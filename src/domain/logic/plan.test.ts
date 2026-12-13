import { describe, expect, it } from "vitest";
import type { SegmentMark } from "../entities/common";
import { alignMarks, carryMarksToPlan, lastMarkFor, entryFor, entryLabel, followUpTasks, latestMarks, marksFromHistory, marksFromPlan, mergeCandidate, mergeEntries, mergeKey, orderSubtasks, planFromHistory, restartFrom, sharesSection, splitEntry, syncPlan, tempoProposal } from "./plan";
import type { Segment } from "../entities/library";
import { wholePieceReady } from "./tempo";
import { oneEntryPerSection } from "@/lib/schemas";

const e = (segmentId: number | undefined, bpm: number) => ({ segmentId, bpm, layers: [], techniques: [] });

describe("carryMarksToPlan", () => {
  it("keeps the planned click level of the next task", () => {
    const next = [{ segmentId: 1, bpm: 60, noteVal: "quarter" as const, click: "bar2" as const, layers: [], techniques: [] }];
    const marks = [{ segmentId: 1, bpm: 70, noteVal: "quarter" as const, click: "none" as const, layers: [], techniques: [] }];
    expect(carryMarksToPlan(next, marks, { tempo: new Set([1]), extras: false })[0]).toMatchObject({ bpm: 70, click: "bar2" });
  });
  const next = [e(1, 60), e(2, 70)];
  const marks = [
    { ...e(1, 84), noteVal: "dotted-quarter" as const, layers: ["rhythm"], techniques: [3], confidence: 4, mood: 2, focus: 5 },
    { segmentId: 2, layers: [], techniques: [], confidence: 3 },
  ];

  it("changes only the picked tempos and never copies ratings", () => {
    const out = carryMarksToPlan(next, marks, { tempo: new Set([1]), extras: false });
    expect(out[0]).toEqual({ segmentId: 1, bpm: 84, noteVal: "dotted-quarter", layers: [], techniques: [] });
    expect(out[1]).toEqual(next[1]);
  });

  it("keeps the planned tempo when none was reached and copies layers only on request", () => {
    const out = carryMarksToPlan(next, marks, { tempo: new Set([1, 2]), extras: true });
    expect(out[1]).toEqual({ segmentId: 2, bpm: 70, layers: [], techniques: [] });
    expect(out[0]).toMatchObject({ layers: ["rhythm"], techniques: [3] });
  });

  it("proposes only sections whose reached tempo differs", () => {
    expect(tempoProposal(next, marks)).toEqual([1]);
    expect(sharesSection(next, marks)).toBe(true);
    expect(sharesSection([e(9, 1)], marks)).toBe(false);
  });
});

describe("restartFrom", () => {
  it("copies musical parameters of the last result and no rating", () => {
    const out = restartFrom([{ segmentId: 1, layers: [], techniques: [] }], [{ ...e(1, 90), layers: ["LH"], techniques: [2], confidence: 5, mood: 1, focus: 1 }]);
    expect(out).toEqual([{ segmentId: 1, bpm: 90, layers: ["LH"], techniques: [2] }]);
  });
});

