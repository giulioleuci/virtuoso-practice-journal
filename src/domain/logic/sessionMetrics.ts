import { compareTempos, normalizedTempo } from "./tempo";
import type { RatingKey, SegmentMark, Tempo } from "../entities/common";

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

/** Ratings a new session still needs on this mark: confidence, plus relaxation when the progression rule counts it; mood and focus are optional. */
export const missingRatings = (mark: SegmentMark): RatingKey[] => [
  ...(mark.confidence === undefined ? ["confidence" as const] : []),
  ...(mark.progression?.minRelaxation !== undefined && mark.relaxation === undefined ? ["relaxation" as const] : []),
];

/** Mean reached/target tempo over the marks that have both (1 = target reached); `goal` overrides the target stored in a mark. */
export function tempoAttainment(marks: SegmentMark[], goal: (mark: SegmentMark) => Tempo | undefined = () => undefined): number | undefined {
  const ratios = marks.flatMap((m) => {
    const target = goal(m) ?? (m.targetBpm !== undefined && m.targetNoteVal !== undefined ? { bpm: m.targetBpm, noteVal: m.targetNoteVal } : undefined);
    if (m.bpm === undefined || m.noteVal === undefined || !target) return [];
    const expected = normalizedTempo(target);
    return expected > 0 ? [normalizedTempo({ bpm: m.bpm, noteVal: m.noteVal }) / expected] : [];
  });
  return ratios.length ? ratios.reduce((a, b) => a + b, 0) / ratios.length : undefined;
}
