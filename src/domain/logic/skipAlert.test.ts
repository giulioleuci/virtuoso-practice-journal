import { describe, expect, it } from "vitest";
import { recentSkips, skipAlert, skipLevel } from "./skipAlert";

const occ = (id: number, done = false, ids: number[] = [1, 2]) => ({ id, done, plan: ids.map((segmentId) => ({ segmentId, layers: [], techniques: [] })) });
const studied = (...ids: number[]) => [{ marks: ids.map((segmentId) => ({ segmentId })) }] as never;

describe("skipAlert", () => {
  it("is empty when the latest occurrence was done", () => expect(skipAlert([occ(2, true), occ(1)], {})).toBeUndefined());
  it("counts the run back to the last executed one", () => expect(skipAlert([occ(3), occ(2), occ(1, true), occ(0)], {})).toEqual({ count: 2, partial: 0 }));
  it("is partial when some subtask was studied", () => expect(skipAlert([occ(2), occ(1)], { 2: studied(1) })).toEqual({ count: 2, partial: 1 }));
  it("reports a mixed run as some of the count partly skipped", () => expect(skipAlert([occ(3), occ(2), occ(1)], { 3: studied(1) })).toEqual({ count: 3, partial: 1 }));
  it("treats full session coverage as executed", () => expect(skipAlert([occ(1)], { 1: studied(1, 2) })).toBeUndefined());
});

describe("skipLevel", () => {
  it.each([[0, 0], [1, 1], [2, 1], [3, 2], [5, 3]])("%i skips is level %i", (count, level) => expect(skipLevel(count)).toBe(level));
  it("honours custom thresholds", () => expect(skipLevel(2, [2, 4, 6])).toBe(1));
});

describe("recentSkips", () => {
  const dated = (id: number, date: string, done = false) => ({ ...occ(id, done), date });
  const since = "2026-12-06";
  it("counts a skip before an executed occurrence, which the streak ignores", () => {
    const earlier = [dated(2, "2026-12-12", true), dated(1, "2026-12-11")];
    expect(skipAlert(earlier, {})).toBeUndefined();
    expect(recentSkips(earlier, {}, since)).toEqual({ count: 1, partial: 0 });
  });
  it("ignores occurrences older than the window", () => expect(recentSkips([dated(2, "2026-12-12"), dated(1, "2026-12-05")], {}, since)).toEqual({ count: 1, partial: 0 }));
  it("separates partly skipped from fully skipped", () =>
    expect(recentSkips([dated(3, "2026-12-12"), dated(2, "2026-12-11"), dated(1, "2026-12-10", true)], { 3: studied(1) }, since)).toEqual({ count: 2, partial: 1 }));
  it("is empty when everything was executed", () => expect(recentSkips([dated(1, "2026-12-12", true)], {}, since)).toBeUndefined());
});
