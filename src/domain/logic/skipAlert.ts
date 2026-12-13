import type { Task } from "@/domain/entities/task";
import type { Session } from "@/domain/entities/session";
import { planCovered, planSegmentIds, remainingSegmentIds } from "./plan";

export type SkipLevels = [number, number, number];
export const DEFAULT_SKIP_LEVELS: SkipLevels = [1, 3, 5];
/** Days looked back for the soft "sometimes skipped" notice. 0 turns it off. */
export const DEFAULT_SKIP_WINDOW = 7;

/** The notice's settings. On a series or routine, absent = use Settings. */
export interface SkipSettings { skipLevels?: SkipLevels; skipWindow?: number }

/** Unexecuted occurrences and how many of them were only partly skipped. */
export interface SkipRun { count: number; partial: number }
/**
 * Notice for today's task. `count`/`partial`: the run of occurrences, newest first, that went unexecuted right before today's (0 if none).
 * `recent`: every unexecuted occurrence within the last `days` days, even before an executed one.
 */
export interface SkipAlert extends SkipRun {
  levels?: SkipLevels; recent?: SkipRun; days?: number;
  /** Per section (`segmentId`): the same notice for a subtask left out, alone or with its whole occurrence. Never partial. */
  subtasks?: Record<number, SkipAlert>;
  /** Subtask notices only: `count` restricted to the look-back days. */
  inWindow?: number;
}

type Occurrence = Pick<Task, "id" | "done" | "plan">;
type Sessions = Record<number, Pick<Session, "marks">[]>;

/** Executed → undefined; otherwise whether it was skipped in whole or only in part (some section was studied but not all). */
function skipKind(occ: Occurrence, sessionsByTask: Sessions): "full" | "partial" | undefined {
  const sessions = sessionsByTask[occ.id!] ?? [];
  if (occ.done || planCovered(occ.plan, sessions)) return undefined;
  return planSegmentIds(occ.plan).length > remainingSegmentIds(occ.plan, sessions).length ? "partial" : "full";
}

/** Walks back from the latest earlier occurrence until one was executed. */
export function skipAlert(earlier: Occurrence[], sessionsByTask: Sessions): SkipRun | undefined {
  let count = 0, partial = 0;
  for (const occ of earlier) {
    const kind = skipKind(occ, sessionsByTask);
    if (!kind) break;
    count++;
    if (kind === "partial") partial++;
  }
  return count ? { count, partial } : undefined;
}

/** Counts every unexecuted occurrence dated `since` or later, whatever was executed in between. */
export function recentSkips(earlier: (Occurrence & Pick<Task, "date">)[], sessionsByTask: Sessions, since: string): SkipRun | undefined {
  let count = 0, partial = 0;
  for (const occ of earlier) {
    if (occ.date < since) continue;
    const kind = skipKind(occ, sessionsByTask);
    if (!kind) continue;
    count++;
    if (kind === "partial") partial++;
  }
  return count ? { count, partial } : undefined;
}

/**
 * Per planned section, the occurrences that left it out, whole occurrences skipped included. `streak`: the run right before
 * today, ended by an occurrence that studied the section (no limit). `inWindow`: the part of that run dated `since` or later.
 * `recent`: every such skip dated `since` or later. `since` undefined: no look-back counts.
 */
export function subtaskSkips(earlier: (Occurrence & Pick<Task, "date">)[], sessionsByTask: Sessions, since: string | undefined): Record<number, { streak: number; inWindow: number; recent: number }> {
  const out: Record<number, { streak: number; inWindow: number; recent: number }> = {};
  const ended = new Set<number>();
  for (const occ of earlier) {
    const kind = skipKind(occ, sessionsByTask);
    const left = new Set(kind ? remainingSegmentIds(occ.plan, sessionsByTask[occ.id!] ?? []) : []);
    const inside = since !== undefined && occ.date >= since;
    for (const id of planSegmentIds(occ.plan)) {
      if (!left.has(id)) { ended.add(id); continue; }
      const row = (out[id] ??= { streak: 0, inWindow: 0, recent: 0 });
      if (!ended.has(id)) { row.streak++; if (inside) row.inWindow++; }
      if (inside) row.recent++;
    }
  }
  return out;
}

/** The notice to show for several sections merged into one subtask: longest run first, then most recent skips. */
export const worstSkip = (alerts: (SkipAlert | undefined)[]): SkipAlert | undefined =>
  alerts.reduce<SkipAlert | undefined>((best, a) => a && (!best || a.count > best.count || (a.count === best.count && (a.recent?.count ?? 0) > (best.recent?.count ?? 0))) ? a : best, undefined);

/** The notice for a task in the diary: the task's own, or a subtask's skipped within the look-back days if worse, even one not planned today. */
export const diarySkip = (alert: SkipAlert): SkipAlert =>
  worstSkip([alert, ...Object.values(alert.subtasks ?? {}).map((sub) => ({ ...sub, count: sub.inWindow ?? 0 }))])!;

/** 0 = no badge; 1..3 = reached that many thresholds. */
export const skipLevel = (count: number, levels: SkipLevels = DEFAULT_SKIP_LEVELS): 0 | 1 | 2 | 3 =>
  levels.filter((n) => count >= n).length as 0 | 1 | 2 | 3;
