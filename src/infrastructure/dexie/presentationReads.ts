import { addedMethods, emptyEntry, latestMarks, type MethodHint } from "@/domain/logic/plan";
import { addDays, dayKey, parseDayKey } from "@/lib/date";
import { DEFAULT_SKIP_RUN_DAYS, DEFAULT_SKIP_WINDOW, taskSkipAlert, type SkipAlert } from "@/domain/logic/skipAlert";
import { application } from "../compositionRoot";
import type { TempoOwner, TempoContext } from "@/domain/entities/tempoProgression";
import type { CollectionKind, LibraryKind } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import type { Session } from "@/domain/entities/session";
import { liveQuery } from "dexie";
import { isPerformable } from "@/domain/logic/repertoireReview";
import { db } from "./db";

const active = <T extends { deletedAt?: number }>(row: T) => !row.deletedAt;

const openTasksOn = (date: string) => db.tasks.where("date").equals(date).filter(row => active(row) && !row.done).toArray();

async function earlierOccurrences(task: Task) {
  const rootId = task.recurrenceTaskId ?? (task.recurrence ? task.id : undefined);
  const sameSeries = (row: Task) => active(row) && row.date < task.date && row.title === task.title;
  if (task.studyRoutineId !== undefined) {
    const earlier = await db.tasks.where("studyRoutineId").equals(task.studyRoutineId).filter(sameSeries).toArray();
    return { earlier, root: undefined };
  }
  if (rootId === undefined) return { earlier: [], root: undefined };
  const earlier = await db.tasks.where("recurrenceTaskId").equals(rootId).filter(sameSeries).toArray();
  const root = await db.tasks.get(rootId);
  if (root && sameSeries(root)) earlier.push(root);
  return { earlier, root };
}

async function sessionsForTasks(tasks: Task[]) {
  const ids = tasks.flatMap(task => task.id === undefined ? [] : [task.id]);
  const sessions = ids.length ? await db.sessions.where("taskId").anyOf(ids).toArray() : [];
  const byTask: Record<number, Session[]> = {};
  for (const session of sessions) if (session.taskId !== undefined) (byTask[session.taskId] ??= []).push(session);
  return byTask;
}

