/** Period and contents of the printed practice summary (pure). */
import type { NoteVal, Tempo } from "@/domain/entities/common";
import type { Assignment, Lesson } from "@/domain/entities/lesson";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { Session } from "@/domain/entities/session";
import { entryKey, members } from "@/domain/logic/plan";
import { topMark } from "@/domain/logic/sessionMetrics";
import { compareTempos, convertTempo } from "@/domain/logic/tempo";
import { parseDayKey, shiftDay } from "@/lib/date";

const PRESET_DAYS = { week: 7, fortnight: 14, month: 30 } as const;
export const SUMMARY_PRESETS = ["week", "fortnight", "month", "custom"] as const;
export type SummaryPreset = (typeof SUMMARY_PRESETS)[number];

/** Days the summary covers. A custom range typed backwards is read as swapped. The last of `lessons` before the period end starts it
 *  the day after: it can only shorten the period, never widen it. */
export function summaryPeriod(preset: SummaryPreset, custom: { from: string; to: string }, today: string, lessons: Pick<Lesson, "date">[]) {
  const [rangeFrom, to] = preset === "custom" ? [custom.from, custom.to].sort() : [shiftDay(today, 1 - PRESET_DAYS[preset]), today];
  const cutoff = to < today ? to : today;
  const lastLesson = lessons.map((l) => l.date).filter((date) => date < cutoff && date >= rangeFrom).sort().at(-1);
  const from = lastLesson ? shiftDay(lastLesson, 1) : rangeFrom;
  const days = Math.round((parseDayKey(to).getTime() - parseDayKey(from).getTime()) / 864e5) + 1;
  return {
    from, to, days,
    /** Homework given at the lesson that opens the period belongs to it. */
    lessonFrom: lastLesson ?? rangeFrom,
    /** As many days right before the period, for the tempo comparison. */
    previous: { from: shiftDay(from, -days), to: shiftDay(from, -1) },
  };
}

/** Homework of the `lessons` held in [from, to], ignored homework left out. */
export function assignmentsBetween(assignments: Assignment[], lessons: Lesson[], from: string, to: string): Assignment[] {
  const ids = new Set(lessons.filter((l) => l.date >= from && l.date <= to).map((l) => l.id));
  return assignments.filter((a) => ids.has(a.lessonId) && !a.ignored);
}

interface SummaryRow {
  key: string;
  title: string;
  /** Sessions that studied it. */
  count: number;
  top?: Tempo;
  /** Change of the top tempo from the previous period, in the target's note value (else the reached one's). */
  delta?: number;
}
export interface PieceRow extends SummaryRow { composer?: string; fragments: SummaryRow[] }

const faster = (best: Tempo | undefined, { bpm, noteVal }: Partial<Tempo>): Tempo | undefined =>
  bpm !== undefined && noteVal !== undefined && (!best || compareTempos({ bpm, noteVal }, best) > 0) ? { bpm, noteVal } : best;

const pieceKey = (s: Session, title: string) =>
  s.itemId !== undefined ? `item:${s.itemId}` : s.taskId !== undefined ? `task:${s.taskId}` : `free:${s.subjectId}:${title}`;

/** One row per material studied in `sessions`, most studied first, with one fragment per section or group of sections. */
export function pieceReport(sessions: Session[], previous: Session[], items: LibraryItem[], segments: Segment[], untitled: string): PieceRow[] {
  const before = new Map<string, Tempo | undefined>();
  for (const s of previous) {
    const key = pieceKey(s, s.snapshot?.itemTitle ?? s.snapshot?.taskTitle ?? "");
    for (const m of s.marks) for (const k of m.segmentId === undefined ? [key] : [key, `${key}#${entryKey(m)}`]) before.set(k, faster(before.get(k), m));
  }
  const itemById = new Map(items.map((item) => [item.id, item]));
  const segmentName = new Map(segments.map((segment) => [segment.id, segment.label]));
  type Tally = Omit<SummaryRow, "delta"> & { target?: NoteVal };
  const pieces = new Map<string, Tally & { composer?: string; fragments: Map<string, Tally> }>();
  for (const s of sessions) {
    const item = s.itemId === undefined ? undefined : itemById.get(s.itemId);
    const title = item?.title ?? s.snapshot?.itemTitle ?? s.snapshot?.taskTitle ?? untitled;
    const key = pieceKey(s, title), top = topMark(s.marks);
    const piece = pieces.get(key) ?? { key, title, composer: item?.composer ?? s.snapshot?.itemComposer, count: 0, fragments: new Map<string, Tally>() };
    pieces.set(key, piece);
    piece.count++;
    if (top) piece.top = faster(piece.top, top);
    piece.target ??= top?.targetNoteVal;
    const seen = new Set<string>();
    for (const m of s.marks) {
      if (m.segmentId === undefined) continue;
      // A group is its own fragment, named after its sections.
      const id = entryKey(m);
      const fragment = piece.fragments.get(id) ?? { key: `${key}#${id}`, title: members(m).map((x) => segmentName.get(x) ?? untitled).join(" + "), count: 0 };
      piece.fragments.set(id, fragment);
      if (!seen.has(id)) fragment.count++;
      seen.add(id);
      fragment.top = faster(fragment.top, m);
      fragment.target ??= m.targetNoteVal;
    }
  }
  const row = ({ target, ...tally }: Tally): SummaryRow => {
    const now = tally.top, then = before.get(tally.key);
    const unit = target ?? now?.noteVal;
    return { ...tally, delta: now && then && unit ? Math.round(convertTempo(now, unit) - convertTempo(then, unit)) : undefined };
  };
  return [...pieces.values()].sort((a, b) => b.count - a.count)
    .map(({ composer, fragments, ...piece }) => ({ ...row(piece), composer, fragments: [...fragments.values()].map(row) }));
}
