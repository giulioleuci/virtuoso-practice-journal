import { useEffect, useRef, useState } from "react";
import { nextPhase, type BlockPhase } from "@/domain/logic/blocks";
import { scheduleBlockEnd } from "@/lib/platform";
import { useCountdown } from "./useCountdown";

interface Options {
  /** Planned minutes per section: blocks run once a section has some. */
  minutes: (number | undefined)[];
  metronome: { on: boolean; pulse: number; beatsPerBar: number; toggle: () => void; cue: () => void };
  /** Shown by the phone when a block ends while the app is hidden. */
  notice: { title: string; body: string };
  /** The section whose turn (or break) it is. */
  onSection: (index: number) => void;
  onDone: () => void;
}

/** Timed blocks: sections run one after another for their planned minutes. Rounds, breaks and the end cue belong to this practice session only; a pause freezes the block. */
export function usePracticeBlocks({ minutes, metronome, notice, onSection, onDone }: Options) {
  const { on: playing, pulse, beatsPerBar, toggle, cue } = metronome;
  const on = minutes.some(Boolean);
  const [paused, setPaused] = useState(false);
  const [phase, setPhase] = useState<BlockPhase>({ kind: "block", index: 0, round: 0 });
  const [rounds, setRounds] = useState(1);
  const [breakMinutes, setBreakMinutes] = useState(0);
  const [endAt, setEndAt] = useState<number>();
  const [frozenMs, setFrozenMs] = useState<number>();
  const [pendingAdvance, setPendingAdvance] = useState<BlockPhase>();

  const begin = (p: BlockPhase) => {
    setPhase(p); setPendingAdvance(undefined);
    const planned = p.kind === "block" ? minutes[p.index] : p.kind === "break" ? breakMinutes : undefined;
    const ms = planned ? planned * 60000 : undefined;
    setEndAt(ms && !paused ? Date.now() + ms : undefined);
    setFrozenMs(ms && paused ? ms : undefined);
  };
  const advance = (p: BlockPhase) => { if (p.kind !== "done") onSection(p.index); begin(p); };
  const endPhase = () => {
    cue();
    const next = nextPhase(phase, minutes.length, rounds, breakMinutes);
    setEndAt(undefined);
    if (next.kind === "done") { setPhase(next); onDone(); return; }
    if (next.kind === "break") { if (playing) toggle(); return begin(next); }
    // The next section waits for the downbeat so the click is never cut mid-bar.
    if (playing) setPendingAdvance(next); else advance(next);
  };
  useCountdown(endAt, endPhase);
  const started = useRef(false);
  useEffect(() => { if (!started.current && on) { started.current = true; begin(phase); } });
  // Reacts to the metronome's downbeat (an external pulse), so it cannot be derived during render.
  // eslint-disable-next-line react-hooks/exhaustive-deps, react-hooks/set-state-in-effect
  useEffect(() => { if (pendingAdvance && (!playing || (pulse > 0 && (pulse - 1) % beatsPerBar === 0))) advance(pendingAdvance); }, [pendingAdvance, pulse, playing]);
  // Hidden mid-block, the phone notifies when it ends; back in view, or once practice is over, the notification is no longer needed.
  const { title, body } = notice;
  useEffect(() => {
    if (endAt === undefined) return;
    const onVisibility = () => void scheduleBlockEnd(document.visibilityState === "hidden" ? new Date(endAt) : undefined, title, body);
    document.addEventListener("visibilitychange", onVisibility);
    return () => document.removeEventListener("visibilitychange", onVisibility);
  }, [endAt, title, body]);
  useEffect(() => () => void scheduleBlockEnd(undefined, "", ""), []);

  const togglePause = () => {
    if (!paused && endAt !== undefined) { setFrozenMs(Math.max(0, endAt - Date.now())); setEndAt(undefined); }
    if (paused && frozenMs !== undefined) { setEndAt(Date.now() + frozenMs); setFrozenMs(undefined); }
    setPaused(!paused);
  };
  /** A section chosen by hand starts its own block, in the round being played. */
  const jumpTo = (index: number) => { if (on) begin({ kind: "block", index, round: phase.kind === "done" ? 0 : phase.round }); };

  return { on, onBreak: phase.kind === "break", rounds, setRounds, breakMinutes, setBreakMinutes, endAt, frozenMs, paused, togglePause, jumpTo };
}
