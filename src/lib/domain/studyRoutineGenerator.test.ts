import { describe, it, expect } from "vitest";
import {
  poolEntryKey,
  confidenceToWeight,
  uniformSampleWithoutReplacement,
  weightedSampleWithoutReplacement,
  generateRoutineTasks,
  routineEnd,
  decayedAverage,
  adaptiveWeight,
  mulberry32,
  collectRoutineWarnings,
  type ResolvedPoolItem,
} from "@/lib/domain/studyRoutineGenerator";
import { emptyEntry, planSegmentIds } from "@/domain/logic/plan";
import type { StudyRoutine } from "@/domain/entities/studyRoutine";

const item = (id: number, title = `i${id}`): ResolvedPoolItem => ({
  key: `item:${id}`,
  type: "item",
  title,
  itemId: id,
  linkType: "item",
});

describe("poolEntryKey", () => {
  it("encodes type and id", () => {
    expect(poolEntryKey({ type: "item", id: 5 })).toBe("item:5");
    expect(poolEntryKey({ type: "segment", id: 9 })).toBe("segment:9");
  });
});

describe("confidenceToWeight", () => {
  it("maps low confidence to high weight and vice versa", () => {
    expect(confidenceToWeight(null)).toBe(3);
    expect(confidenceToWeight(1)).toBe(5);
    expect(confidenceToWeight(2)).toBe(4);
    expect(confidenceToWeight(3)).toBe(3);
    expect(confidenceToWeight(4)).toBe(2);
    expect(confidenceToWeight(5)).toBe(1);
  });
});

describe("sampling", () => {
  it("uniform returns all items when count >= length", () => {
    const items = [item(1), item(2)];
    expect(uniformSampleWithoutReplacement(items, 5)).toHaveLength(2);
  });
  it("weighted returns all items when count >= length", () => {
    const items = [item(1), item(2)];
    expect(weightedSampleWithoutReplacement(items, 5, new Map())).toHaveLength(2);
  });
  it("weighted respects exact count", () => {
    const items = [item(1), item(2), item(3)];
    expect(weightedSampleWithoutReplacement(items, 2, new Map())).toHaveLength(2);
  });
});

const routine = (over: Partial<StudyRoutine>): StudyRoutine => ({
  subjectId: 1,
  groups: [{ id: "g1", name: "G", pool: [{ type: "item", id: 1 }] }],
  matrix: { "1": { g1: 1 } }, // Monday
  weeksAhead: 1,
  repetitionCap: 2,
  useSpacedRepetition: false,
  startDate: "2026-05-18",
  createdAt: 0,
  id: 7,
  ...over,
});

