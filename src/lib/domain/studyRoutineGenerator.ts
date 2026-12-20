import { inheritTempoProgressions } from "@/domain/logic/tempoProgression";
import type { TempoProgression, TempoProgressionRule } from "@/domain/entities/tempoProgression";
/** Pure study-routine task generation: pool keys, adaptive weighting, sampling, day loop.
 *
 * No Dexie access — the repository resolves pool entries and collects practice
 * stats from the DB, then hands the resolved inputs here to produce the tasks.
 */
import type { StudyAdaptivity, StudyGroup, StudyPoolEntry, StudyPoolStat, StudyRoutine } from "@/domain/entities/studyRoutine";
import type { Task } from "@/domain/entities/task";
import type { SegmentEntry } from "@/domain/entities/common";
import { emptyEntry, entryKey, planSegmentIds } from "@/domain/logic/plan";
import { parseDayKey, dayKey, addDays, weekKey } from "@/lib/date";
import { scheduleWindowEnd } from "@/lib/recurrence";
import { importanceRank, routineTaskOrder } from "./taskOrder";
import type { TaskImportance } from "@/domain/entities/task";

export interface ResolvedPoolItem {
  key: string;
  type: "item" | "segment" | "collection";
  title: string;
  /** For segment entries: the parent library item's title. */
  parentTitle?: string;
  itemId?: number;
  segmentIds?: number[];
  collectionId?: number;
  linkType: "item" | "collection" | "free";
  plan?: SegmentEntry[];
  /** Whole-item entries: its sections, drawn instead when a day asks for more entries than the pool holds. */
  sections?: ResolvedPoolItem[];
}

/** Days without practice after which an entry counts as fully "stale". */
const STALE_DAYS = 14;
// A full gap spans the same four weight points as the confidence scale.
const MAX_TEMPO_WEIGHT = 4;

/** Stable identity key for a pool entry. */
export function poolEntryKey(entry: StudyPoolEntry): string {
  return entry.type === "segment" && entry.with?.length ? `segment:${entryKey({ segmentId: entry.id, with: entry.with })}` : `${entry.type}:${entry.id}`;
}

/** Map an average confidence (1-5, or null for no history) to a sampling weight. */
export function confidenceToWeight(avg: number | null): number {
  if (avg === null) return 3;
  if (avg <= 1.5) return 5;
  if (avg <= 2.5) return 4;
  if (avg <= 3.5) return 3;
  if (avg <= 4.5) return 2;
  return 1;
}

/**
 * Average a list of confidence values ordered newest-first, giving recent
 * ratings more say than older ones. Returns null for an empty list.
 */
export function decayedAverage(newestFirst: number[], decay = 0.75): number | null {
  if (!newestFirst.length) return null;
  let weighted = 0;
  let total = 0;
  newestFirst.forEach((value, index) => {
    const factor = decay ** index;
    weighted += value * factor;
    total += factor;
  });
  return weighted / total;
}

function daysBetween(from: string, to: string): number {
  const ms = parseDayKey(to).getTime() - parseDayKey(from).getTime();
  return Math.max(0, Math.round(ms / 86_400_000));
}

/**
 * Low confidence, time since practice and a tempo below target raise the draw weight.
 */
export function adaptiveWeight(
  stat: StudyPoolStat | undefined,
  adaptivity: StudyAdaptivity,
  todayKey: string,
): number {
  if (adaptivity === "uniform") return 1;
  const confidence = stat?.confidence ?? null;
  // No history yet → treat as a new item that should enter rotation quickly.
  const base = confidence === null ? 5 : Math.max(1, Math.min(5, 6 - confidence));
  const days = stat?.lastPracticed ? daysBetween(stat.lastPracticed, todayKey) : STALE_DAYS;
  const recency = Math.min(days / STALE_DAYS, 1) * 2;
  const raw = base + recency + MAX_TEMPO_WEIGHT * (stat?.tempoShortfall ?? 0);
  return adaptivity === "obsessive" ? raw ** 4 : adaptivity === "aggressive" ? raw * raw : raw;
}

/** Build the weight map a draw uses, from practice stats. */
function buildWeights(
  keys: string[],
  stats: Map<string, StudyPoolStat> | null | undefined,
  adaptivity: StudyAdaptivity,
  todayKey: string,
): Map<string, number> {
  return new Map(keys.map((key) => [key, adaptiveWeight(stats?.get(key), adaptivity, todayKey)]));
}

