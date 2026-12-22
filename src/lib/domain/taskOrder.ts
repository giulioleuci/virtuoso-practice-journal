import { TASK_IMPORTANCE, type Task, type TaskImportance } from "@/domain/entities/task";
import type { StudyRoutine } from "@/domain/entities/studyRoutine";

export type DiaryTaskOrder = "routine" | "title" | "created";

export const importanceRank = (importance: TaskImportance = "medium") => TASK_IMPORTANCE.indexOf(importance);

export function routineTaskOrder(task: Task, routine: StudyRoutine): number {
  const index = routine.groups.findIndex(group =>
    (group.combine && task.linkType === "free" && task.title === group.name) || group.pool.some(entry =>
      entry.type === "item" ? entry.id === task.itemId :
      entry.type === "collection" ? entry.id === task.collectionId :
      task.plan.some(section => section.segmentId === entry.id)));
  return index < 0 ? Infinity : index;
}

export function sortDiaryTasks(tasks: Task[], routines: StudyRoutine[], order: DiaryTaskOrder, locale: string): Task[] {
  const byId = new Map(routines.map(routine => [routine.id, routine]));
  const ranks = new Map(tasks.map(task => {
    const routine = byId.get(task.studyRoutineId);
    return [task, routine ? routineTaskOrder(task, routine) : Infinity];
  }));
  return tasks.toSorted((a, b) => {
    const done = Number(a.done) - Number(b.done);
    if (done) return done;
    if (order === "routine") {
      const importance = importanceRank(a.importance) - importanceRank(b.importance);
      if (importance) return importance;
      const origin = Number(b.studyRoutineId !== undefined) - Number(a.studyRoutineId !== undefined);
      if (origin) return origin;
    }
    if (order === "routine" && a.studyRoutineId !== undefined && b.studyRoutineId !== undefined) {
      const routine = a.studyRoutineId - b.studyRoutineId || ranks.get(a) - ranks.get(b);
      if (routine) return routine;
    }
    if (order === "title") {
      const title = a.title.localeCompare(b.title, locale, { numeric: true, sensitivity: "base" });
      if (title) return title;
    }
    return a.createdAt - b.createdAt || (a.id ?? 0) - (b.id ?? 0);
  });
}

/** The day's tasks in order, with neighbours of the same subject gathered under one heading. */
export function diaryTaskGroups(tasks: Task[], routines: StudyRoutine[], order: DiaryTaskOrder, locale: string): { subjectId: number; items: Task[] }[] {
  const groups: { subjectId: number; items: Task[] }[] = [];
  for (const task of sortDiaryTasks(tasks, routines, order, locale)) {
    const previous = groups.at(-1);
    if (previous?.subjectId === task.subjectId) previous.items.push(task);
    else groups.push({ subjectId: task.subjectId, items: [task] });
  }
  return groups;
}
