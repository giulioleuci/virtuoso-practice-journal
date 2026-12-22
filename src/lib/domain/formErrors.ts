/** Blocking problems of the forms, as messages ready to show. */
import type { SegmentEntry, SegmentMark } from "@/domain/entities/common";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import type { LibraryItem } from "@/domain/entities/library";
import type { Task } from "@/domain/entities/task";
import { methodsPending } from "@/domain/logic/plan";
import { missingRatings } from "@/domain/logic/sessionMetrics";
import { bpmSchema, flattenErrors, libraryItemInputSchema, newSessionInputSchema, segmentInputSchema, sessionInputSchema } from "@/lib/schemas";
import type { RecurrenceState } from "./taskForm";

type Translate = (key: string, vars?: Record<string, string | number>) => string;

const methodErrors = (marks: SegmentMark[], t: Translate) => {
  const unanswered = methodsPending(marks);
  return unanswered ? [t("methods.missingSummary", { count: unanswered })] : [];
};

/** Blocking problems of a new session, the first kind found: something studied, every studied section fully rated, valid fields. */
export function newSessionErrors(notes: string, marks: SegmentMark[], t: Translate): string[] {
  if (!marks.length) return [t("rating.pickStudied")];
  const missing = (rating: ReturnType<typeof missingRatings>[number]) => marks.filter((m) => missingRatings(m).includes(rating)).length;
  const unrated = missing("confidence");
  if (unrated) return [t("rating.missingSummary", { count: unrated })];
  const tense = missing("relaxation");
  if (tense) return [t("rating.missingRelaxation", { count: tense })];
  const pending = methodErrors(marks, t);
  return pending.length ? pending : flattenErrors(newSessionInputSchema.safeParse({ notes, marks }));
}

/** Blocking problems of an edited session, all at once. Ratings stay optional: old sessions may lack them. */
export const editedSessionErrors = (date: string, notes: string, marks: SegmentMark[], t: Translate): string[] => [
  ...(date ? [] : [t("session.dateRequired")]),
  ...(marks.length ? [] : [t("rating.pickStudied")]),
  ...methodErrors(marks, t),
  ...flattenErrors(sessionInputSchema.safeParse({ notes, marks })),
];

/** Problems of a task, new or edited. */
export function taskErrors(task: Partial<Pick<Task, "subjectId" | "linkType" | "itemId" | "collectionId">> & { title: string; date: string; plan: SegmentEntry[] }, t: Translate): string[] {
  const e: string[] = [];
  if (!task.subjectId) e.push(t("errors.pickSubject"));
  if (task.linkType === "item" && !task.itemId) e.push(t("errors.pickItem"));
  if (task.linkType === "collection" && !task.collectionId) e.push(t("errors.pickCollection"));
  if (!task.title.trim()) e.push(t("errors.titleRequired"));
  if (!task.date) e.push(t("errors.dateRequired"));
  if (task.plan.some((entry) => entry.bpm !== undefined && !bpmSchema.safeParse(entry.bpm).success)) e.push(t("errors.bpmRange"));
  return e;
}

/** Problems of the "repeat" choices of a new task. */
export function recurrenceErrors(rec: RecurrenceState, nextLessonDate: string | undefined, t: Translate): string[] {
  if (!rec.enabled) return [];
  const e: string[] = [];
  if (rec.kind === "weekdays" && !rec.days.length) e.push(t("errors.pickOneDay"));
  if (rec.kind === "interval" && (rec.everyX < 1 || rec.everyX > 60)) e.push(t("errors.intervalRange"));
  if (rec.endMode === "date" && !rec.endDate) e.push(t("errors.setEndDate"));
  if (rec.endMode === "nextLesson" && !nextLessonDate) e.push(t("errors.noUpcomingLesson"));
  if (rec.endMode === "count" && (rec.occurrences < 1 || rec.occurrences > 200)) e.push(t("errors.occurrencesRange"));
  return e;
}

/** Problems of a teacher's weekly schedule. */
export function lessonRuleErrors(rule: Partial<Pick<LessonRecurrence, "subjectId">> & Pick<LessonRecurrence, "teacher" | "startDate" | "schedules">, t: Translate): string[] {
  const e: string[] = [];
  if (!rule.subjectId) e.push(t("errors.pickSubject"));
  if (!rule.teacher.trim()) e.push(t("errors.teacherRequired"));
  if (!rule.startDate) e.push(t("errors.dateRequired"));
  if (!rule.schedules.length) e.push(t("teacher.schedules"));
  if (rule.schedules.some((s) => !s.startTime || !s.endTime || s.startTime >= s.endTime)) e.push(t("errors.endTimeAfterStart"));
  return e;
}

/** Problems of a library item and its sections, each message once. */
export function libraryItemErrors(item: Partial<LibraryItem>, segments: unknown[], t: Translate): string[] {
  const parsed = libraryItemInputSchema.safeParse(item);
  const e = (parsed.error?.issues ?? []).map(({ path: [field] }) => t(
    field === "title" ? "errors.titleRequired" : field === "subjectId" ? "errors.pickSubject"
      : field === "targetBpm" && (item.targetBpm === undefined || item.noteVal === undefined) ? "library.error.tempoPair" : "library.error.fields"));
  if (segments.some((s) => !segmentInputSchema.safeParse(s).success)) e.push(t("segments.invalid"));
  return [...new Set(e)];
}