describe("syncPlan", () => {
  it("inherits a complete material tempo and replaces it only with a complete section tempo", () => {
    const item = { targetBpm: 88, noteVal: "quarter" as const, techniqueIds: [9] };
    expect(syncPlan([], [{ id: 1 }], item)[0]).toEqual({ segmentId: 1, bpm: 88, noteVal: "quarter", layers: [], techniques: [] });
    expect(syncPlan([], [{ id: 1, targetBpm: 56, noteVal: "eighth" }], item)[0]).toMatchObject({ bpm: 56, noteVal: "eighth" });
    expect(syncPlan([], [{ id: 1, targetBpm: 56 }], item)[0]).toMatchObject({ bpm: 88, noteVal: "quarter" });
    expect(syncPlan([], [{ id: 1 }])[0].bpm).toBeUndefined();
    const saved = [{ segmentId: 1, bpm: 100, noteVal: "half" as const, layers: [], techniques: [] }];
    expect(syncPlan(saved, [{ id: 1 }], item)[0]).toBe(saved[0]);
  });

  it("keeps the historical target figure when the reached figure changes", () => {
    const [mark] = marksFromPlan([{ segmentId: 1, bpm: 88, noteVal: "quarter", layers: [], techniques: [] }]);
    mark.noteVal = "eighth";
    expect(mark).toMatchObject({ targetBpm: 88, targetNoteVal: "quarter", noteVal: "eighth" });
  });
  it("keeps edited entries for still-selected sections and seeds new ones", () => {
    const edited = [{ segmentId: 1, bpm: 90, layers: ["RH"], techniques: [] }];
    const out = syncPlan(edited, [{ id: 1, targetBpm: 60 }, { id: 2, targetBpm: 70, noteVal: "eighth", layers: ["LH"], techniqueIds: [4] }]);
    expect(out[0]).toBe(edited[0]);
    expect(out[1]).toEqual({ segmentId: 2, bpm: 70, noteVal: "eighth", layers: ["LH"], techniques: [4] });
  });
  it("falls back to a whole-task entry from the item", () => {
    expect(syncPlan([], [], { targetBpm: 100 })).toEqual([{ segmentId: undefined, bpm: 100, noteVal: undefined, layers: [], techniques: [] }]);
  });
});

describe("followUpTasks", () => {
  const base = { subjectId: 1, title: "Ballade", itemId: 5, collectionId: undefined, done: false, skipped: undefined };
  const task = { id: 1, date: "2026-10-14", subjectId: 1, title: "Ballade", itemId: 5, collectionId: undefined };
  const marks = [{ ...e(7, 80) }];
  it("keeps open strictly later tasks of the same item that share a section", () => {
    const later = { ...base, id: 2, date: "2026-10-15", plan: [e(7, 60)] };
    const otherSection = { ...base, id: 3, date: "2026-10-15", plan: [e(8, 60)] };
    const otherItem = { ...base, id: 4, date: "2026-10-15", itemId: 6, plan: [e(7, 60)] };
    const past = { ...base, id: 5, date: "2026-10-13", plan: [e(7, 60)] };
    const done = { ...base, id: 6, date: "2026-10-16", done: true, plan: [e(7, 60)] };
    const sooner = { ...base, id: 7, date: "2026-10-14", plan: [e(7, 60)] };
    expect(followUpTasks(task, marks, [later, otherSection, otherItem, past, done, sooner]).map((t) => t.id)).toEqual([2]);
  });
});

describe("planFromHistory", () => {
  const session = (date: string, ...marks: SegmentMark[]) => ({ date, createdAt: 1, marks });
  const latest = latestMarks([session("2026-10-02", e(1, 90)), session("2026-10-01", e(1, 50), e(2, 70)), session("2026-10-03", { segmentId: 3, layers: [], techniques: [] })]);

  it("takes each section's newest reached tempo, whichever session holds it", () => {
    expect(planFromHistory([e(1, 100), e(2, 100), e(3, 100), e(4, 100)], latest).map((x) => x.bpm)).toEqual([90, 70, 100, 100]);
  });

  it("leaves sections under a tempo progression alone", () => {
    const owned = { ...e(1, 100), progression: { id: 1, cycle: 1, minConfidence: 5 } };
    expect(planFromHistory([owned], latest)).toEqual([owned]);
  });
});

describe("marksFromHistory", () => {
  it("starts from the last tempo but keeps the plan's tempo as target", () => {
    const plan = [{ segmentId: 1, bpm: 100, noteVal: "quarter" as const, layers: [], techniques: [] }];
    const latest = new Map([["1", { segmentId: 1, bpm: 72, noteVal: "eighth" as const, layers: [], techniques: [] }]]);
    expect(marksFromHistory(plan, latest)[0]).toMatchObject({ bpm: 72, noteVal: "eighth", targetBpm: 100, targetNoteVal: "quarter" });
  });
});

