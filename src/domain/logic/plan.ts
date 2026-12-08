import type { NoteVal, SegmentEntry, SegmentMark } from "../entities/common";
import type { Session } from "../entities/session";
import type { SubtaskOrder, Task } from "../entities/task";
import type { Segment } from "../entities/library";
import { normalizedTempo, tempoShortfall } from "./tempo";

export const emptyEntry = (segmentId?: number): SegmentEntry => ({ segmentId, layers: [], techniques: [] });

type EntryRef = Pick<SegmentEntry, "segmentId" | "with">;

/** Every section a subtask covers: its own and the ones studied together with it. */
export const members = (e: EntryRef): number[] => (e.segmentId === undefined ? [] : [e.segmentId, ...(e.with ?? [])]);

/** A subtask's identity across plans and sessions: the set of sections it covers. */
export const entryKey = (e: EntryRef): string => members(e).sort((a, b) => a - b).join("+") || "whole";

export const planSegmentIds = (plan: EntryRef[]): number[] => plan.flatMap(members);

/** Sections in library order, for ordering and labelling subtasks. */
const byPosition = (sections: readonly Segment[], ids: number[]) =>
  ids.flatMap((id) => sections.find((s) => s.id === id) ?? []).sort((a, b) => a.position - b.position);

/** "A + B (1-32)": the grouped sections' labels in library order and the bar span they cover. */
export function entryLabel(e: EntryRef, sections: readonly Segment[] | undefined): string | undefined {
  const parts = byPosition(sections ?? [], members(e));
  if (!parts.length) return undefined;
  const starts = parts.map((s) => s.barStart), ends = parts.map((s) => s.barEnd);
  const bars = starts.every((b) => b !== undefined) && ends.every((b) => b !== undefined) ? ` (${Math.min(...(starts as number[]))}-${Math.max(...(ends as number[]))})` : "";
  return parts.map((s) => s.label).join(" + ") + bars;
}

/** A logged subtask's name from the sections stored with its session: "A + B" for a group. */
export const snapshotLabel = (e: EntryRef, segments: readonly { id: string; label: string }[] | undefined): string | undefined =>
  members(e).map((id) => segments?.find((s) => s.id === String(id))?.label).filter(Boolean).join(" + ") || undefined;

/** Whether a result covers `segmentId`, alone or within a group. */
export const covers = (e: EntryRef, segmentId: number): boolean => members(e).includes(segmentId);

/** Order of a task's subtasks: its own choice, else the order of the piece. */
export const scheduledSubtaskOrder = (task: Task): SubtaskOrder => task.subtaskOrder ?? "library";

/** Subtasks sorted by `order`; "furthest" puts the largest gap to the target first (never played counts as furthest), ties in library order. */
export function orderSubtasks<E extends EntryRef>(entries: E[], order: SubtaskOrder | undefined, sections: Segment[] | undefined, locale: string, latest: SegmentMark[] = []): E[] {
  if (!order || order === "custom" || entries.length < 2 || !sections?.length) return entries;
  const first = (e: E) => byPosition(sections, members(e))[0];
  if (order === "alphabetical") return [...entries].sort((a, b) => (first(a)?.label ?? "").localeCompare(first(b)?.label ?? "", locale, { numeric: true, sensitivity: "base" }));
  const library = [...entries].sort((a, b) => (first(a)?.position ?? Infinity) - (first(b)?.position ?? Infinity));
  if (order === "library") return library;
  const gap = (e: E) => { const last = lastMarkFor(latest, e); return last ? tempoShortfall(last) ?? 0 : 1; };
  return library.sort((a, b) => gap(b) - gap(a));
}

export const entryFor = <E extends EntryRef>(entries: E[], ref: EntryRef): E | undefined => entries.find((e) => entryKey(e) === entryKey(ref));

const slower = (a: SegmentEntry, b: SegmentEntry): Pick<SegmentEntry, "bpm" | "noteVal"> => {
  const speed = (e: SegmentEntry) => (e.bpm === undefined || e.noteVal === undefined ? Infinity : normalizedTempo({ bpm: e.bpm, noteVal: e.noteVal }));
  const pick = speed(b) < speed(a) ? b : a;
  return { bpm: pick.bpm, noteVal: pick.noteVal };
};

