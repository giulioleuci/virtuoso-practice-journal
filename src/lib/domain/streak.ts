/** Practice-streak computation (pure). */
import { dayKey, addDays, parseDayKey } from "@/lib/date";
import type { Session } from "@/domain/entities/session";

export interface StreakResult {
  /** Current consecutive-day streak ending today (or yesterday if none today). */
  streak: number;
  /** Longest consecutive-day streak ever. */
  best: number;
}

/**
 * Current and best practice streaks. The current streak counts back from today; if there's no session
 * today, it still counts a streak ending yesterday (grace for "today not done yet").
 */
export function computeStreakFromSessions(sessions: Pick<Session, "date">[], from: Date = new Date()): StreakResult {
  const days = new Set(sessions.map((s) => s.date));
  let d = days.has(dayKey(from)) ? from : addDays(from, -1);
  let streak = 0;
  for (; days.has(dayKey(d)); d = addDays(d, -1)) streak++;

  let best = 0, run = 0, next = "";
  for (const day of [...days].sort()) {
    run = day === next ? run + 1 : 1;
    best = Math.max(best, run);
    next = dayKey(addDays(parseDayKey(day), 1));
  }
  return { streak, best };
}
