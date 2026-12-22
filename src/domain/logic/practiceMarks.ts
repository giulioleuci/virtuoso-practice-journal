import type { SegmentEntry, SegmentMark } from "../entities/common";
import type { Segment } from "../entities/library";
import type { SubtaskOrder } from "../entities/task";
import { alignMarks, lastMarkFor, marksFromPlan, orderSubtasks } from "./plan";

/** Tempo of a section with neither history nor target. */
export const DEFAULT_BPM = 60;
/** Half of a slow target can be slower than anyone starts at. */
const MIN_START_BPM = 30;

/** Marks practice opens with: tempos come later from history (`startingMark`); planned methods are offered, not ticked, so the ones used are the ones the musician picks. */
export const blankMarks = (plan: SegmentEntry[]): SegmentMark[] =>
  marksFromPlan(plan).map((m) => ({ ...m, bpm: undefined, noteVal: undefined, methods: undefined }));

/** Practice marks in the chosen order. Those saved before sections were merged or the piece went whole follow the plan as it is now. */
export function arrangeMarks(plan: SegmentEntry[], saved: SegmentMark[], order: SubtaskOrder, sections: Segment[] | undefined, locale: string, latest?: SegmentMark[]): SegmentMark[] {
  const blank = blankMarks(plan);
  const marks = saved.length ? alignMarks(plan, saved, blank) : blank;
  if (order !== "custom") return orderSubtasks(marks, order, sections, locale, latest);
  const rank = new Map(plan.map((entry, index) => [entry.segmentId, index]));
  return marks.toSorted((a, b) => (rank.get(a.segmentId) ?? rank.size) - (rank.get(b.segmentId) ?? rank.size));
}

/** Where a section starts: its last reached tempo and note value, else half the target, else 60 ♩. A tempo already set stays.
 *  The section resumes with its last meter, but only the planned click level applies: practicing without click is a per-session choice. */
export function startingMark(m: SegmentMark, latest: SegmentMark[]): SegmentMark {
  if (m.bpm !== undefined) return m;
  const prev = lastMarkFor(latest, m);
  return {
    ...m,
    beatsPerBar: m.beatsPerBar ?? prev?.beatsPerBar, meter: m.meter ?? prev?.meter, accents: m.accents ?? prev?.accents,
    dropout: m.dropout ?? prev?.dropout, polyBeats: m.polyBeats ?? prev?.polyBeats,
    subdivisionPulse: m.subdivisionPulse ?? prev?.subdivisionPulse, subdivisionClicks: m.subdivisionClicks ?? prev?.subdivisionClicks,
    bpm: prev?.bpm ?? (m.targetBpm ? Math.max(MIN_START_BPM, Math.round(m.targetBpm / 2)) : DEFAULT_BPM),
    noteVal: (prev?.bpm === undefined ? undefined : prev.noteVal) ?? m.targetNoteVal ?? "quarter",
  };
}
