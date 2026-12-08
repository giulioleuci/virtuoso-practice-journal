import { tempoContextKey, resolveTempoContext } from "@/domain/logic/tempoProgression";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useEffect, useMemo, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { ChevronLeft, MessageSquareQuote } from "lucide-react";
import { toast } from "sonner";
import { getSubjectLayers, getSubjectLayerLabel } from "@/lib/domain/subjectLayers";
import type { SegmentMark, Subject } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import { entryKey, entryLabel, syncPlan, emptyEntry, marksFromHistory, marksFromPlan, orderSubtasks, planSegmentIds, restartFrom, scheduledSubtaskOrder } from "@/domain/logic/plan";
import { missingRatings } from "@/domain/logic/sessionMetrics";
import type { AudioDraft } from "@/domain/entities/audio";
import type { SessionLogInput, SessionTarget } from "@/domain/entities/session";
import { applicationCommands, presentationReads } from "@/lib/applicationCommands";
import { addDays, dayKey, parseDayKey, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { flattenErrors, newSessionInputSchema, segmentMarkSchema } from "@/lib/schemas";
import { taskDraftScope, draftHasContent } from "@/lib/sessionDrafts";
import { useSessionDraft } from "@/presentation/hooks/useSessionDraft";
import { SessionDraftActions } from "@/components/diary/SessionDraftActions";
import { routineAdaptivity } from "@/lib/domain/studyRoutineGenerator";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useSessionSubmission } from "@/presentation/hooks/usePresentationControllers";
import { useProfile, useSubjects, useTask, useTechniques } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Switch } from "@/components/ui/switch";
import { Textarea } from "@/components/ui/textarea";
import { EmptyState } from "@/components/shared/EmptyState";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { PageHeader } from "@/components/shared/PageHeader";
import { FormErrors } from "@/components/shared/StateNotice";
import { MarksEditor } from "@/components/diary/MarksEditor";
import { ClipDrafts } from "@/components/diary/Recorder";
import { LastSessionStrip } from "@/components/diary/LastSessionStrip";
import { BpmSuggestion } from "@/components/diary/BpmSuggestion";
import { MergeHint, WholePieceHint } from "@/components/diary/WholePieceHint";
import { nativeSelect } from "@/components/diary/WhenFields";
import { TeacherAnswersSheet } from "@/components/library/TeacherAnswersSheet";
import { QuestionSectionSelect } from "@/components/library/ItemHelpSheet";

type Prefill = { marks?: SegmentMark[]; notes?: string; clips?: AudioDraft[] };
const marksDraftKey = (taskId: number) => `virtuoso-marks-${taskId}`;
const panel = "max-w-3xl rounded-lg bg-card p-4 shadow-soft sm:p-6";
const section = "mt-6 border-t border-border pt-6";

const initialMarks = (task?: Task | null, prefill?: Prefill): SegmentMark[] => {
  if (prefill?.marks) return prefill.marks;
  if (task?.id) {
    try {
      const old = segmentMarkSchema.array().safeParse(JSON.parse(localStorage.getItem(marksDraftKey(task.id)) ?? "null"));
      if (old.success) return old.data as SegmentMark[];
    } catch { /* A corrupt legacy draft must not prevent logging. */ }
  }
  return marksFromPlan(task?.plan ?? []);
};

/** Blocking problems of a new session: something studied, every studied section fully rated, valid fields. */
const markErrors = (notes: string, marks: SegmentMark[], t: ReturnType<typeof useI18n>["t"]) => {
  if (!marks.length) return [t("rating.pickStudied")];
  const unrated = marks.filter((m) => missingRatings(m).length > 0).length;
  if (unrated) return [t("rating.missingSummary", { count: unrated })];
  return flattenErrors(newSessionInputSchema.safeParse({ notes, marks }));
};

/** Marks as stored: tempo and note value only mean something outside theory subjects. */


