import { useLock } from "@/hooks/useLock";
import { tempoContextKey, resolveTempoContext } from "@/domain/logic/tempoProgression";
import { confirm } from "@/ui/app";
import { focusById } from "@/ui/focus";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useEffect, useMemo, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useLocation, useNavigate, useSearchParams } from "@/ui/router";
import { ChevronLeft, MessageSquareQuote } from "@/ui/icons";
import { toast } from "@/ui/toast";
import type { SegmentMark } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import { alignMarks, entryKey, entryLabel, syncPlan, emptyEntry, marksFromHistory, marksFromPlan, orderSubtasks, planSegmentIds, restartFrom, scheduledSubtaskOrder } from "@/domain/logic/plan";
import type { AudioDraft } from "@/domain/entities/audio";
import type { SessionLogInput, SessionTarget } from "@/domain/entities/session";
import { applicationCommands } from "@/lib/applicationCommands";
import { shiftDay, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { newSessionErrors } from "@/lib/domain/formErrors";
import { taskDraftScope, draftHasContent, dropLegacyMarks, readLegacyMarks } from "@/lib/sessionDrafts";
import { SessionSummarySheet } from "@/components/diary/SessionSummarySheet";
import { sessionSummary, type SummaryRow } from "@/domain/logic/sessionSummary";
import { profileService } from "@/lib/services";
import { useSessionDraft } from "@/presentation/hooks/useSessionDraft";
import { DraftNotice } from "@/components/diary/log/DraftNotice";
import { LogMenu } from "@/components/diary/log/LogMenu";
import { ContextChips } from "@/components/diary/log/ContextChips";
import { SubtaskCards } from "@/components/diary/log/SubtaskCards";
import { SessionBlock } from "@/components/diary/log/SessionBlock";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useSessionSubmission } from "@/presentation/hooks/usePresentationControllers";
import { useProfile, useSubjects, useTask } from "@/presentation/hooks/useEntities";
import { useSubjectOptions } from "@/presentation/hooks/useSubjectOptions";
import { Button } from "@/components/ui/button";
import { DateField, Input } from "@/components/ui/input";
import { Label, LabelRow } from "@/components/ui/label";
import { EmptyState } from "@/components/shared/EmptyState";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { PageHeader } from "@/components/shared/PageHeader";
import { FormErrors } from "@/components/shared/StateNotice";
import { ClipDrafts } from "@/components/diary/Recorder";
import { PieceHints } from "@/components/diary/WholePieceHint";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { useGoBack } from "@/hooks/useGoBack";
import { TeacherAnswersSheet } from "@/components/library/TeacherAnswersSheet";
import { useLatest } from "@/hooks/useLatest";
import { Grid, Press, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, shadows, sizes, useWide } from "@/ui/theme";

type Prefill = { marks?: SegmentMark[]; notes?: string; clips?: AudioDraft[]; durationMs?: number };

/** Adaptive routines re-plan after a log; the outcome is reported on its own, so a planning failure never touches the saved session. */
async function refreshRoutine(routineId: number, fromDate: string, t: ReturnType<typeof useI18n>["t"], openPlan: () => void): Promise<void> {
  try {
    if (!await applicationCommands.routines.adapt(routineId, fromDate)) return;
    toast(t("routine.regenerated"), { description: t("routine.regeneratedKept"), action: { label: t("routine.openPlan"), onPress: openPlan } });
  } catch {
    toast.error(t("routine.regenerateFailed"), { action: { label: t("common.retry"), onPress: () => void refreshRoutine(routineId, fromDate, t, openPlan) } });
  }
}

/** `/log?task=ID` logs a session for a planned task; `/log` logs a free session. */
export default function SessionLogPage() {
  const { t } = useI18n();
  const [params] = useSearchParams();
  const location = useLocation();
  const taskId = params.get("task") ? Number(params.get("task")) : undefined;
  const prefill = (location.state as { prefill?: Prefill } | null)?.prefill;
  const task = useTask(taskId);
  const navigate = useNavigate();
  useEffect(() => {
    if (prefill && task) navigate(location.pathname + location.search, { replace: true, state: null });
  }, [prefill, task, navigate, location.pathname, location.search]);

  if (taskId === undefined) return <FreeSessionForm />;
  if (task === undefined) return <View style={styles.panel} />;
  if (task === null) return <EmptyState title={t("logPage.taskNotFound")} />;
  return <TaskSessionForm key={task.id} task={task} prefill={prefill} />;
}

