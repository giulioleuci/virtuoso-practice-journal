import { expect, it } from "vitest";
import type { TempoObservation, TempoProgression, TempoProgressionRule } from "../entities/tempoProgression";
import type { ClickLevel } from "../constants/clickLevels";
import { capAtTarget, evaluateTempoProgression, inheritedStart, initialTempo, planTempoUpdates, resolveTempoContext, targetEvidence, tempoContextKey } from "./tempoProgression";
import { tempoRuleSchema } from "@/lib/schemas";

const context = { itemId: 9, segmentId: 1, layers: ["RH"], techniques: [1] };
const rule: TempoProgressionRule = { enabled: true, successes: 3, window: 5, minConfidence: 4, increase: { kind: "fixed", value: 2, noteVal: "quarter" }, decrease: { failures: 2, step: { kind: "percent", value: 5 } } };
const state: TempoProgression = { id: 1, owner: { kind: "routine", id: 1 }, context, contextKey: tempoContextKey(context), tempo: { bpm: 70, noteVal: "quarter" }, cycle: 1, startedAt: 1, ruleRevision: 1 };
const observation = (id: number, confidence = 4): TempoObservation => ({ sessionId: id, taskId: 1, date: "2026-10-22", createdAt: id, context, mark: { segmentId: 1, bpm: 140, noteVal: "eighth", confidence, targetBpm: 70, targetNoteVal: "quarter", layers: ["RH"], techniques: [1], progression: { id: 1, cycle: 1, minConfidence: 4 } } });
const evaluate = (observations: TempoObservation[], config = rule) => evaluateTempoProgression(config, state, observations, "2026-10-22");
it("prioritizes reduction; counts evaluable observations only, without waiting for M", () => {
  expect(evaluate([1,2,3,4,5].map(i => observation(i, i > 3 ? 3 : 4))).suggestion).toEqual({ direction: "decrease", tempo: { bpm: 67, noteVal: "quarter" }, reason: "failures" });
  expect(evaluate([1,2,3].map(i => observation(i)), { ...rule, window: 10 }).suggestion?.direction).toBe("increase");
  const missing = observation(1); delete missing.mark.confidence;
  expect(evaluate([missing]).evaluated).toBe(0);
  expect(evaluate([observation(1, 3)]).trailingFailures).toBe(1);
  expect(evaluate([observation(1),observation(2,3),observation(3)], { ...rule, window: undefined }).suggestion).toBeUndefined();
  expect(evaluate([observation(1),observation(1),observation(1)]).evaluated).toBe(1);
});
it("isolates context, cycle, expected tempo and study date", () => {
  for (const patch of [{ progression: { id: 1, cycle: 2, minConfidence: 4 } }, { progression: { id: 2, cycle: 1, minConfidence: 4 } }, { targetBpm: 60 }, { noteVal: undefined }]) {
    const o = observation(1); Object.assign(o.mark, patch); expect(evaluate([o]).evaluated).toBe(0);
  }
  expect(evaluate([{ ...observation(1), date: "2026-10-21" }]).evaluated).toBe(0);
  expect(evaluate([{ ...observation(1), context: { ...context, itemId: 8 } }]).evaluated).toBe(0);
});
it("canonicalizes sets and resolves combined tasks by segment", () => {
  expect(tempoContextKey({ itemId: 9, layers: ["RH","LH","RH"], techniques: [2,1] })).toBe(tempoContextKey({ itemId: 9, layers: ["LH","RH"], techniques: [1,2] }));
  const task = { id: 1, studyRoutineId: 1, date: "2026-10-23", title: "Combined", subjectId: 1, linkType: "free" as const, plan: [observation(1).mark], done: false, createdAt: 1 };
  const segments = [{ id: 1, itemId: 9, label: "A", position: 0, layers: [], createdAt: 1 }];
  expect(resolveTempoContext(task, task.plan[0], segments)).toEqual(context);
  expect(planTempoUpdates({ owner: state.owner, context, tempo: { bpm: 72, noteVal: "quarter" }, tasks: [task], observations: [], segments, fromDate: "2026-10-22" }).updates[0].plan[0].bpm).toBe(72);
  const protectedResult = planTempoUpdates({ owner: state.owner, context, tempo: state.tempo, tasks: [task], observations: [{ ...observation(1), mark: { segmentId: 1, layers: [], techniques: [] } }], segments, fromDate: "2026-10-22" });
  expect(protectedResult.updates).toEqual([]); expect(protectedResult.excluded[0].reason).toBe("studied");
});
it("uses latest qualified source and preserves target evidence across cycles with historical S", () => {
  const old = observation(1); old.mark.bpm = 200;
  expect(initialTempo(context, [observation(2),old], 4)?.sessionId).toBe(2);
  expect(targetEvidence({ ...state, cycle: 2 }, [old], { bpm: 90, noteVal: "quarter" })?.sessionId).toBe(1);
  expect(targetEvidence(state, [], state.tempo)).toBeUndefined();
});
it("stops increases at the target and caps a larger step exactly at it", () => {
  const increase = { evaluated: 2, successes: 2, trailingSuccesses: 2, trailingFailures: 0, suggestion: { direction: "increase" as const, tempo: { bpm: 88, noteVal: "quarter" as const }, reason: "successes" as const } };
  expect(capAtTarget(increase, { bpm: 80, noteVal: "quarter" }, { bpm: 85, noteVal: "quarter" }).suggestion?.tempo).toEqual({ bpm: 85, noteVal: "quarter" });
  expect(capAtTarget(increase, { bpm: 85, noteVal: "quarter" }, { bpm: 85, noteVal: "quarter" }).suggestion).toBeUndefined();
  expect(capAtTarget(increase, { bpm: 90, noteVal: "quarter" }, { bpm: 85, noteVal: "quarter" }).suggestion).toBeUndefined();
  expect(capAtTarget(increase, { bpm: 80, noteVal: "quarter" }, { bpm: 90, noteVal: "quarter" }).suggestion?.tempo).toEqual({ bpm: 88, noteVal: "quarter" });
});
it("validates configurable rules at the boundary", () => {
  expect(tempoRuleSchema.safeParse(rule).success).toBe(true);
  for (const patch of [{ successes: 0 }, { successes: 1.5 }, { window: 0 }, { window: 2 }, { window: "" }, { minConfidence: 6 }, { increase: { kind: "percent", value: NaN } }, { increase: { kind: "percent", value: Infinity } }, { decrease: { failures: 2, step: { kind: "percent", value: 100 } } }]) expect(tempoRuleSchema.safeParse({ ...rule, ...patch }).success).toBe(false);
});

