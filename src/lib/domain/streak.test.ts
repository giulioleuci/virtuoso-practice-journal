import { describe, it, expect } from "vitest";
import { computeStreakFromSessions } from "@/lib/domain/streak";

describe("computeStreakFromSessions", () => {
  const from = new Date(2026, 4, 26); // Tue 2026-05-26
  const streak = (days: string[]) => computeStreakFromSessions(days.map((date) => ({ date })), from);

  it("counts back from today", () => {
    const days = ["2026-05-24", "2026-05-25", "2026-05-26"];
    expect(streak(days)).toEqual({ streak: 3, best: 3 });
  });

  it("allows a streak ending yesterday when today has no session", () => {
    const days = ["2026-05-24", "2026-05-25"];
    expect(streak(days).streak).toBe(2);
  });

  it("returns zero current streak when there's a gap", () => {
    const days = ["2026-05-20", "2026-05-21"];
    expect(streak(days).streak).toBe(0);
  });

  it("computes best streak across history", () => {
    const days = [
      "2026-05-01", "2026-05-02", "2026-05-03", "2026-05-04", // best run of 4
      "2026-05-10",
      "2026-05-25", "2026-05-26", // current run of 2
    ];
    const res = streak(days);
    expect(res.streak).toBe(2);
    expect(res.best).toBe(4);
  });

  it("handles empty input", () => {
    expect(streak([])).toEqual({ streak: 0, best: 0 });
  });

  it("counts a day with several sessions once", () => {
    expect(streak(["2026-05-25", "2026-05-26", "2026-05-26"])).toEqual({ streak: 2, best: 2 });
  });
});
