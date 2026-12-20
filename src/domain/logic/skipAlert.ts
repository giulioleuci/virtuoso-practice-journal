import type { SkipLevels } from "../entities/common";
export type { SkipLevels, SkipSettings } from "../entities/common";
import type { Task } from "@/domain/entities/task";
import type { Session } from "@/domain/entities/session";
import { planCovered, planSegmentIds, remainingSegmentIds } from "./plan";

export const DEFAULT_SKIP_LEVELS: SkipLevels = [1, 3, 5];
/** Days looked back for the soft "sometimes skipped" notice. 0 turns it off. */
export const DEFAULT_SKIP_WINDOW = 7;
/** Days a run of skips keeps counting for the notice: older occurrences no longer light it. */
export const DEFAULT_SKIP_RUN_DAYS = 60;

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
  /** Every subtask left out of the earlier occurrences is one today's task no longer plans: the notice then says so, quietly. */
  unplanned?: boolean;
}

type Occurrence = Pick<Task, "id" | "done" | "plan">;
type Sessions = Record<number, Pick<Session, "marks">[]>;

/** Executed → undefined; otherwise whether it was skipped in whole or only in part (some section was studied but not all). */
function skipKind(occ: Occurrence, sessionsByTask: Sessions): "full" | "partial" | undefined {
  const sessions = sessionsByTask[occ.id!] ?? [];
  if (occ.done || planCovered(occ.plan, sessions)) return undefined;
  return planSegmentIds(occ.plan).length > remainingSegmentIds(occ.plan, sessions).length ? "partial" : "full";
}

/** Walks back from the latest earlier occurrence until one was executed, or one dated before `since`. */
export function skipAlert(earlier: (Occurrence & Partial<Pick<Task, "date">>)[], sessionsByTask: Sessions, since?: string): SkipRun | undefined {
  let count = 0, partial = 0;
  for (const occ of earlier) {
    if (since !== undefined && occ.date !== undefined && occ.date < since) break;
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
 * today, ended by an occurrence that studied the section and counting only occurrences dated `runSince` or later.
 * `recent`: every such skip dated `since` or later. Either undefined: that count is off.
 */
export function subtaskSkips(earlier: (Occurrence & Pick<Task, "date">)[], sessionsByTask: Sessions, since: string | undefined, runSince?: string): Record<number, { streak: number; recent: number }> {
  const out: Record<number, { streak: number; recent: number }> = {};
  const ended = new Set<number>();
  for (const occ of earlier) {
    const kind = skipKind(occ, sessionsByTask);
    const left = new Set(kind ? remainingSegmentIds(occ.plan, sessionsByTask[occ.id!] ?? []) : []);
    for (const id of planSegmentIds(occ.plan)) {
      if (!left.has(id)) { ended.add(id); continue; }
      const row = (out[id] ??= { streak: 0, recent: 0 });
      if (!ended.has(id) && (runSince === undefined || occ.date >= runSince)) row.streak++;
      if (since !== undefined && occ.date >= since) row.recent++;
    }
  }
  return out;
}

export function taskSkipAlert(task: Task, earlier: Task[], byTask: Sessions, { since, runSince, days, levels }: {
  since?: string; runSince: string; days: number; levels?: SkipLevels;
}): SkipAlert | undefined {
  const streak = skipAlert(earlier, byTask, runSince);
  const recent = since ? recentSkips(earlier, byTask, since) : undefined;
  const subtasks: Record<number, SkipAlert> = {};
  const planned = new Set(planSegmentIds(task.plan));
  const runs = Object.entries(subtaskSkips(earlier, byTask, since, runSince)).filter(([, run]) => run.streak || run.recent);
  for (const [id, run] of runs)
    subtasks[Number(id)] = { count: run.streak, partial: 0, recent: run.recent ? { count: run.recent, partial: 0 } : undefined, days, levels };
  if (!streak && !recent && !Object.keys(subtasks).length) return undefined;
  const unplanned = runs.length > 0 && runs.every(([id]) => !planned.has(Number(id)));
  return { count: 0, partial: 0, ...streak, recent, days, levels, subtasks, unplanned };
}

/** The notice to show for several sections merged into one subtask: longest run first, then most recent skips. */
export const worstSkip = <A extends SkipAlert>(alerts: (A | undefined)[]): A | undefined =>
  alerts.reduce<A | undefined>((best, a) => a && (!best || a.count > best.count || (a.count === best.count && (a.recent?.count ?? 0) > (best.recent?.count ?? 0))) ? a : best, undefined);

/** 0 = no badge; 1..3 = reached that many thresholds. */
export const skipLevel = (count: number, levels: SkipLevels = DEFAULT_SKIP_LEVELS): 0 | 1 | 2 | 3 =>
  levels.filter((n) => count >= n).length as 0 | 1 | 2 | 3;
