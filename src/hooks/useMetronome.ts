import { useEffect, useRef, useState } from "react";
import { AudioContext, type OscillatorType } from "react-native-audio-api";
import { appHidden, onAppVisibility } from "@/ui/app";
import type { BeatAccent, ClickLevel, Dropout, Meter } from "@/domain/constants/clickLevels";
import { accentAt, audible, barBeats, beatSeconds, beatSubdivisions, countInBeats } from "@/domain/logic/click";
import { dropoutDecider } from "@/domain/logic/dropout";
import { useLatest } from "./useLatest";

interface Settings {
  bpm: number; beatsPerBar: number; muted: boolean; click?: ClickLevel; meter?: Meter; subdivisionClicks?: boolean;
  accents?: readonly BeatAccent[]; dropout?: Dropout; polyBeats?: number; countIn?: number;
}

const SOUNDS = {
  strong: { type: "square", hz: 1600, gain: 0.5, decay: 0.06 },
  medium: { type: "square", hz: 1350, gain: 0.4, decay: 0.06 },
  weak: { type: "square", hz: 1100, gain: 0.32, decay: 0.06 },
  // Soft, rounder tick so subdivisions never compete with the beat.
  subdivision: { type: "sine", hz: 2400, gain: 0.12, decay: 0.03 },
  poly: { type: "triangle", hz: 660, gain: 0.45, decay: 0.08 },
  count: { type: "sine", hz: 880, gain: 0.4, decay: 0.05 },
  cue: { type: "sine", hz: 1320, gain: 0.5, decay: 0.25 },
} as const satisfies Record<string, { type: OscillatorType; hz: number; gain: number; decay: number }>;
type Sound = keyof typeof SOUNDS;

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
  const [count, setCount] = useState(0);
  const [run, setRun] = useState(0);
  const ctxRef = useRef<AudioContext | null>(null);
  // Read by the scheduler on every wake-up, so tempo, meter and mute changes apply without restarting the bar.
  const live = useLatest(settings);

  const ensureCtx = () => {
    if (!ctxRef.current) {
      ctxRef.current = new AudioContext();
    }
    if (ctxRef.current.state === "suspended") ctxRef.current.resume().catch(() => undefined);
    return ctxRef.current;
  };

  useEffect(() => {
    if (!on) return;
    const ctx = ensureCtx();
    const first = live.current;
    const initialBeats = barBeats(first.meter, first.beatsPerBar);
    const countBar = initialBeats === 1 ? 4 : initialBeats;
    const begin = -countInBeats(first.countIn ?? 0, initialBeats);
    let beat = begin;
    let next = ctx.currentTime + 0.05;
    let last = next - 60 / live.current.bpm;
    let scheduledBpm = live.current.bpm;
    let scheduledMeter = live.current.meter;
    let dropoutKey = JSON.stringify(first.dropout);
    let decide = dropoutDecider(first.dropout);
    let barSilent = false;
    const pulses = new Set<ReturnType<typeof setTimeout>>();
    const atBeat = (fn: () => void) => {
      const timer = setTimeout(() => {
        pulses.delete(timer);
        fn();
      }, Math.max(0, (next - ctx.currentTime) * 1000));
      pulses.add(timer);
    };
    const playPolyrhythm = (length: number) => {
      const { meter, polyBeats } = live.current;
      if (meter === "3:2" && beat % 2 === 0) {
        for (let k = 0; k < 3; k++) click(ctx, next + k * 2 * length / 3, "poly");
      }
      if (polyBeats && beat % polyBeats === 0) click(ctx, next, "poly");
    };
    const playBeat = (length: number, beatsPerBar: number) => {
      const { muted, accents, click: level, meter, subdivisionClicks } = live.current;
      if (beat % beatsPerBar === 0) barSilent = decide(beat / beatsPerBar);
      if (muted || barSilent) return;
      const accent = accentAt(beat, beatsPerBar, accents);
      if (accent !== "mute") {
        const sounds = audible(beat, beatsPerBar, level);
        if (sounds) click(ctx, next, accent);
        if (level === "offbeat" || (sounds && subdivisionClicks)) {
          const parts = beatSubdivisions(meter, beat);
          for (let k = 1; k < parts; k++) click(ctx, next + k * length / parts, level === "offbeat" ? "weak" : "subdivision");
        }
      }
      playPolyrhythm(length);
    };
    const syncClock = (beatsPerBar: number) => {
      const { bpm, meter } = live.current;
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
    };
    const schedule = () => {
      const { bpm, muted, meter, dropout } = live.current;
      const key = JSON.stringify(dropout);
      if (key !== dropoutKey) {
        dropoutKey = key;
        decide = dropoutDecider(dropout);
      }
      const beatsPerBar = barBeats(meter, live.current.beatsPerBar);
      syncClock(beatsPerBar);
      const horizon = ctx.currentTime + (appHidden() ? 1.5 : 0.1);
      while (next < horizon) {
        const length = beatSeconds(meter, beat, bpm);
        if (beat < 0) {
          if (!muted) click(ctx, next, "count");
          const shown = (beat - begin) % countBar + 1;
          atBeat(() => setCount(shown));
        } else {
          if (beat === 0) atBeat(() => setCount(0));
          playBeat(length, beatsPerBar);
          const shown = beat + 1;
          atBeat(() => setPulse(shown));
        }
        last = next;
        next += length;
        beat += 1;
      }
    };
    schedule();
    const id = setInterval(schedule, 25);
    // Android stops timers in the background: there, the end of a silent tone wakes the scheduler.
    let stopped = false;
    const wake = () => {
      if (stopped || !appHidden()) return;
      schedule();
      const tone = ctx.createOscillator();
      const mute = ctx.createGain();
      mute.gain.value = 0;
      tone.onended = wake;
      tone.connect(mute).connect(ctx.destination);
      tone.start(ctx.currentTime);
      tone.stop(ctx.currentTime + 0.5);
    };
    const unsubscribe = onAppVisibility(wake);
    return () => { stopped = true; unsubscribe(); clearInterval(id); pulses.forEach(timer => clearTimeout(timer)); setPulse(0); setCount(0); };
  }, [on, run, live]);

  useEffect(() => () => { ctxRef.current?.close().catch(() => undefined); }, []);

  /** The audio context is created and resumed inside the tap: mobile browsers only unlock audio there. */
  const toggle = () => { if (!on) ensureCtx(); setOn((v) => !v); };
  /** Start over from the count-in (a new section chosen by hand); does nothing while stopped. */
  const restart = () => { if (on) setRun((r) => r + 1); };
  /** Two soft high pings to flag the end of a timed block, running or not. */
  const cue = () => { const ctx = ensureCtx(); click(ctx, ctx.currentTime + 0.01, "cue"); click(ctx, ctx.currentTime + 0.2, "cue"); };
  return { on, pulse, count, toggle, restart, cue };
}
