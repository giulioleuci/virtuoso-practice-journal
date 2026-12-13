import { BPM_MAX, BPM_MIN } from "../constants/noteValues";

/** Taps further apart than this start a new measurement. */
const RESET_MS = 2000;
const KEEP = 9;

/** Add a tap at `now` (ms); the bpm is the mean of the last 8 intervals. */
export function tap(taps: readonly number[], now: number): { taps: number[]; bpm?: number } {
  const last = taps[taps.length - 1];
  const next = last === undefined || now - last > RESET_MS ? [now] : [...taps, now].slice(-KEEP);
  if (next.length < 2) return { taps: next };
  const mean = (now - next[0]) / (next.length - 1);
  return { taps: next, bpm: Math.min(BPM_MAX, Math.max(BPM_MIN, Math.round(60000 / mean))) };
}
