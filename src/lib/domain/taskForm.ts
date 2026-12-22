import { schoolYearEnd } from "@/lib/recurrence";
import type { Segment, LibraryItem } from "@/domain/entities/library";
import type { SubtaskOrder, Task, TaskImportance, TaskRecurrence } from "@/domain/entities/task";
import type { TempoProgressionRule } from "@/domain/entities/tempoProgression";
import { planSegmentIds } from "@/domain/logic/plan";
import type { SkipSettings } from "@/domain/logic/skipAlert";

export type EndMode = "never" | "nextLesson" | "date" | "count";

export interface RecurrenceState {
  enabled: boolean;
  kind: "weekdays" | "interval";
  days: number[];
  everyX: number;
  startDate: string;
  endMode: EndMode;
  endDate: string;
  occurrences: number;
}

export function buildRecurrence(state: RecurrenceState, nextLessonDate?: string): TaskRecurrence | undefined {
  if (!state.enabled) return undefined;
  return {
    kind: state.kind,
    days: state.kind === "weekdays" ? state.days.toSorted() : undefined,
    everyXDays: state.kind === "interval" ? state.everyX : undefined,
    startDate: state.startDate,
    endDate:
      state.endMode === "date" && state.endDate
        ? state.endDate
        : state.endMode === "nextLesson" && nextLessonDate
        ? nextLessonDate
        : state.endMode === "never"
        ? schoolYearEnd(new Date())
        : undefined,
    occurrences: state.endMode === "count" ? state.occurrences : undefined,
  };
}

/** Title offered for the picked material: the piece, plus its section or how many. */
export const linkedTitle = (item: Pick<LibraryItem, "title">, sections: Pick<Segment, "label">[], t: (key: string, vars?: Record<string, string | number>) => string): string =>
  sections.length === 0 ? item.title : `${item.title} — ${sections.length === 1 ? sections[0].label : t("library.segments", { count: sections.length })}`;

export type TaskEdit = Pick<Task, "subjectId" | "linkType" | "itemId" | "collectionId" | "title" | "date" | "plan"> & {
  importance: TaskImportance; executionNotes: string;
  /** Sections picked in the form; `planChanged`: their tempo, layers or repetitions were touched too. */
  segmentIds: number[]; planChanged: boolean;
};
/** Traits belonging to the whole series; only the ones present were edited. */
export interface SeriesEdit { tempo?: { rule?: TempoProgressionRule }; skip?: SkipSettings; order?: SubtaskOrder }

/** What saving the edit form writes. Series traits alone leave the activity itself alone; a change kept to this occurrence (`shared` false) marks it as customized, so later changes of its series or routine skip it. */
export function taskPatch(task: Task, edit: TaskEdit, series: SeriesEdit, shared: boolean): { patch: Partial<Task>; sectionsTouched: boolean } {
  const title = edit.title.trim(), executionNotes = edit.executionNotes.trim();
  const sectionsTouched = edit.planChanged || JSON.stringify(edit.segmentIds) !== JSON.stringify(planSegmentIds(task.plan));
  const ownChange = sectionsTouched || edit.subjectId !== task.subjectId || title !== task.title || edit.date !== task.date ||
    edit.itemId !== task.itemId || edit.collectionId !== task.collectionId ||
    executionNotes !== (task.executionNotes ?? "") || edit.importance !== (task.importance ?? "medium");
  const seriesPatch: Partial<Task> = {
    ...(series.tempo && { tempoRule: series.tempo.rule }),
    ...(series.skip && { skipLevels: series.skip.skipLevels, skipWindow: series.skip.skipWindow, skipRunDays: series.skip.skipRunDays }),
    ...(series.order && { subtaskOrder: series.order }),
  };
  if (!ownChange && Object.keys(seriesPatch).length) return { patch: seriesPatch, sectionsTouched };
  const generated = task.studyRoutineId !== undefined || task.recurrenceTaskId !== undefined || !!task.recurrence;
  return { sectionsTouched, patch: {
    ...seriesPatch,
    subjectId: edit.subjectId, linkType: edit.linkType,
    itemId: edit.linkType === "item" ? edit.itemId : undefined,
    collectionId: edit.linkType === "collection" ? edit.collectionId : undefined,
    title, date: edit.date, plan: edit.plan, importance: edit.importance, executionNotes: executionNotes || undefined,
    ...(generated && ownChange && !shared && { customized: true }),
  } };
}