const withClick = (id: number, click?: ClickLevel, extra: Partial<TempoObservation["mark"]> = {}, confidence = 4): TempoObservation => { const o = observation(id, confidence); o.mark.bpm = 70; o.mark.noteVal = "quarter"; Object.assign(o.mark, { click }, extra); return o; };
const onLadder = (click: ClickLevel | undefined, observations: TempoObservation[]) => { const st = { ...state, click }; return capAtTarget(evaluateTempoProgression(rule, st, observations, "2026-10-22"), st.tempo, st.tempo, { click }); };
it("proposes the downbeat once the target holds, only when weaning off is on", () => {
  const three = evaluate([1,2,3].map(i => observation(i)));
  expect(capAtTarget(three, state.tempo, state.tempo).suggestion).toBeUndefined();
  expect(capAtTarget(three, state.tempo, state.tempo, {}).suggestion).toEqual({ direction: "increase", tempo: state.tempo, click: "first", reason: "successes" });
});
it("climbs the ladder and stops at none", () => {
  expect(onLadder("bar4", [1,2,3].map(i => withClick(i, "bar4"))).suggestion?.click).toBe("none");
  expect(onLadder("none", [1,2,3].map(i => withClick(i, "none"))).suggestion).toBeUndefined();
});
it("counts less support as success and more support as failure", () => {
  expect(evaluateTempoProgression(rule, { ...state, click: "bar2" }, [withClick(1, "none")], "2026-10-22").successes).toBe(1);
  expect(evaluateTempoProgression(rule, { ...state, click: "bar2" }, [withClick(1, "first")], "2026-10-22").trailingFailures).toBe(1);
  expect(evaluateTempoProgression(rule, state, [withClick(1)], "2026-10-22").successes).toBe(1);
});
it("steps back one level after failures, via 1-3 only in four", () => {
  const fail = (bpb: number) => [1,2].map(i => withClick(i, "first", { beatsPerBar: bpb }, 3));
  expect(onLadder("first", fail(4)).suggestion).toEqual({ direction: "decrease", tempo: state.tempo, click: "1-3", reason: "failures" });
  expect(onLadder("first", fail(3)).suggestion?.click).toBe("all");
});
it("writes the click level into future plans", () => {
  const task = { id: 1, studyRoutineId: 1, date: "2026-10-23", title: "T", subjectId: 1, linkType: "free" as const, plan: [{ ...observation(1).mark, click: "first" as const }], done: false, createdAt: 1 };
  const segments = [{ id: 1, itemId: 9, label: "A", position: 0, layers: [], createdAt: 1 }];
  const plan = (click?: ClickLevel) => planTempoUpdates({ owner: state.owner, context, tempo: state.tempo, click, tasks: [task], observations: [], segments, fromDate: "2026-10-22" }).updates[0].plan[0];
  expect(plan("bar2").click).toBe("bar2");
  expect(plan().click).toBeUndefined();
});

