import { addedMethods, emptyEntry, latestMarks, seriesRootId, type MethodHint } from "@/domain/logic/plan";
import { isNewestOfMaterial } from "@/domain/logic/loggedSession";
import { taskProgress, weeklyProgress, type ProgressFilter, type TaskProgress } from "@/domain/logic/progress";
import { addDays, dayKey, parseDayKey, shiftDay } from "@/lib/date";
import { DEFAULT_SKIP_RUN_DAYS, DEFAULT_SKIP_WINDOW, taskSkipAlert, type SkipAlert } from "@/domain/logic/skipAlert";
import { application } from "../compositionRoot";
import type { TempoOwner, TempoContext } from "@/domain/entities/tempoProgression";
import type { LibraryKind } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import type { Session } from "@/domain/entities/session";
import { liveQuery } from "dexie";
import { isPerformable } from "@/domain/logic/repertoireReview";
import { db } from "./db";

const active = <T extends { deletedAt?: number }>(row: T) => !row.deletedAt;

const openTasksOn = (date: string) => db.tasks.where("date").equals(date).filter(row => active(row) && !row.done).toArray();

/** How far back a method hint looks for the last studied occurrence. */
const HINT_DAYS = 90;

/** The series or routine a task repeats in, with its title; undefined for a one-off. */
function seriesKey(task: Task) {
  const root = seriesRootId(task);
  return task.studyRoutineId !== undefined ? `r${task.studyRoutineId}|${task.title}` : root !== undefined ? `s${root}|${task.title}` : undefined;
}

/** Earlier occurrences by series, dated from `from` up to `date`, newest first: one read by date, however old the series are. */
async function earlierOccurrences(from: string, date: string) {
  const bySeries = new Map<string, Task[]>();
  for (const row of (await db.tasks.where("date").between(from, date, true, false).toArray()).reverse()) {
    const key = active(row) ? seriesKey(row) : undefined;
    if (key) bySeries.set(key, [...(bySeries.get(key) ?? []), row]);
  }
  return bySeries;
}

