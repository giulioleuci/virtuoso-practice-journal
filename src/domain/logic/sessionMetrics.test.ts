import { describe, expect, it } from "vitest";
import { missingRatings, tempoAttainment, topBpm, topMark } from "./sessionMetrics";
import { sessionLabel } from "@/lib/format";

describe("tempo summaries", () => {
  it("compares musical velocity and keeps original figures visible", () => {
    const marks = [
      { bpm: 88, noteVal: "quarter" as const, layers: [], techniques: [] },
      { bpm: 56, noteVal: "eighth" as const, layers: [], techniques: [] },
    ];
    expect(topBpm(marks)).toBe(88);
    expect(topMark([marks[0], { ...marks[1], bpm: 150 }])).toBe(marks[0]);
    expect(topBpm([{ bpm: 400, layers: [],techniques: [] }])).toBeUndefined();
    expect(sessionLabel(marks)).toBe("\u{1D15F} = 88 · \u{1D160} = 56");
    expect(topBpm([marks[0], { ...marks[0], bpm: 96 }])).toBe(96);
  });
});

describe("tempoAttainment", () => {
  const m = (bpm?: number, targetBpm?: number) => ({ bpm, noteVal: "quarter" as const, targetBpm, targetNoteVal: "quarter" as const, layers: [], techniques: [] });
  it("averages reached/target, ignoring marks without both", () => {
    expect(tempoAttainment([m(60, 120), m(120, 120)])).toBe(0.75);
    expect(tempoAttainment([m(150, 100)])).toBe(1.5);
    expect(tempoAttainment([m(60), m(undefined, 100)])).toBeUndefined();
  });
});

describe("missingRatings", () => {
  const base = { layers: [], techniques: [] };
  it("asks for relaxation only when the progression rule counts it", () => {
    expect(missingRatings({ ...base, confidence: 4 })).toEqual([]);
    expect(missingRatings(base)).toEqual(["confidence"]);
    const ruled = { ...base, confidence: 4, progression: { id: 1, cycle: 1, minConfidence: 4, minRelaxation: 3 } };
    expect(missingRatings(ruled)).toEqual(["relaxation"]);
    expect(missingRatings({ ...ruled, relaxation: 2 })).toEqual([]);
  });
});
