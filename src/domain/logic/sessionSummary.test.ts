import { expect, it } from "vitest";
import type { SegmentMark } from "@/domain/entities/common";
import type { Session } from "@/domain/entities/session";
import { sessionSummary } from "./sessionSummary";

const mark = (over: Partial<SegmentMark>): SegmentMark => ({ segmentId: 1, layers: [], techniques: [], ...over });
const earlier = (...marks: SegmentMark[]): Session => ({ id: 1, date: "2026-10-01", marks, createdAt: 1 });
const label = () => "A";

it("compares against the previous tempo and the earlier best", () => {
  const [row] = sessionSummary(
    [mark({ bpm: 92, noteVal: "quarter", targetBpm: 120, targetNoteVal: "quarter", confidence: 4 })],
    [mark({ bpm: 80, noteVal: "quarter", confidence: 3 })],
    [earlier(mark({ bpm: 88, noteVal: "quarter" }), mark({ segmentId: 2, bpm: 200, noteVal: "quarter" }))],
    label,
  );
  expect(row).toMatchObject({ label: "A", tempo: { bpm: 92, noteVal: "quarter" }, previous: { bpm: 80, noteVal: "quarter" }, targetPct: 77, reachedTarget: false, record: true, confidence: 4, previousConfidence: 3 });
});
it("has no previous tempo and no record the first time", () => {
  const [row] = sessionSummary([mark({ bpm: 60, noteVal: "quarter" })], [], [], label);
  expect(row.previous).toBeUndefined();
  expect(row.record).toBe(false);
});
it("compares tempos across note values", () => {
  const [row] = sessionSummary([mark({ bpm: 40, noteVal: "quarter" })], [], [earlier(mark({ bpm: 60, noteVal: "eighth" }))], label);
  expect(row.record).toBe(true);
});
it("marks the target as reached at 100 percent and skips marks without a tempo", () => {
  const rows = sessionSummary([mark({ bpm: 120, noteVal: "quarter", targetBpm: 120, targetNoteVal: "quarter" }), mark({ segmentId: 2, confidence: 3 })], [], [], label);
  expect(rows).toHaveLength(1);
  expect(rows[0].reachedTarget).toBe(true);
});