describe("generateRoutineTasks", () => {
  it("follows configured group order instead of matrix order", () => {
    const r = routine({
      groups: [
        { id: "scales", name: "Scale", pool: [{ type: "item", id: 2 }, { type: "item", id: 1 }] },
        { id: "arpeggios", name: "Arpeggi", pool: [{ type: "item", id: 3 }] },
      ],
      matrix: { "1": { arpeggios: 1, scales: 1 }, "2": { arpeggios: 1, scales: 2 } },
    });
    const tasks = generateRoutineTasks({ routine: r, groupItems: new Map([
      ["scales", [item(2), item(1)]], ["arpeggios", [item(3)]],
    ]), stats: null, fromDate: "2026-05-18", createdAt: 0, rng: () => 0 });
    expect(tasks.filter(t => t.date === "2026-05-18").map(t => t.itemId)).toEqual([1, 3]);
    expect(tasks.filter(t => t.date === "2026-05-19").map(t => t.itemId)).toEqual([2, 1, 3]);
  });

  it.each([1, 2])("carries fragment goals whether the item is drawn whole or split (%s slots)", slots => {
    const repetitions = [{ id: "cadence", fragment: "Last two beats", count: 4, bpm: 50, modifiers: ["Slow", "Triplets"] }];
    const source = { ...item(1), plan: [emptyEntry()], sections: [11, 12].map(id => ({
      ...item(1), key: `segment:${id}`, type: "segment" as const, segmentIds: [id], plan: [emptyEntry(id)],
    })) };
    const r = routine({
      groups: [{ id: "g1", name: "G", pool: [{ type: "item", id: 1, repetitions: [{ segmentId: 12, repetitions }] }] }],
      matrix: { "1": { g1: slots } },
    });
    const tasks = generateRoutineTasks({ routine: r, groupItems: new Map([["g1", [source]]]), fromDate: r.startDate, createdAt: 0 });
    expect(tasks).toHaveLength(1);
    expect(tasks[0].plan).toEqual([emptyEntry(11), { ...emptyEntry(12), repetitions }]);
    expect(source.sections[1].plan).toEqual([emptyEntry(12)]);
  });

  it.each([1, 2])("copies the entry's methods to every section, whole or split (%s slots), and to a single section", slots => {
    const source = { ...item(1), plan: [emptyEntry()], sections: [11, 12].map(id => ({
      ...item(1), key: `segment:${id}`, type: "segment" as const, segmentIds: [id], plan: [emptyEntry(id)],
    })) };
    const r = routine({ groups: [{ id: "g1", name: "G", pool: [{ type: "item", id: 1, methods: ["Dotted"] }] }], matrix: { "1": { g1: slots } } });
    const tasks = generateRoutineTasks({ routine: r, groupItems: new Map([["g1", [source]]]), fromDate: r.startDate, createdAt: 0 });
    expect(tasks[0].plan.map(e => e.methods)).toEqual([["Dotted"], ["Dotted"]]);
    const single = generateRoutineTasks({ routine: routine({ groups: [{ id: "g1", name: "G", pool: [{ type: "item", id: 1, methods: ["Slow"] }] }] }), groupItems: new Map([["g1", [item(1)]]]), fromDate: "2026-05-18", createdAt: 0 });
    expect(single[0].plan[0].methods).toEqual(["Slow"]);
  });

  it("keeps each combined entry's own methods", () => {
    const a = { ...item(1), plan: [{ ...emptyEntry(11) }] }, b = { ...item(2), plan: [{ ...emptyEntry(21) }] };
    const r = routine({
      groups: [{ id: "g1", name: "G", combine: true, pool: [{ type: "item", id: 1, methods: ["Dotted"] }, { type: "item", id: 2 }] }],
      matrix: { "1": { g1: 2 } },
    });
    const [task] = generateRoutineTasks({ routine: r, groupItems: new Map([["g1", [a, b]]]), fromDate: r.startDate, createdAt: 0 });
    expect(task.plan.map(e => e.methods)).toEqual([["Dotted"], undefined]);
  });

  it("emits one task on the matrix day within the horizon", () => {
    const groupItems = new Map([["g1", [item(1, "Sonata")]]]);
    const tasks = generateRoutineTasks({ routine: routine({}), groupItems, stats: null, fromDate: "2026-05-18", createdAt: 100 });
    expect(tasks).toHaveLength(1);
    expect(tasks[0].date).toBe("2026-05-18");
    expect(tasks[0].itemId).toBe(1);
    expect(tasks[0].studyRoutineId).toBe(7);
    expect(tasks[0].createdAt).toBe(100);
  });

  it("gives generated tasks the importance of their group", () => {
    const r = routine({ groups: [{ id: "g1", name: "Warm", pool: [{ type: "item", id: 1 }], importance: "warmup" }, { id: "g2", name: "Plain", pool: [{ type: "item", id: 2 }] }], matrix: { "1": { g1: 1, g2: 1 } } });
    const tasks = generateRoutineTasks({ routine: r, groupItems: new Map([["g1", [item(1)]], ["g2", [item(2)]]]), stats: null, fromDate: "2026-05-18", createdAt: 0 });
    expect(tasks.map(t => t.importance)).toEqual(["warmup", undefined]);
  });

  it("respects repetitionCap per week", () => {
    const groupItems = new Map([["g1", [item(1)]]]);
    const r = routine({ matrix: { "1": { g1: 1 }, "3": { g1: 1 } }, repetitionCap: 1, weeksAhead: 2 });
    const tasks = generateRoutineTasks({ routine: r, groupItems, stats: null, fromDate: "2026-05-18", createdAt: 0 });
    // cap=1 → at most 1 per week × 2 weeks
    expect(tasks).toHaveLength(2);
  });

  it("merges segments of the same parent into one task", () => {
    const seg = (id: number): ResolvedPoolItem => ({
      key: `segment:${id}`, type: "segment", title: `P — s${id}`, parentTitle: "P",
      itemId: 42, segmentIds: [id], linkType: "item",
    });
    const groupItems = new Map([["g1", [seg(1), seg(2)]]]);
    const r = routine({ matrix: { "1": { g1: 2 } } });
    const tasks = generateRoutineTasks({ routine: r, groupItems, stats: null, fromDate: "2026-05-18", createdAt: 0 });
    expect(tasks).toHaveLength(1);
    expect(tasks[0].itemId).toBe(42);
    expect(planSegmentIds(tasks[0].plan).sort()).toEqual([1, 2]);
  });
});

