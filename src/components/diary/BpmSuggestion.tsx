import { useCallback, useEffect, useRef, useState } from "react";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import type { Task } from "@/domain/entities/task";
import type { Session } from "@/domain/entities/session";
import type { TempoProgressionRef, Tempo } from "@/domain/entities/common";
import type { ClickLevel } from "@/domain/constants/clickLevels";
import type { TempoContext, TempoOwner, TempoProgression } from "@/domain/entities/tempoProgression";
import type { TempoProgressionPreview } from "@/application/useCases/tempoProgression";
import { resolveTempoContext, tempoContextKey, tempoOwner } from "@/domain/logic/tempoProgression";
import { entryLabel, members, orderSubtasks, scheduledSubtaskOrder } from "@/domain/logic/plan";
import { applicationCommands } from "@/lib/applicationCommands";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { tempoLabel } from "@/lib/format";
import { bpmSchema } from "@/lib/schemas";
import { Button } from "@/components/ui/button";
import { ErrorBoundary } from "@/components/shared/ErrorBoundary";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { focusNode } from "@/ui/focus";
import { P, Div, Details, Summary, H3, Span, Ul, Li } from "@/ui/html";

export function BpmSuggestion({ task, sourceSession, onInitialized, bare = false }: { task: Task; sourceSession?: Session; onInitialized?: (state: TempoProgression, reference: TempoProgressionRef) => void; /** Contents only, no frame or fold: the log page shows them inside a sheet. */ bare?: boolean }) {
  const { t, lang } = useI18n();
  const entries = sourceSession?.marks ?? task.plan;
  const segments = usePresentationRead("segments.ids", [entries.flatMap(e => e.segmentId === undefined ? [] : [e.segmentId])]);
  const [expanded,setExpanded] = useState<string>();
  const [open, setOpen] = useState(false);
  const revealed = useRef(false);
  const reveal = useCallback(() => {
    if (revealed.current) return;
    revealed.current = true;
    setOpen(true);
  }, []);
  const owner = tempoOwner(task);
  if (!owner) return null;
  const target = sourceSession ? { ...task, itemId: sourceSession.subjectId === undefined ? sourceSession.itemId ?? task.itemId : sourceSession.itemId } : task;
  const contexts = orderSubtasks(entries, sourceSession ? undefined : scheduledSubtaskOrder(task), segments, lang)
    .map(entry => resolveTempoContext(target,entry,segments ?? []));
  const body = <>
    {contexts.some(c => !c) && <P className="text-sm text-muted-foreground">{t("tempo.unavailable")}</P>}
    {[...new Map(contexts.flatMap(c => c ? [[tempoContextKey(c),c] as const] : [])).values()].map(context => <ErrorBoundary key={tempoContextKey(context)} inline>
      <ContextSuggestion {...{ task,owner,context,onInitialized,reveal }} sourceTaskId={sourceSession?.taskId} expanded={expanded === tempoContextKey(context)} onExpand={() => setExpanded(tempoContextKey(context))} onClose={() => setExpanded(undefined)} />
    </ErrorBoundary>)}
  </>;
  if (bare) return <Div className="min-w-0 space-y-4">{body}</Div>;
  return <Details open={open} onToggle={(e) => setOpen(e.currentTarget.open)} className="min-w-0 space-y-4 border-y border-border py-2">
    <Summary className="min-h-11 cursor-pointer py-2 font-serif text-xl font-semibold">{t("tempo.title")}</Summary>
    {body}
  </Details>;
}
function ContextSuggestion({ task,owner,context,sourceTaskId,onInitialized,reveal,expanded,onExpand,onClose }: { task: Task; owner: TempoOwner; context: TempoContext; sourceTaskId?: number; onInitialized?: (state: TempoProgression, reference: TempoProgressionRef) => void; reveal: () => void; expanded: boolean; onExpand: () => void; onClose: () => void }) {
  const { t,lang } = useI18n();
  const view = usePresentationRead("tempo.progression", [owner,context]);
  const item = usePresentationRead("library.item", [context.itemId]);
  const sections = usePresentationRead("segments.ids", [members(context)]);
  const [initial,setInitial] = useState<Partial<Tempo>>();
  const [preview,setPreview] = useState<TempoProgressionPreview | null>(null);
  const [busy,setBusy] = useState(false);
  const [message,setMessage] = useState("");
  const [error,setError] = useState("");
  const previewRef = useRef<any>(null);
  const reviewRef = useRef<any>(null);
  const messageRef = useRef<any>(null);
  const source = view?.initial;
  const evaluation = view?.evaluation, suggestion = evaluation?.suggestion;
  const hasSuggestion = !!suggestion && !view?.released;
  useEffect(() => { if (hasSuggestion) reveal(); }, [hasSuggestion, reveal]);
  const initialTempo = initial ?? (source?.mark.bpm !== undefined && source.mark.noteVal ? { bpm: source.mark.bpm,noteVal: source.mark.noteVal } : { noteVal: "quarter" });
  const review = async () => {
    if (busy) return;
    setBusy(true); setError(""); setMessage("");
    try {
      const next = await applicationCommands.tempoProgression.preview({ owner,context,sourceTaskId,initialTempo: !view?.state && !hasSuggestion && bpmSchema.safeParse(initialTempo.bpm).success && initialTempo.noteVal ? initialTempo as Tempo : undefined });
      setPreview(next); onExpand();
      if (!next) setMessage(t("tempo.insufficient"));
      requestAnimationFrame(() => focusNode(previewRef.current));
    } catch { setError(t("tempo.error")); } finally { setBusy(false); }
  };
  const apply = async () => {
    if (busy || !preview) return;
    setBusy(true); setError("");
    try {
      const result = await applicationCommands.tempoProgression.accept(preview);
      if (result.status === "stale") { setPreview(result.preview); setMessage(t("tempo.stale")); }
      else { if (!preview.current) onInitialized?.(result.state,result.reference); setPreview(null); onClose(); setMessage(t("tempo.applied")); requestAnimationFrame(() => focusNode(messageRef.current)); }
    } catch { setError(t("tempo.error")); } finally { setBusy(false); }
  };
  const label = (tempo: Tempo) => tempoLabel(tempo.noteVal,tempo.bpm);
  const clickName = (click: ClickLevel) => t(`click.${click}`);
  const withClick = (tempo: Tempo, click?: ClickLevel) => preview?.currentClick || preview?.proposedClick ? `${label(tempo)} · ${clickName(click ?? "all")}` : label(tempo);
  if (!view) return <P role="status" className="text-sm text-muted-foreground">{t("tempo.loading")}</P>;
  if (!view.rule?.enabled) return <P className="text-sm text-muted-foreground">{t("tempo.disabled")}</P>;
  const working = view.state?.tempo ?? (hasSuggestion ? view.working : undefined);
  const click = view.state?.click;
  const counts = evaluation && t("tempo.counts", { successes: view.rule.window === undefined ? evaluation.trailingSuccesses : evaluation.successes,evaluated: view.rule.window === undefined ? evaluation.evaluated : Math.min(view.rule.window,evaluation.evaluated),required: view.rule.successes }) + (view.rule.window === undefined ? "" : ` · ${t("tempo.windowSize",{ count: view.rule.window })}`);
  return <Div className="min-w-0 space-y-3 text-sm">
    <H3 className="wrap-break-word font-sans font-medium">{item?.title ?? task.title}{context.segmentId !== undefined && ` · ${entryLabel(context, sections) ?? "—"}`}</H3>
    {!!context.layers.length && <P className="wrap-break-word text-muted-foreground">{context.layers.join(", ")}</P>}
    {working ? <>
      <P className="font-numeric tabular-nums">{t("tempo.working")}: {label(working)}{click && click !== "all" && ` · ${clickName(click)}`}</P>
      <P className="text-muted-foreground">{counts}</P>
      {view.released && <P className="font-medium">{t("tempo.released")}</P>}
      {!view.released && suggestion && <P>{t(`tempo.${suggestion.direction === "decrease" ? "decrease" : "increase"}`)}: <Span className="font-numeric tabular-nums">{suggestion.click ? clickName(suggestion.click) : label(suggestion.tempo)}</Span>{suggestion.direction === "decrease" && ` · ${t("tempo.failureCount",{ count: evaluation!.trailingFailures })}`}</P>}
      {evaluation?.blocked && <P>{t("tempo.blocked")}</P>}
      {!view.released && !evaluation?.evaluated && <P className="text-muted-foreground">{t("tempo.emptyCycle")}</P>}
    </> : <>
      {source && <P className="text-muted-foreground">{t("tempo.source", { tempo: tempoLabel(source.mark.noteVal,source.mark.bpm!),date: formatDate(source.date,lang,"medium"),confidence: source.mark.confidence! })}</P>}
      {counts && <P className="text-muted-foreground">{counts}</P>}
      <BpmCoupler bpm={initialTempo.bpm} noteVal={initialTempo.noteVal} onChange={value => { setInitial(value); setPreview(null); }} label={t("tempo.initial")} />
    </>}
    {view.evidence && <P>{t("tempo.evidence",{ tempo: tempoLabel(view.evidence.mark.noteVal,view.evidence.mark.bpm!),date: formatDate(view.evidence.date,lang,"medium"),confidence: view.evidence.mark.progression!.minConfidence })}</P>}
    {(suggestion || (!view.state && bpmSchema.safeParse(initialTempo.bpm).success)) && <Button type="button" ref={reviewRef} variant="outline" disabled={busy} onClick={() => void review()}>{t("tempo.review")}</Button>}
    {expanded && preview && <Div ref={previewRef} tabIndex={-1} className="space-y-3 border-t border-border pt-3">
      <P className="font-numeric tabular-nums">{preview.current && `${withClick(preview.current, preview.currentClick)} → `}{withClick(preview.proposed, preview.proposedClick)}</P>
      {counts && <P>{counts}</P>}
      <P>{t("tempo.updateCount",{ count: preview.updates.length })}</P>
      <Ul className="space-y-1 font-numeric tabular-nums">{preview.updates.map(update => <Li key={update.taskId}>{formatDate(update.date,lang,"long")}</Li>)}</Ul>
      <Ul className="space-y-1 text-muted-foreground">{preview.excluded.map(exclusion => <Li key={exclusion.taskId}>#{exclusion.taskId} · {t(`tempo.excluded${exclusion.reason[0].toUpperCase()}${exclusion.reason.slice(1)}`)}</Li>)}</Ul>
      <Div className="flex flex-wrap gap-2"><Button type="button" disabled={busy} onClick={() => void apply()} className="h-auto min-h-11 whitespace-normal">{t(preview.updates.length ? "tempo.apply" : "tempo.saveFuture",{ count: preview.updates.length })}</Button><Button type="button" variant="ghost" disabled={busy} onClick={() => { onClose(); requestAnimationFrame(() => focusNode(reviewRef.current)); }}>{t("common.cancel")}</Button></Div>
    </Div>}
    {message && <P ref={messageRef} tabIndex={-1} role="status">{message}</P>}{error && <P role="alert" className="text-destructive">{error}</P>}
  </Div>;
}