/** After a failed save, bring the first unanswered required rating into view and focus, so the musician sees which section. */
function focusFirstInvalid() {
  requestAnimationFrame(() => focusById("invalid-rating"));
}


function BackLink({ onPress, to = "/", label }: { onPress?: () => void; to?: string; label?: string }) {
  const { t } = useI18n();
  return (
    <Button variant="link" to={onPress ? undefined : to} onPress={onPress} style={styles.row} textStyle={styles.smallMediumPrimary}>
      <ChevronLeft />{label ?? t("nav.today")}
    </Button>
  );
}

/** One way to finish: save. Leaving for later and discarding live in the menu beside the back link. */
function Footer({ busy, recording, onSave }: { busy: boolean; recording: boolean; onSave: () => void }) {
  const wide = useWide();
  const { t } = useI18n();
  return (
    <FloatingActions style={wide && styles.columnWide}>
      <Button style={styles.save} onPress={onSave} disabled={recording || busy}>{busy ? t("logPage.saving") : t("session.saveSession")}</Button>
    </FloatingActions>
  );
}

function useLogActions(clips: AudioDraft[], storageFailed: boolean, clear: () => void, taskId?: number) {
  const { t } = useI18n();
  const goBack = useGoBack();
  const navigate = useNavigate();
  const profile = useProfile();
  const savedId = useRef<number | undefined>(undefined);
  const [summary, setSummary] = useState<SummaryRow[]>();
  const leave = () => { void (async () => { if (!storageFailed || await confirm(t("draft.leaveWarning"), t("common.cancel"))) goBack(); })(); };
  const discard = async () => {
    try {
      await applicationCommands.audio.discard(clips.map(c => c.uid));
      clear();
      if (taskId !== undefined) dropLegacyMarks(taskId);
      goBack();
    } catch { toast.error(t("errors.couldNotSave")); }
  };
  const finish = (id: number, title: string, rows: SummaryRow[]) => {
    savedId.current = id;
    if (profile?.hideSessionSummary !== true && rows.length) return setSummary(rows);
    toast.success(t("toast.sessionLogged"), { description: title, action: { label: t("toast.openSession"), onPress: () => navigate("/sessions/" + id) } });
    goBack();
  };
  const setSaved = (id: number) => { savedId.current = id; };
  const close = () => { setSummary(undefined); goBack(); };
  const summarySheet = (
    <SessionSummarySheet open={!!summary} rows={summary ?? []} onClose={close}
      onOpenSession={() => navigate("/sessions/" + savedId.current)}
      onDontShow={() => { void profileService.update({ hideSessionSummary: true }); close(); }} />
  );
  return { leave, discard, savedId, setSaved, profile, finish, summarySheet };
}

// ── Task session ───────────────────────────────────────────────────