/** For a subtask with no result of its own: for each section it covers (every section, for the whole piece) the latest result
 *  covering it alone or in a smaller group, given `results` oldest first. */
export function partResults<T>(e: EntryRef, results: readonly T[], ref: (r: T) => EntryRef): T[] {
  const own = members(e);
  const inside = results.filter((r) => { const m = members(ref(r)); return m.length > 0 && (!own.length || m.every((id) => own.includes(id))); });
  const ids = own.length ? own : inside.flatMap((r) => members(ref(r)));
  return [...new Set(ids.flatMap((id) => inside.filter((r) => covers(ref(r), id)).at(-1) ?? []))];
}

/** One result for `e` from its sections' results: the slowest tempo reached and the lowest confidence. */
export function inheritMark(e: EntryRef, parts: SegmentMark[]): SegmentMark {
  const speed = (m: SegmentMark) => (m.bpm === undefined ? Infinity : normalizedTempo({ bpm: m.bpm, noteVal: m.noteVal ?? "quarter" }));
  const { repetitions: _r, progression: _p, notes: _n, ...slowest } = parts.reduce((a, b) => (speed(b) < speed(a) ? b : a));
  const confidences = parts.flatMap((m) => m.confidence ?? []);
  return { ...slowest, segmentId: e.segmentId, with: e.with, confidence: confidences.length ? Math.min(...confidences) : undefined };
}

/** A subtask's latest result; sections merged into it, or the whole piece, not yet studied as such inherit from their sections. */
export function lastMarkFor(latest: SegmentMark[], e: EntryRef): SegmentMark | undefined {
  const own = entryFor(latest, e);
  if (own) return own;
  const parts = partResults(e, latest, (m) => m);
  return parts.length ? inheritMark(e, parts) : undefined;
}

export const mergePairKey = (a: EntryRef, b: EntryRef) => `${entryKey(a)}|${entryKey(b)}`;

/** First two subtasks that sit next to each other in the score and whose latest results hold their planned target at
 *  `minConfidence` or more and that were not turned down: the merge to offer, earlier one first. */
export function mergeCandidate(plan: SegmentEntry[], sections: readonly Segment[], latest: SegmentMark[], minConfidence: number, dismissed: readonly string[] = []): [SegmentEntry, SegmentEntry] | undefined {
  const score = [...sections].sort((a, b) => a.position - b.position).map((s) => s.id);
  const span = (e: SegmentEntry) => members(e).map((id) => score.indexOf(id)).sort((a, b) => a - b);
  const ready = (e: SegmentEntry) => {
    const m = entryFor(latest, e);
    return !!m && (m.confidence ?? 0) >= minConfidence && tempoShortfall(m, e.bpm !== undefined && e.noteVal !== undefined ? { bpm: e.bpm, noteVal: e.noteVal } : undefined) === 0;
  };
  const placed = plan.filter((e) => e.segmentId !== undefined && !span(e).includes(-1)).sort((a, b) => span(a)[0] - span(b)[0]);
  for (let i = 0; i + 1 < placed.length; i++) {
    const [a, b] = [placed[i], placed[i + 1]];
    if (span(a).at(-1)! + 1 === span(b)[0] && !dismissed.includes(mergePairKey(a, b)) && ready(a) && ready(b)) return [a, b];
  }
}

/** One subtask studying `a` and `b` together at the slower of their planned tempos; per-section repetitions and progressions start over. */
export const mergeEntries = (a: SegmentEntry, b: SegmentEntry): SegmentEntry => ({
  segmentId: a.segmentId, with: [...members(a), ...members(b)].slice(1), ...slower(a, b), click: a.click,
  layers: [...new Set([...a.layers, ...b.layers])], techniques: [...new Set([...a.techniques, ...b.techniques])],
});

