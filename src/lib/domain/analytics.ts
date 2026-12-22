/** Pure analytics helpers over sessions. */
import { parseDayKey, shiftDay, weekKeyOf } from "@/lib/date";
import type { Session } from "@/domain/entities/session";

export interface WeeklyCount {
  /** Monday-anchored week key (YYYY-MM-DD). */
  weekKey: string;
  count: number;
}

/**
 * Count sessions per week, sorted chronologically. Optionally keep only the
 * most recent `limit` weeks. Respects `weekStartsOn` (0=Sun, 1=Mon, etc).
 */
export function weeklySessionCounts(
  sessions: Pick<Session, "date">[],
  limit?: number,
  weekStartsOn: number = 1,
): WeeklyCount[] {
  const counts = new Map<string, number>();
  for (const s of sessions) {
    const wk = weekKeyOf(s.date, weekStartsOn);
    counts.set(wk, (counts.get(wk) ?? 0) + 1);
  }
  const sorted = [...counts.entries()]
    .sort((a, b) => a[0].localeCompare(b[0]))
    .map(([weekKey, count]) => ({ weekKey, count }));
  return limit != null ? sorted.slice(-limit) : sorted;
}

/** Sessions of one day; -1 for a day still to come. */
interface DayCount { key: string; count: number }

/** Daily session counts behind the activity charts: the last 12 weeks, or the asked range (its last 90 days at most). */
export function sessionActivity(sessions: Pick<Session, "date">[], from: string | undefined, to: string | undefined, today: string) {
  const hasRange = !!(from || to);
  const selected = sessions.filter((s) => (!from || s.date >= from) && (!to || s.date <= to));
  const counts = new Map<string, number>();
  for (const s of selected) counts.set(s.date, (counts.get(s.date) ?? 0) + 1);
  const end = to || today, oldest = shiftDay(end, hasRange ? -89 : -83), start = from && from > oldest ? from : oldest;
  const daily: DayCount[] = [];
  for (let key = start; key <= end; key = shiftDay(key, 1)) daily.push({ key, count: key > today ? -1 : counts.get(key) ?? 0 });
  const padded = [...Array<null>((parseDayKey(start).getDay() + 6) % 7).fill(null), ...daily];
  const monday = weekKeyOf(today);
  return {
    daily, recent: hasRange ? daily : daily.slice(-14),
    /** Monday-first columns of the heatmap. */
    weeks: Array.from({ length: Math.ceil(padded.length / 7) }, (_, i) => padded.slice(i * 7, i * 7 + 7)),
    thisWeek: selected.filter((s) => s.date >= monday && s.date <= today).length,
    total: selected.length, span: { from: start, to: end },
  };
}
