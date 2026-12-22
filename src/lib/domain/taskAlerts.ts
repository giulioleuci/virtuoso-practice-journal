/** Local-notification plan for recurring tasks and missed practice days (pure). */
import type { Profile } from "@/domain/entities/profile";
import type { Session } from "@/domain/entities/session";
import type { Task } from "@/domain/entities/task";
import { addDays, dayKey } from "@/lib/date";

export const DEFAULT_ALERT_TIME = "09:00";
export const DEFAULT_MISSED_AFTER = 3;
export const ALERT_AHEAD_DAYS = 14;
export const ALERT_LOOKBACK_DAYS = 60;

export interface PlannedAlert { at: Date; kind: "recurring" | "missed"; count: number }

const atTime = (day: Date, time: string) => {
  const [h, m] = time.split(":").map(Number);
  const at = new Date(day);
  at.setHours(h, m, 0, 0);
  return at;
};

function recurringAlerts(tasks: Task[], days: number[], now: Date, time: string): PlannedAlert[] {
  const counts = new Map<string, number>();
  for (const task of tasks) {
    if (task.done || task.skipped || (!task.recurrence && task.recurrenceTaskId === undefined)) continue;
    counts.set(task.date, (counts.get(task.date) ?? 0) + 1);
  }
  const alerts: PlannedAlert[] = [];
  for (let i = 0; i < ALERT_AHEAD_DAYS; i++) {
    const day = addDays(now, i);
    const at = atTime(day, time);
    if (at <= now || (days.length && !days.includes(day.getDay()))) continue;
    const count = counts.get(dayKey(day));
    if (count) alerts.push({ at, kind: "recurring", count });
  }
  return alerts;
}

function missedDays(tasks: Task[], sessions: Pick<Session, "date">[], now: Date) {
  const practiced = new Set(sessions.map(session => session.date));
  for (const task of tasks) if (task.done) practiced.add(task.date);
  if (practiced.has(dayKey(now))) return undefined;
  const planned = new Set(tasks.map(task => task.date));
  let missed = 0;
  for (let i = 1; i <= ALERT_LOOKBACK_DAYS; i++) {
    const key = dayKey(addDays(now, -i));
    if (practiced.has(key)) break;
    if (planned.has(key)) missed++;
  }
  return missed;
}

/**
 * Recurring: one alert per upcoming day (next 14) that still has an open recurring task, on the chosen weekdays.
 * Missed: one alert at the next alert time when the last `missedAlertAfter` planned days in a row had no practice.
 * Days with no plan and no session are neutral. Callers re-plan on every data change, so a session cancels a pending alert.
 */
export function planAlerts(profile: Profile, tasks: Task[], sessions: Pick<Session, "date">[], now: Date): PlannedAlert[] {
  const time = profile.alertTime ?? DEFAULT_ALERT_TIME;
  if (!/^\d{2}:\d{2}$/.test(time)) return [];
  const live = tasks.filter((task) => !task.deletedAt);
  const alerts = profile.recurringAlertEnabled === true
    ? recurringAlerts(live, profile.recurringAlertDays ?? [], now, time)
    : [];

  if (profile.missedAlertEnabled === true) {
    const missed = missedDays(live, sessions, now);
    if (missed !== undefined && missed >= (profile.missedAlertAfter ?? DEFAULT_MISSED_AFTER)) {
      const today = atTime(now, time);
      alerts.push({ at: today > now ? today : atTime(addDays(now, 1), time), kind: "missed", count: missed });
    }
  }
  return alerts;
}
