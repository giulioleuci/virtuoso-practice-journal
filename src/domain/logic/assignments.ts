import type { HelpRequest } from "../entities/helpRequest";
import type { Assignment, Lesson, LessonRecurrence } from "../entities/lesson";
import type { LibraryItem } from "../entities/library";
import type { Task } from "../entities/task";

/** Homework still to do: unplanned, or planned with at least one linked task not yet done or skipped. */
export function isOpenAssignment(a: Pick<Assignment, "taskIds" | "ignored">, activeTasks: Map<number | undefined, Pick<Task, "done" | "skipped">>): boolean {
  if (a.ignored) return false;
  const linked = a.taskIds.flatMap((id) => activeTasks.get(id) ?? []);
  return linked.length === 0 || linked.some((t) => !t.done && !t.skipped);
}

/** Homework of a teacher's past lessons still to do, oldest first. */
export function openHomework(recurrence: Pick<LessonRecurrence, "id" | "subjectId">, assignments: Assignment[], lessons: Lesson[], tasks: Task[]): Assignment[] {
  const lessonIds = new Set(lessons.filter((l) => l.recurrenceId === recurrence.id && l.subjectId === recurrence.subjectId).map((l) => l.id));
  const activeTasks = new Map(tasks.map((task) => [task.id, task]));
  return assignments.filter((a) => lessonIds.has(a.lessonId) && isOpenAssignment(a, activeTasks)).sort((a, b) => a.createdAt - b.createdAt);
}

/** Questions about the material of one subject. */
export function questionsOn(subjectId: number, requests: HelpRequest[], items: LibraryItem[]): HelpRequest[] {
  const subjects = new Map(items.map((i) => [i.id, i.subjectId]));
  return requests.filter((h) => h.itemId !== undefined && subjects.get(h.itemId) === subjectId);
}