function TaskSessionForm({ task, prefill }: { task: Task; prefill?: Prefill }) {
  const wide = useWide();
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const fromPractice = useSearchParams()[0].get("from") === "practice";
  const practiceUrl = `/?practice=${task.id}`;
  const { draft, update, clear, storageFailed } = useSessionDraft(taskDraftScope(task), { marks: (task.id && readLegacyMarks(task.id)) || marksFromPlan(task.plan), notes: "", clips: [], needHelp: false, helpText: "" }, prefill);
  const { notes, clips, needHelp, helpText, helpSegmentId, durationMs, improved, nextFocus } = draft;
  // A draft saved before sections were merged or the piece went whole follows the plan as it is now.
  const marks = alignMarks(task.plan, draft.marks);
  const latestMarks = useLatest(marks);
  const changeMarks = (marks: SegmentMark[]) => update({ marks });
  const [attempted, setAttempted] = useState(false);
  const [recording, setRecording] = useState(false);
  const { leave, discard, savedId, setSaved, finish, summarySheet } = useLogActions(clips, storageFailed, clear, task.id);
  const [showAnswers, setShowAnswers] = useState(false);
  const subject = usePresentationRead("subjects.one", [task.subjectId]);
  const item = usePresentationRead("library.item", [task.itemId]);
  const sections = usePresentationRead("segments.ids", [planSegmentIds(task.plan)]);
  const answeredCount = usePresentationRead("helpRequests.answeredCount", [task.itemId]) ?? 0;
  const { isTheory, layerOptions, techniqueOptions, showTempo } = useSubjectOptions(subject, item);
  // Every planned section keeps a row even if the library segment was deleted; newly ticked rows start from the plan.
  // One row per subtask, keyed by its first section: within a plan every section belongs to one subtask.
  const history = usePresentationRead("sessions.lastMarks", [task.id, task.itemId, planSegmentIds(task.plan), task.date]);
  const rows = orderSubtasks(task.plan, scheduledSubtaskOrder(task), sections, lang, history)
    .flatMap((e) => (e.segmentId === undefined ? [] : [{ id: e.segmentId, label: entryLabel(e, sections) ?? "—" }]));
  const seed = (id: number) => marksFromHistory(task.plan, new Map(history?.map((m) => [entryKey(m), m]))).find((m) => m.segmentId === id) ?? emptyEntry(id);
  const submission = useSessionSubmission(async ({ input }: { input: SessionLogInput }) => { setSaved(await applicationCommands.sessions.log.execute(task, input)); });
  const earlierSessions = usePresentationRead("sessions.segmentHistory", [task.itemId]);

  const errors = useMemo(() => {
    const e = newSessionErrors(notes, marks, t);
    if (needHelp && !helpText.trim()) e.push(t("session.helpDescribe"));
    return e;
  }, [marks, notes, needHelp, helpText, t]);

  const save = async () => {
    setAttempted(true);
    if (errors.length) return focusFirstInvalid();
    if (recording || submission.submitting || !task.id) return;
    const logged = marks;
    const rowsToShow = sessionSummary(logged, history ?? [], earlierSessions ?? [], (m) => entryLabel(m, sections) ?? task.title);
    const ok = await submission.submit({ input: { date: task.date, notes, durationMs, improved, nextFocus, marks: logged, helpText: needHelp ? helpText.trim() : undefined, helpSegmentId, clips } });
    if (ok === undefined) return;
    if (!ok) return void toast.error(submission.error ?? t("errors.couldNotSave"));
    if (task.studyRoutineId) void refreshRoutine(task.studyRoutineId, task.date, t, () => navigate("/tasks?tab=routines"));
    clear();
    dropLegacyMarks(task.id);
    finish(savedId.current!, task.title, rowsToShow);
  };

  return (
    <View style={styles.padded}>
      {summarySheet}
      <View style={styles.rowBetween}>
        <BackLink onPress={fromPractice ? () => navigate(practiceUrl) : leave} to={fromPractice ? practiceUrl : "/"} label={fromPractice ? t("practice.practiceMode") : undefined} />
        <LogMenu onLeave={leave} onDiscard={discard} canDiscard={draftHasContent(draft)} disabled={recording || submission.submitting} />
      </View>
      <PageHeader title={t("logPage.title")} />
      <View style={styles.stack}>
        <Text style={styles.baseSemibold}>{task.title}</Text>
        {item && item.title !== task.title && <Text style={styles.smallMuted}>{item.title}</Text>}
        {task.executionNotes && <Text style={styles.smallMuted}>{task.executionNotes}</Text>}
      </View>
      <View>
        {task.itemId && answeredCount > 0 && (<Press onPress={() => setShowAnswers(true)} style={styles.row2} textStyle={styles.smallMediumPrimary}>
            <MessageSquareQuote />{t("teacherAnswers.openLabel")} <Text style={styles.numeric}>· {answeredCount}</Text>
          </Press>)}
        <View style={[styles.card, wide && styles.paddedWide]}>
          <PieceHints taskId={task.id} />
          <ContextChips task={task} showTempo={showTempo} onRestart={(previous) => changeMarks(restartFrom(marks, previous))} onInitialized={(state, reference) => {
            changeMarks(latestMarks.current.map(mark => {
              const context = resolveTempoContext(task, mark, sections ?? []);
              return context && tempoContextKey(context) === state.contextKey ? { ...mark, targetBpm: state.tempo.bpm, targetNoteVal: state.tempo.noteVal, progression: reference } : mark;
            }));
          }} />
          <SubtaskCards marks={marks} onChange={changeMarks} sections={rows} seed={seed} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={showTempo} showErrors={attempted} />

          <View style={styles.ruled}><ClipDrafts clips={clips} onChange={(clips) => update({ clips })} sections={rows} onRecordingChange={setRecording} /></View>

          <SessionBlock draft={draft} update={update} itemTitle={item?.title} itemId={task.itemId} />
          <FormErrors errors={attempted ? errors : []} style={styles.spaced} />
          <Footer busy={submission.submitting} recording={recording} onSave={() => void save()} />
        </View>
        <View style={styles.spaced2}><DraftNotice storageFailed={storageFailed} hasContent={draftHasContent(draft)} /></View>

      </View>
      {task.itemId && <TeacherAnswersSheet open={showAnswers} onOpenChange={setShowAnswers} itemId={task.itemId} itemTitle={item?.title ?? task.title} />}
    </View>
  );
}

