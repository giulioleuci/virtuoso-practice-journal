import { useEffect, useRef, useState } from "react";
import type { ClickLevel, Meter } from "@/domain/constants/clickLevels";
import { audible, barBeats, beatSeconds, beatSubdivisions } from "@/domain/logic/click";

interface Settings { bpm: number; beatsPerBar: number; muted: boolean; click?: ClickLevel; meter?: Meter; subdivisionClicks?: boolean }

type Sound = "accent" | "beat" | "subdivision";
const SOUNDS: Record<Sound, { type: OscillatorType; hz: number; gain: number; decay: number }> = {
  accent: { type: "square", hz: 1600, gain: 0.5, decay: 0.06 },
  beat: { type: "square", hz: 1100, gain: 0.32, decay: 0.06 },
  // Soft, rounder tick so subdivisions never compete with the beat.
  subdivision: { type: "sine", hz: 2400, gain: 0.12, decay: 0.03 },
};

const click = (ctx: AudioContext, when: number, sound: Sound) => {
  const { type, hz, gain: peak, decay } = SOUNDS[sound];
  const osc = ctx.createOscillator();
  const gain = ctx.createGain();
  osc.frequency.value = hz;
  osc.type = type;
  gain.gain.setValueAtTime(0.0001, when);
  gain.gain.exponentialRampToValueAtTime(peak, when + 0.005);
  gain.gain.exponentialRampToValueAtTime(0.0001, when + decay);
  osc.connect(gain).connect(ctx.destination);
  osc.start(when);
  osc.stop(when + decay + 0.01);
};

/** Click engine: beats are scheduled ahead on the audio clock; timers only wake the scheduler, so a busy main thread
 *  cannot drift the beat. Hidden tabs wake about once a second, so the horizon grows there. */
export function useMetronome(settings: Settings) {
  const [on, setOn] = useState(false);
  const [pulse, setPulse] = useState(0);
  const ctxRef = useRef<AudioContext | null>(null);
  // Read by the scheduler on every wake-up, so tempo, meter and mute changes apply without restarting the bar.
  const live = useRef(settings);
  live.current = settings;

  const ensureCtx = () => {
    if (!ctxRef.current) {
      const Ctor: typeof AudioContext =
        (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext ?? AudioContext;
      ctxRef.current = new Ctor();
    }
    if (ctxRef.current.state === "suspended") ctxRef.current.resume().catch(() => undefined);
    return ctxRef.current;
  };

  useEffect(() => {
    if (!on) return;
    const ctx = ensureCtx();
    let beat = 0;
    let next = ctx.currentTime + 0.05;
    let last = next - 60 / live.current.bpm;
    let scheduledBpm = live.current.bpm;
    let scheduledMeter = live.current.meter;
    const pulses: number[] = [];
    const schedule = () => {
      const { bpm, muted, click: level, meter } = live.current;
      const beatsPerBar = barBeats(meter, live.current.beatsPerBar);
      if (meter !== scheduledMeter) {
        // The beat in flight keeps the length it was scheduled with; the new meter starts on its next downbeat.
        beat = Math.ceil(beat / beatsPerBar) * beatsPerBar;
        scheduledMeter = meter;
        scheduledBpm = bpm;
      } else if (bpm !== scheduledBpm) {
        next = Math.max(last + beatSeconds(meter, beat - 1, bpm), ctx.currentTime);
        scheduledBpm = bpm;
      }
      // Skip missed beats after suspension; durations differ per beat in irregular bars, so step one at a time.
      const lateStart = next;
      while (next < ctx.currentTime) { next += beatSeconds(meter, beat, bpm); beat += 1; }
      if (next !== lateStart) last = next - beatSeconds(meter, beat - 1, bpm);
      const horizon = ctx.currentTime + (document.hidden ? 1.5 : 0.1);
      while (next < horizon) {
        if (!muted && audible(beat, beatsPerBar, level)) {
          click(ctx, next, beat % beatsPerBar === 0 ? "accent" : "beat");
          // Subdivisions follow their beat: a silenced beat keeps its subdivisions silent too.
          const parts = beatSubdivisions(meter, beat), length = beatSeconds(meter, beat, bpm);
          if (live.current.subdivisionClicks) for (let k = 1; k < parts; k++) click(ctx, next + k * length / parts, "subdivision");
        }
        const shown = beat + 1;
        pulses.push(window.setTimeout(() => setPulse(shown), Math.max(0, (next - ctx.currentTime) * 1000)));
        last = next;
        next += beatSeconds(meter, beat, bpm);
        beat += 1;
      }
    };
    schedule();
    const id = window.setInterval(schedule, 25);
    return () => { clearInterval(id); pulses.forEach(clearTimeout); setPulse(0); };
  }, [on]);

  useEffect(() => () => { ctxRef.current?.close().catch(() => undefined); }, []);

  /** The audio context is created and resumed inside the tap: mobile browsers only unlock audio there. */
  const toggle = () => { if (!on) ensureCtx(); setOn((v) => !v); };
  return { on, pulse, toggle };
}