it.each([
  [undefined, 82],
  ["gap", 82],
  ["target", 90],
  ["reached", 88],
] as const)("uses the selected percentage base (%s) and converts note values", (base, bpm) => {
  const performance = observation(1);
  performance.mark.bpm = 160;
  const config: TempoProgressionRule = { ...rule, successes: 1, increase: { kind: "percent", value: 10, base } };
  expect(tempoRuleSchema.parse(config).increase).toEqual(config.increase);
  const result = evaluateTempoProgression(config, state, [performance], performance.date, { bpm: 50, noteVal: "half" });
  expect(result.suggestion?.tempo).toEqual({ bpm, noteVal: "quarter" });
});

it("uses the reached tempo without a target and caps large increases with a target", () => {
  const performance = observation(1);
  const config: TempoProgressionRule = { ...rule, successes: 1, increase: { kind: "percent", value: 10, base: "gap" } };
  expect(evaluate([performance], config).suggestion?.tempo.bpm).toBe(77);
  config.increase.value = 100_000;
  const target = { bpm: 75, noteVal: "quarter" } as const;
  expect(evaluateTempoProgression(config, state, [performance], performance.date, target).suggestion?.tempo).toEqual(target);
});
it("starts merged sections and the whole piece from their sections' slowest tempo and lowest confidence", () => {
  const part = (id: number, segmentId: number, bpm: number, confidence: number): TempoObservation => ({ ...observation(id, confidence), context: { ...context, segmentId }, mark: { ...observation(id, confidence).mark, segmentId, bpm, noteVal: "quarter" } });
  const history = [part(1, 1, 60, 5), part(2, 2, 90, 3), part(3, 1, 80, 4), { ...part(4, 7, 40, 1), context: { ...context, itemId: 8, segmentId: 7 } }];
  const merged = { ...context, with: [2] };
  expect(inheritedStart(merged, history)?.mark).toMatchObject({ segmentId: 1, with: [2], bpm: 80, noteVal: "quarter", confidence: 3 });
  expect(inheritedStart({ itemId: 9, layers: [], techniques: [] }, history)?.mark).toMatchObject({ segmentId: undefined, bpm: 80, confidence: 3 });
  expect(inheritedStart({ ...context, segmentId: 5 }, history)).toBeUndefined();
});
it("counts a result as a success only when it is relaxed enough, if the rule asks for relaxation", () => {
  const relaxed = (id: number, relaxation?: number) => { const o = observation(id); o.mark.relaxation = relaxation; return o; };
  const strict = { ...rule, minRelaxation: 4 };
  expect(evaluate([1,2,3].map(i => relaxed(i, 5)), strict).suggestion?.direction).toBe("increase");
  expect(evaluate([relaxed(1, 5), relaxed(2, 3), relaxed(3)], strict).trailingFailures).toBe(2);
  expect(evaluate([1,2,3].map(i => relaxed(i, 1))).suggestion?.direction).toBe("increase");
  expect(tempoRuleSchema.safeParse({ ...strict, minRelaxation: 6 }).success).toBe(false);
});
