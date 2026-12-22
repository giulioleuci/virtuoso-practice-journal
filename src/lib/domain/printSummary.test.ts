import { expect, it } from "vitest";
import type { SegmentMark } from "@/domain/entities/common";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { Session } from "@/domain/entities/session";
import { pieceReport, summaryPeriod } from "./printSummary";

const today = "2026-10-20", custom = { from: "2026-10-06", to: "2026-10-04" };

it("starts the period after the last lesson inside it, never before its own first day", () => {
  expect(summaryPeriod("week", custom, today, [])).toMatchObject({ from: "2026-10-14", to: today, days: 7, lessonFrom: "2026-10-14", previous: { from: "2026-10-07", to: "2026-10-13" } });
  expect(summaryPeriod("week", custom, today, [{ date: "2026-10-16" }, { date: "2026-10-15" }, { date: today }])).toMatchObject({ from: "2026-10-17", days: 4, lessonFrom: "2026-10-16" });
  expect(summaryPeriod("week", custom, today, [{ date: "2026-10-01" }])).toMatchObject({ from: "2026-10-14", lessonFrom: "2026-10-14" });
  expect(summaryPeriod("custom", custom, today, [])).toMatchObject({ from: "2026-10-04", to: "2026-10-06", days: 3 });
});

it("reports the top tempo per piece and section, compared in the target's note value", () => {
  const mark = (m: Partial<SegmentMark>): SegmentMark => ({ layers: [], techniques: [], noteVal: "quarter", ...m });
  const session = (id: number, marks: SegmentMark[], itemId = 1) => ({ id, itemId, subjectId: 1, date: today, createdAt: id, marks }) as Session;
  const items = [{ id: 1, title: "Ballade", composer: "Chopin" }, { id: 2, title: "Hanon" }] as LibraryItem[];
  const segments = [{ id: 7, label: "Intro" }, { id: 8, label: "Theme" }] as Segment[];
  const report = pieceReport(
    [session(1, [mark({ bpm: 60 })], 2), session(2, [mark({ segmentId: 7, bpm: 80, targetNoteVal: "eighth" }), mark({ segmentId: 7, bpm: 84 })]), session(3, [mark({ segmentId: 7, with: [8], bpm: 50 })])],
    [session(4, [mark({ segmentId: 7, bpm: 70 })])], items, segments, "Untitled");
  expect(report.map((p) => [p.title, p.count, p.top?.bpm, p.delta])).toEqual([["Ballade", 2, 84, 14], ["Hanon", 1, 60, undefined]]);
  // The section's target is in eighths: 84 - 70 quarters are 28 eighths. The group had no earlier result.
  expect(report[0].fragments.map((f) => [f.title, f.count, f.delta])).toEqual([["Intro", 1, 28], ["Intro + Theme", 1, undefined]]);
});
