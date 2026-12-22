import { beforeEach, expect, it, vi } from "vitest";
import { ensureNotificationPermission, scheduleAlerts, scheduleBlockEnd, scheduleReminders } from "./platform";

const phone = vi.hoisted(() => ({ granted: true, answer: true, pending: [] as { identifier: string; content: { title: string }; trigger: Record<string, unknown> }[], asked: 0 }));
vi.mock("expo-notifications", () => ({
  setNotificationHandler: () => {},
  setNotificationChannelAsync: async () => {},
  AndroidImportance: { DEFAULT: 3 },
  SchedulableTriggerInputTypes: { WEEKLY: "weekly", DATE: "date" },
  getPermissionsAsync: async () => ({ granted: phone.granted }),
  requestPermissionsAsync: async () => { phone.asked++; phone.granted = phone.answer; return { granted: phone.answer }; },
  getAllScheduledNotificationsAsync: async () => [...phone.pending],
  cancelScheduledNotificationAsync: async (id: string) => { phone.pending = phone.pending.filter((n) => n.identifier !== id); },
  scheduleNotificationAsync: async (n: (typeof phone.pending)[number]) => { phone.pending.push(n); },
}));
const ids = () => phone.pending.map((n) => Number(n.identifier));
beforeEach(() => { Object.assign(phone, { granted: true, answer: true, pending: [], asked: 0 }); });

it("asks for permission only when it is missing, and takes no for an answer", async () => {
  expect(await ensureNotificationPermission()).toBe(true);
  expect(phone.asked).toBe(0);
  phone.granted = false;
  expect(await ensureNotificationPermission()).toBe(true);
  expect(phone.asked).toBe(1);
  Object.assign(phone, { granted: false, answer: false });
  await scheduleReminders({ time: "18:30", days: [1] });
  expect(phone.pending).toEqual([]);
});

it("replaces the weekly reminders, one per day, with Sunday as day 1", async () => {
  await scheduleReminders({ time: "18:30", days: [] });
  expect(phone.pending.map((n) => n.trigger.weekday)).toEqual([1, 2, 3, 4, 5, 6, 7]);
  await scheduleReminders({ time: "07:05", days: [0, 3], title: "Studio" });
  expect(phone.pending).toMatchObject([{ content: { title: "Studio" }, trigger: { weekday: 1, hour: 7, minute: 5 } }, { trigger: { weekday: 4 } }]);
  await scheduleReminders(null);
  expect(phone.pending).toEqual([]);
});

it("keeps reminders, alerts and the end of a block apart", async () => {
  const at = new Date(2027, 0, 1);
  await scheduleReminders({ time: "18:30", days: [1] });
  await scheduleAlerts([{ at, title: "A", body: "" }, { at, title: "B", body: "" }]);
  await scheduleBlockEnd(at, "Break", "");
  expect(ids()).toEqual([1000, 2000, 2001, 3000]);
  await scheduleAlerts([]);
  await scheduleBlockEnd(undefined, "", "");
  expect(ids()).toEqual([1000]);
});
