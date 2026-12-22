/** Next-lesson-date resolution (pure), built on the canonical recurrence expander. */
import type { Lesson, LessonRecurrence } from "@/domain/entities/lesson";
import { addDays, parseDayKey } from "@/lib/date";
import { slotForDate, upcomingLessonDates } from "@/lib/recurrence";

export interface NextLessonOpts {
  /** Only consider this subject. */
  subjectId: number;
  /** Find the next lesson strictly after this `YYYY-MM-DD` day. Defaults to today. */
  after?: string;
  /** Already-logged lessons to consider alongside recurrence rules. */
  lessons?: Lesson[];
}

/**
 * The earliest lesson date strictly after `after` for the given subject,
 * considering both logged lessons and recurrence rules. Returns undefined when
 * none falls within the horizon.
 */
export function nextLessonDate(
  recurrences: LessonRecurrence[],
  opts: NextLessonOpts,
): string | undefined {
  const { subjectId, after, lessons = [] } = opts;
  const anchor = after ?? null;
  const from = anchor ? addDays(parseDayKey(anchor), 1) : new Date();
  const limit = addDays(anchor ? parseDayKey(anchor) : new Date(), 365);

  const candidates: string[] = [];

  for (const l of lessons) {
    if (l.subjectId === subjectId && (!anchor || l.date > anchor)) candidates.push(l.date);
  }

  for (const r of recurrences) {
    if (r.subjectId !== subjectId || r.deletedAt) continue;
    for (const d of upcomingLessonDates(r, 8, from)) {
      if (anchor && d <= anchor) continue;
      if (parseDayKey(d) > limit) break;
      candidates.push(d);
    }
  }

  candidates.sort();
  return candidates[0];
}

export interface PlannedLesson { rec: LessonRecurrence; date: string }

/** Coming lessons by day and hour: the next one of each teacher, then the ones after. */
export function lessonAgenda(recurrences: LessonRecurrence[], from = new Date()): { next: PlannedLesson[]; later: PlannedLesson[] } {
  const startOf = ({ rec, date }: PlannedLesson) => slotForDate(rec, date)?.startTime ?? "";
  const all = recurrences.flatMap((rec) => upcomingLessonDates(rec, 3, from).map((date) => ({ rec, date })))
    .sort((a, b) => a.date.localeCompare(b.date) || startOf(a).localeCompare(startOf(b)));
  const next = all.filter((l) => all.find((o) => o.rec.id === l.rec.id) === l);
  return { next, later: all.filter((l) => !next.includes(l)) };
}