/** A grouped subtask back into one subtask per section, each keeping the group's targets. */
export const splitEntry = ({ repetitions: _r, progression: _p, with: _w, ...e }: SegmentEntry): SegmentEntry[] =>
  members({ segmentId: e.segmentId, with: _w }).map((segmentId) => ({ ...e, segmentId, layers: [...e.layers], techniques: [...e.techniques] }));

/** Marks a session would leave for a plan (a plan with no sections gives one whole-task mark), prefilled with the plan targets. */
export const marksFromPlan = (plan: SegmentEntry[]): SegmentMark[] => (plan.length ? plan : [emptyEntry()]).map((e) => ({
  ...e, targetBpm: e.bpm, targetNoteVal: e.noteVal,
  ...(e.repetitions?.length && { repetitions: e.repetitions.map(row => ({ ...row, targetCount: row.count, count: 0 })) }),
}));

/** A saved draft's marks against the task's plan now: kept while each still names one of its subtasks (some may be left out),
 *  else rebuilt from the plan, keeping the marks it still holds, so sections merged or studied whole stop asking one by one. */
export function alignMarks(plan: SegmentEntry[], marks: SegmentMark[], fresh = marksFromPlan(plan)): SegmentMark[] {
  return marks.every((m) => entryFor(fresh, m)) ? marks : fresh.map((f) => entryFor(marks, f) ?? f);
}

/** Plan entries updated from `marks` only where the user picked it; a missing reached tempo keeps the planned one. Ratings never carry. */
export const carryMarksToPlan = (plan: SegmentEntry[], marks: SegmentMark[], picks: { tempo: Set<number | undefined>; extras: boolean }): SegmentEntry[] =>
  plan.map((e) => {
    const m = entryFor(marks, e);
    if (!m) return e;
    const tempo = picks.tempo.has(e.segmentId) && m.bpm !== undefined;
    return {
      ...e,
      click: e.click,
      segmentId: e.segmentId,
      bpm: tempo ? m.bpm : e.bpm,
      noteVal: tempo ? m.noteVal ?? e.noteVal : e.noteVal,
      layers: picks.extras ? [...m.layers] : e.layers,
      techniques: picks.extras ? [...m.techniques] : e.techniques,
    };
  });

/** Sections where a tempo was reached that differs from the plan: the default proposal of "update next task". */
export const tempoProposal = (plan: SegmentEntry[], marks: SegmentMark[]): (number | undefined)[] =>
  plan.flatMap((e) => {
    const m = entryFor(marks, e);
    return m?.bpm !== undefined && (m.bpm !== e.bpm || (m.noteVal ?? e.noteVal) !== e.noteVal) ? [e.segmentId] : [];
  });

/** Current marks restarted from a previous result's tempo, layers and techniques; ratings are never copied. */
export const restartFrom = (marks: SegmentMark[], previous: SegmentMark[]): SegmentMark[] =>
  marks.map((m) => {
    const p = entryFor(previous, m);
    return p ? { ...m, bpm: p.bpm, noteVal: p.noteVal, layers: [...p.layers], techniques: [...p.techniques] } : m;
  });

export const sharesSection = (plan: SegmentEntry[], marks: SegmentMark[]): boolean => plan.some((e) => entryFor(marks, e));

interface PlanDefaults { targetBpm?: number; noteVal?: NoteVal; layers?: string[]; techniqueIds?: number[] }

/** Entry seeded from the tempo/layers/techniques stored on a library item or section. */
const seedEntry = (defaults?: PlanDefaults, segmentId?: number): SegmentEntry => ({
  segmentId,
  bpm: defaults?.targetBpm,
  noteVal: defaults?.noteVal,
  layers: [...(defaults?.layers ?? [])],
  techniques: [...(defaults?.techniqueIds ?? [])],
});

/** Plan for a link selection: keeps entries already edited for sections still selected, seeds the new ones.
 *  A group survives while every one of its sections stays selected. */
