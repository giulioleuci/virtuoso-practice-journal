import { describe, expect, it } from "vitest";
import type { SegmentMark } from "../entities/common";
import type { Session } from "../entities/session";
import type { TempoObservation } from "../entities/tempoProgression";
import { addedMethods, latestMarks, lastMarkFor, marksFor, mergeEntries, methodsPending, recentRuns, splitEntry, tempoProposal, withRepetitionMethods } from "./plan";
import { pieceEvidence } from "./readiness";
import { isClean, wholePieceReady } from "./tempo";
import { evaluateInitialProgression } from "./tempoProgression";
import { assistedNeedsMethods, newSessionInputSchema, segmentEntrySchema, segmentMarkSchema } from "@/lib/schemas";

const mark = (extra: Partial<SegmentMark> = {}): SegmentMark => ({ segmentId: 1, layers: [], techniques: [], bpm: 100, noteVal: "quarter", targetBpm: 100, targetNoteVal: "quarter", confidence: 4, ...extra });
const session = (id: number, date: string, marks: SegmentMark[]): Session => ({ id, date, marks, createdAt: id });

describe("clean results", () => {
  it("only an assisted result is not clean; old results without the field are", () => {
    expect(isClean(mark())).toBe(true);
    expect(isClean(mark({ assisted: false, methods: ["Dotted"] }))).toBe(true);
    expect(isClean(mark({ assisted: true, methods: ["Dotted"] }))).toBe(false);
  });

  it("a newer assisted result never hides an older clean one", () => {
    const latest = [...latestMarks([session(1, "2026-10-01", [mark({ bpm: 90 })]), session(2, "2026-10-02", [mark({ bpm: 120, assisted: true, methods: ["Dotted"] })])]).values()];
    expect(latest.map((m) => m.bpm)).toEqual([90]);
    expect(lastMarkFor([mark({ assisted: true, methods: ["x"] })], { segmentId: 1 })).toBeUndefined();
  });

  it("readiness counts only clean results", () => {
    const sections = [{ id: 1 }];
    expect(wholePieceReady(sections, { targetBpm: 100, noteVal: "quarter" }, [mark({ assisted: true, methods: ["x"] })], 4)).toBe(false);
    expect(wholePieceReady(sections, { targetBpm: 100, noteVal: "quarter" }, [mark({ assisted: false, methods: ["x"] })], 4)).toBe(true);
  });

  it("piece evidence keeps assisted results apart", () => {
    const e = pieceEvidence({}, [{ id: 1, label: "A" }], [
      session(1, "2026-10-01", [mark({ bpm: 80, confidence: 3 })]),
      session(2, "2026-10-02", [mark({ bpm: 140, confidence: 5, assisted: true, methods: ["Dotted"] })]),
    ]);
    expect(e.sections[0]).toMatchObject({ lastConfidence: { value: 3 }, lastTempo: { bpm: 80 }, lastAssisted: { bpm: 140, methods: ["Dotted"] }, lastStudied: "2026-10-02" });
    expect(e.best.map((b) => b.bpm)).toEqual([80]);
  });

  it("the tempo progression ignores assisted results", () => {
    const context = { itemId: 1, segmentId: 1, layers: [], techniques: [] };
    const obs = (sessionId: number, m: SegmentMark): TempoObservation => ({ sessionId, date: `2026-10-0${sessionId}`, createdAt: sessionId, context, mark: m });
    const rule = { enabled: true, successes: 1, minConfidence: 4, increase: { kind: "fixed" as const, value: 2, noteVal: "quarter" as const } };
    const start = evaluateInitialProgression(rule, context, [obs(1, mark({ bpm: 80 })), obs(2, mark({ bpm: 120, assisted: true, methods: ["x"] }))], undefined);
    expect(start?.tempo.bpm).toBe(80);
    expect(evaluateInitialProgression(rule, context, [obs(2, mark({ bpm: 120, assisted: true, methods: ["x"] }))], undefined)).toBeUndefined();
  });

  it("an assisted tempo is never proposed for the next task", () => {
    const plan = [{ segmentId: 1, bpm: 80, noteVal: "quarter" as const, layers: [], techniques: [] }];
    expect(tempoProposal(plan, [mark({ bpm: 90 })])).toEqual([1]);
    expect(tempoProposal(plan, [mark({ bpm: 90, assisted: true, methods: ["x"] })])).toEqual([]);
  });
});

