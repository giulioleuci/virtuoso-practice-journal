import type { SegmentEntry, SegmentMark, Tempo } from "../entities/common";
import type { Segment } from "../entities/library";
import type { Task } from "../entities/task";
import type { TempoContext, TempoEvaluation, TempoObservation, TempoOwner, TempoPlanExclusion, TempoPlanUpdate, TempoProgression, TempoProgressionRef, TempoProgressionRule } from "../entities/tempoProgression";
import { BPM_MAX, BPM_MIN, NOTE_VALUES } from "../constants/noteValues";
import type { ClickLevel } from "../constants/clickLevels";
import { clickRank, stepClick } from "./click";
import { compareTempos, convertTempo, isClean, slowest, stepTempo } from "./tempo";
import { entryKey, inheritMark, partResults } from "./plan";

// A group appends its sections, so keys stored before groups existed stay valid.
export const tempoContextKey = (c: TempoContext): string => JSON.stringify([c.itemId, c.segmentId ?? null, [...new Set(c.layers)].sort(), [...new Set(c.techniques)].sort((a,b) => a-b), ...(c.with?.length ? [c.with.toSorted((a,b) => a-b)] : [])]);
export function resolveTempoContext(task: Task, entry: SegmentEntry, segments: readonly Pick<Segment, "id" | "itemId">[]): TempoContext | undefined {
  const segment = entry.segmentId === undefined ? undefined : segments.find(s => s.id === entry.segmentId);
  const itemId = segment?.itemId ?? (entry.segmentId === undefined ? task.itemId : undefined);
  if (itemId === undefined || (segment && task.itemId !== undefined && segment.itemId !== task.itemId)) return undefined;
  return { itemId, segmentId: entry.segmentId, ...(entry.with?.length && { with: [...entry.with] }), layers: [...entry.layers], techniques: [...entry.techniques] };
}
export const tempoOwner = (task: Task): TempoOwner | undefined => task.studyRoutineId !== undefined ? { kind: "routine", id: task.studyRoutineId } : task.recurrenceTaskId !== undefined ? { kind: "recurrence", id: task.recurrenceTaskId } : task.recurrence && task.id !== undefined ? { kind: "recurrence", id: task.id } : undefined;
export const belongsToOwner = (task: Task, owner: TempoOwner): boolean => { const actual = tempoOwner(task); return actual?.kind === owner.kind && actual.id === owner.id; };
const validTempo = (bpm: number | undefined, noteVal: unknown): boolean => Number.isInteger(bpm) && bpm! >= BPM_MIN && bpm! <= BPM_MAX && NOTE_VALUES.includes(noteVal as Tempo["noteVal"]);
type Bar = Pick<TempoProgressionRule, "minConfidence" | "minRelaxation">;
/** The result is confident enough and, when the rule counts relaxation, loose enough. */
const clearsBar = (mark: SegmentMark, bar: Bar): boolean => mark.confidence! >= bar.minConfidence && (bar.minRelaxation === undefined || (mark.relaxation ?? 0) >= bar.minRelaxation);
const qualified = (o: TempoObservation, context: TempoContext, bar: Bar | number): boolean => isClean(o.mark) && tempoContextKey(o.context) === tempoContextKey(context) && validTempo(o.mark.bpm, o.mark.noteVal) && Number.isInteger(o.mark.confidence) && o.mark.confidence! <= 5 && clearsBar(o.mark, typeof bar === "number" ? { minConfidence: bar } : bar);
const ordered = (observations: readonly TempoObservation[]): TempoObservation[] => observations.toSorted((a,b) => a.date.localeCompare(b.date) || a.createdAt-b.createdAt || a.sessionId-b.sessionId);
/** Where a progression on `context` starts: its latest result at `minConfidence` or more among `own`, else what its sections pass on
 *  from `all` (merged sections or the whole piece not yet studied as such). */
export const initialTempo = (context: TempoContext, own: readonly TempoObservation[], bar: Bar | number, all = own): TempoObservation | undefined =>
  ordered(own).filter(o => qualified(o, context, bar)).at(-1) ?? inheritedStart(context, all);
/** Sections merged into one subtask, or the whole piece, with no result of their own start from their sections' latest results:
 *  the slowest tempo reached, at the lowest confidence. */
