import { taskRepository } from "./taskRepository";
import { tempoProgressionRepository } from "./tempoProgressionRepository";
import { db } from "@/infrastructure/dexie/db";
import type { Task } from "@/domain/entities/task";
import type {
  StudyPoolEntry,
  StudyPoolStat,
  StudyRoutine,
  StudyRoutineInput,
} from "@/domain/entities/studyRoutine";
import { addDays, dayKey, getDefaultWeekStartsOn, now, parseDayKey, startOfWeek, endOfWeek, today } from "@/lib/date";
import { entryKey, members, syncPlan, type MethodHint } from "@/domain/logic/plan";
import { meanConfidence } from "@/domain/logic/sessionMetrics";
import { tempoShortfall } from "@/domain/logic/tempo";
import type { SegmentMark, Tempo } from "@/domain/entities/common";
import {
  decayedAverage,
  generateRoutineTasks,
  poolEntryKey,
  routineAdaptivity,
  routineWindowEnd,
  taskPoolKeys,
  type ResolvedPoolItem,
} from "@/lib/domain/studyRoutineGenerator";
import type { DateRange } from "@/lib/domain/applyScope";

type PoolSection = Extract<StudyPoolEntry, { type: "segment" }>;

async function resolvePoolEntries(entries: StudyPoolEntry[]): Promise<Map<string, ResolvedPoolItem>> {
  const unique = [...new Map(entries.map((entry) => [poolEntryKey(entry), entry])).values()];
  const ids = (type: StudyPoolEntry["type"]) => unique.flatMap((entry) => entry.type !== type ? [] : entry.type === "segment" ? members({ segmentId: entry.id, with: entry.with }) : [entry.id]);
  const [items, segments, collections] = await Promise.all([
    ids("item").length ? db.library.where("id").anyOf(ids("item")).toArray() : [],
    ids("segment").length ? db.segments.where("id").anyOf(ids("segment")).toArray() : [],
    ids("collection").length ? db.collections.where("id").anyOf(ids("collection")).toArray() : [],
  ]);
  const itemSegments = ids("item").length ? await db.segments.where("itemId").anyOf(ids("item")).filter((segment) => !segment.deletedAt).toArray() : [];
  itemSegments.sort((a, b) => a.position - b.position);
  const parentIds = [...new Set(segments.map((segment) => segment.itemId))];
  const parents = parentIds.length ? await db.library.where("id").anyOf(parentIds).toArray() : [];
  const parentById = new Map(parents.map(item => [item.id, item]));
  const result = new Map<string, ResolvedPoolItem>();
  for (const entry of unique) {
    const key = poolEntryKey(entry);
    if (entry.type === "item") {
      const item = items.find((row) => row.id === entry.id);
      if (item && !item.deletedAt) {
        const sections = itemSegments.filter((segment) => segment.itemId === item.id).map((segment): ResolvedPoolItem => ({
          key: `segment:${segment.id}`, type: "segment", title: `${item.title} — ${segment.label}`, parentTitle: item.title, itemId: item.id, segmentIds: [segment.id], plan: syncPlan([], [segment], item), linkType: "item",
        }));
        result.set(key, { key, type: "item", title: item.title, itemId: item.id, linkType: "item", plan: syncPlan([], [], item), sections });
      }
    } else if (entry.type === "segment") {
      // A group draws as one subtask; it is dropped while any of its sections is gone.
      const parts = members({ segmentId: entry.id, with: entry.with }).map((id) => segments.find((row) => row.id === id));
      const segment = parts[0];
      const parent = segment && parentById.get(segment.itemId);
      if (parts.every((part) => part && !part.deletedAt && part.itemId === segment!.itemId) && segment && parent && !parent.deletedAt) {
        const title = parent.title;
        const [first] = syncPlan([], [segment], parent);
        result.set(key, { key, type: "segment", title: `${title} — ${parts.map((part) => part!.label).join(" + ")}`, parentTitle: title, itemId: segment.itemId,
          segmentIds: parts.map((part) => part!.id), plan: [entry.with?.length ? { ...first, with: [...entry.with] } : first], linkType: "item" });
      }
    } else {
      const collection = collections.find((row) => row.id === entry.id);
      if (collection && !collection.deletedAt) result.set(key, { key, type: "collection", title: collection.name, collectionId: collection.id, linkType: "collection" });
    }
  }
  return result;
}