describe("whole item asked for more entries than the pool holds", () => {
  it("draws that many sections into one task", () => {
    const seg = (id: number): ResolvedPoolItem => ({
      key: `segment:${id}`, type: "segment", title: `P — s${id}`, parentTitle: "P",
      itemId: 42, segmentIds: [id], linkType: "item",
    });
    const whole: ResolvedPoolItem = { key: "item:42", type: "item", title: "P", itemId: 42, linkType: "item", sections: [seg(1), seg(2), seg(3), seg(4)] };
    const r = routine({ matrix: { "1": { g1: 3 } } });
    const tasks = generateRoutineTasks({ routine: r, groupItems: new Map([["g1", [whole]]]), stats: null, fromDate: "2026-05-18", createdAt: 0 });
    expect(tasks).toHaveLength(1);
    expect(planSegmentIds(tasks[0].plan)).toHaveLength(3);
  });
});

describe("adaptive weighting", () => {
  it("weights recent ratings more than older ones", () => {
    // Newest-first: the latest rating pulls the average towards itself.
    expect(decayedAverage([1, 5, 5])!).toBeLessThan((1 + 5 + 5) / 3);
    expect(decayedAverage([5, 1, 1])!).toBeGreaterThan((5 + 1 + 1) / 3);
    expect(decayedAverage([])).toBeNull();
  });

  it("gives entries without history a high weight", () => {
    const fresh = adaptiveWeight(undefined, "balanced", "2026-05-18");
    const solid = adaptiveWeight({ confidence: 5, lastPracticed: "2026-05-18", sessions: 4 }, "balanced", "2026-05-18");
    expect(fresh).toBeGreaterThan(solid);
  });

  it("raises the weight of entries untouched for a long time", () => {
    const stale = adaptiveWeight({ confidence: 4, lastPracticed: "2026-04-01", sessions: 3 }, "balanced", "2026-05-18");
    const fresh = adaptiveWeight({ confidence: 4, lastPracticed: "2026-05-18", sessions: 3 }, "balanced", "2026-05-18");
    expect(stale).toBeGreaterThan(fresh);
  });

  it("flattens every weight in uniform mode", () => {
    expect(adaptiveWeight({ confidence: 1, sessions: 2, tempoShortfall: 0.6 }, "uniform", "2026-05-18")).toBe(1);
  });

  it("raises weight with the distance below target at equal confidence and recency", () => {
    const weight = (tempoShortfall: number) => adaptiveWeight({ confidence: 4, sessions: 2, tempoShortfall }, "balanced", "2026-05-18");
    expect(weight(0.6)).toBeGreaterThan(weight(0.2));
    expect(weight(0.2)).toBeGreaterThan(weight(0));
  });

  it("amplifies differences in aggressive mode", () => {
    const weak = { confidence: 1, lastPracticed: "2026-05-18", sessions: 2 };
    const strong = { confidence: 5, lastPracticed: "2026-05-18", sessions: 2 };
    const balancedRatio = adaptiveWeight(weak, "balanced", "2026-05-18") / adaptiveWeight(strong, "balanced", "2026-05-18");
    const aggressiveRatio = adaptiveWeight(weak, "aggressive", "2026-05-18") / adaptiveWeight(strong, "aggressive", "2026-05-18");
    expect(aggressiveRatio).toBeGreaterThan(balancedRatio);
  });

  it("favours the weak parts even more in obsessive mode", () => {
    const weak = { confidence: 1, lastPracticed: "2026-05-18", sessions: 2 };
    const strong = { confidence: 5, lastPracticed: "2026-05-18", sessions: 2 };
    const ratio = (level: "aggressive" | "obsessive") => adaptiveWeight(weak, level, "2026-05-18") / adaptiveWeight(strong, level, "2026-05-18");
    expect(ratio("obsessive")).toBeGreaterThan(ratio("aggressive"));
  });
});

