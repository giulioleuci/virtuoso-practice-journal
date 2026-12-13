import type { Task } from "@/domain/entities/task";
import type { Session } from "@/domain/entities/session";
import { planCovered, planSegmentIds, remainingSegmentIds } from "./plan";

export type SkipLevels = [number, number, number];
export const DEFAULT_SKIP_LEVELS: SkipLevels = [1, 3, 5];

/** Run of occurrences, newest first, that the musician did not execute before today's. */
export interface SkipAlert { count: number; /** How many of `count` were only partly skipped. */ partial: number; levels?: SkipLevels }

type Occurrence = Pick<Task, "id" | "done" | "plan">;

/** Walks back from the latest earlier occurrence until one was executed. Partial occurrence: some section was studied but not all. */
export function skipAlert(earlier: Occurrence[], sessionsByTask: Record<number, Pick<Session, "marks">[]>): SkipAlert | undefined {
  let count = 0, partial = 0;
  for (const occ of earlier) {
    const sessions = sessionsByTask[occ.id!] ?? [];
    if (occ.done || planCovered(occ.plan, sessions)) break;
    count++;
    if (planSegmentIds(occ.plan).length > remainingSegmentIds(occ.plan, sessions).length) partial++;
  }
  return count ? { count, partial } : undefined;
}

/** 0 = no badge; 1..3 = reached that many thresholds. */
export const skipLevel = (count: number, levels: SkipLevels = DEFAULT_SKIP_LEVELS): 0 | 1 | 2 | 3 =>
  levels.filter((n) => count >= n).length as 0 | 1 | 2 | 3;
