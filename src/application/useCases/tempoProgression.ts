import type { ClickLevel } from "@/domain/constants/clickLevels";
import type { Tempo } from "@/domain/entities/common";
import type { TempoContext, TempoEvaluation, TempoObservation, TempoOwner, TempoPlanExclusion, TempoPlanUpdate, TempoProgression, TempoProgressionRule, TempoProgressionRef } from "@/domain/entities/tempoProgression";
import type { TempoOwnerData } from "@/domain/entities/tempoProgression";
import { tempoProgressionRepository } from "@/infrastructure/repositories/dexie/tempoProgressionRepository";
import { capAtTarget, evaluateInitialProgression, evaluateTempoProgression, initialTempo, planTempoUpdates, targetEvidence, tempoContextKey } from "@/domain/logic/tempoProgression";
import { bpmSchema, noteValSchema } from "@/lib/schemas";
import { members } from "@/domain/logic/plan";
import { dayKey } from "@/lib/date";
export type TempoChangeRequest = { owner: TempoOwner; context: TempoContext; initialTempo?: Tempo; sourceTaskId?: number };
export type TempoProgressionView = { state?: TempoProgression; rule?: TempoProgressionRule; initial?: TempoObservation; working?: Tempo; evaluation?: TempoEvaluation; evidence?: TempoObservation; released?: boolean };
export type TempoProgressionPreview = { request: TempoChangeRequest; current?: Tempo; currentClick?: ClickLevel; proposed: Tempo; proposedClick?: ClickLevel; expectedCycle?: number; expectedRuleRevision: number; fingerprint: string; updates: TempoPlanUpdate[]; excluded: TempoPlanExclusion[] };
export type TempoAcceptResult = { status: "applied"; state: TempoProgression; reference: TempoProgressionRef } | { status: "stale"; preview: TempoProgressionPreview | null };
const targetOf = (data: TempoOwnerData, context: TempoContext) => {
  const segment = data.segments.find(s => s.id === context.segmentId), item = data.items.find(i => i.id === context.itemId);
  return segment?.targetBpm !== undefined && segment.noteVal !== undefined ? segment : item;
};
const targetTempo = (t: { targetBpm?: number; noteVal?: Tempo["noteVal"] } | undefined): Tempo | undefined => t?.targetBpm !== undefined && t.noteVal !== undefined ? { bpm: t.targetBpm, noteVal: t.noteVal } : undefined;
const findState = (data: TempoOwnerData, context: TempoContext) => data.states.find(s => s.contextKey === tempoContextKey(context));
type TempoProgressionRead = Pick<typeof tempoProgressionRepository, "read" | "history">;