describe("deterministic preview", () => {
  it("produces the same draw for the same seed", () => {
    const groupItems = new Map([["g1", [item(1), item(2), item(3), item(4)]]]);
    const r = routine({ groups: [{ id: "g1", name: "G", pool: [{ type: "item", id: 1 }] }], matrix: { "1": { g1: 2 } }, adaptivity: "balanced" });
    const run = () => generateRoutineTasks({ routine: r, groupItems, stats: null, fromDate: "2026-05-18", createdAt: 0, rng: mulberry32(42) }).map((t) => t.itemId);
    expect(run()).toEqual(run());
  });
});

describe("per-group caps and back-to-back avoidance", () => {
  it("uses the group cap over the routine cap", () => {
    const groupItems = new Map([["g1", [item(1)]]]);
    const r = routine({
      groups: [{ id: "g1", name: "G", pool: [{ type: "item", id: 1 }], repetitionCap: 1 }],
      matrix: { "1": { g1: 1 }, "3": { g1: 1 } },
      repetitionCap: 5,
    });
    expect(generateRoutineTasks({ routine: r, groupItems, stats: null, fromDate: "2026-05-18", createdAt: 0 })).toHaveLength(1);
  });

  it("prefers an entry not drawn the previous day", () => {
    const groupItems = new Map([["g1", [item(1), item(2)]]]);
    const r = routine({ matrix: { "1": { g1: 1 }, "2": { g1: 1 } }, repetitionCap: 5, avoidBackToBack: true });
    const tasks = generateRoutineTasks({ routine: r, groupItems, stats: null, fromDate: "2026-05-18", createdAt: 0 });
    expect(tasks).toHaveLength(2);
    expect(tasks[0].itemId).not.toBe(tasks[1].itemId);
  });
});

describe("combined groups", () => {
  const seg = (itemId: number, id: number): ResolvedPoolItem => ({ key: `segment:${id}`, type: "segment", title: `i${itemId}`, itemId, segmentIds: [id], plan: [{ segmentId: id, layers: [], techniques: [] }], linkType: "item" });
  const run = (combine: boolean) => generateRoutineTasks({
    routine: routine({ groups: [{ id: "g1", name: "Scale", pool: [], combine }], matrix: { "1": { g1: 4 } } }),
    groupItems: new Map([["g1", [seg(1, 10), seg(1, 11), seg(2, 20), seg(2, 21)]]]),
    stats: null, fromDate: "2026-05-18", createdAt: 0,
  });
  it("folds sections of several items into one free task", () => {
    const tasks = run(true);
    expect(tasks).toHaveLength(1);
    expect(tasks[0]).toMatchObject({ title: "Scale", linkType: "free", itemId: undefined });
    expect(planSegmentIds(tasks[0].plan).sort()).toEqual([10, 11, 20, 21]);
  });
  it("keeps one task per item when off", () => expect(run(false)).toHaveLength(2));

  it("keeps the custom pool order for the drawn sections", () => {
    const draws = [0.6, 0.1];
    const tasks = generateRoutineTasks({
      routine: routine({
        subtaskOrder: "custom",
        groups: [{ id: "g1", name: "Scale", pool: [], combine: true }],
        matrix: { "1": { g1: 2 } }, adaptivity: "balanced",
      }),
      groupItems: new Map([["g1", [seg(1, 11), seg(2, 20), seg(3, 31)]]]),
      fromDate: "2026-05-18", createdAt: 0, rng: () => draws.shift()!,
    });
    expect(tasks).toHaveLength(1);
    expect(tasks[0].subtaskOrder).toBe("custom");
    expect(planSegmentIds(tasks[0].plan)).toEqual([11, 20]);
  });
});

