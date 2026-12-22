import { tempoContextKey, resolveTempoContext } from "@/domain/logic/tempoProgression";
import { confirm } from "@/ui/app";
import { focusById } from "@/ui/focus";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useEffect, useMemo, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useSearchParams } from "@/ui/router";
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
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { EmptyState } from "@/components/shared/EmptyState";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { PageHeader } from "@/components/shared/PageHeader";
import { FormErrors } from "@/components/shared/StateNotice";
import { ClipDrafts } from "@/components/diary/Recorder";
import { PieceHints } from "@/components/diary/WholePieceHint";
import { nativeSelect } from "@/components/diary/WhenFields";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { useGoBack } from "@/hooks/useGoBack";
import { TeacherAnswersSheet } from "@/components/library/TeacherAnswersSheet";
import { useLatest } from "@/hooks/useLatest";
import { Div, P, Button as HtmlButton, Span, Form, Label as HtmlLabel } from "@/ui/html";

type Prefill = { marks?: SegmentMark[]; notes?: string; clips?: AudioDraft[]; durationMs?: number };
const panel = "max-w-3xl rounded-lg bg-card p-4 shadow-soft sm:p-6";
const section = "mt-6 border-t border-border pt-6";

/** Adaptive routines re-plan after a log; the outcome is reported on its own, so a planning failure never touches the saved session. */
async function refreshRoutine(routineId: number, fromDate: string, t: ReturnType<typeof useI18n>["t"], openPlan: () => void): Promise<void> {
  try {
    if (!await applicationCommands.routines.adapt(routineId, fromDate)) return;
    toast(t("routine.regenerated"), { description: t("routine.regeneratedKept"), action: { label: t("routine.openPlan"), onClick: openPlan } });
  } catch {
    toast.error(t("routine.regenerateFailed"), { action: { label: t("common.retry"), onClick: () => void refreshRoutine(routineId, fromDate, t, openPlan) } });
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
  if (task === undefined) return <Div className="paper-skeleton h-40 w-full" />;
  if (task === null) return <EmptyState title={t("logPage.taskNotFound")} />;
  return <TaskSessionForm key={task.id} task={task} prefill={prefill} />;
}

/** After a failed save, bring the first unanswered required rating into view and focus, so the musician sees which section. */
function focusFirstInvalid() {
  requestAnimationFrame(() => focusById("invalid-rating"));
}


function BackLink({ onClick, to = "/", label }: { onClick?: () => void; to?: string; label?: string }) {
  const { t } = useI18n();
  return (
    <Link to={to} onClick={onClick ? (event) => { event.preventDefault(); onClick(); } : undefined} className="inline-flex min-h-11 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
      <ChevronLeft className="h-4 w-4" />{label ?? t("nav.today")}
    </Link>
  );
}

/** One way to finish: save. Leaving for later and discarding live in the menu beside the back link. */
function Footer({ busy, recording }: { busy: boolean; recording: boolean }) {
  const { t } = useI18n();
  return (
    <FloatingActions className="min-[700px]:max-w-3xl [&>button]:h-auto [&>button]:min-h-11 [&>button]:flex-1 [&>button]:whitespace-normal">
      <Button type="submit" disabled={recording || busy}>{busy ? t("logPage.saving") : t("session.saveSession")}</Button>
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
    toast.success(t("toast.sessionLogged"), { description: title, action: { label: t("toast.openSession"), onClick: () => navigate("/sessions/" + id) } });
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

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    setAttempted(true);
    if (errors.length) return focusFirstInvalid();
    if (recording || submission.submitting || !task.id) return;
    const logged = marks;
    const rowsToShow = sessionSummary(logged, history ?? [], earlierSessions ?? [], (m) => entryLabel(m, sections) ?? task.title);
    const ok = await submission.submit({ input: { date: task.date, notes, durationMs, improved, nextFocus, marks: logged, helpText: needHelp ? helpText.trim() : undefined, helpSegmentId, clips } });
    if (!ok) return void toast.error(submission.error ?? t("errors.couldNotSave"));
    if (task.studyRoutineId) void refreshRoutine(task.studyRoutineId, task.date, t, () => navigate("/tasks?tab=routines"));
    clear();
    dropLegacyMarks(task.id);
    finish(savedId.current!, task.title, rowsToShow);
  };

  return (
    <Div className="pb-32">
      {summarySheet}
      <Div className="mb-4 flex items-center justify-between gap-2">
        <BackLink onClick={fromPractice ? () => navigate(practiceUrl) : leave} to={fromPractice ? practiceUrl : "/"} label={fromPractice ? t("practice.practiceMode") : undefined} />
        <LogMenu onLeave={leave} onDiscard={discard} canDiscard={draftHasContent(draft)} disabled={recording || submission.submitting} />
      </Div>
      <PageHeader title={t("logPage.title")}  />
      <Div className="-mt-3 mb-5 space-y-1">
        <P className="wrap-break-word text-base font-semibold">{task.title}</P>
        {item && item.title !== task.title && <P className="wrap-break-word text-sm text-muted-foreground">{item.title}</P>}
        {task.executionNotes && <P className="whitespace-pre-wrap text-sm text-muted-foreground">{task.executionNotes}</P>}
      </Div>
      <Div>
        {task.itemId && answeredCount > 0 && (
          <HtmlButton type="button" onClick={() => setShowAnswers(true)} className="mb-4 inline-flex min-h-11 items-center gap-1.5 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
            <MessageSquareQuote className="h-4 w-4" />{t("teacherAnswers.openLabel")} <Span className="tabular-nums opacity-70">· {answeredCount}</Span>
          </HtmlButton>
        )}
        <Form onSubmit={save} className={`${panel} min-w-0`}>
          <PieceHints taskId={task.id} />
          <ContextChips task={task} showTempo={showTempo} onRestart={(previous) => changeMarks(restartFrom(marks, previous))} onInitialized={(state, reference) => {
            changeMarks(latestMarks.current.map(mark => {
              const context = resolveTempoContext(task, mark, sections ?? []);
              return context && tempoContextKey(context) === state.contextKey ? { ...mark, targetBpm: state.tempo.bpm, targetNoteVal: state.tempo.noteVal, progression: reference } : mark;
            }));
          }} />
          <SubtaskCards marks={marks} onChange={changeMarks} sections={rows} seed={seed} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={showTempo} showErrors={attempted} />

          <Div className={section}><ClipDrafts clips={clips} onChange={(clips) => update({ clips })} sections={rows} onRecordingChange={setRecording} /></Div>

          <SessionBlock draft={draft} update={update} itemTitle={item?.title} itemId={task.itemId} />
          <FormErrors errors={attempted ? errors : []} className="mt-6" />
          <Footer busy={submission.submitting} recording={recording} />
        </Form>
        <Div className="mt-4"><DraftNotice storageFailed={storageFailed} hasContent={draftHasContent(draft)} /></Div>

      </Div>
      {task.itemId && <TeacherAnswersSheet open={showAnswers} onOpenChange={setShowAnswers} itemId={task.itemId} itemTitle={item?.title ?? task.title} />}
    </Div>
  );
}

// ── Free session ───────────────────────────────────────────────────

function FreeSessionForm() {
  const { t } = useI18n();
  const subjects = useSubjects();
  const todayKey = today();
  const { draft, update, clear, storageFailed, restored } = useSessionDraft("free", { marks: marksFromPlan([]), notes: "", clips: [], needHelp: false, helpText: "", title: "", date: todayKey });
  const { subjectId, itemId, marks, notes, durationMs, improved, nextFocus, clips, needHelp, helpText, helpSegmentId, title = "", date = todayKey } = draft;
  const [attempted, setAttempted] = useState(false);
  const [recording, setRecording] = useState(false);
  const { leave, discard, profile, finish, summarySheet } = useLogActions(clips, storageFailed, clear);
  const [busy, setBusy] = useState(false);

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

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    setAttempted(true);
    if (errors.length) return focusFirstInvalid();
    if (recording || busy || subjId === undefined) return;
    setBusy(true);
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
    <Div className="pb-32">
      {summarySheet}
      <Div className="mb-4 flex items-center justify-between gap-2">
        <BackLink onClick={leave} />
        <LogMenu onLeave={leave} onDiscard={discard} canDiscard={draftHasContent(draft)} disabled={recording || busy} />
      </Div>
      <PageHeader title={t("logPage.free")}  />
      <Div>
        <Form onSubmit={save} className={`${panel} min-w-0`}>
          <Div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Div className="grid gap-1.5">
              <Label className="text-xs font-medium text-foreground">{t("logPage.dateLabel")}</Label>
              <Input type="date" required aria-label={t("logPage.dateLabel")} value={date} min={minDate} max={todayKey} onChange={(e) => update({ date: e.target.value })} />
            </Div>
            {(subjects?.length ?? 0) > 1 && (
              <HtmlLabel className="grid gap-1.5 text-xs font-medium">
                {t("common.subject")}
                <SubjectSelect subjects={subjects} value={subjId} onChange={(subjectId) => update({ subjectId, itemId: undefined, helpSegmentId: undefined })} className={nativeSelect} />
              </HtmlLabel>
            )}
            <HtmlLabel className="grid gap-1.5 text-xs font-medium">
              {t("logPage.itemOptional")}
              <Select value={itemId === undefined ? "__none" : String(itemId)} onValueChange={(value) => update({ itemId: value === "__none" ? undefined : Number(value), helpSegmentId: undefined })} ><SelectTrigger className={nativeSelect}><SelectValue /></SelectTrigger><SelectContent>
                <SelectItem value="__none">{t("common.none")}</SelectItem>
                {pieces?.map((i) => <SelectItem key={i.id} value={String(i.id)}>{i.title}</SelectItem>)}
              </SelectContent></Select>
            </HtmlLabel>
            {!itemId && (
              <HtmlLabel className="grid gap-1.5 text-xs font-medium">
                {t("logPage.titleLabel")}
                <Input value={title} maxLength={160} onChange={(e) => update({ title: e.target.value })} placeholder={t("logPage.free")} />
              </HtmlLabel>
            )}
          </Div>

          <Div className={section}>
            <SubtaskCards marks={marks} onChange={(marks) => update({ marks })} sections={itemSegments?.map((s) => ({ id: s.id, label: s.label }))} seed={(id) => withHistory(syncPlan([], itemSegments?.filter(s => s.id === id) ?? [], item))[0]} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={showTempo} showErrors={attempted} />
          </Div>

          <Div className={section}><ClipDrafts clips={clips} onChange={(clips) => update({ clips })} sections={itemSegments?.map((s) => ({ id: s.id, label: s.label })) ?? []} onRecordingChange={setRecording} /></Div>

          <SessionBlock draft={draft} update={update} itemTitle={item?.title} itemId={itemId} />
          <FormErrors errors={attempted ? errors : []} className="mt-6" />
          <Footer busy={busy} recording={recording} />
        </Form>
        <Div className="mt-4"><DraftNotice storageFailed={storageFailed} hasContent={draftHasContent(draft)} /></Div>
      </Div>
    </Div>
  );
}