describe("grouped subtasks", () => {
  const sec = (id: number, label: string, position: number, barStart?: number, barEnd?: number): Segment => ({ id, itemId: 1, label, position, barStart, barEnd, layers: [], createdAt: 1 });
  const sections = [sec(1, "C", 0, 1, 8), sec(2, "A", 1, 9, 16), sec(3, "B", 2, 17, 32)];
  const q = (segmentId: number, bpm: number, extra = {}) => ({ segmentId, bpm, noteVal: "quarter" as const, layers: [], techniques: [], ...extra });

  it("orders by the piece, by name, or furthest from target first with unplayed subtasks leading", () => {
    const plan = [q(3, 60), q(2, 60), q(1, 60)];
    expect(orderSubtasks(plan, "library", sections, "en").map(x => x.segmentId)).toEqual([1, 2, 3]);
    expect(orderSubtasks(plan, "alphabetical", sections, "en").map(x => x.segmentId)).toEqual([2, 3, 1]);
    const latest = [q(1, 90, { targetBpm: 100, targetNoteVal: "quarter" }), q(2, 50, { targetBpm: 100, targetNoteVal: "quarter" })];
    expect(orderSubtasks(plan, "furthest", sections, "en", latest).map(x => x.segmentId)).toEqual([3, 2, 1]);
    expect(orderSubtasks(plan, "custom", sections, "en")).toBe(plan);
  });

  it("tells a group from its sections, whatever order its members were stored in", () => {
    const group = q(1, 70, { with: [2] });
    expect(entryFor([q(1, 60), group], { segmentId: 2, with: [1] })).toBe(group);
    expect(entryFor([group], { segmentId: 1 })).toBeUndefined();
    const latest = latestMarks([{ date: "2026-01-01", createdAt: 1, marks: [q(1, 60)] }, { date: "2026-01-02", createdAt: 1, marks: [group] }]);
    expect([...latest.keys()]).toEqual(["1", "1+2"]);
    expect(entryLabel(q(1, 60, { with: [3] }), sections)).toBe("C + B (1-32)");
  });

  it("merges keeping the first targets and splits back keeping the group's", () => {
    const merged = mergeEntries(q(1, 80, { layers: ["rh"], repetitions: [{ count: 2 }] }), q(2, 60, { with: [3], layers: ["lh"] }));
    expect(merged).toEqual({ segmentId: 1, with: [2, 3], bpm: 60, noteVal: "quarter", click: undefined, layers: ["rh", "lh"], techniques: [] });
    expect(splitEntry(merged).map(x => [x.segmentId, x.bpm, x.with])).toEqual([[1, 60, undefined], [2, 60, undefined], [3, 60, undefined]]);
  });

  it("keeps a group while all its sections stay selected", () => {
    const plan = [q(1, 70, { with: [2] }), q(3, 60)];
    expect(syncPlan(plan, sections)).toEqual(plan);
    expect(syncPlan(plan, [sections[0], sections[2]]).map(x => [x.segmentId, x.with])).toEqual([[1, undefined], [3, undefined]]);
  });

  it("offers the longest run next to each other in the score that all hold the target, unless turned down", () => {
    const hit = (segmentId: number, extra = {}) => q(segmentId, 100, { confidence: 4, ...extra });
    const plan = [q(1, 100), q(2, 100), q(3, 100)];
    expect(mergeCandidate(plan, sections, [hit(1), hit(3)], 4)).toBeUndefined();
    expect(mergeCandidate(plan, sections, [hit(1), hit(2)], 4)?.map(x => x.segmentId)).toEqual([1, 2]);
    expect(mergeCandidate(plan, sections, [hit(1), hit(2), hit(3)], 4)?.map(x => x.segmentId)).toEqual([1, 2, 3]);
    // A pair turned down does not hide the longer run; a run turned down hides every run inside it.
    expect(mergeCandidate(plan, sections, [hit(1), hit(2), hit(3)], 4, [mergeKey([plan[0], plan[1]])])?.map(x => x.segmentId)).toEqual([1, 2, 3]);
    expect(mergeCandidate(plan, sections, [hit(1), hit(2), hit(3)], 4, [mergeKey(plan)])).toBeUndefined();
    expect(mergeCandidate(plan, sections, [hit(1), hit(2), hit(3)], 4, [mergeKey(plan), "3|4"])).toBeUndefined();
    expect(mergeCandidate(plan, sections, [hit(1), hit(2, { confidence: 3 })], 4)).toBeUndefined();
    const grouped = [q(1, 100, { with: [2] }), q(3, 100)];
    expect(mergeCandidate(grouped, sections, [hit(1, { with: [2] }), hit(3)], 4)?.map(x => x.segmentId)).toEqual([1, 3]);
    expect(mergeCandidate(grouped, sections, [hit(1), hit(2), hit(3)], 4)?.map(x => x.segmentId)).toEqual([1, 3]);
    expect(mergeCandidate(grouped, sections, [hit(1), hit(2, { confidence: 3 }), hit(3)], 4)).toBeUndefined();
  });

  it("counts a group's result for each of its sections towards the whole piece", () => {
    const goal = { targetBpm: 100, noteVal: "quarter" as const };
    const marks = [q(1, 100, { with: [2], confidence: 4 }), q(3, 100, { confidence: 4 })];
    expect(wholePieceReady(sections.map(s => ({ ...s, ...goal })), goal, marks, 4)).toBe(true);
  });

  it("lets a section belong to one subtask only", () => {
    expect(oneEntryPerSection([q(1, 60, { with: [2] }), q(3, 60)])).toBe(true);
    expect(oneEntryPerSection([q(1, 60, { with: [2] }), q(2, 60)])).toBe(false);
  });
});