/** Adaptive routines re-plan after a log; the outcome is reported on its own, so a planning failure never touches the saved session. */
async function refreshRoutine(routineId: number, fromDate: string, t: ReturnType<typeof useI18n>["t"], openPlan: () => void): Promise<void> {
  const routine = await presentationReads.read("routines.one", [routineId]);
  if (!routine || routineAdaptivity(routine) === "uniform") return;
  try {
    await applicationCommands.routines.regenerate(routine, fromDate);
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
  if (task === undefined) return <div className="paper-skeleton h-40 w-full" />;
  if (task === null) return <EmptyState title={t("logPage.taskNotFound")} />;
  return <TaskSessionForm key={task.id} task={task} prefill={prefill} />;
}

/** After a failed save, bring the first unanswered required rating into view and focus, so the musician sees which section. */
function focusFirstInvalid() {
  requestAnimationFrame(() => document.querySelector<HTMLElement>('[role="group"][aria-invalid="true"] button')?.focus());
}

function useGoBack() {
  const navigate = useNavigate();
  return () => (window.history.length > 1 ? navigate(-1) : navigate("/"));
}

function BackLink({ onClick, to = "/", label }: { onClick?: () => void; to?: string; label?: string }) {
  const { t } = useI18n();
  return (
    <Link to={to} onClick={onClick ? (event) => { event.preventDefault(); onClick(); } : undefined} className="mb-4 inline-flex min-h-11 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
      <ChevronLeft className="h-4 w-4" />{label ?? t("nav.today")}
    </Link>
  );
}

function Footer({ onCancel, busy, recording }: { onCancel: () => void; busy: boolean; recording: boolean }) {
  const { t } = useI18n();
  return (
    <FloatingActions className="flex-wrap min-[700px]:max-w-3xl [&>button]:h-auto [&>button]:min-h-11 [&>button]:min-w-0 [&>button]:whitespace-normal">
      <Button type="button" variant="ghost" disabled={busy} onClick={onCancel}>{t("draft.leave")}</Button>
      <Button type="submit" disabled={recording || busy}>{busy ? t("logPage.saving") : t("session.saveSession")}</Button>
    </FloatingActions>
  );
}

function HelpQuestion({ on, onToggle, text, onText, itemTitle, itemId, segmentId, onSegment }: { on: boolean; onToggle: (v: boolean) => void; text: string; onText: (v: string) => void; itemTitle?: string; itemId?: number; segmentId?: number; onSegment: (segmentId: number | undefined) => void }) {
  const { t } = useI18n();
  return (
    <div className={section}>
      <div className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <div className="text-sm font-medium">{t("session.needHelp")}</div>
          <div className="text-xs text-muted-foreground">{t("session.flagLesson")}</div>
        </div>
        <Switch checked={on} onCheckedChange={onToggle} aria-label={t("session.needHelp")} />
      </div>
      {on && (
        <div className="mt-3 space-y-2">
          <Textarea value={text} maxLength={1000} onChange={(e) => onText(e.target.value)} placeholder={t("help.questionPlaceholder")} rows={3} aria-label={t("help.questionPlaceholder")} />
          <QuestionSectionSelect itemId={itemId} value={segmentId} onChange={onSegment} />
          <p className="text-xs text-muted-foreground">{itemTitle ? t("logPage.helpLinked", { title: itemTitle }) : t("logPage.helpNoItem")}</p>
        </div>
      )}
    </div>
  );
}

function useSubjectOptions(subject: Subject | undefined) {
  const { t } = useI18n();
  const techniques = useTechniques();
  const isTheory = subject?.type === "theory";
  const layerOptions = useMemo(
    () => getSubjectLayers(subject).map(l => ({ value: l, label: getSubjectLayerLabel(subject, l, t) })),
    [subject, t],
  );
  const techniqueOptions = useMemo(() => (techniques ?? []).filter((x) => x.subjectId === subject?.id).map((x) => ({ value: x.id, label: x.name })), [techniques, subject]);
  return { isTheory, layerOptions, techniqueOptions };
}

// ── Task session ───────────────────────────────────────────────────

function TaskSessionForm({ task, prefill }: { task: Task; prefill?: Prefill }) {
  const { t, lang } = useI18n();
  const goBack = useGoBack();
  const navigate = useNavigate();
  const savedId = useRef<number>();
  const fromPractice = useSearchParams()[0].get("from") === "practice";
  const practiceUrl = `/?practice=${task.id}`;
  const { draft, update, clear, storageFailed } = useSessionDraft(taskDraftScope(task), { marks: initialMarks(task), notes: "", clips: [], needHelp: false, helpText: "" }, prefill);
  const { marks, notes, clips, needHelp, helpText, helpSegmentId } = draft;
  const latestMarks = useRef(marks); latestMarks.current = marks;
  const changeMarks = (marks: SegmentMark[]) => update({ marks });
  const [attempted, setAttempted] = useState(false);
  const [recording, setRecording] = useState(false);
  const leave = () => { if (!storageFailed || window.confirm(t("draft.leaveWarning"))) goBack(); };
  const discard = async () => {
    try { await applicationCommands.audio.discard(clips.map(c => c.uid)); clear(); localStorage.removeItem(marksDraftKey(task.id!)); goBack(); }
    catch { toast.error(t("errors.couldNotSave")); }
  };
  const [showAnswers, setShowAnswers] = useState(false);
  const subject = usePresentationRead("subjects.one", [task.subjectId]);
  const item = usePresentationRead("library.item", [task.itemId]);
  const sections = usePresentationRead("segments.ids", [planSegmentIds(task.plan)]);
  const answeredCount = usePresentationRead("helpRequests.answeredCount", [task.itemId]) ?? 0;
  const { isTheory, layerOptions, techniqueOptions } = useSubjectOptions(subject);
  // Every planned section keeps a row even if the library segment was deleted; newly ticked rows start from the plan.
  // One row per subtask, keyed by its first section: within a plan every section belongs to one subtask.
  const history = usePresentationRead("sessions.lastMarks", [task.id, task.itemId, planSegmentIds(task.plan), task.date]);
  const rows = orderSubtasks(task.plan, scheduledSubtaskOrder(task), sections, lang, history)
    .flatMap((e) => (e.segmentId === undefined ? [] : [{ id: e.segmentId, label: entryLabel(e, sections) ?? "—" }]));
  const seed = (id: number) => marksFromHistory(task.plan, new Map(history?.map((m) => [entryKey(m), m]))).find((m) => m.segmentId === id) ?? emptyEntry(id);
  const submission = useSessionSubmission(async ({ input }: { input: SessionLogInput }) => { savedId.current = await applicationCommands.sessions.log.execute(task, input); });

  const errors = useMemo(() => {
    const e = markErrors(notes, marks, t);
    if (needHelp && !helpText.trim()) e.push(t("session.helpDescribe"));
    return e;
  }, [marks, notes, needHelp, helpText, t]);

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    setAttempted(true);
    if (errors.length) return focusFirstInvalid();
    if (recording || submission.submitting || !task.id) return;
    const logged = marks;
    const ok = await submission.submit({ input: { date: task.date, notes, marks: logged, helpText: needHelp ? helpText.trim() : undefined, helpSegmentId, clips } });
    if (!ok) return void toast.error(submission.error ?? t("errors.couldNotSave"));
    if (task.studyRoutineId) void refreshRoutine(task.studyRoutineId, task.date, t, () => navigate("/tasks?tab=routines"));
    clear();
    try { localStorage.removeItem(marksDraftKey(task.id)); } catch { /* Session is already saved. */ }
    toast.success(t("toast.sessionLogged"), { description: task.title, action: { label: t("toast.openSession"), onClick: () => navigate(`/sessions/${savedId.current}`) } });
    goBack();
  };

  return (
    <div className="pb-24">
      <BackLink onClick={fromPractice ? () => navigate(practiceUrl) : leave} to={fromPractice ? practiceUrl : "/"} label={fromPractice ? t("practice.practiceMode") : undefined} />
      <PageHeader title={t("logPage.title")}  />
      <div className="-mt-3 mb-5 space-y-1">
        <p className="break-words text-base font-semibold">{task.title}</p>
        {item && item.title !== task.title && <p className="break-words text-sm text-muted-foreground">{item.title}</p>}
        {task.executionNotes && <p className="whitespace-pre-wrap text-sm text-muted-foreground">{task.executionNotes}</p>}
      </div>
      <div>
        {task.itemId && answeredCount > 0 && (
          <button type="button" onClick={() => setShowAnswers(true)} className="mb-4 inline-flex min-h-11 items-center gap-1.5 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
            <MessageSquareQuote className="h-4 w-4" />{t("teacherAnswers.openLabel")} <span className="tabular-nums opacity-70">· {answeredCount}</span>
          </button>
        )}
        <form onSubmit={save} className={`${panel} min-w-0`}>
          {item && item.kind !== "theory" && <>
            <WholePieceHint task={task} item={item} onApplied={(plan) => { if (!draftHasContent(draft)) changeMarks(marksFromPlan(plan)); }} />
            <MergeHint task={task} item={item} onApplied={(plan) => { if (!draftHasContent(draft)) changeMarks(marksFromPlan(plan)); }} />
          </>}
          {(item ? item.kind !== "theory" : !isTheory) && <div className="mb-5"><BpmSuggestion task={task} onInitialized={(state,reference) => {
            changeMarks(latestMarks.current.map(mark => {
              const context = resolveTempoContext(task,mark,sections ?? []);
              return context && tempoContextKey(context) === state.contextKey ? { ...mark,targetBpm: state.tempo.bpm,targetNoteVal: state.tempo.noteVal,progression: reference } : mark;
            }));
          }} /></div>}

          <LastSessionStrip task={task} onRestart={(previous) => changeMarks(restartFrom(marks, previous))} />
          <div className="mt-4"><MarksEditor marks={marks} onChange={changeMarks} sections={rows} seed={seed} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={item ? item.kind !== "theory" : !isTheory} showErrors={attempted} /></div>

          <div className={section}><ClipDrafts clips={clips} onChange={(clips) => update({ clips })} sections={rows} onRecordingChange={setRecording} /></div>

          <div className={`${section} space-y-2`}>
            <Label className="text-xs font-medium text-foreground">{t("session.notes")}</Label>
            <Textarea rows={3} maxLength={2000} aria-label={t("session.notes")} value={notes} onChange={(e) => update({ notes: e.target.value })} placeholder={t("session.notesPlaceholder")} />
          </div>

          <HelpQuestion on={needHelp} onToggle={(needHelp) => update({ needHelp })} text={helpText} onText={(helpText) => update({ helpText })} itemTitle={item?.title} itemId={task.itemId} segmentId={helpSegmentId} onSegment={(helpSegmentId) => update({ helpSegmentId })} />
          <FormErrors errors={attempted ? errors : []} className="mt-6" />
          <Footer onCancel={leave} busy={submission.submitting} recording={recording} />
        </form>
        <div className="mt-4"><SessionDraftActions storageFailed={storageFailed} hasContent={draftHasContent(draft)} onDiscard={discard} disabled={recording || submission.submitting} /></div>

      </div>
      {task.itemId && <TeacherAnswersSheet open={showAnswers} onOpenChange={setShowAnswers} itemId={task.itemId} itemTitle={item?.title ?? task.title} />}
    </div>
  );
}