const RECENT_SESSIONS = 8;

type PracticeRow = { confidence?: number; shortfall?: number; date: string; createdAt: number };

function statFrom(rows: PracticeRow[]): StudyPoolStat {
  const sorted = rows.toSorted((a, b) => b.createdAt - a.createdAt);
  const values = sorted.map((row) => row.confidence).filter((value): value is number => value !== undefined).slice(0, RECENT_SESSIONS);
  return {
    confidence: decayedAverage(values),
    tempoShortfall: sorted.reduce<PracticeRow | undefined>((latest, row) =>
      row.shortfall !== undefined && (!latest || row.date > latest.date) ? row : latest, undefined)?.shortfall,
    lastPracticed: sorted[0]?.date,
    sessions: sorted.length,
  };
}

/**
 * Practice history per pool entry. Reads sessions and the library once.
 */
async function computeStats(entries: StudyPoolEntry[]): Promise<Map<string, StudyPoolStat>> {
  const unique = [...new Map(entries.map((entry) => [poolEntryKey(entry), entry])).values()];
  const stats = new Map<string, StudyPoolStat>();
  if (!unique.length) return stats;

  const [sessions, segments, items] = await Promise.all([db.sessions.toArray(), db.segments.filter(s => !s.deletedAt).toArray(), db.library.filter(i => !i.deletedAt).toArray()]);
  const segmentById = new Map(segments.map(segment => [segment.id, segment]));
  const itemById = new Map(items.map(item => [item.id, item]));
  const goal = (value?: { targetBpm?: number; noteVal?: Tempo["noteVal"] }): Tempo | undefined =>
    value?.targetBpm !== undefined && value.noteVal !== undefined ? { bpm: value.targetBpm, noteVal: value.noteVal } : undefined;

  const byItem = new Map<number, PracticeRow[]>();
  const byCollection = new Map<number, PracticeRow[]>();
  const bySegment = new Map<string, PracticeRow[]>();

  for (const session of sessions) {
    const date = { date: session.date, createdAt: session.createdAt };
    const marks = session.marks.map(mark => {
      const segment = segmentById.get(mark.segmentId);
      const itemId = segment?.itemId ?? session.itemId;
      return { mark, itemId, shortfall: tempoShortfall(mark, goal(segment) ?? goal(itemById.get(itemId))) };
    });
    const toRow = (entries: { mark: SegmentMark; shortfall?: number }[]): PracticeRow => ({
      ...date,
      confidence: meanConfidence(entries.map(entry => entry.mark)),
      shortfall: entries.reduce<number | undefined>((max, entry) =>
        entry.shortfall === undefined ? max : Math.max(max ?? 0, entry.shortfall), undefined),
    });
    const itemIds = new Set(marks.map(entry => entry.itemId));
    for (const itemId of itemIds) {
      if (itemId !== undefined) byItem.set(itemId, [...(byItem.get(itemId) ?? []), toRow(marks.filter(entry => entry.itemId === itemId))]);
    }
    if (session.collectionId !== undefined) byCollection.set(session.collectionId, [...(byCollection.get(session.collectionId) ?? []), toRow(marks)]);
    for (const { mark, shortfall } of marks) {
      if (mark.segmentId !== undefined) bySegment.set(entryKey(mark), [...(bySegment.get(entryKey(mark)) ?? []), { confidence: mark.confidence, shortfall, ...date }]);
    }
  }

  const collectionIds = unique.filter((entry) => entry.type === "collection").map((entry) => entry.id);
  const members = collectionIds.length
    ? await db.collectionItems.where("collectionId").anyOf(collectionIds).toArray()
    : [];

  for (const entry of unique) {
    const key = poolEntryKey(entry);
    if (entry.type === "item") {
      stats.set(key, statFrom(byItem.get(entry.id) ?? []));
    } else if (entry.type === "segment") {
      stats.set(key, statFrom(bySegment.get(entryKey({ segmentId: entry.id, with: entry.with })) ?? []));
    } else {
      // A collection inherits the history of its own tasks plus that of its pieces.
      const memberRows = members
        .filter((member) => member.collectionId === entry.id)
        .flatMap((member) => byItem.get(member.itemId) ?? []);
      stats.set(key, statFrom([...(byCollection.get(entry.id) ?? []), ...memberRows]));
    }
  }
  return stats;
}