describe("plans", () => {
  const entry = (segmentId: number, methods?: string[]) => ({ segmentId, layers: [], techniques: [], ...(methods && { methods }) });
  it("merging unites methods and splitting gives each section a copy", () => {
    const joined = mergeEntries(entry(1, ["Dotted"]), entry(2, ["Dotted", "Hands apart"]));
    expect(joined.methods).toEqual(["Dotted", "Hands apart"]);
    expect(mergeEntries(entry(1), entry(2)).methods).toBeUndefined();
    const [a, b] = splitEntry(joined);
    expect([a.methods, b.methods]).toEqual([["Dotted", "Hands apart"], ["Dotted", "Hands apart"]]);
    expect(a.methods).not.toBe(b.methods);
  });

  it("a method used in a repetition enters the section's methods", () => {
    const rep = { id: "r", fragment: "", count: 1, modifiers: ["dotted", "Other"] };
    expect(withRepetitionMethods(["Hands apart"], [rep], ["Dotted", "Hands apart"])).toEqual(["Hands apart", "Dotted"]);
    expect(withRepetitionMethods(undefined, [rep], [])).toBeUndefined();
  });

  it("with-or-without answers are pending until chosen", () => {
    expect(methodsPending([{ methods: ["x"] }, { methods: ["x"], assisted: false }, {}])).toBe(1);
  });
});

describe("schemas", () => {
  it("assisted needs methods", () => {
    expect(assistedNeedsMethods([{ assisted: true }])).toBe(false);
    expect(assistedNeedsMethods([{ assisted: true, methods: [] }])).toBe(false);
    expect(assistedNeedsMethods([{ assisted: true, methods: ["x"] }, { assisted: false }, {}])).toBe(true);
    expect(newSessionInputSchema.safeParse({ marks: [mark({ assisted: true })] }).success).toBe(false);
    expect(newSessionInputSchema.safeParse({ marks: [mark({ assisted: true, methods: ["x"] })] }).success).toBe(true);
  });

  it("both fields are optional and survive parsing", () => {
    expect(segmentEntrySchema.parse({ layers: [], techniques: [] })).toEqual({ layers: [], techniques: [] });
    expect(segmentEntrySchema.parse({ layers: [], techniques: [], methods: ["Dotted"] }).methods).toEqual(["Dotted"]);
    expect(segmentMarkSchema.parse(mark({ assisted: true, methods: ["Dotted"] })).assisted).toBe(true);
  });
});

describe("methods added on the fly", () => {
  const entry = (segmentId: number, methods?: string[], extra = {}) => ({ segmentId, layers: [], techniques: [], ...(methods && { methods }), ...extra });
  it("offers what the last run used beyond its plan, minus what the plan holds now", () => {
    const runs = [{ plan: [entry(1, ["Dotted"])], marks: [mark({ methods: ["Dotted", "Accents"] })] }];
    expect(addedMethods(entry(1, ["Dotted"]), runs)).toEqual(["Accents"]);
    expect(addedMethods(entry(1, ["Dotted", "Accents"]), runs)).toEqual([]);
  });
  it("only the last run counts: a method dropped since is no longer offered", () => {
    const runs = [
      { plan: [entry(1)], marks: [mark()] },
      { plan: [entry(1)], marks: [mark({ methods: ["Accents"] })] },
    ];
    expect(addedMethods(entry(1), runs)).toEqual([]);
    expect(addedMethods(entry(2), runs)).toEqual([]);
  });
  it("a subtask merged since reads the runs of its sections", () => {
    const runs = [{ plan: [entry(1), entry(2)], marks: [mark({ segmentId: 1, methods: ["Accents"] }), mark({ segmentId: 2, methods: ["Staccato"] })] }];
    expect(addedMethods(entry(1, undefined, { with: [2] }), runs).sort()).toEqual(["Accents", "Staccato"]);
  });
  it("a section studied inside a group, or merged sections studied apart, are found for the history", () => {
    const group = mark({ segmentId: 1, with: [2] });
    expect(marksFor({ segmentId: 2 }, [group])).toEqual([group]);
    expect(marksFor({ segmentId: 1, with: [2] }, [mark({ segmentId: 1 }), mark({ segmentId: 2 })])).toHaveLength(2);
    expect(marksFor({ segmentId: 3 }, [group])).toEqual([]);
  });
  it("recentRuns keeps the three newest sessions that studied the subtask", () => {
    const sessions = [1, 2, 3, 4].map((n) => session(n, `2026-10-0${n}`, [mark({ bpm: 60 + n })]));
    sessions.push(session(5, "2026-10-09", [mark({ segmentId: 7 })]));
    expect(recentRuns(sessions, { segmentId: 1 }).map((r) => r.session.id)).toEqual([4, 3, 2]);
  });
});
