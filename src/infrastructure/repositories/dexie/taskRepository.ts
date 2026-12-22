import { tempoProgressionRepository } from "./tempoProgressionRepository";
import { inheritTempoProgressions, tempoOwner } from "@/domain/logic/tempoProgression";
import { sectionRepetitionsSchema, tempoRuleSchema } from "@/lib/schemas";
import { db } from "@/infrastructure/dexie/db";
import type { Task } from "@/domain/entities/task";
import type { NewTaskInput } from "@/domain/entities/task";
import { entryFor, entryKey, mergeEntries, planCovered, planSegmentIds, syncPlan } from "@/domain/logic/plan";
import { now, today } from "@/lib/date";
import { windowedRecurrenceDates } from "@/lib/recurrence";
import { inRange, type DateRange } from "@/lib/domain/applyScope";

const active = <T extends { deletedAt?: number }>(row: T) => !row.deletedAt;
async function removeMany(ids: number[]) {
  if (!ids.length) return { soft: 0, hard: 0 };
  const withSessions = new Set(await db.sessions.where("taskId").anyOf(ids).uniqueKeys() as number[]);
  const protectedRoots = new Set((await db.tasks.where("recurrenceTaskId").anyOf(ids).toArray()).filter(t => !ids.includes(t.id!) || withSessions.has(t.id!)).map(t => t.recurrenceTaskId));
  const owners = new Set((await db.tempoProgressions.where("[owner.kind+owner.id]").anyOf(ids.map(id => ["recurrence",id])).toArray()).map(s => s.owner.id));
  const softIds = ids.filter((id) => withSessions.has(id) || protectedRoots.has(id) || owners.has(id));
  const hardIds = ids.filter((id) => !softIds.includes(id));
  await db.transaction("rw", db.tasks, async () => {
    if (softIds.length) await db.tasks.bulkUpdate(softIds.map((key) => ({ key, changes: { deletedAt: now() } })));
    if (hardIds.length) await db.tasks.bulkDelete(hardIds);
  });
  return { soft: softIds.length, hard: hardIds.length };
}
/** `task` with the tempo history of its series or routine carried into its plan. */
async function withTempoHistory(task: Task) {
  const owner = tempoOwner(task);
  if (!owner) return task;
  const data = await tempoProgressionRepository.read(owner);
  return inheritTempoProgressions(task, data.states, data.rule, data.segments);
}
/** `tasks` without the ones a session was already logged for. */
async function unstudied(tasks: Task[]) {
  const studied = new Set(tasks.length ? await db.sessions.where("taskId").anyOf(tasks.map(t => t.id!)).uniqueKeys() : []);
  return tasks.filter(t => !studied.has(t.id!));
}
function applySeriesRepetitions(plan: Task["plan"], config: NonNullable<Task["seriesRepetitions"]>): Task["plan"] {
  return plan.map(entry => {
    const saved = entryFor(config, entry);
    return saved ? { ...entry, repetitions: saved.repetitions, methods: saved.methods } : entry;
  });
}

/** Writes the next stretch of one recurring series; idempotent per `materializedUntil`. */
async function extendOne(rootId: number, todayKey: string) {
  return db.transaction("rw", [db.tasks, db.tempoProgressions, db.studyRoutines, db.sessions, db.segments, db.library], async () => {
    const root = await db.tasks.get(rootId);
    if (!root?.recurrence) return 0;
    const live = (await db.tasks.where("recurrenceTaskId").equals(rootId).filter(active).toArray()).concat(active(root) ? [root] : []).sort((a, b) => a.date.localeCompare(b.date));
    if (root.deletedAt && !live.some((t) => t.date >= todayKey)) return 0;
    const dates = windowedRecurrenceDates(root.recurrence, root.materializedUntil ?? live.at(-1)?.date, todayKey);
    if (!dates.length) return 0;
    const source = live.filter((t) => !t.customized).at(-1) ?? live.at(-1) ?? root;
    const { id: _id, date: _date, done: _done, skipped: _skipped, executionNotes: _notes, customized: _customized, recurrence: _rec, seriesRepetitions: _repetitions, tempoRule: _rule, tempoRuleRevision: _revision, materializedUntil: _until, deletedAt: _deleted, ...template } = source;
    const owner = tempoOwner({ ...template, recurrenceTaskId: rootId } as Task);
    const data = owner ? await tempoProgressionRepository.read(owner) : undefined;
    const createdAt = now();
    const have = new Set(live.map((t) => t.date)); // a touched row left past the window must not be doubled
    await db.tasks.bulkAdd(dates.filter((date) => !have.has(date)).map((date) => {
      const task = { ...template, date, done: false, recurrenceTaskId: rootId, subtaskOrder: root.subtaskOrder, createdAt } as Task;
      if (root.seriesRepetitions && task.subjectId === root.subjectId && task.itemId === root.itemId && task.collectionId === root.collectionId) task.plan = applySeriesRepetitions(task.plan, root.seriesRepetitions);
      return data ? inheritTempoProgressions(task, data.states, data.rule, data.segments) : task;
    }));
    await db.tasks.update(rootId, { materializedUntil: dates.at(-1) });
    return dates.filter((date) => !have.has(date)).length;
  });
}

