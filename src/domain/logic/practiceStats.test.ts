import { expect, it } from "vitest";
import type { Session } from "@/domain/entities/session";
import { practiceStats, shareBy } from "./practiceStats";

const s = (id: number, date: string, over: Partial<Session> = {}): Session => ({ id, date, marks: [], createdAt: id, ...over });
// Monday 2026-12-07 twice, Wednesday 2026-12-09 once.
const week = [s(1, "2026-12-07"), s(2, "2026-12-07"), s(3, "2026-12-09")];

it("counts weekdays, active days and the best day", () => {
  const stats = practiceStats(week, "2026-12-07", "2026-12-13");
  expect(stats.weekdays[1]).toBe(2);
  expect(stats.weekdays[3]).toBe(1);
  expect(stats).toMatchObject({ activeDays: 2, sessionsPerActiveDay: 1.5, bestDay: { date: "2026-12-07", sessions: 2 } });
  expect(stats.minutes).toBeUndefined();
});
it("leaves out sessions outside the window", () => {
  expect(practiceStats(week, "2026-12-08", "2026-12-13").activeDays).toBe(1);
  expect(practiceStats([], "2026-12-08", "2026-12-13")).toMatchObject({ activeDays: 0, sessionsPerActiveDay: undefined, bestDay: undefined });
});
it("sums timed sessions into minutes", () => {
  const stats = practiceStats([...week, s(4, "2026-12-09", { durationMs: 1_800_000 })], "2026-12-07", "2026-12-13");
  expect(stats.minutes).toMatchObject({ total: 30, perActiveDay: 30, bestDay: { date: "2026-12-09", minutes: 30 } });
  expect(stats.minutes!.perDay).toBeCloseTo(30 / 7);
});
it("folds the groups past the top into one other row", () => {
  const many = Array.from({ length: 10 }, (_, i) => s(i, "2026-12-07", { snapshot: { taskTitle: `T${i}`, subjectName: `S${i}` } }));
  const rows = shareBy(many, (x) => ({ key: x.snapshot!.subjectName, label: x.snapshot!.subjectName }), 8);
  expect(rows).toHaveLength(9);
  expect(rows[8]).toMatchObject({ key: "other", sessions: 2 });
});
