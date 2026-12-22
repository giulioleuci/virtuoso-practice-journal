import { BPM_MAX, BPM_MIN, NOTE_VALUES, type NoteVal } from "../constants/noteValues";
import type { SegmentMark, Tempo, TempoStep } from "../entities/common";

const weights: Record<NoteVal, number> = { whole: 16, half: 8, quarter: 4, eighth: 2, sixteenth: 1, "dotted-half": 12, "dotted-quarter": 6, "dotted-eighth": 3 };
export const normalizedTempo = (tempo: Tempo): number => tempo.bpm * weights[tempo.noteVal];
export const convertTempo = (tempo: Tempo, noteVal: NoteVal): number => normalizedTempo(tempo) / weights[noteVal];
export const clampBpm = (bpm: number): number => Math.min(BPM_MAX, Math.max(BPM_MIN, bpm));
export const compareTempos = (a: Tempo, b: Tempo): number => Math.sign(normalizedTempo(a) - normalizedTempo(b));
/** The slowest of `items` (earliest on ties): a missing note value counts as a quarter, a missing tempo as never slowest. */
export const slowest = <T>(items: readonly T[], tempoOf: (item: T) => Partial<Tempo> = (item) => item as Partial<Tempo>): T => {
  const speed = (item: T) => { const { bpm, noteVal = "quarter" } = tempoOf(item); return bpm === undefined ? Infinity : normalizedTempo({ bpm, noteVal }); };
  return items.reduce((a, b) => (speed(b) < speed(a) ? b : a));
};

/** A result reached without study methods: the only kind that counts toward readiness and tempo progression. */
export const isClean = (mark: Pick<SegmentMark, "assisted">): boolean => !mark.assisted;

export function tempoShortfall(mark: SegmentMark, goal?: Tempo): number | undefined {
  if (mark.bpm === undefined || mark.noteVal === undefined) return undefined;
  const target = goal ?? (mark.targetBpm !== undefined && mark.targetNoteVal !== undefined
    ? { bpm: mark.targetBpm, noteVal: mark.targetNoteVal } : undefined);
  if (!target) return undefined;
  const expected = normalizedTempo(target);
  const reached = normalizedTempo({ bpm: mark.bpm, noteVal: mark.noteVal });
  return expected > 0 && reached > 0 ? Math.max(0, 1 - reached / expected) : undefined;
}

type TempoGoal = { targetBpm?: number; noteVal?: NoteVal };
/** The target tempo stored on a material or section, when complete. */
export const goalOf = (value?: TempoGoal): Tempo | undefined => value?.targetBpm !== undefined && value.noteVal !== undefined ? { bpm: value.targetBpm, noteVal: value.noteVal } : undefined;

/** Every section has a latest result, alone or in a group, holding its target tempo (the section's, else the item's, else the one
 *  planned then) at `minConfidence` or more. */
export const wholePieceReady = (sections: (TempoGoal & { id: number })[], item: TempoGoal, latest: SegmentMark[], minConfidence: number): boolean =>
  sections.length > 0 && sections.every(section => latest.some(mark =>
    isClean(mark) && (mark.segmentId === section.id || !!mark.with?.includes(section.id)) && (mark.confidence ?? 0) >= minConfidence && tempoShortfall(mark, goalOf(section) ?? goalOf(item)) === 0));

export function stepTempo(current: Tempo, step: TempoStep, direction: "increase" | "decrease", percent?: { baseBpm: number; ceiling?: Tempo }): Tempo | undefined {
  const sign = direction === "increase" ? 1 : -1;
  let speed: number;
  if (step.kind === "percent") {
    let bpm = Math.round(current.bpm + sign * (step.value / 100) * (percent?.baseBpm ?? current.bpm));
    if (direction === "increase") bpm = Math.max(bpm, Math.floor(current.bpm) + 1);
    else if (bpm === current.bpm) bpm--;
    if (percent?.ceiling && bpm >= convertTempo(percent.ceiling, current.noteVal)) return percent.ceiling;
    if (bpm <= 0) return undefined;
    speed = normalizedTempo({ bpm, noteVal: current.noteVal });
  } else speed = normalizedTempo(current) + sign * normalizedTempo({ bpm: step.value, noteVal: step.noteVal });
  return representTempo(speed, current.noteVal, step);
}

function representTempo(speed: number, preferred: NoteVal, step: TempoStep): Tempo | undefined {
  if (!Number.isFinite(speed) || speed <= 0) return undefined;
  const candidates = [preferred, ...(step.kind === "fixed" ? [step.noteVal] : []), ...NOTE_VALUES];
  for (const noteVal of candidates) {
    const bpm = speed / weights[noteVal];
    if (Number.isInteger(bpm) && bpm >= BPM_MIN && bpm <= BPM_MAX) return { bpm, noteVal };
  }
}
