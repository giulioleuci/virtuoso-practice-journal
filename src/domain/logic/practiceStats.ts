import type { Session } from "../entities/session";

export interface PracticeStats {
  activeDays: number;
  sessionsPerActiveDay?: number;
  bestDay?: { date: string; sessions: number };
  /** Sessions per weekday, index = Date#getDay (0 = Sunday). */
  weekdays: number[];
  /** Absent when no session in the window has a duration. */
  minutes?: { total: number; perDay: number; perActiveDay: number; bestDay: { date: string; minutes: number } };
}

const DAY_MS = 86_400_000;
const dayNumber = (key: string) => Date.UTC(+key.slice(0, 4), +key.slice(5, 7) - 1, +key.slice(8, 10)) / DAY_MS;
const best = <T extends { date: string }>(byDate: Map<string, number>, make: (date: string, value: number) => T): T | undefined => {
  let top: T | undefined, topValue = 0;
  for (const [date, value] of [...byDate].toSorted(([a], [b]) => a.localeCompare(b))) if (value > topValue) { top = make(date, value); topValue = value; }
  return top;
};

/** Practice statistics for sessions dated in [from, to] (inclusive day keys). */
export function practiceStats(sessions: Session[], from: string, to: string): PracticeStats {
  const inWindow = sessions.filter((s) => s.date >= from && s.date <= to);
  const counts = new Map<string, number>(), minutes = new Map<string, number>(), weekdays = Array<number>(7).fill(0);
  for (const s of inWindow) {
    counts.set(s.date, (counts.get(s.date) ?? 0) + 1);
    weekdays[new Date(dayNumber(s.date) * DAY_MS).getUTCDay()]++;
    if (s.durationMs !== undefined) minutes.set(s.date, (minutes.get(s.date) ?? 0) + s.durationMs / 60000);
  }
  const total = [...minutes.values()].reduce((a, b) => a + b, 0);
  const days = dayNumber(to) - dayNumber(from) + 1;
  return {
    activeDays: counts.size,
    sessionsPerActiveDay: counts.size ? inWindow.length / counts.size : undefined,
    bestDay: best(counts, (date, n) => ({ date, sessions: n })),
    weekdays,
    minutes: minutes.size ? { total, perDay: total / days, perActiveDay: total / minutes.size, bestDay: best(minutes, (date, m) => ({ date, minutes: m }))! } : undefined,
  };
}

/** Sessions ranked by group; groups past `top` fold into one `other` row (empty label: the caller names it). Sessions without a group are skipped. */
export function shareBy(sessions: Session[], group: (s: Session) => { key: string; label: string } | undefined, top = 8): { key: string; label: string; sessions: number }[] {
  const groups = new Map<string, { key: string; label: string; sessions: number }>();
  for (const s of sessions) {
    const g = group(s);
    if (g) groups.set(g.key, { ...g, sessions: (groups.get(g.key)?.sessions ?? 0) + 1 });
  }
  const ranked = [...groups.values()].sort((a, b) => b.sessions - a.sessions || a.label.localeCompare(b.label));
  const rest = ranked.slice(top).reduce((n, g) => n + g.sessions, 0);
  return rest ? [...ranked.slice(0, top), { key: "other", label: "", sessions: rest }] : ranked;
}
