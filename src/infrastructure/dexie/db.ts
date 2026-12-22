import Dexie, { type Table } from "dexie";
import { THEORY_LAYERS } from "@/domain/constants/theoryLayers";
import type { Draft } from "@/domain/entities/common";
import type { Profile } from "@/domain/entities/profile";
import type { Subject, Technique } from "@/domain/entities/common";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { Task } from "@/domain/entities/task";
import { today } from "@/lib/date";
import { pruneSchedule } from "./schedulePrune";
import { withSessionContext } from "@/domain/logic/sessionContext";
import type { Recording } from "@/domain/entities/audio";
import type { Session } from "@/domain/entities/session";
import type { Lesson, LessonFrequency, LessonRecurrence } from "@/domain/entities/lesson";
import type { Collection, CollectionItem } from "@/domain/entities/collection";
import type { HelpRequest } from "@/domain/entities/helpRequest";
import type { StudyRoutine } from "@/domain/entities/studyRoutine";
import type { PerformanceEvent, PerformanceItem } from "@/domain/entities/performance";


class VirtuosoDB extends Dexie {
  declare tempoProgressions: Table<import("@/domain/entities/tempoProgression").TempoProgression, number, Draft<import("@/domain/entities/tempoProgression").TempoProgression>>;
  declare profile: Table<Profile, string>;
  declare subjects: Table<Subject, number, Draft<Subject>>;
  declare techniques: Table<Technique, number, Draft<Technique>>;
  declare library: Table<LibraryItem, number, Draft<LibraryItem>>;
  declare segments: Table<Segment, number, Draft<Segment>>;
  declare tasks: Table<Task, number, Draft<Task>>;
  declare sessions: Table<Session, number, Draft<Session>>;
  declare recordings: Table<Recording, number, Draft<Recording>>;
  declare helpRequests: Table<HelpRequest, number, Draft<HelpRequest>>;
  declare recurrences: Table<LessonRecurrence, number, Draft<LessonRecurrence>>;
  declare lessons: Table<Lesson, number, Draft<Lesson>>;
  declare assignments: Table<import("@/domain/entities/lesson").Assignment, number, Draft<import("@/domain/entities/lesson").Assignment>>;
  declare collections: Table<Collection, number, Draft<Collection>>;
  declare collectionItems: Table<CollectionItem, number, Draft<CollectionItem>>;
  declare studyRoutines: Table<StudyRoutine, number, Draft<StudyRoutine>>;
  declare performances: Table<PerformanceEvent, number, Draft<PerformanceEvent>>;
  declare performanceItems: Table<PerformanceItem, number, Draft<PerformanceItem>>;