async function profileWeekStartsOn() {
  const profile = await db.profile.get("me");
  return profile?.weekStartsOn ?? (profile ? getDefaultWeekStartsOn(profile.lang) : 1);
}

const slotKey = (task: Pick<Task, "date" | "itemId" | "collectionId" | "title">) => `${task.date}|${task.itemId ?? ""}|${task.collectionId ?? ""}|${task.itemId ?? task.collectionId ? "" : task.title}`;

/** Per-week draw counters and the previous day's draws, so a run continues the one before it. */
async function weekContext(routineId: number, fromDate: string, weekStartsOn: number) {
  const from = parseDayKey(fromDate);
  const first = dayKey(startOfWeek(from, weekStartsOn));
  const last = dayKey(endOfWeek(from, weekStartsOn));
  const prev = dayKey(addDays(from, -1));
  const rows = await db.tasks.where("studyRoutineId").equals(routineId).filter((t) => !t.deletedAt && t.date >= (prev < first ? prev : first) && t.date <= last).toArray();
  const counters = new Map<string, number>(), lastUsed = new Map<string, string>();
  for (const task of rows) {
    if (task.date === prev) for (const key of taskPoolKeys(task)) lastUsed.set(key, prev);
    if (task.date >= first && (task.date < fromDate || task.done)) for (const key of taskPoolKeys(task)) counters.set(key, (counters.get(key) ?? 0) + 1);
  }
  return { counters, lastUsed };
}

async function generate(routine: StudyRoutine, fromDate: string, toDate: string, seedCounters?: Map<string, number>, kept: Pick<Task, "date" | "itemId" | "collectionId" | "title">[] = [], lastUsed?: Map<string, string>) {
  return db.transaction("rw", db.tables, async () => {
  routine = await db.studyRoutines.get(routine.id);
  if (!routine || routine.deletedAt) return 0;
  const entries = routine.groups.flatMap((group) => group.pool);
  const pool = await resolvePoolEntries(entries);
  const groupItems = new Map(
    routine.groups.map((group) => [
      group.id,
      group.pool.map((entry) => pool.get(poolEntryKey(entry))).filter((item): item is ResolvedPoolItem => Boolean(item)),
    ]),
  );
  const tasks = generateRoutineTasks({
    routine,
    groupItems,
    stats: routineAdaptivity(routine) === "uniform" ? null : await computeStats([
      ...entries,
      ...[...pool.values()].flatMap(item => (item.sections ?? []).flatMap(section => (section.segmentIds ?? []).map(id => ({ type: "segment" as const, id })))),
    ]),
    fromDate,
    toDate,
    lastUsed,
    createdAt: now(),
    seedCounters,
    weekStartsOn: await profileWeekStartsOn(),
    tempoProgressions: await db.tempoProgressions.where("[owner.kind+owner.id]").equals(["routine",routine.id]).toArray(),
  });
  // ponytail: a kept task only suppresses the identical draw on its day; a different draw still lands beside it. Make generation slot-aware if days feel crowded.
  // Any task the routine still has from fromDate on (done today, customized, or left by an earlier run) blocks the same draw.
  const existing = await db.tasks.where("studyRoutineId").equals(routine.id).filter((task) => !task.deletedAt && task.date >= fromDate).toArray();
  const taken = new Set([...kept, ...existing].map(slotKey));
  const fresh = tasks.filter((task) => !taken.has(slotKey(task)));
  if (fresh.length) await db.tasks.bulkAdd(fresh);
  const until = dayKey(addDays(parseDayKey(toDate), -1));
  // A run limited to a range must not pull back what the routine already wrote beyond it.
  await db.studyRoutines.update(routine.id, { materializedUntil: routine.materializedUntil && routine.materializedUntil > until ? routine.materializedUntil : until });
  return fresh.length;
  });
}