const tasksById = async (ids: readonly number[]) => (await db.tasks.bulkGet([...new Set(ids)])).flatMap((task) => task ?? []);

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
  /** The plan page: every series (dated at its start, however old) and the tasks from `from` on, or all of them. */
  "tasks.plan": async (seriesOnly: boolean, from?: string) => {
    if (!seriesOnly && !from) return db.tasks.filter(active).toArray();
    const [series, upcoming] = await Promise.all([
      db.tasks.orderBy("recurrence.kind").filter(active).toArray(),
      seriesOnly ? [] : db.tasks.where("date").aboveOrEqual(from!).filter((task) => active(task) && !task.recurrence).toArray(),
    ]);
    return [...series, ...upcoming].sort((a, b) => a.id! - b.id!);
  },
  /** The live tasks some homework is linked to. */
  "tasks.assigned": async () => (await tasksById((await db.assignments.toArray()).flatMap((assignment) => assignment.taskIds))).filter(active),
  "tasks.ids": tasksById,
  "tasks.one": async (id?: number) => id === undefined ? null : (await db.tasks.get(id)) ?? null,
  "tasks.itemCount": (itemId: number) => db.tasks.where("itemId").equals(itemId).count(),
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
  /** Where each task of `date` stands. ponytail: reads the whole history of the day's materials; index sessions by [itemId+date] if one material alone reaches many thousands. */
  "tasks.progress": async (date: string) => Object.fromEntries(await Promise.all((await db.tasks.where("date").equals(date).filter(active).toArray()).map(async (task) => {
    const { itemId } = task;
    const [sessions, item, segments] = await Promise.all([
      itemId !== undefined ? db.sessions.where("itemId").equals(itemId).toArray() : db.sessions.where("taskId").equals(task.id!).toArray(),
      itemId === undefined ? undefined : db.library.get(itemId),
      itemId === undefined ? [] : db.segments.where("itemId").equals(itemId).filter(active).toArray(),
    ]);
    return [task.id!, taskProgress(task, sessions, item && active(item) ? [item] : [], segments)] as const;
  }))) as Record<number, TaskProgress | undefined>,
  /** Per task of `date`: earlier occurrences of its series (same title) that went unexecuted: the run right before today, and those within the look-back window. */
  "tasks.skipAlerts": async (date?: string) => {
    const out: Record<number, SkipAlert> = {};
    if (!date) return out;
    const settings = await db.profile.get("me");
    const back = (days: number) => dayKey(addDays(parseDayKey(date), -days));
    const open = await Promise.all((await openTasksOn(date)).filter(seriesKey).map(async (task) => {
      const own = task.studyRoutineId !== undefined ? await db.studyRoutines.get(task.studyRoutineId) : await db.tasks.get(seriesRootId(task)!);
      const days = own?.skipWindow ?? settings?.skipWindow ?? DEFAULT_SKIP_WINDOW;
      const runSince = back(own?.skipRunDays ?? settings?.skipRunDays ?? DEFAULT_SKIP_RUN_DAYS);
      const since = days > 0 ? back(days) : undefined;
      // Older occurrences never change the notice (streaks and counts stop at runSince/since).
      return { task, from: since !== undefined && since < runSince ? since : runSince, options: { since, runSince, days, levels: own?.skipLevels } };
    }));
    if (!open.length) return out;
    const bySeries = await earlierOccurrences(open.map((row) => row.from).sort()[0], date);
    const rows = open.map((row) => ({ ...row, earlier: (bySeries.get(seriesKey(row.task)!) ?? []).filter((task) => task.date >= row.from) }));
    const byTask = await sessionsForTasks(rows.flatMap((row) => row.earlier));
    for (const { task, earlier, options } of rows) {
      const alert = earlier.length ? taskSkipAlert(task, earlier, byTask, options) : undefined;
      if (alert) out[task.id!] = alert;
    }
    return out;
  },
  /** Per open task of `date` in a series or routine: the methods its last studied occurrence added on the fly that its plan still lacks, per subtask. */
  "tasks.methodHints": async (date?: string) => {
    const out: Record<number, MethodHint[]> = {};
    if (!date) return out;
    const open = (await openTasksOn(date)).filter(seriesKey);
    if (!open.length) return out;
    const bySeries = await earlierOccurrences(dayKey(addDays(parseDayKey(date), -HINT_DAYS)), date);
    const byTask = await sessionsForTasks(open.flatMap((task) => bySeries.get(seriesKey(task)!) ?? []));
    for (const task of open) {
      const runs = (bySeries.get(seriesKey(task)!) ?? []).flatMap(({ id, plan }) => (byTask[id!] ?? []).map((session) => ({ session, plan, marks: session.marks })))
        .sort((a, b) => b.session.date.localeCompare(a.session.date) || b.session.id - a.session.id);
      const hints = (task.plan.length ? task.plan : [emptyEntry()]).flatMap((entry) => { const methods = addedMethods(entry, runs); return methods.length ? [{ segmentId: entry.segmentId, with: entry.with, methods }] : []; });
      if (hints.length) out[task.id!] = hints;
    }
    return out;
  },
  /** A session, and whether nothing newer was logged on its material. */
  "sessions.one": async (id: number) => {
    const session = await db.sessions.get(id);
    if (!session) return null;
    const same = session.itemId !== undefined ? db.sessions.where("itemId").equals(session.itemId) : db.sessions.where("taskId").equals(session.taskId ?? -1);
    return { session, latest: isNewestOfMaterial(session, await same.toArray()) };
  },
  "sessions.count": (from = "", to = "\uffff") => db.sessions.where("date").between(from, to, true, true).count(),
  "sessions.firstDay": async () => (await db.sessions.orderBy("date").first())?.date ?? null,
  /** The days practiced, oldest first, read from the index alone. */
  "sessions.days": async (from = "", to = "\uffff") => (await db.sessions.where("date").between(from, to, true, true).uniqueKeys()).map((date) => ({ date: date as string })),
  "sessions.items": async (itemIds: readonly number[] = []) => (await Promise.all([...new Set(itemIds)].map((id) => db.sessions.where("itemId").equals(id).toArray()))).flat(),
  /** `weeks` weeks of progress ending at `end`, from the sessions of those weeks alone. */
  "progress.weekly": async (filter: ProgressFilter, weeks: number, end: string) => {
    // weeklyProgress counts whole Monday weeks, the one of `end` included to its Sunday.
    const sessions = await db.sessions.where("date").between(shiftDay(end, -7 * weeks), shiftDay(end, 6), true, true).toArray();
    return weeklyProgress(sessions, await tasksById(sessions.flatMap((s) => s.taskId ?? [])), filter, weeks, end);
  },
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
  "lessons.one": async (id?: number) => id === undefined ? null : (await db.lessons.get(id)) ?? null,
  "lessons.all": () => db.lessons.orderBy("date").reverse().toArray(),
  "assignments.all": () => db.assignments.toArray(),
  "assignments.lesson": async (lessonId?: number) => lessonId === undefined ? [] : db.assignments.where("lessonId").equals(lessonId).toArray(),
  "helpRequests.all": () => db.helpRequests.toArray(),
  "helpRequests.openCount": () => db.helpRequests.filter((request) => !request.resolved).count(),
  "helpRequests.item": async (itemId?: number) => itemId === undefined ? [] : db.helpRequests.where("itemId").equals(itemId).toArray(),
  "helpRequests.answeredItem": async (itemId?: number) => itemId === undefined ? [] : db.helpRequests.where("itemId").equals(itemId).filter((request) => !!request.answer).toArray(),
  "helpRequests.answeredCount": async (itemId?: number) => itemId === undefined ? 0 : db.helpRequests.where("itemId").equals(itemId).filter((request) => !!request.answer).count(),
  "helpRequests.answeredItemIds": async () => new Set((await db.helpRequests.filter((request) => !!request.answer && !!request.itemId).toArray()).map((request) => request.itemId!)),
  "collections.active": () => db.collections.filter(active).toArray(),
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