export function inheritedStart(context: TempoContext, observations: readonly TempoObservation[]): TempoObservation | undefined {
  const own = tempoContextKey(context);
  const parts = partResults(context, ordered(observations).filter(o => o.context.itemId === context.itemId && isClean(o.mark) && tempoContextKey(o.context) !== own && validTempo(o.mark.bpm, o.mark.noteVal)), o => o.context);
  if (!parts.length) return undefined;
  return { ...slowest(parts, o => o.mark), context, mark: inheritMark(context, parts.map(o => o.mark)) };
}
export const targetEvidence = (state: TempoProgression, observations: readonly TempoObservation[], target: Tempo): TempoObservation | undefined => ordered(observations).filter(o => o.mark.progression?.id === state.id && qualified(o, state.context, o.mark.progression) && compareTempos(o.mark as Tempo, target) >= 0).at(-1);

export function evaluateTempoProgression(rule: TempoProgressionRule, state: TempoProgression, observations: readonly TempoObservation[], cycleStartDate: string, target?: Tempo): TempoEvaluation {
  return evaluate(rule, state, observations, o =>
    o.mark.progression?.id === state.id && o.mark.progression.cycle === state.cycle && o.date >= cycleStartDate && matchesTarget(o.mark, state.tempo), target);
}

export function evaluateInitialProgression(rule: TempoProgressionRule, context: TempoContext, observations: readonly TempoObservation[], target?: Tempo) {
  const untracked = observations.filter(o => !o.mark.progression);
  const source = initialTempo(context, untracked, rule, observations);
  if (!source) return undefined;
  const tempo = { bpm: source.mark.bpm!, noteVal: source.mark.noteVal! };
  // A confident performance is evidence at the starting tempo even when the plan aimed higher.
  const evaluation = evaluate(rule, { context, tempo }, untracked, ({ mark }) =>
    matchesTarget(mark, tempo) || (clearsBar(mark, rule) && compareTempos(mark as Tempo, tempo) >= 0), target);
  return { source, tempo, evaluation };
}

const matchesTarget = (mark: TempoObservation["mark"], tempo: Tempo) =>
  validTempo(mark.targetBpm, mark.targetNoteVal) && compareTempos({ bpm: mark.targetBpm!, noteVal: mark.targetNoteVal! }, tempo) === 0;

function evaluate(rule: TempoProgressionRule, state: Pick<TempoProgression, "context" | "tempo" | "click">, observations: readonly TempoObservation[], eligible: (observation: TempoObservation) => boolean, target: Tempo | undefined): TempoEvaluation {
  const result: TempoEvaluation = { evaluated: 0, successes: 0, trailingSuccesses: 0, trailingFailures: 0 };
  if (!rule.enabled) return result;
  const seen = new Set<number>();
  const evaluable = ordered(observations).filter(o => {
    if (seen.has(o.sessionId) || !qualified(o, state.context, 1) || !eligible(o)) return false;
    seen.add(o.sessionId); return true;
  });
  const successes = evaluable.map(o => clearsBar(o.mark, rule) && compareTempos(o.mark as Tempo, state.tempo) >= 0 && clickRank(o.mark.click) >= clickRank(state.click));
  result.beatsPerBar = evaluable.at(-1)?.mark.beatsPerBar;
  result.evaluated = successes.length;
  result.successes = (rule.window === undefined ? successes : successes.slice(-rule.window)).filter(Boolean).length;
  for (let i = successes.length-1; i >= 0 && successes[i]; i--) result.trailingSuccesses++;
  for (let i = successes.length-1; i >= 0 && !successes[i]; i--) result.trailingFailures++;
  const reduce = rule.decrease && result.trailingFailures >= rule.decrease.failures;
  const increase = (rule.window === undefined ? result.trailingSuccesses : result.successes) >= rule.successes;
  if (reduce || increase) {
    const direction = reduce ? "decrease" : "increase";
    const step = reduce ? rule.decrease!.step : rule.increase;
    let tempo: Tempo | undefined;
    if (!reduce && step.kind === "percent") {
      const mark = evaluable[successes.lastIndexOf(true)].mark;
      const noteVal = state.tempo.noteVal;
      const reached = { bpm: convertTempo(mark as Tempo, noteVal), noteVal };
      const targetBpm = target && convertTempo(target, reached.noteVal);
      let baseBpm = reached.bpm;
      if (targetBpm !== undefined && rule.increase.base !== "reached") {
        baseBpm = rule.increase.base === "target" ? targetBpm : Math.max(0, targetBpm - reached.bpm);
      }
      tempo = stepTempo(reached, step, direction, { baseBpm, ceiling: target });
    } else {
      tempo = stepTempo(state.tempo, step, direction);
    }
    // On the ladder a failure steps the click back, never the tempo.
    if (reduce && clickRank(state.click) > 0) result.suggestion = { direction, tempo: state.tempo, click: stepClick(state.click, "down", result.beatsPerBar), reason: "failures" };
    else if (tempo) result.suggestion = { direction, tempo, reason: reduce ? "failures" : "successes" };
    else result.blocked = "tempo-out-of-range";
  }
  return result;
}

