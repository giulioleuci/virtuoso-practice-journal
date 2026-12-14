import { compareTempos, normalizedTempo } from "./tempo";
import type { RatingKey, SegmentMark } from "../entities/common";

/** Mark with the highest tempo, carrying its note value. */
export const topMark = (marks: SegmentMark[]): SegmentMark | undefined =>
  marks.reduce<SegmentMark | undefined>((best,m) => m.bpm !== undefined && m.noteVal !== undefined && (!best || compareTempos({ bpm: m.bpm,noteVal: m.noteVal },{ bpm: best.bpm!,noteVal: best.noteVal! }) > 0) ? m : best,undefined);

export const topBpm = (marks: SegmentMark[]): number | undefined => topMark(marks)?.bpm;

/** Mean of one rating over the marks that have it. */
export function meanRating(marks: SegmentMark[], key: RatingKey): number | undefined {
  const rated = marks.flatMap((m) => { const value = m[key]; return value ? [value] : []; });
  return rated.length ? rated.reduce((a, b) => a + b, 0) / rated.length : undefined;
}

export const meanConfidence = (marks: SegmentMark[]) => meanRating(marks, "confidence");

/** Ratings a new session still needs on this mark: only confidence is required, mood and focus are optional. */
export const missingRatings = (mark: SegmentMark): RatingKey[] => (mark.confidence === undefined ? ["confidence"] : []);

/** Mean reached/target tempo over the marks holding both (1 = target reached); undefined when none does. */
export function tempoAttainment(marks: SegmentMark[]): number | undefined {
  const ratios = marks.flatMap((m) => {
    if (m.bpm === undefined || m.noteVal === undefined || m.targetBpm === undefined || m.targetNoteVal === undefined) return [];
    const target = normalizedTempo({ bpm: m.targetBpm, noteVal: m.targetNoteVal });
    return target > 0 ? [normalizedTempo({ bpm: m.bpm, noteVal: m.noteVal }) / target] : [];
  });
  return ratios.length ? ratios.reduce((a, b) => a + b, 0) / ratios.length : undefined;
}