  constructor() {
    super("virtuoso");
    this.version(1).stores({ profile: "id", subjects: "++id, name, type", library: "++id, subjectId, kind, title", segments: "++id, itemId", tasks: "++id, date, subjectId, itemId, done", sessions: "++id, taskId, date", helpRequests: "++id, sessionId, itemId, resolved", recurrences: "++id, subjectId", lessons: "++id, recurrenceId, subjectId, date", assignments: "++id, lessonId, transformed" });
    this.version(2).stores({ techniques: "++id, subjectId, name" });
    this.version(3).stores({ subjects: "++id, name, type, deletedAt", library: "++id, subjectId, kind, title, deletedAt", segments: "++id, itemId, deletedAt", tasks: "++id, date, subjectId, itemId, done, deletedAt", recurrences: "++id, subjectId, deletedAt", techniques: "++id, subjectId, name, deletedAt" });
    this.version(4).stores({ collections: "++id, name, composer, defaultSubjectId, deletedAt", collectionItems: "++id, collectionId, itemId, [collectionId+itemId]" });
    this.version(5).stores({ tasks: "++id, date, subjectId, itemId, collectionId, done, deletedAt" }).upgrade(async (tx) => { await tx.table("tasks").toCollection().modify((t: Task & { segmentId?: number; segmentIds?: number[] }) => { if (t.segmentId && !t.segmentIds?.length) t.segmentIds = [t.segmentId]; delete t.segmentId; if (!t.linkType) t.linkType = t.itemId ? "item" : "free"; }); });
    this.version(6).stores({ collections: "++id, name, kind, composer, defaultSubjectId, deletedAt" });
    this.version(7).stores({ studyRoutines: "++id, subjectId, deletedAt", tasks: "++id, date, subjectId, itemId, collectionId, done, deletedAt, studyRoutineId" });
    this.version(8).stores({ tasks: "++id, date, subjectId, itemId, collectionId, done, deletedAt, studyRoutineId, recurrenceTaskId" });
    this.version(9).stores({});
    this.version(10).stores({}).upgrade(async (tx) => { await tx.table("recurrences").toCollection().modify((r: LessonRecurrence & { dayOfWeek?: number; startTime?: string; endTime?: string; frequency?: LessonFrequency }) => { if (!r.schedules || !r.schedules.length) r.schedules = [{ dayOfWeek: r.dayOfWeek ?? 1, startTime: r.startTime ?? "17:00", endTime: r.endTime ?? "18:00", frequency: r.frequency ?? "weekly" }]; delete r.dayOfWeek; delete r.startTime; delete r.endTime; delete r.frequency; }); });
    this.version(11).stores({ pendingAssignments: "++id, subjectId, recurrenceId, createdAt" });
    this.version(12).stores({
      library: "++id, subjectId, kind, title, deletedAt, inRepertoire, nextReviewAt",
      performances: "++id, date, subjectId, deletedAt",
      performanceItems: "++id, eventId, itemId, [eventId+itemId]",
    });
    // v13: tasks/sessions/assignments change shape (plan, marks, taskIds) and pre-release data is not migrated.
    this.version(13).stores({ assignments: "++id, lessonId, *taskIds", pendingAssignments: null }).upgrade(async (tx) => {
      for (const table of ["tasks", "sessions", "assignments", "helpRequests", "studyRoutines"]) await tx.table(table).clear();
    });
    // v14: sessions keep their own subject/content references (task optional); legacy rows are back-filled from their task, never cleared.
    this.version(14).stores({ sessions: "++id, taskId, date, subjectId, itemId" }).upgrade(async (tx) => {
      const sessions = tx.table("sessions");
      await sessions.bulkPut(withSessionContext(await sessions.toArray(), await tx.table("tasks").toArray()));
    });
    // v15: clip metadata (exported with backups); the audio itself lives in the separate "virtuoso-audio" database.
    this.version(15).stores({ recordings: "++id, &uid, sessionId" });
    this.version(16).stores({}).upgrade(async tx => {
      await tx.table("library").toCollection().modify(item => { delete item.studyStatus; });
    });
    // Previously, theory aspects were fixed even when subjects stored an empty list.
    this.version(17).stores({}).upgrade(async tx => {
      await tx.table("subjects").toCollection().modify((subject: Subject) => {
        if (subject.type === "theory" && !subject.layers?.length) subject.layers = [...THEORY_LAYERS];
      });
    });
    this.version(18).stores({
      tempoProgressions: "++id, [owner.kind+owner.id], &[owner.kind+owner.id+contextKey]",
      sessions: "++id, taskId, date, subjectId, itemId, *tempoProgressionIds, *tempoSegmentIds",
    }).upgrade(async tx => {
      await tx.table("sessions").toCollection().modify((s: Session) => {
        s.tempoSegmentIds = [...new Set(s.marks.flatMap(m => m.segmentId === undefined ? [] : [m.segmentId]))].sort((a,b) => a-b);
      });
    });
    // v19: the schedule is written only a rolling window ahead; pre-window future rows are dropped unless touched.
    this.version(19).stores({}).upgrade(tx => pruneSchedule({ tasks: tx.table("tasks"), sessions: tx.table("sessions"), assignments: tx.table("assignments"), studyRoutines: tx.table("studyRoutines") }, today()));
    // v20: index only, no row changes. It holds just the tasks with a recurrence, so series are found without reading every task.
    this.version(20).stores({ tasks: "++id, date, subjectId, itemId, collectionId, done, deletedAt, studyRoutineId, recurrenceTaskId, recurrence.kind" });
  }
}

export const db = new VirtuosoDB();