/** Named live reads; a missing id/date argument yields an empty result instead of a Dexie key error. */
const reads = {
  "tempo.progression": (owner: TempoOwner, context: TempoContext) => application.tempoProgression.view(owner, context),
  "subjects.active": () => db.subjects.filter(active).toArray(),
  "subjects.one": async (id?: number) => id === undefined ? undefined : db.subjects.get(id),
  "techniques.active": () => db.techniques.filter(active).toArray(),
  "library.active": () => db.library.filter(active).toArray(),
  "library.performable": () => db.library.filter(row => active(row) && isPerformable(row.kind)).toArray(),
  "repertoire.active": () => db.library.filter((row) => active(row) && isPerformable(row.kind) && !!row.inRepertoire).toArray(),
  "library.byKind": async (kind?: LibraryKind) => kind ? db.library.where("kind").equals(kind).filter(active).toArray() : [],
  "library.item": async (id?: number) => id === undefined ? undefined : db.library.get(id),
  "library.segments": async (itemId?: number) => itemId === undefined ? [] : db.segments.where("itemId").equals(itemId).filter(active).sortBy("position"),
  "library.subject": async (subjectId?: number) => subjectId === undefined ? [] : db.library.where("subjectId").equals(subjectId).filter(active).toArray(),
  "segments.active": () => db.segments.filter(active).toArray(),
  "segments.ids": async (ids: readonly number[]) => ids?.length ? db.segments.where("id").anyOf(ids.filter((id) => typeof id === "number")).toArray() : [],
  "performances.active": () => db.performances.filter(active).toArray(),
  "performances.links": () => db.performanceItems.toArray(),
  "tasks.active": () => db.tasks.filter(active).toArray(),
  "tasks.all": () => db.tasks.toArray(),
  "tasks.one": async (id?: number) => id === undefined ? null : (await db.tasks.get(id)) ?? null,
  "tasks.item": async (itemId?: number) => itemId === undefined ? [] : db.tasks.where("itemId").equals(itemId).toArray(),
  "tasks.range": async (from?: string, to?: string) => from && to ? db.tasks.where("date").between(from, to, true, true).filter(active).toArray() : [],
  "tasks.diaryDate": async (date?: string) => {
    if (!date) return { tasks: [], sessionsByTask: {} as Record<number, Session[]> };
    const tasks = await db.tasks.where("date").equals(date).filter(active).toArray();
    return { tasks, sessionsByTask: await sessionsForTasks(tasks) };
  },
  "tasks.carryover": async (from?: string, to?: string) => from && to
    ? db.tasks.where("date").between(from, to, true, false).filter((task) => active(task) && !task.done && !task.skipped).toArray()
    : [],
  "tasks.ignored": async (from?: string, to?: string) => from && to
    ? db.tasks.where("date").between(from, to, true, false).filter((task) => active(task) && !!task.skipped && !task.done).toArray()
    : [],
  /** Per task of `date`: earlier occurrences of its series (same title) that went unexecuted: the run right before today, and those within the look-back window. */
  "tasks.skipAlerts": async (date?: string) => {
    const out: Record<number, SkipAlert> = {};
    if (!date) return out;
    const settings = await db.profile.get("me");
    await Promise.all((await openTasksOn(date)).map(async (task) => {
      const found = await earlierOccurrences(task);
      if (!found.earlier.length) return;
      const own = task.studyRoutineId !== undefined ? await db.studyRoutines.get(task.studyRoutineId) : found.root;
      const days = own?.skipWindow ?? settings?.skipWindow ?? DEFAULT_SKIP_WINDOW;
      const runSince = dayKey(addDays(parseDayKey(date), -(own?.skipRunDays ?? settings?.skipRunDays ?? DEFAULT_SKIP_RUN_DAYS)));
      const since = days > 0 ? dayKey(addDays(parseDayKey(date), -days)) : undefined;
      // Older occurrences never change the notice (streaks and counts stop at runSince/since): skip loading their sessions.
      const from = since !== undefined && since < runSince ? since : runSince;
      const earlier = found.earlier.filter(row => row.date >= from).sort((a, b) => b.date.localeCompare(a.date));
      if (!earlier.length) return;
      const alert = taskSkipAlert(task, earlier, await sessionsForTasks(earlier), { since, runSince, days, levels: own?.skipLevels });
      if (alert) out[task.id!] = alert;
    }));
    return out;
  },
  /** Per open task of `date` in a series or routine: the methods its last studied occurrence added on the fly that its plan still lacks, per subtask. */
  "tasks.methodHints": async (date?: string) => {
    const out: Record<number, MethodHint[]> = {};
    if (!date) return out;
    for (const task of await openTasksOn(date)) {
      const { earlier } = await earlierOccurrences(task);
      if (!earlier.length) continue;
      const plans = new Map(earlier.map((row) => [row.id!, row.plan]));
      const runs = (await db.sessions.where("taskId").anyOf([...plans.keys()]).toArray()).toSorted((a, b) => b.date.localeCompare(a.date) || b.id - a.id)
        .map((session) => ({ plan: plans.get(session.taskId!)!, marks: session.marks }));
      const hints = (task.plan.length ? task.plan : [emptyEntry()]).flatMap((entry) => { const methods = addedMethods(entry, runs); return methods.length ? [{ segmentId: entry.segmentId, with: entry.with, methods }] : []; });
      if (hints.length) out[task.id!] = hints;
    }
    return out;
  },
  "sessions.all": () => db.sessions.toArray(),
  "sessions.range": (from?: string, to?: string) => {
    if (from && to) return db.sessions.where("date").between(from, to, true, true).toArray();
    if (from) return db.sessions.where("date").aboveOrEqual(from).toArray();
    if (to) return db.sessions.where("date").belowOrEqual(to).toArray();
    return db.sessions.toArray();
  },
  "sessions.lastForTask": async (taskId?: number, itemId?: number, before?: string) => {
    if (!before) return null;
    const rows = itemId !== undefined ? db.sessions.where("itemId").equals(itemId) : taskId !== undefined ? db.sessions.where("taskId").equals(taskId) : null;
    const sessions = rows ? await rows.and((session) => session.date < before).sortBy("date") : [];
    return sessions.at(-1) ?? null;
  },
  // Newest earlier mark per section across every session that touched it: routines draw different sections each day, so the last session of an item rarely holds them all.
  "sessions.lastMarks": async (taskId: number | undefined, itemId: number | undefined, segmentIds: readonly number[] | undefined, before: string) => {
    if (!before) return [];
    const ids = segmentIds ?? [];
    const found = await Promise.all([
      taskId !== undefined ? db.sessions.where("taskId").equals(taskId).toArray() : [],
      itemId !== undefined ? db.sessions.where("itemId").equals(itemId).toArray() : [],
      ids.length ? db.sessions.where("tempoSegmentIds").anyOf(ids).toArray() : [],
    ]);
    return [...latestMarks([...new Map(found.flat().map((s) => [s.id, s])).values()].filter((s) => s.date < before)).values()];
  },
  /** Every saved session that studied one of `segmentIds` (alone or in a group), or the whole `itemId`. */
  "sessions.studying": async (itemId?: number, segmentIds?: readonly number[]) => {
    const found = await Promise.all([
      itemId !== undefined && !segmentIds?.length ? db.sessions.where("itemId").equals(itemId).toArray() : [],
      segmentIds?.length ? db.sessions.where("tempoSegmentIds").anyOf(segmentIds).toArray() : [],
    ]);
    return [...new Map(found.flat().map((s) => [s.id, s])).values()];
  },
  "sessions.segmentHistory": async (itemId?: number) => itemId === undefined ? [] : db.sessions.where("itemId").equals(itemId).toArray(),
  "recordings.session": async (sessionId?: number) => sessionId === undefined ? [] : db.recordings.where("sessionId").equals(sessionId).toArray(),
  "recordings.item": async (itemId?: number) => {
    if (itemId === undefined) return [];
    const ids = await db.sessions.where("itemId").equals(itemId).primaryKeys();
    return ids.length ? db.recordings.where("sessionId").anyOf(ids).toArray() : [];
  },
  "profile.current": async () => (await db.profile.get("me")) ?? null,
  "routines.active": () => db.studyRoutines.filter(active).toArray(),
  "routines.one": async (id?: number) => id === undefined ? null : (await db.studyRoutines.get(id)) ?? null,
  "recurrences.active": () => db.recurrences.filter(active).toArray(),
  "lessons.all": () => db.lessons.orderBy("date").reverse().toArray(),
  "assignments.all": () => db.assignments.toArray(),
  "assignments.lesson": async (lessonId?: number) => lessonId === undefined ? [] : db.assignments.where("lessonId").equals(lessonId).toArray(),
  "helpRequests.all": () => db.helpRequests.toArray(),
  "helpRequests.openCount": () => db.helpRequests.filter((request) => !request.resolved).count(),
  "helpRequests.item": async (itemId?: number) => itemId === undefined ? [] : db.helpRequests.where("itemId").equals(itemId).toArray(),
  "helpRequests.answeredItem": async (itemId?: number) => itemId === undefined ? [] : db.helpRequests.where("itemId").equals(itemId).filter((request) => !!request.answer).toArray(),
  "helpRequests.answeredCount": async (itemId?: number) => itemId === undefined ? 0 : db.helpRequests.where("itemId").equals(itemId).filter((request) => !!request.answer).count(),
  "helpRequests.answeredItemIds": async () => new Set((await db.helpRequests.filter((request) => !!request.answer && !!request.itemId).toArray()).map((request) => request.itemId!)),
  "collections.active": (kind?: CollectionKind) => db.collections.filter((row) => active(row) && (!kind || row.kind === kind)).toArray(),
  "collections.all": () => db.collections.toArray(),
  "collections.one": async (id?: number) => id === undefined ? undefined : db.collections.get(id),
  "collections.items": async (collectionId?: number) => collectionId === undefined ? [] : db.collectionItems.where("collectionId").equals(collectionId).sortBy("position"),
  "collectionLinks.all": () => db.collectionItems.toArray(),
  "collectionLinks.item": async (itemId?: number) => itemId === undefined ? [] : db.collectionItems.where("itemId").equals(itemId).toArray(),
};

type Reads = typeof reads;
export type ReadOperation = keyof Reads;
export type ReadParameters<K extends ReadOperation> = Parameters<Reads[K]>;
export type ReadResult<K extends ReadOperation> = Awaited<ReturnType<Reads[K]>>;

export const presentationReads = {
  read<K extends ReadOperation>(operation: K, parameters?: ReadParameters<K>): Promise<ReadResult<K>> {
    return (reads[operation] as (...args: unknown[]) => Promise<ReadResult<K>>)(...(parameters ?? []));
  },
  /** Runs `reader` and again only when a table or range it read changes; Dexie tracks that, so a write elsewhere costs nothing. */
  watch<T>(reader: () => Promise<T>, next: (value: T) => void, error: (reason: unknown) => void) {
    const subscription = liveQuery(reader).subscribe({ next, error });
    return () => subscription.unsubscribe();
  },
};
