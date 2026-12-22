/** Local notifications: practice reminders (ids 1000+), task alerts (2000+) and the end of a timed block (3000). */
import * as Notifications from "expo-notifications";

const CHANNEL = "practice";

Notifications.setNotificationHandler({
  handleNotification: async () => ({ shouldShowBanner: true, shouldShowList: true, shouldPlaySound: true, shouldSetBadge: false }),
});

export interface ReminderSchedule {
  /** "HH:MM" 24h format. */
  time: string;
  /** Days of week 0..6 (0 = Sun). Empty = every day. */
  days: number[];
  /** Optional title/body overrides. */
  title?: string;
  body?: string;
}

const REMINDER_ID_BASE = 1000;

export async function ensureNotificationPermission(): Promise<boolean> {
  try {
    // Android needs a channel before it will ask or show anything.
    await Notifications.setNotificationChannelAsync(CHANNEL, { name: "Practice", importance: Notifications.AndroidImportance.DEFAULT });
    return (await Notifications.getPermissionsAsync()).granted || (await Notifications.requestPermissionsAsync()).granted;
  } catch {
    return false;
  }
}

/** Cancels every pending notification with ids in `base`..`base + 99`. */
async function cancelRange(base: number) {
  const pending = await Notifications.getAllScheduledNotificationsAsync().catch(() => []);
  for (const { identifier } of pending) {
    const id = Number(identifier);
    if (id >= base && id < base + 100) await Notifications.cancelScheduledNotificationAsync(identifier).catch(() => undefined);
  }
}

const notify = (id: number, title: string, body: string, trigger: Notifications.SchedulableNotificationTriggerInput) =>
  Notifications.scheduleNotificationAsync({ identifier: String(id), content: { title, body }, trigger }).catch(() => undefined);

const at = (date: Date): Notifications.SchedulableNotificationTriggerInput => ({ type: Notifications.SchedulableTriggerInputTypes.DATE, date, channelId: CHANNEL });

export async function scheduleReminders(schedule: ReminderSchedule | null): Promise<void> {
  // Always clear any prior schedule before re-arming.
  await cancelRange(REMINDER_ID_BASE);
  if (!schedule || !(await ensureNotificationPermission())) return;
  const [hour, minute] = schedule.time.split(":").map(Number);
  if (Number.isNaN(hour) || Number.isNaN(minute)) return;
  const days = schedule.days.length ? schedule.days : [0, 1, 2, 3, 4, 5, 6];
  for (const [index, day] of days.entries()) {
    // Weekdays are 1..7 (Sunday = 1).
    await notify(REMINDER_ID_BASE + index, schedule.title ?? "Virtuoso", schedule.body ?? "Time to practice.", { type: Notifications.SchedulableTriggerInputTypes.WEEKLY, weekday: day + 1, hour, minute, channelId: CHANNEL });
  }
}

/** The one pending "next block" notification; `undefined` cancels it. Separate from scheduleAlerts, which replaces every task alert. */
const BLOCK_END_ID = 3000;
export async function scheduleBlockEnd(when: Date | undefined, title: string, body: string): Promise<void> {
  await Notifications.cancelScheduledNotificationAsync(String(BLOCK_END_ID)).catch(() => undefined);
  if (!when || !(await ensureNotificationPermission())) return;
  await notify(BLOCK_END_ID, title, body, at(when));
}

/** One-off notifications; each call replaces the previous set. */
const ALERT_ID_BASE = 2000;
export async function scheduleAlerts(alerts: { at: Date; title: string; body: string }[]): Promise<void> {
  await cancelRange(ALERT_ID_BASE);
  if (!alerts.length || !(await ensureNotificationPermission())) return;
  for (const [index, alert] of alerts.slice(0, 100).entries()) await notify(ALERT_ID_BASE + index, alert.title, alert.body, at(alert.at));
}
