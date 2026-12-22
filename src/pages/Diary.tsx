import { AccessibilityInfo, useWindowDimensions } from "react-native";
import { useEffect, useMemo, useState } from "react";
import { useAssignedTasks, useAssignments, useSessionCount, useSessionDays, useSessionsInRange, useStudyRoutines, useTask } from "@/presentation/hooks/useEntities";
import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { assignmentsToPlan } from "@/presentation/utils/assignments";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import type { Task } from "@/domain/entities/task";
import type { Profile } from "@/domain/entities/profile";
import type { LessonRecurrence, LessonScheduleSlot } from "@/domain/entities/lesson";
import type { Subject } from "@/domain/entities/common";
import { tasksService, sessionsService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { today, formatDate, shiftDay } from "@/lib/date";
import { lessonsOn } from "@/lib/recurrence";
import { computeStreakFromSessions } from "@/lib/domain/streak";
import { diaryTaskGroups, type DiaryTaskOrder } from "@/lib/domain/taskOrder";
import { planTempoLabel, sessionLabel } from "@/lib/format";
import { subjectColorCss } from "@/lib/subjectColors";
import { CompleteIcon, PlayIcon, CarryOverIcon, ResetIcon, HideIcon, ArrowRightIcon, SessionIcon, MetronomeIcon } from "@/lib/icons";
import { Link, useNavigate, useOutletContext, useSearchParams } from "@/ui/router";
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
import { Check, ClipboardList, CheckSquare, MessageSquareQuote, Pencil, Trash2, AudioLines } from "@/ui/icons";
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
import { toast } from "@/ui/toast";
import { useOnChange } from "@/hooks/useOnChange";
import { usePagination } from "@/hooks/usePagination";
import { Span, Div, Section, Progress, P, H2, Ul, Li, Button as HtmlButton, Details, Summary, Aside, Strong, Figure, Figcaption } from "@/ui/html";

/** Round tool buttons on the phone rail: a 32px disc with a 44px hit area, in px so large text does not stretch the rail (the size variant's 48px minimum is lifted); square again from 700px. */
const RAIL_BUTTON = "relative h-11 w-11 max-[699px]:h-[32px] max-[699px]:w-[32px] max-[699px]:rounded-full max-[699px]:min-h-0 max-[699px]:min-w-0 max-[699px]:[&_svg]:h-4 max-[699px]:[&_svg]:w-4 max-[699px]:before:absolute max-[699px]:before:inset-[-6px] max-[699px]:before:content-['']";

export default function Diary() {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const wide = useWindowDimensions().width >= 700;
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
  const pendingCount = assignmentsToPlan(useAssignments(), useAssignedTasks()).length;

  const studyRoutines = useStudyRoutines();
  const { subjects, subjectMap } = useSubjectIndex();
  const routineNames = useMemo(() => new Map((studyRoutines ?? []).map((r) => [r.id, r.name])), [studyRoutines]);

  const recurrences = usePresentationRead("recurrences.active");
  const todayLessons = useMemo(() => lessonsOn(recurrences ?? [], todayKey), [recurrences, todayKey]);

  const sessionCount = useSessionCount();
  const practiced = useSessionDays();
  const { streak, best: bestStreak } = useMemo(() => computeStreakFromSessions(practiced ?? []), [practiced]);
  // Sessions logged without a task have no row of their own: list them so a free session never vanishes from its day.
  const freeSessions = (useSessionsInRange(date, date) ?? []).filter((s) => s.taskId === undefined);

  const carryoverDays = profile?.carryoverDays ?? 2;
  const carryoverFrom = shiftDay(todayKey, -carryoverDays);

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
  const [selectedCarryIds, setSelectedCarryIds] = useState<number[]>([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | null>(null);
  const [taskOrder, setTaskOrder] = useState<DiaryTaskOrder>("routine");
  const [completed, setCompleted] = useState<{ task: Task; viaKeyboard: boolean } | null>(null);
  const [selecting, setSelecting] = useState(false);
  const [pickedIds, setPickedIds] = useState<number[]>([]);
  const [confirmBulkDelete, setConfirmBulkDelete] = useState(false);
  const [bulkBusy, setBulkBusy] = useState(false);

  const ignoredTasks = usePresentationRead("tasks.ignored", [carryoverFrom, todayKey]);
  const carryPager = usePagination(carryoverTasks ?? [], 4);
  const ignoredPager = usePagination(ignoredTasks ?? [], 5);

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

  const taskGroups = useMemo(() => diaryTaskGroups(filteredTasks ?? [], studyRoutines ?? [], taskOrder, lang), [filteredTasks, studyRoutines, taskOrder, lang]);

  const emptyQuote = useMemo(() => pickQuote(undefined, lang), [lang]);
  const heroQuote = useMemo(() => pickQuote(undefined, lang, todayKey), [lang, todayKey]);
  const showHeroQuote = profile?.hideHeroQuote !== true;

  const progress = usePresentationRead("tasks.progress", [date]) ?? {};

  const dot = (s?: Subject, decorative = false) => (
    <Span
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
  const pickedOpen = picked.filter((x) => !x.done);
  const tomorrow = shiftDay(todayKey, 1);
  const runBulk = async (action: (ids: number[]) => Promise<unknown>, items: Task[], messageKey: string) => {
    if (bulkBusy || !picked.length) return;
    const count = picked.length;
    setBulkBusy(true);
    try {
      await action(items.map((x) => x.id!));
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
    <Div className="pb-24">

      <PageHeader
        title={isToday ? t("diary.hello", { name: profile?.name ?? "Musician" }) : t("diary.dayTasks")}
        actions={<>
          {(tasks?.length !== 0 || sessionCount !== 0) && <SessionFAB className="leading-tight max-[699px]:min-w-0 max-[699px]:shrink max-[699px]:px-3" />}
          <Button asChild variant="outline" size="icon" className="h-12 w-12" title={t("practice.metronome")}><Link to="/metronome" aria-label={t("practice.metronome")}><MetronomeIcon aria-hidden /></Link></Button>
          <Button variant="outline" size="icon" className="h-12 w-12" title={t("tuner.title")} aria-label={t("tuner.title")} onClick={() => setTunerOpen(true)}><AudioLines aria-hidden /></Button>
        </>}
      />
      {todayLessons.length > 0 && (
        <Div className="mb-6 space-y-4">
          {todayLessons.map(({ rec, slot }) => (
            <LessonTodayBanner key={`${rec.id}-${slot?.dayOfWeek}-${slot?.startTime}`} rec={rec} slot={slot} subjects={subjects ?? []} t={t} />
          ))}
        </Div>
      )}
      <Div className="mb-6 min-[700px]:-mt-3">
        <WeekStrip date={date} onSelect={selectDay} />
      </Div>

      <Div className="grid gap-8 min-[1151px]:grid-cols-[minmax(0,1fr)_300px]">
        <Div className="min-w-0 space-y-6">
          {isToday && sessionCount === 1 && profile?.reminderEnabled === false && (
            <Button variant="outline" asChild><Link to="/profile#settings-preferences">{t("diary.setupReminder")}</Link></Button>
          )}
          {pendingCount > 0 && (
            <Link to="/lessons/assignments" className="flex items-center gap-3 rounded-lg bg-warning-subtle px-3 py-3 text-sm font-medium text-warning hover:underline underline-offset-4">
              <ClipboardList className="h-4 w-4 shrink-0" />
              <Span className="min-w-0 flex-1 tabular-nums">{t("diary.homework", { count: pendingCount })}</Span>
              <ArrowRightIcon className="h-4 w-4 shrink-0" />
            </Link>
          )}

          {allDone && tasks && tasks.length > 0 && (
            <EndOfDaySummary count={tasks.length} t={t} navigate={navigate} />
          )}

          <Section>
            {(() => {
              const lead = <>
                {!!totalCount && <Span className="tabular-nums">{t("diary.doneSummary", { done: doneCount, total: totalCount })}</Span>}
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
              ) : !isToday && <Div className="mb-2 flex items-center text-[0.8125rem] text-muted-foreground">{lead}</Div>;
            })()}
            {!!totalCount && <Progress value={doneCount} max={totalCount} className="mb-3 block h-1.5 w-full appearance-none overflow-hidden rounded-full border-0 bg-secondary [&::-webkit-progress-bar]:bg-secondary [&::-webkit-progress-value]:bg-success [&::-moz-progress-bar]:bg-success" aria-label={t("diary.doneSummary", { done: doneCount, total: totalCount })} />}

            {tasks === undefined ? (
              <Div className="space-y-2">
                <Div className="paper-skeleton h-20" />
                <Div className="paper-skeleton h-20" />
              </Div>
            ) : !tasks?.length ? (
              sessionCount === 0 ? (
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
              <P className="py-6 text-center text-sm text-muted-foreground">{t("common.noResults")}</P>
            ) : (
              <Div className="space-y-6">
                {taskGroups.map(({ subjectId, items }, groupIndex) => {
                  const groupSubject = subjectMap.get(subjectId);
                  const completed = items.filter((task) => task.done).length;
                  return (
                    <Section key={`${subjectId}-${groupIndex}`}>
                      <Div className="mb-1 flex items-center justify-between gap-3">
                        <H2 className="flex min-w-0 items-center gap-2 font-serif text-xl font-semibold">
                          {dot(groupSubject, true)}
                          <Span className="wrap-break-word">{groupSubject?.name ?? t("diary.otherSubject")}</Span>
                        </H2>
                        {taskGroups.length > 1 && <Span className="shrink-0 text-xs tabular-nums text-muted-foreground">{t("diary.groupProgress", { done: completed, total: items.length })}</Span>}
                      </Div>
                      <Ul className="divide-y divide-border">
                        {items.map((task) => {
                          const sess = (task.id && sessionsByTask[task.id]) || [];
                          const last = sess[sess.length - 1];
                          const { attained, confidence, relaxation } = progress[task.id!] ?? {};
                          const start = !selecting && !task.done && <Button variant="outline" size="icon" className={cn(RAIL_BUTTON, "max-[699px]:before:inset-[-7px] max-[699px]:border-transparent max-[699px]:bg-primary max-[699px]:text-primary-foreground max-[699px]:hover:bg-primary/90")} onClick={() => setPracticeTask(task)} aria-label={`${t("diary.startPractice")}: ${task.title}`} title={t("diary.start")}>
                                  <PlayIcon />
                                </Button>;
                          return (
                            <Li key={task.id} className="grid grid-cols-[32px_minmax(0,1fr)] items-start gap-x-3 py-3 min-[700px]:py-4 min-[700px]:grid-cols-[1.5rem_minmax(0,1fr)_auto] min-[700px]:gap-y-1">
                              {/* Phones: one rail left of the text holds start / done / log (done tasks: done / edit / log); desktop keeps the buttons on the right. */}
                              <Div className="flex flex-col items-center gap-[12px] min-[700px]:contents">
                              {!wide && start}
                              {selecting ? (
                                <Checkbox
                                  className="my-[6px] h-5 w-5 min-[700px]:mt-1"
                                  checked={task.id !== undefined && pickedIds.includes(task.id)}
                                  aria-label={t("diary.selectTask", { title: task.title })}
                                  onCheckedChange={(on) => task.id !== undefined && togglePicked(task.id, on === true)}
                                />
                              ) : (
                                <HtmlButton
                                  type="button"
                                  aria-label={task.done ? t("diary.markNotDone") : t("tasks.markDone")}
                                  title={task.done ? t("diary.markNotDone") : t("tasks.markDone")}
                                  // With a screen reader on, the completion bar takes focus.
                                  onClick={() => void (task.done ? reopen(task) : AccessibilityInfo.isScreenReaderEnabled().then((reader) => complete(task, reader)))}
                                  className={cn(
                                    "relative grid h-[32px] w-[32px] shrink-0 before:absolute before:inset-[-8px] before:content-[''] place-items-center rounded-full border-2 transition-colors min-[700px]:mt-0.5 min-[700px]:h-6 min-[700px]:w-6 min-[700px]:before:-inset-3",
                                    task.done ? "border-success bg-success" : "border-muted-foreground hover:border-primary",
                                  )}
                                >
                                  {task.done && <CompleteIcon className="h-3.5 w-3.5 text-success-foreground" strokeWidth={3} />}
                                </HtmlButton>
                              )}
                              {!selecting && (
                                <Div className="max-[699px]:contents min-[700px]:col-start-3 min-[700px]:row-start-1 min-[700px]:-my-2.5 min-[700px]:flex min-[700px]:gap-1">
                                {wide && start}
                                {task.done && last && <Button asChild variant="ghost" size="icon" className={cn(RAIL_BUTTON, "max-[699px]:bg-secondary")}>
                                  <Link to={`/sessions/${last.id}`} aria-label={`${t("common.edit")}: ${task.title}`} title={t("common.edit")}><Pencil /></Link>
                                </Button>}
                                <Button asChild variant="ghost" size="icon" className={cn(RAIL_BUTTON, "max-[699px]:bg-secondary")}>
                                  <Link to={`/log?task=${task.id}`} aria-label={`${t("diary.logResults")}: ${task.title}`} title={t("diary.logResults")}><SessionIcon /></Link>
                                </Button>
                                </Div>
                              )}
                              </Div>

                              <Div className="flex min-w-0 flex-col gap-1 min-[700px]:grid min-[700px]:grid-cols-[minmax(0,1fr)_minmax(7rem,.45fr)] min-[700px]:gap-x-4 min-[700px]:gap-y-2 min-[700px]:[&>*:nth-child(n+3)]:col-span-full">
                                <Div className={cn("text-left text-base font-medium leading-snug wrap-break-word", task.done && "text-muted-foreground line-through")}>
                                  {task.title}
                                </Div>
                                {task.studyRoutineId && routineNames.get(task.studyRoutineId) && (
                                  <Div className="text-xs text-muted-foreground">{t("diary.routine")}: {routineNames.get(task.studyRoutineId)}</Div>
                                )}
                                {(attained !== undefined || confidence !== undefined || relaxation !== undefined) && (
                                  <Div className="flex items-center gap-2">
                                    {attained !== undefined && (
                                      <Progress value={Math.min(attained, 1)} max={1} aria-label={t("diary.tempoReached", { pct: Math.round(attained * 100) })}
                                        className={cn("block h-1 min-w-0 max-w-24 flex-1 appearance-none overflow-hidden rounded-full border-0 bg-secondary [&::-webkit-progress-bar]:bg-secondary",
                                          attained > 1 ? "[&::-webkit-progress-value]:bg-info [&::-moz-progress-bar]:bg-info" : attained === 1 ? "[&::-webkit-progress-value]:bg-success [&::-moz-progress-bar]:bg-success" : "[&::-webkit-progress-value]:bg-primary [&::-moz-progress-bar]:bg-primary")} />
                                    )}
                                    <Span className="ml-auto flex items-center gap-2">
                                      {confidence !== undefined && <StarMeter value={confidence} label={t("diary.confidenceAvg", { value: confidence.toFixed(1) })} />}
                                      {relaxation !== undefined && <HeartMeter value={relaxation} label={t("diary.relaxationAvg", { value: relaxation.toFixed(1) })} />}
                                    </Span>
                                  </Div>
                                )}
                                {!task.done && skipAlerts?.[task.id!] && <SkipBadge alert={skipAlerts[task.id!]} levels={skipAlerts[task.id!].levels ?? profile.skipLevels} />}
                                <MethodsHint task={task} hints={methodHints?.[task.id!]} />
                                {task.itemId && answeredItemIds.has(task.itemId) && (
                                  <HtmlButton
                                    onClick={() => setAnswersFor({ itemId: task.itemId!, title: task.title })}
                                    className="flex min-h-11 w-fit items-center gap-1.5 text-xs font-medium text-primary hover:underline underline-offset-4"
                                  >
                                    <MessageSquareQuote className="h-3.5 w-3.5" />
                                    {t("teacherAnswers.openLabel")}
                                  </HtmlButton>
                                )}
                              </Div>

                            </Li>
                          );
                        })}
                      </Ul>
                    </Section>
                  );
                })}
              </Div>
            )}
          </Section>

          {!!freeSessions.length && (
            <Section>
              <SectionHeader title={t("diary.freeSessions")} />
              <Ul className="divide-y divide-border">
                {freeSessions.map((s) => (
                  <Li key={s.id}>
                    <Link to={`/sessions/${s.id}`} className="flex min-h-11 items-center justify-between gap-3 py-3 hover:underline underline-offset-4">
                      <Span className="min-w-0 wrap-break-word text-sm font-medium">{s.snapshot?.taskTitle ?? t("logPage.free")}</Span>
                      {sessionLabel(s.marks) && <Span className="shrink-0 text-xs tabular-nums text-primary">{sessionLabel(s.marks)}</Span>}
                    </Link>
                  </Li>
                ))}
              </Ul>
            </Section>
          )}

          {isToday && !!carryoverTasks?.length && (
            <Section>
              <SectionHeader
                title={t("diary.unfinished")}
                action={<Span className="text-xs tabular-nums text-muted-foreground">{t("diary.fromLastDays", { count: carryoverDays })}</Span>}
              />
              {carryoverTasks.length > 1 && <CarryoverBatchActions tasks={carryoverTasks} todayKey={todayKey} selectedIds={selectedCarryIds} onSelectionChange={setSelectedCarryIds} />}
              <Ul className="divide-y divide-border">
                {carryPager.pageItems.map((task) => {
                  const subject = subjectMap.get(task.subjectId);
                  return (
                    <Li key={task.id} className="flex items-center gap-3 py-3 min-[700px]:py-3.5">
                      <Checkbox
                        checked={task.id !== undefined && selectedCarryIds.includes(task.id)}
                        aria-label={t("diary.selectTask", { title: task.title })}
                        onCheckedChange={(checked) => {
                          const id = task.id;
                          if (id === undefined) return;
                          setSelectedCarryIds((previous) => (checked ? [...previous.filter((value) => value !== id), id] : previous.filter((value) => value !== id)));
                        }}
                      />
                      <Div className="min-w-0 flex-1">
                        <Div className="wrap-break-word text-sm font-medium">{task.title}</Div>
                        <Div className="mt-0.5 flex flex-wrap items-center gap-x-3 text-xs text-muted-foreground tabular-nums">
                          {dot(subject)}
                          <Span>{formatDate(task.date, lang, "short", true)}</Span>
                          {planTempoLabel(task.plan) && <Span>{planTempoLabel(task.plan)}</Span>}
                        </Div>
                      </Div>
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
                    </Li>
                  );
                })}
              </Ul>
              <Pager page={carryPager.page} totalPages={carryPager.totalPages} onChange={carryPager.setPage} />
            </Section>
          )}

          {isToday && !!ignoredTasks?.length && (
            <Details className="group border-t border-border pt-4">
              <Summary className="flex min-h-11 cursor-pointer list-none items-center gap-2 text-sm text-muted-foreground">
                <HideIcon className="h-4 w-4" /> {t("diary.ignored", { count: ignoredTasks.length })}
              </Summary>
              <Ul className="mt-3 divide-y divide-border">
                {ignoredPager.pageItems.map((task) => (
                  <Li key={task.id} className="flex items-center gap-3 py-3">
                    <Div className="min-w-0 flex-1">
                      <Div className="wrap-break-word text-sm font-medium">{task.title}</Div>
                      <Div className="text-xs tabular-nums text-muted-foreground">
                        {formatDate(task.date, lang, "short", true)}
                        {planTempoLabel(task.plan) && <> · {planTempoLabel(task.plan)}</>}
                      </Div>
                    </Div>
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
                  </Li>
                ))}
              </Ul>
              <Pager page={ignoredPager.page} totalPages={ignoredPager.totalPages} onChange={ignoredPager.setPage} />
            </Details>
          )}
        </Div>

        <Aside className="min-w-0 space-y-6 min-[901px]:space-y-8">
          {streak > 0 && (
            <Section>
              <H2 className="mb-1 font-sans text-sm font-medium text-muted-foreground">{t("diary.continuity")}</H2>
              <P className="flex items-baseline gap-2">
                <Strong className="font-numeric text-xl font-semibold tabular-nums">{t("common.daysShort", { count: streak })}</Strong>
                {bestStreak > streak && <Span className="text-xs text-muted-foreground">· {t("diary.bestStreak", { count: bestStreak })}</Span>}
              </P>
              <Link to="/analytics" className="inline-flex min-h-11 items-center gap-1.5 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
                {t("nav.progress")} <ArrowRightIcon className="h-3.5 w-3.5" />
              </Link>
            </Section>
          )}

          {showHeroQuote && (
            <Figure className="border-t border-border pt-5">
              <P className="font-serif text-xl italic leading-snug text-foreground/80">«{heroQuote.text}»</P>
              <Figcaption className="mt-1.5 text-xs text-muted-foreground">{heroQuote.author}</Figcaption>
            </Figure>
          )}
        </Aside>
      </Div>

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
          <Span className="text-sm"><Strong className="font-numeric font-semibold tabular-nums">{t("diary.selectedCount", { count: picked.length })}</Strong></Span>
          <Span className="flex gap-1">
            <Button size="sm" variant="ghost" onClick={() => setPickedIds((filteredTasks ?? []).flatMap((x) => (x.id === undefined ? [] : [x.id])))}>{t("common.all")}</Button>
            <Button size="sm" variant="ghost" onClick={() => setPickedIds([])}>{t("common.none")}</Button>
          </Span>
          <Span className="flex flex-wrap gap-1.5">
            <Button size="sm" disabled={bulkBusy || !picked.length} onClick={() => runBulk((ids) => tasksService.bulkSetDone(ids, true), pickedOpen, "toast.tasksBulkDone")}>
              <Check />{t("diary.bulkComplete")}
            </Button>
            <Button size="sm" variant="outline" disabled={bulkBusy || !picked.length} onClick={() => runBulk((ids) => tasksService.bulkMove(ids, tomorrow), pickedOpen, "diary.bulkMoved")}>
              <CarryOverIcon />{t("diary.bulkTomorrow")}
            </Button>
            <Button size="sm" variant="outline" disabled={bulkBusy || !picked.length} onClick={() => runBulk(tasksService.bulkSkip, picked, "toast.ignored")}>
              <HideIcon />{t("diary.bulkArchive")}
            </Button>
            <Button size="sm" variant="outline" className="text-destructive hover:text-destructive" disabled={bulkBusy || !picked.length} onClick={() => setConfirmBulkDelete(true)}>
              <Trash2 />{t("common.delete")}
            </Button>
          </Span>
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
        onConfirm={() => runBulk(tasksService.bulkRemove, picked, "diary.bulkRemoved")} />
      <ConfirmDialog open={confirmUncomplete !== null} onOpenChange={(o) => { if (!o) setConfirmUncomplete(null); }} title={t("dialog.markNotDone")} description={t("dialog.markNotDoneDesc")} confirmLabel={t("dialog.reopen")}
        onConfirm={async () => {
          if (confirmUncomplete?.id === undefined) return;
          await sessionsService.deleteByTask(confirmUncomplete.id);
          toast.success(t("toast.taskReopened"));
        }} />
    </Div>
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
  slot?: LessonScheduleSlot;
  subjects: Subject[];
  t: (k: string, v?: Record<string, string | number>) => string;
}) {
  const subject = subjects.find((s) => s.id === rec.subjectId);
  // Resume only this slot's lesson; any other lesson in progress is reached through the shell's chip.
  const path = liveLessonPath({ recurrenceId: rec.id, date: today() });
  const resume = useLiveLesson() === path;
  return (
    <Div className="rounded-lg bg-info-subtle p-4 shadow-soft sm:p-6">
      <H2 className="font-sans text-sm font-semibold text-info">
        {rec.teacher ? t("diary.lessonTodayWith", { teacher: rec.teacher }) : t("diary.lessonToday")}
      </H2>
      {(subject || slot) && (
        <P className="mt-1 wrap-break-word text-sm text-info">
          {subject?.name}{subject && slot ? " · " : ""}{slot ? slot.startTime : ""}
        </P>
      )}
      <Button asChild className="mt-3 min-h-11">
        <Link to={path}>
          {t(resume ? "lessonLive.resume" : "lessonLive.title")} <ArrowRightIcon className="h-3.5 w-3.5" />
        </Link>
      </Button>
      <LessonExtraActions subjectId={rec.subjectId} />
    </Div>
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
    <Div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-2 rounded-lg bg-success-subtle px-4 py-3">
      <P className="flex items-center gap-2 text-sm font-medium text-success">
        <SessionIcon className="h-5 w-5 shrink-0" />
        {t("toast.tasksBulkDone", { count })}
      </P>
      <Button size="sm" variant="ghost" className="text-success max-sm:min-h-11" onClick={() => navigate("/history")}>
        {t("diary.viewHistory")} <ArrowRightIcon className="ml-1 h-3.5 w-3.5" />
      </Button>
    </Div>
  );
}