const locks = new Map<number, Promise<unknown>>();

// Serialized per routine: overlapping runs would each delete then each add, duplicating the plan.
function serialized<T>(id: number, fn: () => Promise<T>): Promise<T> {
  const run = (locks.get(id) ?? Promise.resolve()).catch(() => undefined).then(fn);
  locks.set(id, run);
  return run;
}

/** `includeToday`: the edit was aimed at today too. Either way the past is never touched, nor is a day already studied. */
interface RegenerateOptions { to?: string; includeToday?: boolean }

async function regenerate(routine: StudyRoutine, requestedFrom: string, { to, includeToday = false }: RegenerateOptions = {}) {
  return db.transaction("rw", db.tables, async () => {
  const floor = includeToday ? today() : dayKey(addDays(parseDayKey(today()), 1));
  const fromDate = requestedFrom > floor ? requestedFrom : floor;
  routine = await db.studyRoutines.get(routine.id);
  if (!routine || routine.deletedAt) return;
  const future = await db.tasks.where("studyRoutineId").equals(routine.id).filter((task) => !task.done && task.date >= fromDate && (!to || task.date <= to)).toArray();
  const studied = new Set(await db.sessions.where("taskId").anyOf(future.map(t => t.id!)).uniqueKeys() as number[]);
  const replaceable = future.filter((task) => !task.customized && !studied.has(task.id!));
  // Customized copies sharing a slot (left by earlier duplicate runs) collapse to one.
  const seen = new Set<string>();
  for (const task of future.filter((t) => t.customized)) { if (seen.has(slotKey(task))) replaceable.push(task); else seen.add(slotKey(task)); }
  if (replaceable.length) await db.tasks.bulkDelete(replaceable.map((task) => task.id));
  const { counters, lastUsed } = await weekContext(routine.id, fromDate, await profileWeekStartsOn());
  const windowEnd = routineWindowEnd(routine, today());
  const dayAfterTo = to ? dayKey(addDays(parseDayKey(to), 1)) : windowEnd;
  await generate(routine, fromDate, dayAfterTo < windowEnd ? dayAfterTo : windowEnd, counters, future.filter((task) => task.customized && !replaceable.includes(task)), lastUsed);
  });
}

