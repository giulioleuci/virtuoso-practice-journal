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
export interface SkipAlert extends SkipRun { levels?: SkipLevels; recent?: SkipRun; days?: number }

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

/** 0 = no badge; 1..3 = reached that many thresholds. */
export const skipLevel = (count: number, levels: SkipLevels = DEFAULT_SKIP_LEVELS): 0 | 1 | 2 | 3 =>
  levels.filter((n) => count >= n).length as 0 | 1 | 2 | 3;