// ── Free session ───────────────────────────────────────────────────

function FreeSessionForm() {
  const { t } = useI18n();
  const goBack = useGoBack();
  const navigate = useNavigate();
  const subjects = useSubjects();
  const profile = useProfile();
  const todayKey = today();
  const { draft, update, clear, storageFailed, restored } = useSessionDraft("free", { marks: initialMarks(), notes: "", clips: [], needHelp: false, helpText: "", title: "", date: todayKey });
  const { subjectId, itemId, marks, notes, clips, needHelp, helpText, helpSegmentId, title = "", date = todayKey } = draft;
  const [attempted, setAttempted] = useState(false);
  const [recording, setRecording] = useState(false);
  const leave = () => { if (!storageFailed || window.confirm(t("draft.leaveWarning"))) goBack(); };
  const discard = async () => {
    try { await applicationCommands.audio.discard(clips.map(c => c.uid)); clear(); goBack(); }
    catch { toast.error(t("errors.couldNotSave")); }
  };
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
  const withHistory = (plan: ReturnType<typeof syncPlan>) => marksFromHistory(plan, new Map(history?.map((m) => [entryKey(m), m])));
  const { isTheory, layerOptions, techniqueOptions } = useSubjectOptions(subject);
  const minDate = useMemo(() => dayKey(addDays(parseDayKey(todayKey), -(profile?.lateRecoveryDays ?? 3))), [todayKey, profile?.lateRecoveryDays]);

  const errors = useMemo(() => {
    const e = markErrors(notes, marks, t);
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
      const id = await applicationCommands.sessions.log.execute(target, { date, notes, marks: marks, helpText: needHelp && itemId ? helpText.trim() : undefined, helpSegmentId, clips });
      clear();
      toast.success(t("toast.sessionLogged"), { description: target.title, action: { label: t("toast.openSession"), onClick: () => navigate(`/sessions/${id}`) } });
      goBack();
    } catch (err) {
      toast.error((err as Error).message || t("errors.couldNotSave"));
      setBusy(false);
    }
  };

  return (
    <div className="pb-24">
      <BackLink onClick={leave} />
      <PageHeader title={t("logPage.free")}  />
      <div>
        <form onSubmit={save} className={`${panel} min-w-0`}>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div className="grid gap-1.5">
              <Label className="text-xs font-medium text-foreground">{t("logPage.dateLabel")}</Label>
              <Input type="date" required aria-label={t("logPage.dateLabel")} value={date} min={minDate} max={todayKey} onChange={(e) => update({ date: e.target.value })} />
            </div>
            {(subjects?.length ?? 0) > 1 && (
              <label className="grid gap-1.5 text-xs font-medium">
                {t("common.subject")}
                <Select value={String(subjId ?? "")} onValueChange={(value) => update({ subjectId: Number(value), itemId: undefined, helpSegmentId: undefined })} ><SelectTrigger className={nativeSelect}><SelectValue /></SelectTrigger><SelectContent>
                  {subjects?.map((s) => <SelectItem key={s.id} value={String(s.id)}>{s.name}</SelectItem>)}
                </SelectContent></Select>
              </label>
            )}
            <label className="grid gap-1.5 text-xs font-medium">
              {t("logPage.itemOptional")}
              <Select value={itemId === undefined ? "__none" : String(itemId)} onValueChange={(value) => update({ itemId: value === "__none" ? undefined : Number(value), helpSegmentId: undefined })} ><SelectTrigger className={nativeSelect}><SelectValue /></SelectTrigger><SelectContent>
                <SelectItem value="__none">{t("common.none")}</SelectItem>
                {pieces?.map((i) => <SelectItem key={i.id} value={String(i.id)}>{i.title}</SelectItem>)}
              </SelectContent></Select>
            </label>
            {!itemId && (
              <label className="grid gap-1.5 text-xs font-medium">
                {t("logPage.titleLabel")}
                <Input value={title} maxLength={160} onChange={(e) => update({ title: e.target.value })} placeholder={t("logPage.free")} />
              </label>
            )}
          </div>

          <div className={section}>
            <MarksEditor marks={marks} onChange={(marks) => update({ marks })} sections={itemSegments?.map((s) => ({ id: s.id, label: s.label }))} seed={(id) => withHistory(syncPlan([], itemSegments?.filter(s => s.id === id) ?? [], item))[0]} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={item ? item.kind !== "theory" : !isTheory} showErrors={attempted} />
          </div>

          <div className={section}><ClipDrafts clips={clips} onChange={(clips) => update({ clips })} sections={itemSegments?.map((s) => ({ id: s.id, label: s.label })) ?? []} onRecordingChange={setRecording} /></div>

          <div className={`${section} space-y-2`}>
            <Label className="text-xs font-medium text-foreground">{t("session.notes")}</Label>
            <Textarea rows={3} maxLength={2000} aria-label={t("session.notes")} value={notes} onChange={(e) => update({ notes: e.target.value })} placeholder={t("session.notesPlaceholder")} />
          </div>

          <HelpQuestion on={needHelp} onToggle={(needHelp) => update({ needHelp })} text={helpText} onText={(helpText) => update({ helpText })} itemTitle={item?.title} itemId={itemId} segmentId={helpSegmentId} onSegment={(helpSegmentId) => update({ helpSegmentId })} />
          <FormErrors errors={attempted ? errors : []} className="mt-6" />
          <Footer onCancel={leave} busy={busy} recording={recording} />
        </form>
        <div className="mt-4"><SessionDraftActions storageFailed={storageFailed} hasContent={draftHasContent(draft)} onDiscard={discard} disabled={recording || busy} /></div>
      </div>
    </div>
  );
}