describe("collectRoutineWarnings", () => {
  it("flags a day asking for more than the pool holds", () => {
    const warnings = collectRoutineWarnings({
      groups: [{ id: "g1", name: "Scale", pool: [{ type: "item", id: 1 }] }],
      matrix: { "1": { g1: 3 } },
      repetitionCap: 5,
    });
    expect(warnings.some((w) => w.kind === "dayExceedsPool")).toBe(true);
  });

  it("flags a cap too low for the weekly demand", () => {
    const warnings = collectRoutineWarnings({
      groups: [{ id: "g1", name: "Scale", pool: [{ type: "item", id: 1 }] }],
      matrix: { "1": { g1: 1 }, "2": { g1: 1 }, "3": { g1: 1 } },
      repetitionCap: 1,
    });
    expect(warnings.some((w) => w.kind === "capTooLow")).toBe(true);
  });
});

it("inherits accepted context tempo and cycle, excluding other owners and uninitialized contexts", () => {
  const context = { itemId: 1, layers: [], techniques: [] };
  const tempoRule = { enabled: true, successes: 3, minConfidence: 4, increase: { kind: "percent" as const, value: 3 } };
  const r = routine({ tempoRule });
  const state = { id: 1, owner: { kind: "routine" as const, id: r.id }, context, contextKey: JSON.stringify([1,null,[],[]]), tempo: { bpm: 72, noteVal: "quarter" as const }, cycle: 2, startedAt: 1, ruleRevision: 1 };
  const groupItems = new Map([["g1", [{ ...item(1), plan: [{ bpm: 60, noteVal: "quarter" as const, layers: [], techniques: [] }] }]]]);
  const generate = (states = [state], enabled = true) => generateRoutineTasks({ routine: { ...r, tempoRule: { ...tempoRule, enabled } }, groupItems, fromDate: r.startDate, createdAt: 1, tempoProgressions: states });
  expect(generate()[0].plan[0]).toMatchObject({ bpm: 72, progression: { id: 1, cycle: 2, minConfidence: 4 } });
  expect(generate([{ ...state, owner: { kind: "routine", id: 999 } }])[0].plan[0].bpm).toBe(60);
  expect(generate([],true)[0].plan[0].progression).toBeUndefined();
  expect(generate([state],false)[0].plan[0].bpm).toBe(60);
});

describe("generateRoutineTasks window and continuity", () => {
  const rng = mulberry32(1);
  const two = new Map([["g1", [item(1), item(2)]]]);

  it("stops before toDate", () => {
    const r = routine({ matrix: { "1": { g1: 1 }, "2": { g1: 1 }, "3": { g1: 1 }, "4": { g1: 1 }, "5": { g1: 1 } }, weeksAhead: 4 });
    const tasks = generateRoutineTasks({ routine: r, groupItems: two, stats: null, fromDate: "2026-05-18", toDate: "2026-05-21", createdAt: 0, rng });
    expect(tasks.map((t) => t.date)).toEqual(["2026-05-18", "2026-05-19", "2026-05-20"]);
  });

  it("routineEnd is startDate plus weeksAhead weeks", () => {
    expect(routineEnd({ startDate: "2026-10-18", weeksAhead: 49 })).toBe("2027-09-26");
  });

  it("avoids repeating the previous run's last draw", () => {
    const r = routine({ avoidBackToBack: true });
    const first = (key: string) => generateRoutineTasks({ routine: r, groupItems: two, stats: null, fromDate: "2026-05-18", createdAt: 0, rng: () => 0, lastUsed: new Map([[key, "2026-05-17"]]) })[0].itemId;
    expect([first("item:1"), first("item:2")].sort()).toEqual([1, 2]);
  });

  it("holds repetitionCap across the seeded week", () => {
    const r = routine({ repetitionCap: 1, weeksAhead: 2 });
    const tasks = generateRoutineTasks({ routine: r, groupItems: two, stats: null, fromDate: "2026-05-18", createdAt: 0, rng, seedCounters: new Map([["item:1", 1], ["item:2", 1]]) });
    expect(tasks.map((t) => t.date)).toEqual(["2026-05-25"]);
  });
});
