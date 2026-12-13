import { describe, expect, it } from "vitest";
import { subtaskCounts, recentSkips, skipAlert, skipLevel, subtaskSkips, worstSkip } from "./skipAlert";

const occ = (id: number, done = false, ids: number[] = [1, 2]) => ({ id, done, plan: ids.map((segmentId) => ({ segmentId, layers: [], techniques: [] })) });
const studied = (...ids: number[]) => [{ marks: ids.map((segmentId) => ({ segmentId })) }] as never;

describe("skipAlert", () => {
  it("is empty when the latest occurrence was done", () => expect(skipAlert([occ(2, true), occ(1)], {})).toBeUndefined());
  it("counts the run back to the last executed one", () => expect(skipAlert([occ(3), occ(2), occ(1, true), occ(0)], {})).toEqual({ count: 2, partial: 0 }));
  it("is partial when some subtask was studied", () => expect(skipAlert([occ(2), occ(1)], { 2: studied(1) })).toEqual({ count: 2, partial: 1 }));
  it("reports a mixed run as some of the count partly skipped", () => expect(skipAlert([occ(3), occ(2), occ(1)], { 3: studied(1) })).toEqual({ count: 3, partial: 1 }));
  it("stops at an occurrence dated before since", () =>
    expect(skipAlert([{ ...occ(3), date: "2026-12-12" }, { ...occ(2), date: "2026-12-11" }, { ...occ(1), date: "2026-10-01" }], {}, "2026-11-01")).toEqual({ count: 2, partial: 0 }));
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

describe("subtaskSkips", () => {
  const dated = (id: number, date: string, done = false) => ({ ...occ(id, done), date });
  const since = "2026-12-06";
  it("counts the partial skips in a row for the section left out", () =>
    expect(subtaskSkips([dated(3, "2026-12-12"), dated(2, "2026-12-11")], { 3: studied(1), 2: studied(1) }, since)).toEqual({ 2: { streak: 2, recent: 2 } }));
  it("stops the run where the section was studied but still counts it softly", () =>
    expect(subtaskSkips([dated(3, "2026-12-12"), dated(2, "2026-12-11"), dated(1, "2026-12-10")], { 3: studied(1, 2), 2: studied(1), 1: studied(1) }, since)).toEqual({ 2: { streak: 0, recent: 2 } }));
  it("counts a fully skipped occurrence for each of its sections", () =>
    expect(subtaskSkips([dated(3, "2026-12-12"), dated(2, "2026-12-11"), dated(1, "2026-12-10")], { 3: studied(1), 1: studied(1) }, since)).toEqual({ 1: { streak: 0, recent: 1 }, 2: { streak: 3, recent: 3 } }));
  it("studying a section ends its run without touching the others", () =>
    expect(subtaskSkips([dated(2, "2026-12-12", true), dated(1, "2026-12-11")], {}, since)).toEqual({ 1: { streak: 0, recent: 1 }, 2: { streak: 0, recent: 1 } }));
  it("counts the run only from runSince, the soft count by its own days", () =>
    expect(subtaskSkips([dated(3, "2026-12-12"), dated(2, "2026-12-01"), dated(1, "2026-10-01")], {}, since, "2026-11-01")[1]).toEqual({ streak: 2, recent: 1 }));
  it("without a window only the run counts", () =>
    expect(subtaskSkips([dated(2, "2026-12-12"), dated(1, "2026-12-11")], { 2: studied(1), 1: studied(1) }, undefined)).toEqual({ 2: { streak: 2, recent: 0 } }));
});

describe("subtaskCounts", () => {
  const sub = (count: number, planned: boolean, recent = 0) => ({ count, partial: 0, recent: recent ? { count: recent, partial: 0 } : undefined, days: 7, planned });
  it("adds up the runs of every section, whichever they are", () =>
    expect(subtaskCounts({ count: 3, partial: 3, subtasks: { 1: sub(2, true), 2: sub(3, true) } })).toEqual({ today: 5, elsewhere: 0 }));
  it("keeps sections planned today apart from those no longer planned", () =>
    expect(subtaskCounts({ count: 2, partial: 0, subtasks: { 1: sub(2, false), 2: sub(1, true), 3: sub(1, true) } })).toEqual({ today: 2, elsewhere: 2 }));
  it("falls back to the soft count when a group has no run", () =>
    expect(subtaskCounts({ count: 0, partial: 0, subtasks: { 1: sub(0, true, 2), 2: sub(0, true, 1), 3: sub(0, false, 1) } })).toEqual({ today: 3, elsewhere: 1 }));
  it("is empty without subtasks", () => expect(subtaskCounts({ count: 1, partial: 0 })).toEqual({ today: 0, elsewhere: 0 }));
});

describe("worstSkip", () => {
  it("picks the longest run, then the most recent skips", () => {
    const a = { count: 1, partial: 0 }, b = { count: 0, partial: 0, recent: { count: 3, partial: 0 } }, c = { count: 2, partial: 0 };
    expect(worstSkip([undefined, a, b])).toBe(a);
    expect(worstSkip([b, c, a])).toBe(c);
    expect(worstSkip([undefined])).toBeUndefined();
  });
});
