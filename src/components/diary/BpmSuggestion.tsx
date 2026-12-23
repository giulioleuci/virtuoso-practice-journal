import { useLock } from "@/hooks/useLock";
import { useCallback, useEffect, useRef, useState, type ComponentRef } from "react";
import { StyleSheet, View } from "react-native";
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
import { Details, Summary, Text } from "@/ui/elements";
import { colors, fonts, sizes, shared } from "@/ui/theme";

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
    {contexts.some(c => !c) && <Text style={styles.smallMuted}>{t("tempo.unavailable")}</Text>}
    {[...new Map(contexts.flatMap(c => c ? [[tempoContextKey(c),c] as const] : [])).values()].map(context => <ErrorBoundary key={tempoContextKey(context)} inline>
      <ContextSuggestion {...{ task,owner,context,onInitialized,reveal }} sourceTaskId={sourceSession?.taskId} expanded={expanded === tempoContextKey(context)} onExpand={() => setExpanded(tempoContextKey(context))} onClose={() => setExpanded(undefined)} />
    </ErrorBoundary>)}
  </>;
  if (bare) return <View style={styles.stack}>{body}</View>;
  return <Details open={open} onToggle={setOpen} style={styles.ruledStack}>
    <Summary style={styles.box} textStyle={styles.serifDisplaySemibold}>{t("tempo.title")}</Summary>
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
  const [busy, setBusy] = useLock();
  const [message,setMessage] = useState("");
  const [error,setError] = useState("");
  const previewRef = useRef<ComponentRef<typeof View>>(null);
  const reviewRef = useRef<ComponentRef<typeof View>>(null);
  const messageRef = useRef<ComponentRef<typeof View>>(null);
  const source = view?.initial;
  const evaluation = view?.evaluation, suggestion = evaluation?.suggestion;
  const hasSuggestion = !!suggestion && !view?.released;
  useEffect(() => { if (hasSuggestion) reveal(); }, [hasSuggestion, reveal]);
  const initialTempo = initial ?? (source?.mark.bpm !== undefined && source.mark.noteVal ? { bpm: source.mark.bpm,noteVal: source.mark.noteVal } : { noteVal: "quarter" });
  const review = async () => {
    if (!setBusy(true)) return;
    setError(""); setMessage("");
    try {
      const next = await applicationCommands.tempoProgression.preview({ owner,context,sourceTaskId,initialTempo: !view?.state && !hasSuggestion && bpmSchema.safeParse(initialTempo.bpm).success && initialTempo.noteVal ? initialTempo as Tempo : undefined });
      setPreview(next); onExpand();
      if (!next) setMessage(t("tempo.insufficient"));
      requestAnimationFrame(() => focusNode(previewRef.current));
    } catch { setError(t("tempo.error")); } finally { setBusy(false); }
  };
  const apply = async () => {
    if (busy || !preview) return;
    if (!setBusy(true)) return;
    setError("");
    try {
      const result = await applicationCommands.tempoProgression.accept(preview);
      if (result.status === "stale") { setPreview(result.preview); setMessage(t("tempo.stale")); }
      else { if (!preview.current) onInitialized?.(result.state,result.reference); setPreview(null); onClose(); setMessage(t("tempo.applied")); requestAnimationFrame(() => focusNode(messageRef.current)); }
    } catch { setError(t("tempo.error")); } finally { setBusy(false); }
  };
  const label = (tempo: Tempo) => tempoLabel(tempo.noteVal,tempo.bpm);
  const clickName = (click: ClickLevel) => t(`click.${click}`);
  const withClick = (tempo: Tempo, click?: ClickLevel) => preview?.currentClick || preview?.proposedClick ? `${label(tempo)} · ${clickName(click ?? "all")}` : label(tempo);
  if (!view) return <Text role="status" style={styles.smallMuted}>{t("tempo.loading")}</Text>;
  if (!view.rule?.enabled) return <Text style={styles.smallMuted}>{t("tempo.disabled")}</Text>;
  const working = view.state?.tempo ?? (hasSuggestion ? view.working : undefined);
  const click = view.state?.click;
  const counts = evaluation && t("tempo.counts", { successes: view.rule.window === undefined ? evaluation.trailingSuccesses : evaluation.successes,evaluated: view.rule.window === undefined ? evaluation.evaluated : Math.min(view.rule.window,evaluation.evaluated),required: view.rule.successes }) + (view.rule.window === undefined ? "" : ` · ${t("tempo.windowSize",{ count: view.rule.window })}`);
  return <View style={styles.stack2}>
    <Text style={styles.smallMedium} role="heading" aria-level={3}>{item?.title ?? task.title}{context.segmentId !== undefined && ` · ${entryLabel(context, sections) ?? "—"}`}</Text>
    {!!context.layers.length && <Text style={styles.smallMuted2}>{context.layers.join(", ")}</Text>}
    {working ? <>
      <Text style={styles.numericSmall}>{t("tempo.working")}: {label(working)}{click && click !== "all" && ` · ${clickName(click)}`}</Text>
      <Text style={styles.smallMuted2}>{counts}</Text>
      {view.released && <Text style={styles.smallMedium2}>{t("tempo.released")}</Text>}
      {!view.released && suggestion && <Text style={styles.small}>{t(`tempo.${suggestion.direction === "decrease" ? "decrease" : "increase"}`)}: <Text style={styles.numeric}>{suggestion.click ? clickName(suggestion.click) : label(suggestion.tempo)}</Text>{suggestion.direction === "decrease" && ` · ${t("tempo.failureCount",{ count: evaluation!.trailingFailures })}`}</Text>}
      {evaluation?.blocked && <Text style={styles.small}>{t("tempo.blocked")}</Text>}
      {!view.released && !evaluation?.evaluated && <Text style={styles.smallMuted2}>{t("tempo.emptyCycle")}</Text>}
    </> : <>
      {source && <Text style={styles.smallMuted2}>{t("tempo.source", { tempo: tempoLabel(source.mark.noteVal,source.mark.bpm!),date: formatDate(source.date,lang,"medium"),confidence: source.mark.confidence! })}</Text>}
      {counts && <Text style={styles.smallMuted2}>{counts}</Text>}
      <BpmCoupler bpm={initialTempo.bpm} noteVal={initialTempo.noteVal} onChange={value => { setInitial(value); setPreview(null); }} label={t("tempo.initial")} />
    </>}
    {view.evidence && <Text style={styles.small}>{t("tempo.evidence",{ tempo: tempoLabel(view.evidence.mark.noteVal,view.evidence.mark.bpm!),date: formatDate(view.evidence.date,lang,"medium"),confidence: view.evidence.mark.progression!.minConfidence })}</Text>}
    {(suggestion || (!view.state && bpmSchema.safeParse(initialTempo.bpm).success)) && <Button style={shared.start} ref={reviewRef} variant="outline" disabled={busy} onPress={() => void review()}>{t("tempo.review")}</Button>}
    {expanded && preview && <View ref={previewRef} style={styles.ruledStack2}>
      <Text style={styles.numericSmall}>{preview.current && `${withClick(preview.current, preview.currentClick)} → `}{withClick(preview.proposed, preview.proposedClick)}</Text>
      {counts && <Text style={styles.small}>{counts}</Text>}
      <Text style={styles.small}>{t("tempo.updateCount",{ count: preview.updates.length })}</Text>
      <View style={styles.stack3} role="list">{preview.updates.map(update => <Text key={update.taskId} style={styles.numericSmall2} role="listitem">{formatDate(update.date,lang,"long")}</Text>)}</View>
      <View style={styles.stack3} role="list">{preview.excluded.map(exclusion => <Text key={exclusion.taskId} style={styles.smallMuted} role="listitem">#{exclusion.taskId} · {t(`tempo.excluded${exclusion.reason[0].toUpperCase()}${exclusion.reason.slice(1)}`)}</Text>)}</View>
      <View style={styles.rowWrap}><Button disabled={busy} onPress={() => void apply()}>{t(preview.updates.length ? "tempo.apply" : "tempo.saveFuture",{ count: preview.updates.length })}</Button><Button variant="ghost" disabled={busy} onPress={() => { onClose(); requestAnimationFrame(() => focusNode(reviewRef.current)); }}>{t("common.cancel")}</Button></View>
    </View>}
    {message && <Text ref={messageRef} role="status" style={styles.small}>{message}</Text>}{error && <Text role="alert" style={styles.smallDestructive}>{error}</Text>}
  </View>;
}

const styles = StyleSheet.create({
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  stack: { gap: 16 },
  ruledStack: { borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border, paddingVertical: 8, gap: 16 },
  box: { minHeight: 44, paddingVertical: 8 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl },
  stack2: { gap: 12 },
  smallMedium: { ...sizes.sm, fontFamily: fonts.sans, fontWeight: "500" },
  smallMuted2: { ...sizes.sm, color: colors.mutedForeground },
  numericSmall: { ...sizes.sm, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  smallMedium2: { ...sizes.sm, fontWeight: "500" },
  small: { ...sizes.sm },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  ruledStack2: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 12, gap: 12 },
  stack3: { gap: 4 },
  numericSmall2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  smallDestructive: { ...sizes.sm, color: colors.destructive },
});