export const studyRoutineRepository = {
  async create(input: StudyRoutineInput) {
    if (input.weeksAhead < 1) throw new Error("Study routine requires at least one week");
    if (input.repetitionCap < 1) throw new Error("Study routine requires a positive repetition cap");
    if (!input.groups.length || input.groups.some((group) => !group.pool.length)) throw new Error("Study routine requires a non-empty pool for every group");
    const id = await db.studyRoutines.add({ ...input, tempoRuleRevision: input.tempoRule ? 1 : undefined, createdAt: now() }) as number;
    const routine = await db.studyRoutines.get(id);
    if (routine) await generate(routine, input.startDate, routineWindowEnd(routine, today()));
    return id;
  },
  regenerateFromDate(routine: StudyRoutine, fromDate: string, options?: RegenerateOptions) {
    return serialized(routine.id, () => regenerate(routine, fromDate, options));
  },
  /** Re-plans an adaptive routine from `fromDate` once a session was logged; false when it has nothing to adapt. */
  async adapt(id: number, fromDate: string): Promise<boolean> {
    const routine = await db.studyRoutines.get(id);
    if (!routine || routineAdaptivity(routine) === "uniform") return false;
    await studyRoutineRepository.regenerateFromDate(routine, fromDate);
    return true;
  },
  /** Tops every live routine up to the rolling window; returns tasks added. */
  async extend(todayKey: string) {
    let added = 0;
    for (const { id } of await db.studyRoutines.filter((r) => !r.deletedAt).toArray()) {
      added += await serialized(id, async () => {
        const routine = await db.studyRoutines.get(id);
        if (!routine || routine.deletedAt) return 0;
        const toDate = routineWindowEnd(routine, todayKey);
        const next = routine.materializedUntil ? dayKey(addDays(parseDayKey(routine.materializedUntil), 1)) : routine.startDate;
        const fromDate = next > todayKey ? next : todayKey;
        if (fromDate >= toDate) return 0;
        const { counters, lastUsed } = await weekContext(id, fromDate, await profileWeekStartsOn());
        return generate(routine, fromDate, toDate, counters, [], lastUsed);
      });
    }
    return added;
  },
  /** `range`: the days whose open, untouched tasks are drawn again; the routine itself is always saved. Default: the days after today. */
  async update(id: number, patch: Partial<StudyRoutine>, range?: DateRange) {
    await db.transaction("rw", [db.studyRoutines, db.tempoProgressions, db.tasks, db.sessions, db.segments, db.library], async () => {
      if ("tempoRule" in patch) await tempoProgressionRepository.configure({ kind: "routine", id },patch.tempoRule,now());
      const { tempoRule: _rule, tempoRuleRevision: _revision, ...fields } = patch;
      await db.studyRoutines.update(id,fields);
      if (fields.subtaskOrder !== undefined) {
        await db.tasks.where("studyRoutineId").equals(id).filter(task => !task.done && task.date >= today()).modify({ subtaskOrder: fields.subtaskOrder });
      }
    });
    // A new order alone (chosen while practicing) reorders the open tasks above; it must not redraw them.
    if (Object.keys(patch).every(key => key === "subtaskOrder")) return;
    const routine = await db.studyRoutines.get(id);
    if (routine) await studyRoutineRepository.regenerateFromDate(routine, range?.from ?? today(), range && { to: range.to, includeToday: true });
  },
  /** `parts` drawn as one subtask in every group of routine `id` that holds them all; tasks from `fromDate` on are drawn again. */
  async mergeSections(id: number, parts: PoolSection[], fromDate: string) {
    const routine = await db.studyRoutines.get(id);
    if (!routine) throw new Error("Routine is missing");
    const keys = parts.map(poolEntryKey);
    const methods = [...new Set(parts.flatMap(p => p.methods ?? []))];
    const merged: PoolSection = { type: "segment", id: parts[0].id, with: parts.flatMap(p => members({ segmentId: p.id, with: p.with })).slice(1), ...(methods.length && { methods }) };
    const groups = routine.groups.map(group => keys.every(key => group.pool.some(e => poolEntryKey(e) === key))
      ? { ...group, pool: group.pool.flatMap(e => poolEntryKey(e) === keys[0] ? [merged] : keys.includes(poolEntryKey(e)) ? [] : [e]) } : group);
    await db.studyRoutines.update(id, { groups });
    await studyRoutineRepository.regenerateFromDate({ ...routine, groups }, fromDate);
  },
  /** Study methods planned by default from tomorrow on, on the pool entry drawing each hinted subtask: its own section entry, else its piece's.
   *  A piece entry plans them on every section it draws. */
  async addMethods(id: number, hints: MethodHint[], itemId?: number) {
    const routine = await db.studyRoutines.get(id);
    if (!routine) throw new Error("Routine is missing");
    const add = new Map<string, string[]>();
    for (const hint of hints) {
      const piece = hint.segmentId === undefined ? itemId : (await db.segments.get(hint.segmentId))?.itemId ?? itemId;
      const keys = [hint.segmentId !== undefined && `segment:${entryKey({ segmentId: hint.segmentId, with: hint.with })}`, piece !== undefined && `item:${piece}`].filter((key): key is string => !!key);
      const key = keys.find((k) => routine.groups.some((group) => group.pool.some((entry) => poolEntryKey(entry) === k)));
      if (key) add.set(key, [...add.get(key) ?? [], ...hint.methods]);
    }
    if (!add.size) return;
    const groups = routine.groups.map((group) => ({ ...group, pool: group.pool.map((entry) => {
      const more = add.get(poolEntryKey(entry));
      return more ? { ...entry, methods: [...new Set([...entry.methods ?? [], ...more])] } : entry;
    }) }));
    await studyRoutineRepository.update(id, { groups });
  },
  async remove(id: number) {
    const future = await db.tasks.where("studyRoutineId").equals(id).filter((task) => !task.done && task.date >= today()).toArray();
    if (future.length) await taskRepository.bulkRemove(future.map(task => task.id!));
    await db.studyRoutines.update(id, { deletedAt: now() });
  },
};