export class TempoProgressionUseCase {
  constructor(private readonly clock: () => number = Date.now) {}
  async view(owner: TempoOwner, context: TempoContext): Promise<TempoProgressionView> {
    return this.readView(await tempoProgressionRepository.read(owner), context, tempoProgressionRepository);
  }
  private async readView(data: TempoOwnerData, context: TempoContext, tx: TempoProgressionRead): Promise<TempoProgressionView> {
    const state = findState(data, context), rule = data.rule;
    if (!rule?.enabled) return { state, rule };
    const target = targetTempo(targetOf(data, context));
    const ladder = rule.releaseClick ? { click: state?.click } : undefined;
    if (!state) {
      const start = evaluateInitialProgression(rule, context, data.observations, target);
      if (start) return { rule, initial: start.source, working: start.tempo, evaluation: capAtTarget(start.evaluation, start.tempo, target, ladder) };
      return { rule, initial: initialTempo(context, await tx.history(context), rule) };
    }
    const evaluation = capAtTarget(evaluateTempoProgression(rule,state,data.observations,dayKey(new Date(state.startedAt)),target),state.tempo,target,ladder);
    const released = state.click === "none" && (rule.window === undefined ? evaluation.trailingSuccesses : evaluation.successes) >= rule.successes;
    return { state, rule, working: state.tempo, evaluation, released, evidence: target && targetEvidence(state, data.observations, target) };
  }
  private async prepare(request: TempoChangeRequest, tx: TempoProgressionRead): Promise<TempoProgressionPreview | null> {
    const data = await tx.read(request.owner);
    if (!data.rule?.enabled) return null;
    if (!data.items.some(i => i.id === request.context.itemId) || members(request.context).some(id => !data.segments.some(s => s.id === id && s.itemId === request.context.itemId))) throw new Error("Invalid tempo context");
    const { state, initial, working, evaluation } = await this.readView(data, request.context, tx);
    const suggestion = state || !request.initialTempo ? evaluation?.suggestion : undefined;
    const current = state?.tempo ?? (suggestion ? working : undefined);
    const proposedClick = suggestion?.click;
    const mark = initial?.mark;
    const startingTempo = working ?? (mark?.bpm !== undefined && mark.noteVal ? { bpm: mark.bpm, noteVal: mark.noteVal } : undefined);
    const proposed = state ? suggestion?.tempo : request.initialTempo ?? suggestion?.tempo ?? startingTempo;
    if (!proposed) return null;
    bpmSchema.parse(proposed.bpm); noteValSchema.parse(proposed.noteVal);
    const reference = state ? { id: state.id, cycle: state.cycle+1, minConfidence: data.rule.minConfidence, minRelaxation: data.rule.minRelaxation } : undefined;
    const plans = planTempoUpdates({ ...data, context: request.context, tempo: proposed, click: proposedClick, reference, fromDate: dayKey(new Date(this.clock())), sourceTaskId: current ? request.sourceTaskId : undefined });
    const fingerprint = JSON.stringify({ request, proposed, proposedClick, current, currentClick: state?.click, rule: data.rule, revision: data.ruleRevision, state, observations: data.observations.toSorted((a,b) => a.sessionId-b.sessionId || (a.mark.segmentId ?? 0)-(b.mark.segmentId ?? 0)), initial, tasks: data.tasks.toSorted((a,b) => a.id!-b.id!), segments: data.segments, items: data.items, plans });
    return { request, current, currentClick: state?.click, proposed, proposedClick, expectedCycle: state?.cycle, expectedRuleRevision: data.ruleRevision, fingerprint, ...plans };
  }
  preview(request: TempoChangeRequest) { return this.prepare(request,tempoProgressionRepository); }
  accept(preview: TempoProgressionPreview): Promise<TempoAcceptResult> {
    return tempoProgressionRepository.transaction<TempoAcceptResult>(async tx => {
      const fresh = await this.prepare(preview.request,tx);
      if (!fresh || fresh.fingerprint !== preview.fingerprint) return { status: "stale", preview: fresh };
      const data = await tx.read(fresh.request.owner), previous = findState(data,fresh.request.context);
      const next = { ...previous, owner: fresh.request.owner, context: fresh.request.context, contextKey: tempoContextKey(fresh.request.context), tempo: fresh.proposed, click: fresh.proposedClick, cycle: (previous?.cycle ?? 0)+1, startedAt: this.clock(), ruleRevision: data.ruleRevision };
      const id = await tx.putState(next);
      const state = { ...next, id };
      const { updates } = planTempoUpdates({ ...data, context: state.context, tempo: state.tempo, click: state.click, reference: { id, cycle: state.cycle, minConfidence: data.rule!.minConfidence, minRelaxation: data.rule!.minRelaxation }, fromDate: dayKey(new Date(this.clock())), sourceTaskId: fresh.current ? fresh.request.sourceTaskId : undefined });
      for (const update of updates) await tx.putPlan(update.taskId,update.plan);
      return { status: "applied", state, reference: { id,cycle: state.cycle,minConfidence: data.rule!.minConfidence,minRelaxation: data.rule!.minRelaxation } };
    });
  }
  configure(owner: TempoOwner, rule: TempoProgressionRule | undefined) { return tempoProgressionRepository.configure(owner,rule,this.clock()); }
}
