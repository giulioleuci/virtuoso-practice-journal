import { expect, it } from "vitest";
import type { SegmentMark } from "../entities/common";
import { arrangeMarks, startingMark } from "./practiceMarks";

const mark = (m: Partial<SegmentMark>): SegmentMark => ({ layers: [], techniques: [], ...m });

it("starts from the last result, else half the target, else 60 quarters", () => {
  const latest = [mark({ segmentId: 1, bpm: 92, noteVal: "eighth", meter: "compound", click: "none" })];
  expect(startingMark(mark({ segmentId: 1, targetBpm: 120, targetNoteVal: "quarter" }), latest)).toMatchObject({ bpm: 92, noteVal: "eighth", meter: "compound" });
  expect(startingMark(mark({ segmentId: 1 }), latest).click).toBeUndefined();
  expect(startingMark(mark({ segmentId: 2, targetBpm: 121, targetNoteVal: "half" }), latest)).toMatchObject({ bpm: 61, noteVal: "half" });
  expect(startingMark(mark({ segmentId: 2, targetBpm: 40 }), latest)).toMatchObject({ bpm: 30, noteVal: "quarter" });
  expect(startingMark(mark({ segmentId: 2 }), latest)).toMatchObject({ bpm: 60, noteVal: "quarter" });
  const chosen = mark({ segmentId: 1, bpm: 70 });
  expect(startingMark(chosen, latest)).toBe(chosen);
});

it("keeps the plan's own order for custom and rebuilds saved marks the plan no longer has", () => {
  const plan = [mark({ segmentId: 2, bpm: 80, methods: ["Slow"] }), mark({ segmentId: 1 })];
  const ids = (marks: SegmentMark[]) => marks.map((m) => m.segmentId);
  expect(ids(arrangeMarks(plan, [mark({ segmentId: 1 }), mark({ segmentId: 2 })], "custom", undefined, "en"))).toEqual([2, 1]);
  const rebuilt = arrangeMarks(plan, [mark({ segmentId: 9 }), mark({ segmentId: 1, confidence: 4 })], "custom", undefined, "en");
  expect(rebuilt.map((m) => [m.segmentId, m.confidence, m.bpm, m.methods])).toEqual([[2, undefined, undefined, undefined], [1, 4, undefined, undefined]]);
});