// ── Free session ───────────────────────────────────────────────────

function FreeSessionForm() {
  const wide = useWide();
  const { t } = useI18n();
  const subjects = useSubjects();
  const todayKey = today();
  const { draft, update, clear, storageFailed, restored } = useSessionDraft("free", { marks: marksFromPlan([]), notes: "", clips: [], needHelp: false, helpText: "", title: "", date: todayKey });
  const { subjectId, itemId, marks, notes, durationMs, improved, nextFocus, clips, needHelp, helpText, helpSegmentId, title = "", date = todayKey } = draft;
  const [attempted, setAttempted] = useState(false);
  const [recording, setRecording] = useState(false);
  const { leave, discard, profile, finish, summarySheet } = useLogActions(clips, storageFailed, clear);
  const [busy, setBusy] = useLock();

  const subject = subjects?.find((s) => s.id === (subjectId ?? subjects?.[0]?.id));
  const subjId = subject?.id;
  const pieces = usePresentationRead("library.subject", [subjId]);
  const item = pieces?.find((i) => i.id === itemId);
  const itemSegments = usePresentationRead("library.segments", [itemId]);
  const seededSelection = useRef({ itemId, ready: restored });
  useEffect(() => {
    if (seededSelection.current.ready && seededSelection.current.itemId === itemId) return;
    if (itemId !== undefined && (itemSegments === undefined || !item)) return;
    seededSelection.current = { itemId, ready: true };
    update({ marks: itemSegments?.length ? [] : marksFromPlan(syncPlan([], [], item)) });
  }, [itemId, item, itemSegments, update]);
  const history = usePresentationRead("sessions.lastMarks", [undefined, itemId, itemSegments?.map((s) => s.id), todayKey]);
  const earlierSessions = usePresentationRead("sessions.segmentHistory", [itemId]);
  const withHistory = (plan: ReturnType<typeof syncPlan>) => marksFromHistory(plan, new Map(history?.map((m) => [entryKey(m), m])));
  const { isTheory, layerOptions, techniqueOptions, showTempo } = useSubjectOptions(subject, item);
  const minDate = shiftDay(todayKey, -(profile?.lateRecoveryDays ?? 3));

  const errors = useMemo(() => {
    const e = newSessionErrors(notes, marks, t);
    if (subjId === undefined) e.push(t("errors.pickSubject"));
    if (!date) e.push(t("session.dateRequired"));
    if (needHelp && !helpText.trim()) e.push(t("session.helpDescribe"));
    if (needHelp && !itemId) e.push(t("logPage.helpNoItem"));
    return e;
  }, [marks, notes, subjId, date, needHelp, helpText, itemId, t]);

  const save = async () => {
    setAttempted(true);
    if (errors.length) return focusFirstInvalid();
    if (recording || busy || subjId === undefined) return;
    if (!setBusy(true)) return;
    try {
      const target: SessionTarget = { subjectId: subjId, linkType: itemId ? "item" : "free", itemId, title: item?.title ?? (title.trim() || t("logPage.free")), plan: [] };
      const id = await applicationCommands.sessions.log.execute(target, { date, notes, durationMs, improved, nextFocus, marks: marks, helpText: needHelp && itemId ? helpText.trim() : undefined, helpSegmentId, clips });
      clear();
      const rowsToShow = sessionSummary(marks, history ?? [], earlierSessions ?? [], (m) => entryLabel(m, itemSegments) ?? target.title);
      finish(id, target.title, rowsToShow);
    } catch (err) {
      toast.error((err as Error).message || t("errors.couldNotSave"));
      setBusy(false);
    }
  };

  return (
    <View style={styles.padded}>
      {summarySheet}
      <View style={styles.rowBetween}>
        <BackLink onPress={leave} />
        <LogMenu onLeave={leave} onDiscard={discard} canDiscard={draftHasContent(draft)} disabled={recording || busy} />
      </View>
      <PageHeader title={t("logPage.free")} />
      <View>
        <View style={[styles.card, wide && styles.paddedWide]}>
          <Grid columns={wide ? 2 : 1} gap={16}>
            <View style={styles.stack2}>
              <Label textStyle={styles.xsMediumForeground}>{t("logPage.dateLabel")}</Label>
              <DateField aria-label={t("logPage.dateLabel")} value={date} min={minDate} max={todayKey} onChange={(value) => update({ date: value })} />
            </View>
            {(subjects?.length ?? 0) > 1 && (<LabelRow style={styles.stack2} textStyle={styles.xsMedium}>
                {t("common.subject")}
                <SubjectSelect subjects={subjects} value={subjId} onChange={(subjectId) => update({ subjectId, itemId: undefined, helpSegmentId: undefined })} />
              </LabelRow>)}
            <LabelRow style={styles.stack2} textStyle={styles.xsMedium}>
              {t("logPage.itemOptional")}
              <Select value={itemId === undefined ? "__none" : String(itemId)} onValueChange={(value) => update({ itemId: value === "__none" ? undefined : Number(value), helpSegmentId: undefined })}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent>
                <SelectItem value="__none">{t("common.none")}</SelectItem>
                {pieces?.map((i) => <SelectItem key={i.id} value={String(i.id)}>{i.title}</SelectItem>)}
              </SelectContent></Select>
            </LabelRow>
            {!itemId && (<LabelRow style={styles.stack2} textStyle={styles.xsMedium}>
                {t("logPage.titleLabel")}
                <Input value={title} maxLength={160} placeholder={t("logPage.free")} onChangeText={(value) => update({ title: value })} onSubmit={() => void save()} />
              </LabelRow>)}
          </Grid>

          <View style={styles.ruled}>
            <SubtaskCards marks={marks} onChange={(marks) => update({ marks })} sections={itemSegments?.map((s) => ({ id: s.id, label: s.label }))} seed={(id) => withHistory(syncPlan([], itemSegments?.filter(s => s.id === id) ?? [], item))[0]} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={showTempo} showErrors={attempted} />
          </View>

          <View style={styles.ruled}><ClipDrafts clips={clips} onChange={(clips) => update({ clips })} sections={itemSegments?.map((s) => ({ id: s.id, label: s.label })) ?? []} onRecordingChange={setRecording} /></View>

          <SessionBlock draft={draft} update={update} itemTitle={item?.title} itemId={itemId} />
          <FormErrors errors={attempted ? errors : []} style={styles.spaced} />
          <Footer busy={busy} recording={recording} onSave={() => void save()} />
        </View>
        <View style={styles.spaced2}><DraftNotice storageFailed={storageFailed} hasContent={draftHasContent(draft)} /></View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  save: { flex: 1 },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  row: { minHeight: 44, paddingHorizontal: 0, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  columnWide: { maxWidth: 768 },
  padded: { paddingBottom: 128 },
  rowBetween: { marginBottom: 16, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  stack: { marginTop: -12, marginBottom: 20, gap: 4 },
  baseSemibold: { fontWeight: "600", ...sizes.base },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  row2: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 6, alignSelf: "flex-start" },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], opacity: 0.7, flexShrink: 1 },
  card: { maxWidth: 768, borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft },
  paddedWide: { padding: 24 },
  ruled: { marginTop: 24, borderTopWidth: 1, borderColor: colors.border, paddingTop: 24 },
  spaced: { marginTop: 24 },
  spaced2: { marginTop: 16 },
  stack2: { gap: 6 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  xsMedium: { fontWeight: "500", ...sizes.xs },
});
