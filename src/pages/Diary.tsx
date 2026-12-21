import { useEffect, useMemo, useState } from "react";
import { useActiveTasks, useAssignments, useLibrary, useSegments, useSessions, useStudyRoutines, useSubjects, useTask } from "@/presentation/hooks/useEntities";
import { assignmentsToPlan } from "@/presentation/utils/assignments";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import type { Task } from "@/domain/entities/task";
import type { Profile } from "@/domain/entities/profile";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import type { Subject } from "@/domain/entities/common";
import { covers, latestMarks, members } from "@/domain/logic/plan";
import type { NoteVal, SegmentMark, Tempo } from "@/domain/entities/common";
import { meanConfidence, meanRating, tempoAttainment } from "@/domain/logic/sessionMetrics";
import { tasksService, sessionsService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { today, dayKey, formatDate, now, addDays, parseDayKey } from "@/lib/date";
import { slotForDate } from "@/lib/recurrence";
import { computeStreakFromSessions } from "@/lib/domain/streak";
import { sortDiaryTasks, type DiaryTaskOrder } from "@/lib/domain/taskOrder";
import { planTempoLabel, sessionLabel } from "@/lib/format";
import { subjectColorCss } from "@/lib/subjectColors";
import { CompleteIcon, PlayIcon, CarryOverIcon, ResetIcon, HideIcon, ArrowRightIcon, SessionIcon, MetronomeIcon } from "@/lib/icons";
import { Link, useNavigate, useOutletContext, useSearchParams } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/EmptyState";
import { PracticeMode } from "@/components/diary/PracticeMode";
import { Tuner } from "@/components/diary/Tuner";
import { HeartMeter, StarMeter } from "@/components/shared/StarMeter";
import { SkipBadge } from "@/components/diary/SkipBadge";
import { MethodsHint } from "@/components/diary/MethodsHint";
import { CarryoverBatchActions } from "@/components/diary/CarryoverBatchActions";
import { Checkbox } from "@/components/ui/checkbox";
import { TeacherAnswersSheet } from "@/components/library/TeacherAnswersSheet";
import { Check, ClipboardList, CheckSquare, MessageSquareQuote, Pencil, Trash2, AudioLines } from "lucide-react";
import { SessionFAB } from "@/components/diary/SessionFAB";
import { CompletionBar } from "@/components/diary/CompletionBar";
import { WeekStrip } from "@/components/diary/WeekStrip";
import { LessonExtraActions } from "@/components/lessons/LessonExtraActions";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { PageHeader } from "@/components/shared/PageHeader";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";

import { Pager } from "@/components/shared/Pager";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { pickQuote } from "@/lib/quotes";
import { liveLessonPath } from "@/lib/liveLesson";
import { useLiveLesson } from "@/presentation/hooks/useLiveLesson";
import { cn } from "@/lib/utils";
import { isNative } from "@/lib/platform";
import { toast } from "sonner";
import { useOnChange } from "@/hooks/useOnChange";

const memoizeBy = <K extends object, V>(compute: (key: K) => V) => {
  const cache = new WeakMap<K, V>();
  return (key: K) => { let value = cache.get(key); if (!value) cache.set(key, value = compute(key)); return value; };
};


/** Round tool buttons on the phone rail: a 32px disc with a 44px hit area, in px so large text does not stretch the rail (the size variant's 48px minimum is lifted); square again from 700px. */
const RAIL_BUTTON = "relative h-11 w-11 max-[699px]:h-[32px] max-[699px]:w-[32px] max-[699px]:rounded-full max-[699px]:min-h-0 max-[699px]:min-w-0 max-[699px]:[&_svg]:h-4 max-[699px]:[&_svg]:w-4 max-[699px]:before:absolute max-[699px]:before:inset-[-6px] max-[699px]:before:content-['']";

interface Progress { attained?: number; confidence?: number; relaxation?: number }

export default function Diary() {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const { profile } = useOutletContext<{ profile: Profile }>();
  const todayKey = today();
  const [params, setParams] = useSearchParams();
  const dateParam = params.get("date");
  const date = dateParam && /^\d{4}-\d{2}-\d{2}$/.test(dateParam) ? dateParam : todayKey;
  const isToday = date === todayKey;
  const selectDay = (d: string) => setParams(d === todayKey ? {} : { date: d }, { replace: true });

  const diary = usePresentationRead("tasks.diaryDate", [date]);
  const { tasks, sessionsByTask } = diary ?? { tasks: undefined, sessionsByTask: {} };
  const skipAlerts = usePresentationRead("tasks.skipAlerts", [date]);
  const methodHints = usePresentationRead("tasks.methodHints", [date]);
  // Same rule as the nav badge and Lessons: homework whose tasks were all deleted is pending again.
  const pendingCount = assignmentsToPlan(useAssignments(), useActiveTasks()).length;

  const studyRoutines = useStudyRoutines();
  const subjects = useSubjects();
  const subjectMap = useMemo(() => {
    const map = new Map<number, Subject>();
    for (const s of subjects ?? []) {
      if (s.id !== undefined) map.set(s.id, s);
    }
    return map;
  }, [subjects]);

  const routineNames = useMemo(() => {
    const map = new Map<number, string>();
    for (const r of studyRoutines ?? []) {
      if (r.id !== undefined && r.name) map.set(r.id, r.name);
    }
    return map;
  }, [studyRoutines]);

  // Today's lessons from recurrences (with the matching slot for the day)
  const recurrences = usePresentationRead("recurrences.active");
  const todayLessons = useMemo(() => {
    const out: { rec: LessonRecurrence; slot: ReturnType<typeof slotForDate> }[] = [];
    for (const r of recurrences ?? []) {
      const slot = slotForDate(r, todayKey);
      if (slot) out.push({ rec: r, slot });
    }
    return out;
  }, [recurrences, todayKey]);


  // All-time sessions for streak calculation
  const allSessions = useSessions();
  const { streak, best: bestStreak } = useMemo(() => computeStreakFromSessions(allSessions ?? []), [allSessions]);
  // Sessions logged without a task have no row of their own: list them so a free session never vanishes from its day.
  const freeSessions = useMemo(() => (allSessions ?? []).filter((s) => s.date === date && s.taskId === undefined), [allSessions, date]);

  const carryoverDays = profile?.carryoverDays ?? 2;
  const carryoverFrom = useMemo(() => {
    const d = new Date(now());
    d.setDate(d.getDate() - carryoverDays);
    return dayKey(d);
  }, [carryoverDays]);

  const carryoverTasksRaw = usePresentationRead("tasks.carryover", [carryoverFrom, todayKey]);
  const carryoverTasks = useMemo(() => carryoverTasksRaw ? carryoverTasksRaw.toSorted((a, b) => b.date.localeCompare(a.date)) : carryoverTasksRaw, [carryoverTasksRaw]);

  const [practiceTask, setPracticeTask] = useState<Task | null>(null);
  const [tunerOpen, setTunerOpen] = useState(false);
  // `/?practice=ID` reopens practice mode, e.g. from the log page it led to.
  const requested = useTask(Number(params.get("practice")) || undefined);
  useOnChange([requested], () => { if (requested) setPracticeTask(requested); });
  useEffect(() => {
    if (requested) setParams((p) => { p.delete("practice"); return p; }, { replace: true });
  }, [requested, setParams]);
  const [answersFor, setAnswersFor] = useState<{ itemId: number; title: string } | null>(null);
  const answeredItemIds = usePresentationRead("helpRequests.answeredItemIds") ?? new Set<number>();
  const [confirmUncomplete, setConfirmUncomplete] = useState<Task | null>(null);
  const [carryPage, setCarryPage] = useState(0);
  const [selectedCarryIds, setSelectedCarryIds] = useState<number[]>([]);
  const [ignoredPage, setIgnoredPage] = useState(0);
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | null>(null);
  const [taskOrder, setTaskOrder] = useState<DiaryTaskOrder>("routine");
  const [completed, setCompleted] = useState<{ task: Task; viaKeyboard: boolean } | null>(null);
  const [selecting, setSelecting] = useState(false);
  const [pickedIds, setPickedIds] = useState<number[]>([]);
  const [confirmBulkDelete, setConfirmBulkDelete] = useState(false);
  const [bulkBusy, setBulkBusy] = useState(false);
  const CARRY_PAGE_SIZE = 4;
  const IGNORED_PAGE_SIZE = 5;

  const ignoredTasks = usePresentationRead("tasks.ignored", [carryoverFrom, todayKey]);

  const doneCount = tasks?.filter((x) => x.done).length ?? 0;
  const totalCount = tasks?.length ?? 0;
  const allDone = totalCount > 0 && doneCount === totalCount;

  // Subject filter options: only subjects present in today's tasks
  const subjectFilterOptions = useMemo(() => {
    if (!tasks || !subjects) return [];
    const idSet = new Set(tasks.map((t) => t.subjectId));
    return (subjects ?? []).filter((s) => s.id !== undefined && idSet.has(s.id));
  }, [tasks, subjects]);

  const filteredTasks = useMemo(() => {
    if (!tasks) return tasks;
    if (selectedSubjectId === null) return tasks;
    return tasks.filter((t) => t.subjectId === selectedSubjectId);
  }, [tasks, selectedSubjectId]);

  const taskGroups = useMemo(() => {
    const groups: { subjectId: number; items: Task[] }[] = [];
    for (const task of sortDiaryTasks(filteredTasks ?? [], studyRoutines ?? [], taskOrder, lang)) {
      const previous = groups.at(-1);
      if (previous?.subjectId === task.subjectId) previous.items.push(task);
      else groups.push({ subjectId: task.subjectId, items: [task] });
    }
    return groups;
  }, [filteredTasks, studyRoutines, taskOrder, lang]);

  const emptyQuote = useMemo(() => pickQuote(undefined, lang), [lang]);
  const heroQuote = useMemo(() => pickQuote(undefined, lang, todayKey), [lang, todayKey]);
  const showHeroQuote = profile?.hideHeroQuote !== true;

  const libraryItems = useLibrary(), allSegments = useSegments();
  // Progress of a task = latest result per subtask over the whole history of its material (or of the task itself, if free-form),
  // measured against the section's goal tempo, else the material's, else the target saved with the result.
  // Sorting the history is the costly part and renders are frequent at launch: compute once per task until sessions, library or sections change.
  // Last known progress of the day's cards: stars and hearts show at the first paint while the whole history is still loading.
  const savedProgress = useMemo(() => { try { const saved = JSON.parse(localStorage.getItem("diary-progress") ?? "null"); return saved?.date === date ? saved.byTask as Record<number, Progress> : {}; } catch { return {}; } }, [date]);
  const progressOf = useMemo(() => {
    const computeProgress = (task: Task): Progress => {
      const history = (allSessions ?? []).filter((s) => (task.itemId !== undefined ? s.itemId === task.itemId : s.taskId === task.id));
      // A whole-piece entry covers every section; a group covers each of its members.
      const inPlan = (m: SegmentMark) => !task.plan.length || task.plan.some((e) => !members(e).length || members(m).some((id) => covers(e, id)));
      const item = libraryItems?.find((i) => i.id === task.itemId);
      const goalOf = (g?: { targetBpm?: number; noteVal?: NoteVal }): Tempo | undefined => g?.targetBpm !== undefined && g.noteVal !== undefined ? { bpm: g.targetBpm, noteVal: g.noteVal } : undefined;
      const goal = (m: SegmentMark) => goalOf(allSegments?.find((x) => x.id === m.segmentId)) ?? goalOf(item);
      return {
        attained: tempoAttainment([...latestMarks(history).values()].filter(inPlan), goal),
        confidence: meanConfidence([...latestMarks(history, (m) => m.confidence !== undefined).values()].filter(inPlan)),
        relaxation: meanRating([...latestMarks(history, (m) => m.relaxation !== undefined).values()].filter(inPlan), "relaxation"),
      };
    };
    return memoizeBy((task: Task) => (allSessions === undefined && savedProgress[task.id!]) || computeProgress(task));
  }, [allSessions, libraryItems, allSegments, savedProgress]);
  useEffect(() => {
    if (!allSessions || !tasks) return;
    try { localStorage.setItem("diary-progress", JSON.stringify({ date, byTask: Object.fromEntries(tasks.map((task) => [task.id, progressOf(task)])) })); } catch { /* storage full or blocked */ }
  }, [allSessions, tasks, progressOf, date]);

  const dot = (s?: Subject, decorative = false) => (
    <span
      className="inline-block h-2.5 w-2.5 shrink-0 rounded-full"
      style={{ backgroundColor: subjectColorCss(s?.color, s?.type, s?.customColor) }}
      {...(decorative ? { "aria-hidden": true } : { title: s?.name, role: "img", "aria-label": s?.name })}
    />
  );

  // One-tap completion marks the task done; results are logged separately and never invented.
  const complete = async (task: Task, viaKeyboard = false) => {
    try {
      await tasksService.toggleDone(task.id!, true);
      setCompleted({ task, viaKeyboard });
    } catch {
      toast.error(t("rate.failed"));
    }
  };
  const reopen = async (task: Task) => {
    const logged = (sessionsByTask[task.id!] ?? []).some((s) => s.date === task.date);
    if (logged) return setConfirmUncomplete(task);
    await tasksService.toggleDone(task.id!, false);
    toast(t("toast.taskReopened"));
  };
  const undoComplete = async () => {
    if (!completed?.task.id) return;
    const { task } = completed;
    setCompleted(null);
    await tasksService.toggleDone(task.id!, false);
    toast(t("toast.taskReopened"));
  };
  const picked = (filteredTasks ?? []).filter((x) => x.id !== undefined && pickedIds.includes(x.id));
  const tomorrow = dayKey(addDays(parseDayKey(todayKey), 1));
  const runBulk = async (action: (items: Task[]) => Promise<void>, messageKey: string) => {
    if (bulkBusy || !picked.length) return;
    const count = picked.length;
    setBulkBusy(true);
    try {
      await action(picked);
      toast.success(t(messageKey, { count }));
      setPickedIds([]);
    } catch {
      toast.error(t("diary.batchError"));
    } finally {
      setBulkBusy(false);
    }
  };
  const togglePicked = (id: number, on: boolean) => setPickedIds((prev) => (on ? [...prev.filter((v) => v !== id), id] : prev.filter((v) => v !== id)));
  const stopSelecting = () => { setSelecting(false); setPickedIds([]); };

  return (
    <div className="pb-24">

      <PageHeader
        title={isToday ? t("diary.hello", { name: profile?.name ?? "Musician" }) : t("diary.dayTasks")}
        actions={<>
          {(tasks?.length !== 0 || allSessions?.length !== 0) && <SessionFAB className="leading-tight max-[699px]:min-w-0 max-[699px]:flex-1 max-[699px]:px-3" />}
          <Button asChild variant="outline" size="icon" className="h-12 w-12" title={t("practice.metronome")}><Link to="/metronome" aria-label={t("practice.metronome")}><MetronomeIcon aria-hidden /></Link></Button>
          <Button variant="outline" size="icon" className="h-12 w-12" title={t("tuner.title")} aria-label={t("tuner.title")} onClick={() => setTunerOpen(true)}><AudioLines aria-hidden /></Button>
        </>}
      />
      {todayLessons.length > 0 && (
        <div className="mb-6 space-y-4">
          {todayLessons.map(({ rec, slot }) => (
            <LessonTodayBanner key={`${rec.id}-${slot?.dayOfWeek}-${slot?.startTime}`} rec={rec} slot={slot} subjects={subjects ?? []} t={t} />
          ))}
        </div>
      )}
      <div className="-mt-3 mb-6">
        <WeekStrip date={date} onSelect={selectDay} />
      </div>

      <div className="grid gap-8 min-[1151px]:grid-cols-[minmax(0,1fr)_300px]">
        <div className="min-w-0 space-y-6">
          {isToday && isNative() && allSessions?.length === 1 && profile?.reminderEnabled === false && (
            <Button variant="outline" asChild><Link to="/profile#settings-preferences">{t("diary.setupReminder")}</Link></Button>
          )}
          {pendingCount > 0 && (
            <Link to="/lessons/assignments" className="flex items-center gap-3 rounded-lg bg-warning-subtle px-3 py-3 text-sm font-medium text-warning hover:underline underline-offset-4">
              <ClipboardList className="h-4 w-4 shrink-0" />
              <span className="min-w-0 flex-1 tabular-nums">{t("diary.homework", { count: pendingCount })}</span>
              <ArrowRightIcon className="h-4 w-4 shrink-0" />
            </Link>
          )}

          {allDone && tasks && tasks.length > 0 && (
            <EndOfDaySummary count={tasks.length} t={t} navigate={navigate} />
          )}

          <section>
            {(() => {
              const lead = <>
                {!!totalCount && <span className="tabular-nums">{t("diary.doneSummary", { done: doneCount, total: totalCount })}</span>}
                {!isToday && <Button size="sm" variant="ghost" className="max-sm:min-h-11" onClick={() => selectDay(todayKey)}>{t("diary.backToToday")}</Button>}
                {!!totalCount && (
                  <Button size="sm" variant="ghost" className="ml-auto max-sm:min-h-11" aria-pressed={selecting} onClick={() => (selecting ? stopSelecting() : setSelecting(true))}>
                    {selecting ? <Check /> : <CheckSquare />} {selecting ? t("diary.selectDone") : t("common.select")}
                  </Button>
                )}
              </>;
              return (!!totalCount || subjectFilterOptions.length > 1) ? (
                <FilterPanel lead={lead} filters={selectedSubjectId === null ? [] : [{ key: "subject", label: `${t("common.subject")}: ${subjectMap.get(selectedSubjectId)?.name ?? selectedSubjectId}`, onRemove: () => setSelectedSubjectId(null) }]} onReset={() => setSelectedSubjectId(null)} resultCount={filteredTasks?.length}
                  sorting={!!totalCount && <FilterSelect label={t("diary.sortTasks")} value={taskOrder} onChange={setTaskOrder} options={[
                    { value: "routine", label: t("diary.sortRoutine") },
                    { value: "title", label: t("diary.sortTitle") },
                    { value: "created", label: t("diary.sortCreated") },
                  ]} />}>
                  {subjectFilterOptions.length > 1 && <FilterSelect label={t("common.subject")} value={selectedSubjectId === null ? "all" : String(selectedSubjectId)} onChange={value => setSelectedSubjectId(value === "all" ? null : Number(value))} options={[
                    { value: "all", label: `${t("diary.allSubjects")} (${tasks?.length ?? 0})` },
                    ...subjectFilterOptions.map(s => ({ value: String(s.id), label: `${s.name} (${tasks?.filter(task => task.subjectId === s.id).length ?? 0})` })),
                  ]} />}
                </FilterPanel>
              ) : !isToday && <div className="mb-2 flex items-center text-[0.8125rem] text-muted-foreground">{lead}</div>;
            })()}
            {!!totalCount && <progress value={doneCount} max={totalCount} className="mb-3 block h-1.5 w-full appearance-none overflow-hidden rounded-full border-0 bg-secondary [&::-webkit-progress-bar]:bg-secondary [&::-webkit-progress-value]:bg-success [&::-moz-progress-bar]:bg-success" aria-label={t("diary.doneSummary", { done: doneCount, total: totalCount })} />}

            {tasks === undefined ? (
              <div className="space-y-2">
                <div className="paper-skeleton h-20" />
                <div className="paper-skeleton h-20" />
              </div>
            ) : !tasks?.length ? (
              allSessions?.length === 0 ? (
                <EmptyState
                  title={t("diary.firstTitle")}
                  hint={t("diary.firstHint")}
                  cta={{ label: t("diary.logSession"), icon: SessionIcon, onClick: () => navigate("/log") }}
                  secondary={{ label: t("diary.beginTask"), onClick: () => navigate("/tasks/new", { state: { date } }) }}
                />
              ) : (
                <EmptyState
                  hint={t("diary.empty")}
                  quote={showHeroQuote ? undefined : emptyQuote}
                  cta={{ label: t("diary.beginTask"), onClick: () => navigate("/tasks/new", { state: { date } }) }}
                />
              )
            ) : !filteredTasks?.length ? (
              <p className="py-6 text-center text-sm text-muted-foreground">{t("common.noResults")}</p>
            ) : (
              <div className="space-y-6">
                {taskGroups.map(({ subjectId, items }, groupIndex) => {
                  const groupSubject = subjectMap.get(subjectId);
                  const completed = items.filter((task) => task.done).length;
                  return (
                    <section key={`${subjectId}-${groupIndex}`} aria-label={groupSubject?.name ?? t("diary.otherSubject")}>
                      <div className="mb-1 flex items-center justify-between gap-3">
                        <h2 className="flex min-w-0 items-center gap-2 font-serif text-xl font-semibold">
                          {dot(groupSubject, true)}
                          <span className="wrap-break-word">{groupSubject?.name ?? t("diary.otherSubject")}</span>
                        </h2>
                        {taskGroups.length > 1 && <span className="shrink-0 text-xs tabular-nums text-muted-foreground">{t("diary.groupProgress", { done: completed, total: items.length })}</span>}
                      </div>
                      <ul className="divide-y divide-border">
                        {items.map((task) => {
                          const sess = (task.id && sessionsByTask[task.id]) || [];
                          const last = sess[sess.length - 1];
                          const { attained, confidence, relaxation } = progressOf(task);
                          return (
                            <li key={task.id} className="grid grid-cols-[32px_minmax(0,1fr)] items-start gap-x-3 py-3 min-[700px]:py-4 min-[700px]:grid-cols-[1.5rem_minmax(0,1fr)_auto] min-[700px]:gap-y-1">
                              {/* Phones: one rail left of the text holds start / done / log (done tasks: done / edit / log); desktop keeps the buttons on the right. */}
                              <div className="flex flex-col items-center gap-[12px] min-[700px]:contents">
                              {selecting ? (
                                <Checkbox
                                  className="my-[6px] h-5 w-5 min-[700px]:mt-1"
                                  checked={task.id !== undefined && pickedIds.includes(task.id)}
                                  aria-label={t("diary.selectTask", { title: task.title })}
                                  onCheckedChange={(on) => task.id !== undefined && togglePicked(task.id, on === true)}
                                />
                              ) : (
                                <button
                                  type="button"
                                  aria-label={task.done ? t("diary.markNotDone") : t("tasks.markDone")}
                                  title={task.done ? t("diary.markNotDone") : t("tasks.markDone")}
                                  // detail 0: activated from the keyboard, so the completion bar takes focus.
                                  onClick={(e) => void (task.done ? reopen(task) : complete(task, e.detail === 0))}
                                  className={cn(
                                    "relative grid h-[32px] w-[32px] shrink-0 max-[699px]:order-2 before:absolute before:inset-[-6px] before:content-[''] place-items-center rounded-full border-2 transition-colors min-[700px]:mt-0.5 min-[700px]:h-6 min-[700px]:w-6 min-[700px]:before:-inset-2.5",
                                    task.done ? "border-success bg-success" : "border-muted-foreground hover:border-primary",
                                  )}
                                >
                                  {task.done && <CompleteIcon className="h-3.5 w-3.5 text-success-foreground" strokeWidth={3} />}
                                </button>
                              )}
                              {!selecting && (
                                <div className="max-[699px]:contents min-[700px]:col-start-3 min-[700px]:row-start-1 min-[700px]:-my-2.5 min-[700px]:flex min-[700px]:gap-1">
                                {!task.done && <Button variant="outline" size="icon" className={cn(RAIL_BUTTON, "max-[699px]:order-1 max-[699px]:border-transparent max-[699px]:bg-primary max-[699px]:text-primary-foreground max-[699px]:hover:bg-primary/90")} onClick={() => setPracticeTask(task)} aria-label={`${t("diary.startPractice")}: ${task.title}`} title={t("diary.start")}>
                                  <PlayIcon />
                                </Button>}
                                {task.done && last && <Button asChild variant="ghost" size="icon" className={cn(RAIL_BUTTON, "max-[699px]:order-3 max-[699px]:bg-secondary")}>
                                  <Link to={`/sessions/${last.id}`} aria-label={`${t("common.edit")}: ${task.title}`} title={t("common.edit")}><Pencil /></Link>
                                </Button>}
                                <Button asChild variant="ghost" size="icon" className={cn(RAIL_BUTTON, "max-[699px]:order-4 max-[699px]:bg-secondary")}>
                                  <Link to={`/log?task=${task.id}`} aria-label={`${t("diary.logResults")}: ${task.title}`} title={t("diary.logResults")}><SessionIcon /></Link>
                                </Button>
                                </div>
                              )}
                              </div>

                              <div className="flex min-w-0 flex-col gap-1 min-[700px]:grid min-[700px]:grid-cols-[minmax(0,1fr)_minmax(7rem,.45fr)] min-[700px]:gap-x-4 min-[700px]:gap-y-2 min-[700px]:[&>*:nth-child(n+3)]:col-span-full">
                                <div className={cn("text-left text-base font-medium leading-snug wrap-break-word", task.done && "text-muted-foreground line-through")}>
                                  {task.title}
                                </div>
                                {task.studyRoutineId && routineNames.get(task.studyRoutineId) && (
                                  <div className="text-xs text-muted-foreground">{t("diary.routine")}: {routineNames.get(task.studyRoutineId)}</div>
                                )}
                                {(attained !== undefined || confidence !== undefined || relaxation !== undefined) && (
                                  <div className="flex items-center gap-2">
                                    {attained !== undefined && (
                                      <progress value={Math.min(attained, 1)} max={1} aria-label={t("diary.tempoReached", { pct: Math.round(attained * 100) })}
                                        className={cn("block h-1 min-w-0 max-w-24 flex-1 appearance-none overflow-hidden rounded-full border-0 bg-secondary [&::-webkit-progress-bar]:bg-secondary",
                                          attained > 1 ? "[&::-webkit-progress-value]:bg-info [&::-moz-progress-bar]:bg-info" : attained === 1 ? "[&::-webkit-progress-value]:bg-success [&::-moz-progress-bar]:bg-success" : "[&::-webkit-progress-value]:bg-primary [&::-moz-progress-bar]:bg-primary")} />
                                    )}
                                    <span className="ml-auto flex items-center gap-2">
                                      {confidence !== undefined && <StarMeter value={confidence} label={t("diary.confidenceAvg", { value: confidence.toFixed(1) })} />}
                                      {relaxation !== undefined && <HeartMeter value={relaxation} label={t("diary.relaxationAvg", { value: relaxation.toFixed(1) })} />}
                                    </span>
                                  </div>
                                )}
                                {!task.done && skipAlerts?.[task.id!] && <SkipBadge alert={skipAlerts[task.id!]} levels={skipAlerts[task.id!].levels ?? profile.skipLevels} />}
                                <MethodsHint task={task} hints={methodHints?.[task.id!]} />
                                {task.itemId && answeredItemIds.has(task.itemId) && (
                                  <button
                                    onClick={() => setAnswersFor({ itemId: task.itemId!, title: task.title })}
                                    className="flex min-h-11 w-fit items-center gap-1.5 text-xs font-medium text-primary hover:underline underline-offset-4"
                                  >
                                    <MessageSquareQuote className="h-3.5 w-3.5" />
                                    {t("teacherAnswers.openLabel")}
                                  </button>
                                )}
                              </div>

                            </li>
                          );
                        })}
                      </ul>
                    </section>
                  );
                })}
              </div>
            )}
          </section>

          {!!freeSessions.length && (
            <section>
              <SectionHeader title={t("diary.freeSessions")} />
              <ul className="divide-y divide-border">
                {freeSessions.map((s) => (
                  <li key={s.id}>
                    <Link to={`/sessions/${s.id}`} className="flex min-h-11 items-center justify-between gap-3 py-3 hover:underline underline-offset-4">
                      <span className="min-w-0 wrap-break-word text-sm font-medium">{s.snapshot?.taskTitle ?? t("logPage.free")}</span>
                      {sessionLabel(s.marks) && <span className="shrink-0 text-xs tabular-nums text-primary">{sessionLabel(s.marks)}</span>}
                    </Link>
                  </li>
                ))}
              </ul>
            </section>
          )}

          {isToday && !!carryoverTasks?.length && (
            <section>
              <SectionHeader
                title={t("diary.unfinished")}
                action={<span className="text-xs tabular-nums text-muted-foreground">{t("diary.fromLastDays", { count: carryoverDays })}</span>}
              />
              {carryoverTasks.length > 1 && <CarryoverBatchActions tasks={carryoverTasks} todayKey={todayKey} selectedIds={selectedCarryIds} onSelectionChange={setSelectedCarryIds} />}
              {(() => {
                const totalPages = Math.max(1, Math.ceil(carryoverTasks.length / CARRY_PAGE_SIZE));
                const page = Math.min(carryPage, totalPages - 1);
                const slice = carryoverTasks.slice(page * CARRY_PAGE_SIZE, page * CARRY_PAGE_SIZE + CARRY_PAGE_SIZE);
                return (
                  <>
                    <ul className="divide-y divide-border">
                      {slice.map((task) => {
                        const subject = subjectMap.get(task.subjectId);
                        return (
                          <li key={task.id} className="flex items-center gap-3 py-3 min-[700px]:py-3.5">
                            <Checkbox
                              checked={task.id !== undefined && selectedCarryIds.includes(task.id)}
                              aria-label={t("diary.selectTask", { title: task.title })}
                              onCheckedChange={(checked) => {
                                const id = task.id;
                                if (id === undefined) return;
                                setSelectedCarryIds((previous) => (checked ? [...previous.filter((value) => value !== id), id] : previous.filter((value) => value !== id)));
                              }}
                            />
                            <div className="min-w-0 flex-1">
                              <div className="wrap-break-word text-sm font-medium">{task.title}</div>
                              <div className="mt-0.5 flex flex-wrap items-center gap-x-3 text-xs text-muted-foreground tabular-nums">
                                {dot(subject)}
                                <span>{formatDate(task.date, lang, "short", true)}</span>
                                {planTempoLabel(task.plan) && <span>{planTempoLabel(task.plan)}</span>}
                              </div>
                            </div>
                            <Button
                              size="sm"
                              variant="outline"
                              className="min-h-11 sm:min-h-0"
                              aria-label={t("diary.moveToToday")}
                              onClick={async () => {
                                if (!task.id) return;
                                await tasksService.carryOver(task, todayKey);
                                toast.success(t("toast.movedToToday"));
                              }}
                            >
                              <CarryOverIcon /> {t("common.today")}
                            </Button>
                            <Button
                              size="icon"
                              variant="ghost"
                              className="h-11 w-11"
                              aria-label={t("common.ignore")}
                              onClick={async () => {
                                if (!task.id) return;
                                await tasksService.skip(task.id);
                                toast(t("toast.ignored"));
                              }}
                            >
                              <HideIcon />
                            </Button>
                          </li>
                        );
                      })}
                    </ul>
                    <Pager page={page} totalPages={totalPages} onChange={setCarryPage} />
                  </>
                );
              })()}
            </section>
          )}

          {isToday && !!ignoredTasks?.length &&
            (() => {
              const totalPages = Math.max(1, Math.ceil(ignoredTasks.length / IGNORED_PAGE_SIZE));
              const page = Math.min(ignoredPage, totalPages - 1);
              const slice = ignoredTasks.slice(page * IGNORED_PAGE_SIZE, page * IGNORED_PAGE_SIZE + IGNORED_PAGE_SIZE);
              return (
                <details className="group border-t border-border pt-4">
                  <summary className="flex min-h-11 cursor-pointer list-none items-center gap-2 text-sm text-muted-foreground">
                    <HideIcon className="h-4 w-4" /> {t("diary.ignored", { count: ignoredTasks.length })}
                  </summary>
                  <ul className="mt-3 divide-y divide-border">
                    {slice.map((task) => (
                      <li key={task.id} className="flex items-center gap-3 py-3">
                        <div className="min-w-0 flex-1">
                          <div className="wrap-break-word text-sm font-medium">{task.title}</div>
                          <div className="text-xs tabular-nums text-muted-foreground">
                            {formatDate(task.date, lang, "short", true)}
                            {planTempoLabel(task.plan) && <> · {planTempoLabel(task.plan)}</>}
                          </div>
                        </div>
                        <Button
                          size="sm"
                          className="max-sm:min-h-11"
                          aria-label={t("diary.unignore")}
                          onClick={async () => {
                            if (!task.id) return;
                            await tasksService.unskip(task.id);
                            toast.success(t("toast.restored"));
                          }}
                        >
                          <ResetIcon /> {t("diary.unignore")}
                        </Button>
                      </li>
                    ))}
                  </ul>
                  <Pager page={page} totalPages={totalPages} onChange={setIgnoredPage} />
                </details>
              );
            })()}
        </div>

        <aside className="min-w-0 space-y-6 min-[901px]:space-y-8">
          {streak > 0 && (
            <section>
              <h2 className="mb-1 font-sans text-sm font-medium text-muted-foreground">{t("diary.continuity")}</h2>
              <p className="flex items-baseline gap-2">
                <strong className="font-numeric text-xl font-semibold tabular-nums">{t("common.daysShort", { count: streak })}</strong>
                {bestStreak > streak && <span className="text-xs text-muted-foreground">· {t("diary.bestStreak", { count: bestStreak })}</span>}
              </p>
              <Link to="/analytics" className="mt-2 inline-flex items-center gap-1.5 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
                {t("nav.progress")} <ArrowRightIcon className="h-3.5 w-3.5" />
              </Link>
            </section>
          )}

          {showHeroQuote && (
            <figure className="border-t border-border pt-5">
              <p className="font-serif text-xl italic leading-snug text-foreground/80">«{heroQuote.text}»</p>
              <figcaption className="mt-1.5 text-xs text-muted-foreground">{heroQuote.author}</figcaption>
            </figure>
          )}
        </aside>
      </div>

      {completed && (
        <CompletionBar
          key={completed.task.id}
          task={completed.task}
          focusUndo={completed.viaKeyboard}
          onClose={() => setCompleted(null)}
          onUndo={() => void undoComplete()}
          onLog={() => { const id = completed.task.id; setCompleted(null); navigate(`/log?task=${id}`); }}
        />
      )}

      {selecting && (
        <FloatingActions
          role="toolbar"
          aria-label={t("diary.selectionBar")}
          className="max-w-[760px] flex-wrap justify-between gap-x-4 gap-y-2 px-3.5 py-2.5 [&_button]:max-sm:min-h-11"
        >
          <span className="text-sm"><strong className="font-numeric font-semibold tabular-nums">{t("diary.selectedCount", { count: picked.length })}</strong></span>
          <span className="flex gap-1">
            <Button size="sm" variant="ghost" onClick={() => setPickedIds((filteredTasks ?? []).flatMap((x) => (x.id === undefined ? [] : [x.id])))}>{t("common.all")}</Button>
            <Button size="sm" variant="ghost" onClick={() => setPickedIds([])}>{t("common.none")}</Button>
          </span>
          <span className="flex flex-wrap gap-1.5">
            <Button size="sm" disabled={bulkBusy || !picked.length} onClick={() => runBulk(async (items) => { await tasksService.bulkSetDone(items.filter((x) => !x.done).flatMap((x) => (x.id === undefined ? [] : [x.id])), true); }, "toast.tasksBulkDone")}>
              <Check />{t("diary.bulkComplete")}
            </Button>
            <Button size="sm" variant="outline" disabled={bulkBusy || !picked.length} onClick={() => runBulk(async (items) => { for (const x of items) if (!x.done) await tasksService.update(x.id!, { date: tomorrow }); }, "diary.bulkMoved")}>
              <CarryOverIcon />{t("diary.bulkTomorrow")}
            </Button>
            <Button size="sm" variant="outline" disabled={bulkBusy || !picked.length} onClick={() => runBulk(async (items) => { for (const x of items) await tasksService.skip(x.id!); }, "toast.ignored")}>
              <HideIcon />{t("diary.bulkArchive")}
            </Button>
            <Button size="sm" variant="outline" className="text-destructive hover:text-destructive" disabled={bulkBusy || !picked.length} onClick={() => setConfirmBulkDelete(true)}>
              <Trash2 />{t("common.delete")}
            </Button>
          </span>
        </FloatingActions>
      )}

      {practiceTask && (
        <PracticeMode
          task={practiceTask}
          onClose={() => setPracticeTask(null)}
          onFinish={({ marks, clips, durationMs }) => {
            navigate(`/log?task=${practiceTask.id}&from=practice`, { state: { prefill: { marks, clips, durationMs } } });
            setPracticeTask(null);
          }}
          onShowAnswers={
            practiceTask.itemId && answeredItemIds.has(practiceTask.itemId)
              ? () => setAnswersFor({ itemId: practiceTask.itemId!, title: practiceTask.title })
              : undefined
          }
        />
      )}
      {tunerOpen && <Tuner onClose={() => setTunerOpen(false)} />}
      {answersFor && (
        <TeacherAnswersSheet
          open={answersFor !== null}
          onOpenChange={(o) => { if (!o) setAnswersFor(null); }}
          itemId={answersFor.itemId}
          itemTitle={answersFor.title}
        />
      )}
      <ConfirmDialog open={confirmBulkDelete} onOpenChange={setConfirmBulkDelete} title={t("diary.bulkDeleteTitle")} description={t("diary.bulkDeleteDesc")}
        onConfirm={() => runBulk(async (items) => { await tasksService.bulkRemove(items.map((x) => x.id!)); }, "diary.bulkRemoved")} />
      <ConfirmDialog open={confirmUncomplete !== null} onOpenChange={(o) => { if (!o) setConfirmUncomplete(null); }} title={t("dialog.markNotDone")} description={t("dialog.markNotDoneDesc")} confirmLabel={t("dialog.reopen")}
        onConfirm={async () => {
          if (confirmUncomplete?.id === undefined) return;
          await sessionsService.deleteByTask(confirmUncomplete.id);
          toast.success(t("toast.taskReopened"));
        }} />
    </div>
  );
}

// ─── Sub-components ──────────────────────────────────────────────────────────

function LessonTodayBanner({
  rec,
  slot,
  subjects,
  t,
}: {
  rec: LessonRecurrence;
  slot?: ReturnType<typeof slotForDate>;
  subjects: Subject[];
  t: (k: string, v?: Record<string, string | number>) => string;
}) {
  const subject = subjects.find((s) => s.id === rec.subjectId);
  // Resume only this slot's lesson; any other lesson in progress is reached through the shell's chip.
  const path = liveLessonPath({ recurrenceId: rec.id, date: today() });
  const resume = useLiveLesson() === path;
  return (
    <div className="rounded-lg bg-info-subtle p-4 shadow-soft sm:p-6">
      <h2 className="font-sans text-sm font-semibold text-info">
        {rec.teacher ? t("diary.lessonTodayWith", { teacher: rec.teacher }) : t("diary.lessonToday")}
      </h2>
      {(subject || slot) && (
        <p className="mt-1 wrap-break-word text-sm text-info">
          {subject?.name}{subject && slot ? " · " : ""}{slot ? slot.startTime : ""}
        </p>
      )}
      <Button asChild className="mt-3 min-h-11">
        <Link to={path}>
          {t(resume ? "lessonLive.resume" : "lessonLive.title")} <ArrowRightIcon className="h-3.5 w-3.5" />
        </Link>
      </Button>
      <LessonExtraActions subjectId={rec.subjectId} />
    </div>
  );
}

function EndOfDaySummary({
  count,
  t,
  navigate,
}: {
  count: number;
  t: (k: string, v?: Record<string, string | number>) => string;
  navigate: ReturnType<typeof useNavigate>;
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-2 rounded-lg bg-success-subtle px-4 py-3">
      <p className="flex items-center gap-2 text-sm font-medium text-success">
        <SessionIcon className="h-5 w-5 shrink-0" />
        {t("toast.tasksBulkDone", { count })}
      </p>
      <Button size="sm" variant="ghost" className="text-success max-sm:min-h-11" onClick={() => navigate("/history")}>
        {t("diary.viewHistory")} <ArrowRightIcon className="ml-1 h-3.5 w-3.5" />
      </Button>
    </div>
  );
}