describe("alignMarks", () => {
  const rated = (segmentId: number | undefined) => ({ ...e(segmentId, 60), confidence: 3 });
  it("keeps a draft whose subtasks are all still planned, even a subset", () => {
    const marks = [rated(1)];
    expect(alignMarks([e(1, 60), e(2, 60)], marks)).toBe(marks);
  });
  it("follows a plan that went whole or merged sections, keeping what still matches", () => {
    expect(alignMarks([e(undefined, 80)], [rated(1), rated(2)])).toEqual([expect.objectContaining({ segmentId: undefined, targetBpm: 80 })]);
    const merged = [{ ...e(1, 60), with: [2] }, e(3, 60)];
    const out = alignMarks(merged, [rated(1), rated(2), rated(3)]);
    expect(out.map((m) => [m.segmentId, m.with, m.confidence])).toEqual([[1, [2], undefined], [3, undefined, 3]]);
  });
});

describe("lastMarkFor", () => {
  const m = (segmentId: number, bpm: number, confidence: number, extra = {}) => ({ ...e(segmentId, bpm), noteVal: "quarter" as const, confidence, ...extra });
  // Oldest first: section 2 was studied alone, then inside 1+2.
  const latest = [m(2, 50, 2), m(3, 70, 5), m(1, 80, 4, { with: [2] })];
  it("keeps a subtask's own result", () => {
    expect(lastMarkFor(latest, { segmentId: 3 })).toBe(latest[1]);
  });
  it("gives sections merged later, or the whole piece, their parts' slowest tempo and lowest confidence", () => {
    expect(lastMarkFor(latest, { segmentId: 1, with: [2, 3] })).toMatchObject({ segmentId: 1, with: [2, 3], bpm: 70, confidence: 4 });
    expect(lastMarkFor(latest, {})).toMatchObject({ segmentId: undefined, bpm: 70, confidence: 4 });
    expect(lastMarkFor([m(1, 100, 5), { ...m(2, 60, 3), noteVal: "eighth" as const }], {})).toMatchObject({ bpm: 60, noteVal: "eighth", confidence: 3 });
    expect(lastMarkFor(latest, { segmentId: 4, with: [5] })).toBeUndefined();
  });
});