/** The target tempo is a ceiling: once reached, an "increase" climbs the click ladder instead (only when `ladder` is given, i.e. the rule weans off the click), and a tempo increase never overshoots it. */
export function capAtTarget(evaluation: TempoEvaluation, current: Tempo, target: Tempo | undefined, ladder?: { click?: ClickLevel }): TempoEvaluation {
  const s = evaluation.suggestion;
  if (!target || !s || s.direction !== "increase") return evaluation;
  if (compareTempos(current, target) >= 0) {
    const next = ladder && stepClick(ladder.click, "up");
    return { ...evaluation, suggestion: next ? { direction: "increase", tempo: current, click: next, reason: s.reason } : undefined };
  }
  return compareTempos(s.tempo, target) > 0 ? { ...evaluation, suggestion: { ...s, tempo: { ...target } } } : evaluation;
}

export function planTempoUpdates(input: { owner: TempoOwner; context: TempoContext; tempo: Tempo; click?: ClickLevel; reference?: TempoProgressionRef; tasks: readonly Task[]; observations: readonly TempoObservation[]; segments: readonly Pick<Segment, "id" | "itemId">[]; fromDate: string; sourceTaskId?: number }): { updates: TempoPlanUpdate[]; excluded: TempoPlanExclusion[] } {
  const updates: TempoPlanUpdate[] = [], excluded: TempoPlanExclusion[] = [];
  for (const task of input.tasks.toSorted((a,b) => a.date.localeCompare(b.date) || a.id!-b.id!)) {
    if (task.id === undefined || !belongsToOwner(task, input.owner)) continue;
    const matches = (entry: SegmentEntry) => { const c = resolveTempoContext(task, entry, input.segments); return c !== undefined && tempoContextKey(c) === tempoContextKey(input.context); };
    if (!task.plan.some(matches)) continue;
    const studied = task.plan.some(e => matches(e) && input.observations.some(o => o.taskId === task.id && entryKey(o.mark) === entryKey(e)));
    const reason = task.id === input.sourceTaskId ? "source" : task.deletedAt !== undefined || task.done || task.skipped ? "closed" : task.customized ? "customized" : task.date < input.fromDate ? "past" : studied ? "studied" : undefined;
    if (reason) excluded.push({ taskId: task.id, reason });
    else updates.push({ taskId: task.id, date: task.date, plan: task.plan.map(e => matches(e) ? { ...e, ...input.tempo, click: input.click, progression: input.reference } : e) });
  }
  return { updates, excluded };
}

export function inheritTempoProgressions(task: Task, states: readonly TempoProgression[], rule: TempoProgressionRule | undefined, segments: readonly Pick<Segment,"id"|"itemId">[]): Task {
  if (!rule?.enabled || task.customized) return task;
  return { ...task, plan: task.plan.map(entry => {
    const context = resolveTempoContext(task,entry,segments);
    const state = context && states.find(s => belongsToOwner(task,s.owner) && s.contextKey === tempoContextKey(context));
    return state ? { ...entry, ...state.tempo, click: state.click, progression: { id: state.id, cycle: state.cycle, minConfidence: rule.minConfidence, minRelaxation: rule.minRelaxation } } : entry;
  }) };
}