export const taskRepository = {
  list: () => db.tasks.filter(active).toArray(),
  byDate: (date: string) => db.tasks.where("date").equals(date).filter(active).toArray(),
  async create(input: NewTaskInput) {
    const ts = now(); const { recurrence, ...rest } = input;
    if (rest.plan.some(entry => entry.repetitions?.length)) sectionRepetitionsSchema.parse(rest.plan);
    if (rest.tempoRule) { tempoRuleSchema.parse(rest.tempoRule); if (!recurrence) throw new Error("Tempo rule requires recurrence"); rest.tempoRuleRevision = 1; }
    const { tempoRule: _rule, tempoRuleRevision: _revision, skipLevels: _levels, skipWindow: _window, skipRunDays: _runDays, ...child } = rest;
    if (!recurrence) {
      const task = { ...rest, done: false, createdAt: ts };
      if (!tempoOwner(task) || task.customized) return db.tasks.add(task) as Promise<number>;
      return db.transaction("rw", [db.tasks, db.tempoProgressions, db.studyRoutines, db.sessions, db.segments, db.library], async () =>
        db.tasks.add(await withTempoHistory(task)) as Promise<number>);
    }
    const dates = windowedRecurrenceDates(recurrence, undefined, today()); if (!dates.length) throw new Error("Recurrence produced no dates");
    let firstId = 0;
    await db.transaction("rw", db.tasks, async () => { firstId = await db.tasks.add({ ...rest, date: dates[0], recurrence, materializedUntil: dates.at(-1), done: false, createdAt: ts }) as number; if (dates.length > 1) await db.tasks.bulkAdd(dates.slice(1).map((date) => ({ ...child, date, done: false, recurrenceTaskId: firstId, createdAt: ts }))); });
    return firstId;
  },
  /** Tops every live recurring series up to the rolling window; returns rows added. */
  async extendSeries(todayKey: string) {
    let added = 0;
    for (const id of await db.tasks.orderBy("recurrence.kind").primaryKeys()) added += await extendOne(id, todayKey);
    return added;
  },
  /** `range`: the days of the series the edit reaches besides `id` itself (open, unstudied, untouched occurrences from today on):
   *  title, notes, importance when they changed, and with `repeatInSeries` the sections and their repetitions. Without it, only `id`
   *  changes, plus the older series traits. */
  async update(id: number, patch: Partial<Task>, subtaskSequence?: number[], repeatInSeries = false, range?: DateRange) {
    await db.transaction("rw", [db.tasks, db.sessions, db.tempoProgressions, db.studyRoutines, db.segments, db.library], async () => {
      const current = await db.tasks.get(id);
      if (patch.plan?.some(entry => entry.repetitions?.length)) sectionRepetitionsSchema.parse(patch.plan);
      if ("tempoRule" in patch) {
        if (!current || (!current.recurrence && current.recurrenceTaskId === undefined)) throw new Error("Tempo rule requires recurrence");
        await tempoProgressionRepository.configure({ kind: "recurrence", id: current.recurrenceTaskId ?? id },patch.tempoRule,now());
      }
      const { tempoRule: _rule, tempoRuleRevision: _revision, skipLevels, skipWindow, skipRunDays, ...fields } = patch;
      await db.tasks.update(id, fields);
      if (("skipLevels" in patch || "skipWindow" in patch || "skipRunDays" in patch) && current) await db.tasks.update(current.recurrenceTaskId ?? id, { skipLevels, skipWindow, skipRunDays });
      // Importance is a series trait: later undone, untouched occurrences follow it.
      const root = current?.recurrenceTaskId ?? (current?.recurrence ? id : undefined);
      if (!range && current && root !== undefined && fields.importance !== undefined) await db.tasks.where("recurrenceTaskId").equals(root).filter(t => t.date > current.date && !t.done && !t.customized).modify({ importance: fields.importance });
      if (range && current && root !== undefined) {
        const shared: Partial<Pick<Task, "title" | "executionNotes" | "importance">> = {};
        if (fields.title !== undefined && fields.title !== current.title) shared.title = fields.title;
        if ("executionNotes" in fields && fields.executionNotes !== current.executionNotes) shared.executionNotes = fields.executionNotes;
        if (fields.importance !== undefined && fields.importance !== current.importance) shared.importance = fields.importance;
        if (Object.keys(shared).length) {
          const reached = await db.tasks.where("id").equals(root).or("recurrenceTaskId").equals(root).filter(t =>
            t.id !== id && !t.deletedAt && !t.done && !t.customized && t.date >= today() && inRange(t.date, range)).toArray();
          await db.tasks.bulkUpdate((await unstudied(reached)).map(task => ({ key: task.id!, changes: shared })));
        }
      }
      if (repeatInSeries && current && root !== undefined && fields.plan) {
        const owner = await db.tasks.get(root);
        if (!owner || owner.subjectId !== current.subjectId || owner.itemId !== current.itemId || owner.collectionId !== current.collectionId ||
            (fields.subjectId ?? current.subjectId) !== current.subjectId || fields.itemId !== current.itemId || fields.collectionId !== current.collectionId) throw new Error("Series target changed");
        const config = sectionRepetitionsSchema.parse(fields.plan.map(({ segmentId, repetitions, methods }) => ({ segmentId, repetitions, methods })));
        const combined = [...(owner.seriesRepetitions ?? []).filter(entry => !entryFor(config, entry)), ...config];
        // Later days still to be written follow the series only when the edit has no end.
        if (!range?.to) await db.tasks.update(root, { seriesRepetitions: combined });
        const future = await db.tasks.where("recurrenceTaskId").equals(root).filter(task =>
          task.id !== id && task.date >= today() && (range ? inRange(task.date, range) : task.date > current.date) && !task.deletedAt && !task.done && !task.customized &&
          task.subjectId === current.subjectId && task.itemId === current.itemId && task.collectionId === current.collectionId
        ).toArray();
        // The edited sections become the series' sections: kept ones keep each occurrence's own targets, new ones take the edit.
        const plan = fields.plan;
        await db.tasks.bulkUpdate((await unstudied(future)).map(task => ({
          key: task.id!, changes: { plan: applySeriesRepetitions(plan.map(entry => entryFor(task.plan, entry) ?? entry), config) },
        })));
      }
      if (current && root !== undefined && fields.subtaskOrder !== undefined) {
        const rank = new Map((subtaskSequence ?? planSegmentIds(fields.plan ?? current.plan)).map((segmentId, index) => [segmentId, index]));
        await db.tasks.where("id").equals(root).or("recurrenceTaskId").equals(root).modify(task => {
          task.subtaskOrder = fields.subtaskOrder;
          if (fields.subtaskOrder === "custom") {
            task.plan.sort((a, b) => (rank.get(a.segmentId) ?? rank.size) - (rank.get(b.segmentId) ?? rank.size));
          }
        });
      }
      // Sections added to an already logged plan need their own coverage.
      if (!patch.plan) return;
      const sessions = await db.sessions.where("taskId").equals(id).toArray();
      if (sessions.length) await db.tasks.update(id, { done: planCovered(patch.plan, sessions) });
    });
  },
  /** Whole-item practice instead of sections for `id` and the open, unstudied tasks on its item from its date on; routines draw the
   *  whole item from now on. Returns the new plan of `id`, or undefined when `id` itself was left (already studied). */
  async studyWhole(id: number) {
    return db.transaction("rw", [db.tasks, db.sessions, db.library, db.segments, db.studyRoutines, db.tempoProgressions], async () => {
      const task = await db.tasks.get(id);
      const item = task?.itemId === undefined ? undefined : await db.library.get(task.itemId);
      if (!task || !item) throw new Error("Task has no library item");
      const candidates = (await db.tasks.where("itemId").equals(item.id!).filter(t => !t.done && !t.deletedAt && planSegmentIds(t.plan).length > 0 &&
        (t.id === id || (t.date >= task.date && t.date >= today()))).toArray()).sort((a, b) => Number(b.id === id) - Number(a.id === id) || a.date.localeCompare(b.date));
      // Sections of one item drawn on the same day of the same series or routine collapse into one whole-item task.
      const slots = new Set<string>(), extra: number[] = [];
      let own: Task["plan"] | undefined;
      for (const t of await unstudied(candidates)) {
        const slot = `${t.date}|${t.recurrenceTaskId ?? (t.recurrence ? t.id : "")}|${t.studyRoutineId ?? ""}`;
        if (slots.has(slot)) { extra.push(t.id!); continue; }
        slots.add(slot);
        const next = await withTempoHistory({ ...t, plan: syncPlan([], [], item) });
        await db.tasks.update(t.id!, { plan: next.plan });
        if (t.id === id) own = next.plan;
      }
      await removeMany(extra);
      const sections = new Set(await db.segments.where("itemId").equals(item.id!).primaryKeys() as number[]);
      for (const routineId of new Set(candidates.flatMap(t => t.studyRoutineId ?? []))) {
        const routine = await db.studyRoutines.get(routineId);
        if (!routine) continue;
        // ponytail: a group asking for more entries a day than its pool holds still splits the item into sections; lower its count if that happens.
        await db.studyRoutines.update(routineId, { groups: routine.groups.map(group => {
          const pool = group.pool.filter(entry => !(entry.type === "segment" && sections.has(entry.id)));
          return pool.length === group.pool.length ? group : { ...group, pool: pool.some(entry => entry.type === "item" && entry.id === item.id) ? pool : [...pool, { type: "item" as const, id: item.id! }] };
        }) });
      }
      return own;
    });
  },
  /** Subtasks `a` and `b` (entry keys) studied as one from task `id` on: `id` and the open, unstudied tasks on its item from its date
   *  that plan both. Routine tasks are left alone (their pools draw sections one by one). Returns the new plan of `id`, if it changed. */
  async mergeSubtasks(id: number, keys: string[]) {
    return db.transaction("rw", [db.tasks, db.sessions, db.library, db.segments, db.studyRoutines, db.tempoProgressions], async () => {
      const task = await db.tasks.get(id);
      if (task?.itemId === undefined) throw new Error("Task has no library item");
      const holds = (t: Task) => keys.every(key => t.plan.some(e => entryKey(e) === key));
      const candidates = await db.tasks.where("itemId").equals(task.itemId).filter(t => !t.done && !t.deletedAt && t.studyRoutineId === undefined && holds(t) &&
        (t.id === id || (t.date >= task.date && t.date >= today()))).toArray();
      let own: Task["plan"] | undefined;
      for (const t of await unstudied(candidates)) {
        const parts = keys.map(key => t.plan.find(e => entryKey(e) === key)!);
        const next = await withTempoHistory({ ...t, plan: t.plan.flatMap(e => e === parts[0] ? [parts.reduce((a, b) => mergeEntries(a, b))] : parts.includes(e) ? [] : [e]) });
        await db.tasks.update(t.id!, { plan: next.plan });
        if (t.id === id) own = next.plan;
      }
      return own;
    });
  },
  toggleDone: async (id: number, done: boolean) => { await db.tasks.update(id, { done }); },
  async remove(id: number) { const result = await removeMany([id]); return result.soft ? "soft" as const : "hard" as const; },
  bulkRemove: removeMany,
  async removeSeries(rootId: number) { return removeMany([rootId, ...(await db.tasks.where("recurrenceTaskId").equals(rootId).primaryKeys() as number[])]); },
  skip: async (id: number) => { await db.tasks.update(id, { skipped: true }); },
  unskip: async (id: number) => { await db.tasks.update(id, { skipped: false }); },
  async carryOver(task: Task, toDate: string) {
    return db.transaction("rw", [db.tasks, db.tempoProgressions, db.studyRoutines, db.sessions, db.segments, db.library], async () => {
      const current = task.id === undefined ? task : await db.tasks.get(task.id);
      if (!current) throw new Error("Task disappeared");
      const source = current.customized ? current : await withTempoHistory(current);
      const { id, date: _date, done: _done, skipped: _skipped, ...rest } = source;
      const newId = await db.tasks.add({ ...rest, date: toDate, recurrenceTaskId: source.recurrenceTaskId ?? (source.recurrence ? id : undefined), recurrence: undefined, seriesRepetitions: undefined, tempoRule: undefined, tempoRuleRevision: undefined, done: false, createdAt: now() }) as number;
      if (id !== undefined) await db.tasks.update(id, { skipped: true });
      return newId;
    });
  },
  bulkSkip: async (ids: number[]) => { await db.tasks.bulkUpdate(ids.map((key) => ({ key, changes: { skipped: true } }))); },
  async bulkMove(ids: number[], date: string) { for (const id of ids) await taskRepository.update(id, { date }); },
  bulkSetDone: async (ids: number[], done: boolean) => { await db.tasks.bulkUpdate(ids.map((key) => ({ key, changes: { done } }))); },
  hasSessions: async (id: number) => (await db.sessions.where("taskId").equals(id).count()) > 0,
  hardDelete: async (id: number) => { await removeMany([id]); },
  restore: async (task: Task) => { await db.tasks.add(task); },
};