/** Small deterministic PRNG so a preview can be reproduced from a seed. */
export function mulberry32(seed: number): () => number {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

export function weightedSampleWithoutReplacement(
  items: ResolvedPoolItem[],
  count: number,
  weights: Map<string, number>,
  rng: () => number = Math.random,
): ResolvedPoolItem[] {
  if (count >= items.length) return [...items];
  const remaining = [...items];
  const selected: ResolvedPoolItem[] = [];

  for (let i = 0; i < count && remaining.length > 0; i++) {
    const total = remaining.reduce((sum, item) => sum + (weights.get(item.key) ?? 3), 0);
    let r = rng() * total;
    let idx = remaining.length - 1;
    for (let j = 0; j < remaining.length; j++) {
      r -= weights.get(remaining[j].key) ?? 3;
      if (r <= 0) { idx = j; break; }
    }
    selected.push(...remaining.splice(idx, 1));
  }

  return selected;
}

export function uniformSampleWithoutReplacement(
  items: ResolvedPoolItem[],
  count: number,
  rng: () => number = Math.random,
): ResolvedPoolItem[] {
  if (count >= items.length) return [...items];
  const arr = [...items];
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr.slice(0, count);
}

function buildTask(
  item: ResolvedPoolItem,
  date: string,
  routine: StudyRoutine,
  createdAt: number,
  importance?: TaskImportance,
): Omit<Task, "id"> {
  return {
    date,
    subjectId: routine.subjectId,
    linkType: item.linkType,
    itemId: item.itemId,
    collectionId: item.collectionId,
    title: item.title,
    plan: (item.plan ?? (item.segmentIds ?? []).map((id) => emptyEntry(id))).map(entry => ({ ...entry, layers: [...entry.layers], techniques: [...entry.techniques] })),
    done: false,
    studyRoutineId: routine.id,
    createdAt,
    ...(importance && { importance }),
  };
}

/** Resolve the adaptivity of a routine, accepting the legacy boolean flag. */
export function routineAdaptivity(routine: Pick<StudyRoutine, "adaptivity" | "useSpacedRepetition">): StudyAdaptivity {
  if (routine.adaptivity) return routine.adaptivity;
  return routine.useSpacedRepetition ? "balanced" : "uniform";
}

/** Exclusive last day of a routine. */
export const routineEnd = (routine: Pick<StudyRoutine, "startDate" | "weeksAhead">): string =>
  dayKey(addDays(parseDayKey(routine.startDate), routine.weeksAhead * 7));

/** Exclusive end of what is written now: the routine end or the rolling window, whichever comes first. */
export const routineWindowEnd = (routine: Pick<StudyRoutine, "startDate" | "weeksAhead">, today: string): string =>
  [routineEnd(routine), dayKey(addDays(parseDayKey(scheduleWindowEnd(routine.startDate, today)), 1))].sort()[0];

/** Pool keys a generated task counts against. */
export function taskPoolKeys(task: Pick<Task, "collectionId" | "itemId" | "plan">): string[] {
  if (task.collectionId) return [`collection:${task.collectionId}`];
  const ids = planSegmentIds(task.plan);
  if (ids.length) return task.plan.flatMap((e) => (e.segmentId === undefined ? [] : [`segment:${entryKey(e)}`]));
  return task.itemId ? [`item:${task.itemId}`] : [];
}

export interface GenerateRoutineTasksOptions {
  tempoProgressions?: readonly TempoProgression[];
  tempoRule?: TempoProgressionRule;
  routine: StudyRoutine;
  groupItems: Map<string, ResolvedPoolItem[]>;
  stats?: Map<string, StudyPoolStat> | null;
  fromDate: string;
  createdAt: number;
  /** Exclusive end of generation; defaults to fromDate + weeksAhead weeks. */
  toDate?: string;
  /** Pool key -> last date drawn before fromDate, for avoidBackToBack across runs. */
  lastUsed?: Map<string, string>;
  /** Per-key counters already used up in the current week (regeneration). */
  seedCounters?: Map<string, number>;
  weekStartsOn?: number;
  /** Deterministic source of randomness (preview). */
  rng?: () => number;
}

function plannedItems(items: ResolvedPoolItem[], plans: Map<string, StudyPoolEntry>, count: number) {
  const split = count > items.length;
  return items.flatMap(item => {
    const config = plans.get(item.key);
    const withRepetitions = (entry: SegmentEntry): SegmentEntry => {
      const repetitions = config?.repetitions?.find(row => row.segmentId === entry.segmentId)?.repetitions;
      return { ...entry, ...(repetitions?.length && { repetitions }), ...(config?.methods?.length && { methods: [...config.methods] }) };
    };
    const sections = config ? item.sections?.map(section => ({
      ...section, plan: section.plan?.map(withRepetitions),
    })) : item.sections;
    if (split && sections?.length) return sections;
    if (!config) return [item];

    const sectionPlan = sections?.flatMap(section => section.plan ?? []);
    const plan = sectionPlan?.some(entry => entry.repetitions?.length || entry.methods?.length)
      ? sectionPlan
      : (item.plan ?? [emptyEntry()]).map(withRepetitions);
    return [{ ...item, sections, plan }];
  });
}

type CombinedGroup = { name: string; items: ResolvedPoolItem[]; importance?: TaskImportance };

function combinedPlan(items: ResolvedPoolItem[]) {
  const plan = new Map<number, SegmentEntry>();
  for (const item of items) {
    const entries = item.sections?.length ? item.sections.flatMap(section => section.plan ?? []) : item.plan ?? [];
    for (const entry of entries) plan.set(entry.segmentId ?? -plan.size - 1, entry);
  }
  return [...plan.values()];
}

/**
 * Generate the concrete tasks for a routine over its horizon, given resolved
 * pool items per group and (optionally) practice stats. Pure: no DB.
 */
export function generateRoutineTasks({
  routine,
  groupItems,
  stats,
  fromDate,
  createdAt,
  seedCounters,
  toDate,
  lastUsed,
  weekStartsOn = 1,
  rng = Math.random,
  tempoProgressions = [],
  tempoRule = routine.tempoRule,
}: GenerateRoutineTasksOptions): Omit<Task, "id">[] {
  const startDate = parseDayKey(fromDate);
  const endDate = toDate ? parseDayKey(toDate) : addDays(startDate, routine.weeksAhead * 7);
  const adaptivity = routineAdaptivity(routine);

  const tasks: Omit<Task, "id">[] = [];

  let currentWeekKey = weekKey(startDate, weekStartsOn);
  let weekCounts = new Map<string, number>(seedCounters ?? []);
  const lastUsedDate = new Map<string, string>(lastUsed ?? []);

  const groups = routine.groups.map(group => ({
    group,
    items: groupItems.get(group.id) ?? [],
    plans: new Map(group.pool.filter(entry => entry.repetitions?.length || entry.methods?.length).map(entry => [poolEntryKey(entry), entry])),
  }));

  function draw(group: StudyGroup, items: ResolvedPoolItem[], count: number, dateStr: string, previousDay: string) {
    const cap = group.repetitionCap ?? routine.repetitionCap;
    const available = items.filter((item) => (weekCounts.get(item.key) ?? 0) < cap);
    if (!available.length) return [];

    // Prefer entries not practised the previous day, unless nothing is left.
    const spaced = routine.avoidBackToBack
      ? available.filter((item) => lastUsedDate.get(item.key) !== previousDay)
      : available;
    const pickFrom = spaced.length ? spaced : available;

    const toSelect = Math.min(count, pickFrom.length);
    const weights = buildWeights(pickFrom.map((item) => item.key), stats, adaptivity, dateStr);
    const drawn =
      adaptivity === "uniform"
        ? uniformSampleWithoutReplacement(pickFrom, toSelect, rng)
        : weightedSampleWithoutReplacement(pickFrom, toSelect, weights, rng);
    return routine.subtaskOrder === "custom" ? pickFrom.filter(item => drawn.includes(item)) : drawn;
  }

  function scheduleDay(d: Date, groupCounts: Record<string, number>) {
    const dateStr = dayKey(d);
    const previousDay = dayKey(addDays(d, -1));
    const daySelected: ResolvedPoolItem[] = [];
    const combined: CombinedGroup[] = [];
    const importanceOf = new Map<ResolvedPoolItem, TaskImportance | undefined>();

    for (const { group, items, plans } of groups) {
      const count = groupCounts[group.id] ?? 0;
      if (count <= 0) continue;
      const selected = draw(group, plannedItems(items, plans, count), count, dateStr, previousDay);
      // A "combine" group spanning several library items becomes one task; sections of different items sit in one plan.
      for (const item of selected) importanceOf.set(item, group.importance);
      const merge = group.combine ? selected.filter((i) => i.type !== "collection") : [];
      if (new Set(merge.map((i) => i.itemId)).size > 1) {
        combined.push({ name: group.name, items: merge, importance: group.importance });
        daySelected.push(...selected.filter((i) => !merge.includes(i)));
      } else daySelected.push(...selected);
    }

    for (const item of [...daySelected, ...combined.flatMap((c) => c.items)]) {
      weekCounts.set(item.key, (weekCounts.get(item.key) ?? 0) + 1);
      lastUsedDate.set(item.key, dateStr);
    }

    appendTasks(dateStr, daySelected, combined, importanceOf);
  }

  function appendTasks(
    dateStr: string,
    daySelected: ResolvedPoolItem[],
    combined: CombinedGroup[],
    importanceOf: Map<ResolvedPoolItem, TaskImportance | undefined>,
  ) {
    // Merge segment entries sharing a parent item into a single task.
    const segsByItem = new Map<number, { segs: ResolvedPoolItem[]; title: string }>();
    for (const item of daySelected) {
      if (item.type === "segment" && item.itemId !== undefined) {
        const entry = segsByItem.get(item.itemId) ?? { segs: [], title: item.parentTitle ?? item.title };
        entry.segs.push(item);
        segsByItem.set(item.itemId, entry);
      } else {
        tasks.push(buildTask(item, dateStr, routine, createdAt, importanceOf.get(item)));
      }
    }
    for (const { name, items, importance } of combined) {
      tasks.push(buildTask({ key: `group:${name}`, type: "item", title: name, plan: combinedPlan(items), linkType: "free" }, dateStr, routine, createdAt, importance));
    }
    for (const [itemId, { segs, title }] of segsByItem) {
      tasks.push(buildTask(
        {
          key: `item:${itemId}`,
          type: "item",
          title,
          itemId,
          segmentIds: segs.flatMap((s) => s.segmentIds ?? []),
          plan: segs.flatMap(s => s.plan ?? (s.segmentIds ?? []).map(id => emptyEntry(id))),
          linkType: "item",
        },
        dateStr,
        routine,
        createdAt,
        // Segments drawn by several groups: the most urgent importance wins.
        segs.map((s) => importanceOf.get(s)).filter((i) => i !== undefined).sort((a, b) => importanceRank(a) - importanceRank(b))[0],
      ));
    }
  }

  let d = new Date(startDate);
  while (d.getTime() < endDate.getTime()) {
    const wk = weekKey(d, weekStartsOn);
    if (wk !== currentWeekKey) {
      currentWeekKey = wk;
      weekCounts = new Map<string, number>();
    }

    const dayOfWeek = d.getDay();
    const groupCounts = routine.matrix[String(dayOfWeek)];
    if (groupCounts) scheduleDay(d, groupCounts);
    d = addDays(d, 1);
  }

  const pool = [...groupItems.values()].flatMap(items => items.flatMap(item => [item, ...(item.sections ?? [])]));
  const segments = pool.flatMap(item => item.itemId === undefined ? [] : (item.segmentIds ?? item.plan?.flatMap(e => e.segmentId === undefined ? [] : [e.segmentId]) ?? []).map(id => ({ id, itemId: item.itemId! })));
  return tasks.map(task => inheritTempoProgressions({ ...task, subtaskOrder: routine.subtaskOrder },tempoProgressions,tempoRule,segments)).sort((a, b) => a.date.localeCompare(b.date) || routineTaskOrder(a, routine) - routineTaskOrder(b, routine));
}

/** Schedule problems worth showing before a routine is saved. */
export interface RoutineWarning {
  kind: "dayExceedsPool" | "capTooLow";
  day?: number;
  groupName: string;
}

export function collectRoutineWarnings(
  routine: Pick<StudyRoutine, "groups" | "matrix" | "repetitionCap">,
): RoutineWarning[] {
  const warnings: RoutineWarning[] = [];
  for (const [day, counts] of Object.entries(routine.matrix)) {
    for (const [groupId, count] of Object.entries(counts)) {
      const group = routine.groups.find((g) => g.id === groupId);
      if (!group || count <= 0) continue;
      if (count > group.pool.length) {
        warnings.push({ kind: "dayExceedsPool", day: Number(day), groupName: group.name });
      }
    }
  }
  for (const group of routine.groups) {
    const weekly = Object.values(routine.matrix).reduce((sum, counts) => sum + (counts[group.id] ?? 0), 0);
    const cap = group.repetitionCap ?? routine.repetitionCap;
    if (weekly > group.pool.length * cap) {
      warnings.push({ kind: "capTooLow", groupName: group.name });
    }
  }
  return warnings;
}