export function syncPlan(plan: SegmentEntry[], segments: (PlanDefaults & { id: number })[], item?: PlanDefaults): SegmentEntry[] {
  if (!segments.length) return [entryFor(plan, {}) ?? seedEntry(item)];
  const selected = new Set(segments.map((s) => s.id));
  const groups = plan.filter((e) => e.with?.length && members(e).every((id) => selected.has(id)));
  const grouped = new Set(groups.flatMap(members));
  return segments.flatMap((s) => {
    const group = groups.find((e) => e.segmentId === s.id);
    if (group || grouped.has(s.id)) return group ? [group] : [];
    const tempo = s.targetBpm !== undefined && s.noteVal !== undefined ? s : item;
    return [entryFor(plan, { segmentId: s.id }) ?? seedEntry({ ...s, targetBpm: tempo?.targetBpm, noteVal: tempo?.noteVal }, s.id)];
  });
}

/** First entry with a target tempo, for one-line task summaries. */
export const firstTempo = (plan: SegmentEntry[]): SegmentEntry | undefined => plan.find((e) => e.bpm);

/** Open tasks on or after `task.date` aimed at the same target and sharing a section with `marks`, earliest first. */
export function followUpTasks<T extends Pick<Task, "id" | "date" | "subjectId" | "title" | "itemId" | "collectionId" | "done" | "skipped" | "plan">>(
  task: Pick<Task, "id" | "date" | "subjectId" | "title" | "itemId" | "collectionId">,
  marks: SegmentMark[],
  tasks: T[],
): T[] {
  const sameTarget = (c: T) =>
    task.itemId !== undefined ? c.itemId === task.itemId
      : task.collectionId !== undefined ? c.collectionId === task.collectionId
        : c.subjectId === task.subjectId && c.title === task.title;
  return tasks
    .filter((c) => c.id !== task.id && !c.done && !c.skipped && c.date >= task.date && sameTarget(c) && sharesSection(c.plan, marks))
    .sort((a, b) => a.date.localeCompare(b.date));
}

/** Newest mark with a tempo per subtask (keyed by `entryKey`) over `sessions`; later sessions win. */
export const latestMarks = (sessions: Pick<Session, "date" | "createdAt" | "marks">[]): Map<string, SegmentMark> => {
  const latest = new Map<string, SegmentMark>();
  [...sessions].sort((a, b) => a.date.localeCompare(b.date) || a.createdAt - b.createdAt)
    .forEach((s) => s.marks.forEach((m) => { if (m.bpm !== undefined) { latest.delete(entryKey(m)); latest.set(entryKey(m), m); } })); // oldest first
  return latest;
};

/** Plan sections restarted from their last reached tempo; sections under a tempo progression keep the engine's tempo. */
export const planFromHistory = (plan: SegmentEntry[], latest: Map<string, SegmentMark>): SegmentEntry[] =>
  plan.map((e) => {
    const m = e.progression || e.segmentId === undefined ? undefined : lastMarkFor([...latest.values()], e);
    return m ? { ...e, bpm: m.bpm, noteVal: m.noteVal ?? e.noteVal } : e;
  });

/** Marks from `plan` whose starting tempo follows `planFromHistory` while the target stays the plan's. */
export const marksFromHistory = (plan: SegmentEntry[], latest: Map<string, SegmentMark>): SegmentMark[] => {
  const start = planFromHistory(plan, latest);
  return marksFromPlan(plan).map((m, i) => (start[i] ? { ...m, bpm: start[i].bpm, noteVal: start[i].noteVal } : m));
};

/** Planned sections that none of `sessions` has a result for. */
export const remainingSegmentIds = (plan: SegmentEntry[], sessions: Pick<Session, "marks">[]): number[] => {
  const studied = new Set(sessions.flatMap((s) => planSegmentIds(s.marks)));
  return planSegmentIds(plan).filter((id) => !studied.has(id));
};

/** A task is done once its sessions cover every planned section; a task without sections needs one studied entry. */
export const planCovered = (plan: SegmentEntry[], sessions: Pick<Session, "marks">[]): boolean =>
  planSegmentIds(plan).length ? remainingSegmentIds(plan, sessions).length === 0 : sessions.some((s) => s.marks.length > 0);
