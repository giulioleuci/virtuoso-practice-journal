import { AccessibilityInfo, StyleSheet, View } from "react-native";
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
import { toast } from "@/ui/toast";
import { useOnChange } from "@/hooks/useOnChange";
import { usePagination } from "@/hooks/usePagination";
import { Details, Grid, Press, Rows, Summary, Text, Progress } from "@/ui/elements";
import { alpha, colors, fonts, radius, shadows, sizes, useWide, shared } from "@/ui/theme";

export default function Diary() {
  const wide = useWide();
  const big = useWide(900);
  const huge = useWide(1151);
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
    <View
      style={[styles.box, { backgroundColor: subjectColorCss(s?.color, s?.type, s?.customColor) }]}
      {...(decorative ? { "aria-hidden": true } : { title: s?.name, role: "img", "aria-label": s?.name })} />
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
    <View style={styles.padded}>

      <PageHeader
        title={isToday ? t("diary.hello", { name: profile?.name ?? "Musician" }) : t("diary.dayTasks")}
        actions={<>
          {(tasks?.length !== 0 || sessionCount !== 0) && <SessionFAB style={!wide && styles.boxPhone} />}
          <Button variant="outline" size="icon" to="/metronome" aria-label={t("practice.metronome")}><MetronomeIcon /></Button>
          <Button variant="outline" size="icon" aria-label={t("tuner.title")} onPress={() => setTunerOpen(true)}><AudioLines /></Button>
        </>} />
      {todayLessons.length > 0 && (<View style={styles.stack}>
          {todayLessons.map(({ rec, slot }) => (
            <LessonTodayBanner key={`${rec.id}-${slot?.dayOfWeek}-${slot?.startTime}`} rec={rec} slot={slot} subjects={subjects ?? []} t={t} />
          ))}
        </View>)}
      <View style={[styles.spaced, wide && styles.spacedWide]}>
        <WeekStrip date={date} onSelect={selectDay} />
      </View>

      <Grid columns={huge ? [{ fr: 1 }, 300] : 1} gap={32} align="flex-start">
        <View style={styles.stack3}>
          {isToday && sessionCount === 1 && profile?.reminderEnabled === false && (<Button style={shared.start} variant="outline" to="/profile#settings-preferences">{t("diary.setupReminder")}</Button>)}
          {pendingCount > 0 && (<Link to="/lessons/assignments" style={styles.panelRow} textStyle={styles.smallMediumWarning}>
              <ClipboardList />
              <Text style={styles.numeric}>{t("diary.homework", { count: pendingCount })}</Text>
              <ArrowRightIcon />
            </Link>)}

          {allDone && tasks && tasks.length > 0 && (<EndOfDaySummary count={tasks.length} t={t} navigate={navigate} />)}

          <View>
            {(() => {
              const lead = <>
                {!!totalCount && <Text style={styles.numeric2}>{t("diary.doneSummary", { done: doneCount, total: totalCount })}</Text>}
                {!isToday && <Button size="sm" variant="ghost" onPress={() => selectDay(todayKey)} style={!wide && styles.sizedPhone}>{t("diary.backToToday")}</Button>}
                {!!totalCount && (<Button size="sm" variant="ghost" aria-pressed={selecting} onPress={() => (selecting ? stopSelecting() : setSelecting(true))} style={[styles.spaced2, !wide && styles.sizedPhone]}>
                    {selecting ? <Check /> : <CheckSquare />} {selecting ? t("diary.selectDone") : t("common.select")}
                  </Button>)}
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
              ) : !isToday && <View style={styles.row}>{lead}</View>;
            })()}
            {!!totalCount && <Progress value={doneCount} max={totalCount} color={colors.success} aria-label={t("diary.doneSummary", { done: doneCount, total: totalCount })} style={styles.panel} />}

            {tasks === undefined ? (<View style={styles.stack4}>
                <View style={styles.panel2} />
                <View style={styles.panel2} />
              </View>) : !tasks?.length ? (sessionCount === 0 ? (<EmptyState
                  title={t("diary.firstTitle")}
                  hint={t("diary.firstHint")}
                  cta={{ label: t("diary.logSession"), icon: SessionIcon, onPress: () => navigate("/log") }}
                  secondary={{ label: t("diary.beginTask"), onPress: () => navigate("/tasks/new", { state: { date } }) }} />) : (<EmptyState
                  hint={t("diary.empty")}
                  quote={showHeroQuote ? undefined : emptyQuote}
                  cta={{ label: t("diary.beginTask"), onPress: () => navigate("/tasks/new", { state: { date } }) }} />)) : !filteredTasks?.length ? (<Text style={styles.smallMuted}>{t("common.noResults")}</Text>) : (<View style={styles.stack3}>
                {taskGroups.map(({ subjectId, items }, groupIndex) => {
                  const groupSubject = subjectMap.get(subjectId);
                  const completed = items.filter((task) => task.done).length;
                  return (
                    <View key={`${subjectId}-${groupIndex}`}>
                      <View style={styles.rowBetween}>
                        <View style={styles.row2} role="heading" aria-level={2}>
                          {dot(groupSubject, true)}
                          <Text style={styles.serifDisplaySemibold}>{groupSubject?.name ?? t("diary.otherSubject")}</Text>
                        </View>
                        {taskGroups.length > 1 && <Text style={styles.numericXsMuted}>{t("diary.groupProgress", { done: completed, total: items.length })}</Text>}
                      </View>
                      <Rows role="list">
                        {items.map((task) => {
                          const sess = (task.id && sessionsByTask[task.id]) || [];
                          const last = sess[sess.length - 1];
                          const { attained, confidence, relaxation } = progress[task.id!] ?? {};
                          const start = !selecting && !task.done && <Button variant="outline" size="icon" onPress={() => setPracticeTask(task)} aria-label={`${t("diary.startPractice")}: ${task.title}`} style={!wide && styles.panelPhone} hitSlop={7} textStyle={!wide && styles.primaryForegroundPhone}>
                                  <PlayIcon />
                                </Button>;
                          const tick = selecting ? (
                                <Checkbox
                                  checked={task.id !== undefined && pickedIds.includes(task.id)}
                                  aria-label={t("diary.selectTask", { title: task.title })}
                                  onCheckedChange={(on) => task.id !== undefined && togglePicked(task.id, on === true)} style={[styles.box2, wide && styles.spacedWide2]} />
                          ) : (
                                <Press
                                  aria-label={task.done ? t("diary.markNotDone") : t("tasks.markDone")}
                                  // With a screen reader on, the completion bar takes focus.
                                  onPress={() => void (task.done ? reopen(task) : AccessibilityInfo.isScreenReaderEnabled().then((reader) => complete(task, reader)))}
                                  style={[styles.bordered, wide && styles.boxWide, task.done ? styles.panel3 : styles.box3]} hitSlop={8}>
                                  {task.done && <CompleteIcon size={14} color={colors.primaryForeground} />}
                                </Press>
                          );
                          const tools = !selecting && <>
                                {task.done && last && <Button variant="ghost" size="icon" to={`/sessions/${last.id}`} aria-label={`${t("common.edit")}: ${task.title}`} style={!wide && styles.panelPhone2} hitSlop={6}><Pencil /></Button>}
                                <Button variant="ghost" size="icon" to={`/log?task=${task.id}`} aria-label={`${t("diary.logResults")}: ${task.title}`} style={!wide && styles.panelPhone2} hitSlop={6}><SessionIcon /></Button>
                          </>;
                          return (
                            <Grid key={task.id} style={[styles.padded2, wide && styles.paddedWide]} columns={wide ? [24, { fr: 1 }, "auto"] : [32, { fr: 1 }]} gap={12} align="flex-start" role="listitem">
                              {/* Phones: one rail left of the text holds start / done / log (done tasks: done / edit / log); desktop keeps the buttons on the right. */}
                              {wide ? tick : <View style={styles.rail}>{start}{tick}{tools}</View>}

                              <Grid columns={wide ? [{ fr: 1 }, { fr: 0.45 }] : 1} wholeFrom={2} gap={wide ? 8 : 4}>
                                <Text style={[styles.baseMedium, task.done && styles.muted]}>
                                  {task.title}
                                </Text>
                                {task.studyRoutineId && routineNames.get(task.studyRoutineId) && (<Text style={styles.xsMuted}>{t("diary.routine")}: {routineNames.get(task.studyRoutineId)}</Text>)}
                                {(attained !== undefined || confidence !== undefined || relaxation !== undefined) && (<View style={styles.row3}>
                                    {attained !== undefined && (<Progress value={Math.min(attained, 1)} max={1} color={attained > 1 ? colors.info : attained === 1 ? colors.success : colors.primary} aria-label={t("diary.tempoReached", { pct: Math.round(attained * 100) })} style={styles.panel4} />)}
                                    <View style={styles.row4}>
                                      {confidence !== undefined && <StarMeter value={confidence} label={t("diary.confidenceAvg", { value: confidence.toFixed(1) })} />}
                                      {relaxation !== undefined && <HeartMeter value={relaxation} label={t("diary.relaxationAvg", { value: relaxation.toFixed(1) })} />}
                                    </View>
                                  </View>)}
                                {!task.done && skipAlerts?.[task.id!] && <SkipBadge alert={skipAlerts[task.id!]} levels={skipAlerts[task.id!].levels ?? profile.skipLevels} />}
                                {methodHints?.[task.id!] && <MethodsHint task={task} hints={methodHints[task.id!]} />}
                                {task.itemId && answeredItemIds.has(task.itemId) && (<Press
                                    onPress={() => setAnswersFor({ itemId: task.itemId!, title: task.title })}
                                    style={styles.row5} textStyle={styles.xsMediumPrimary}>
                                    <MessageSquareQuote size={14} />
                                    {t("teacherAnswers.openLabel")}
                                  </Press>)}
                              </Grid>
                              {wide && <View style={styles.rowWide}>{start}{tools}</View>}
                            </Grid>
                          );
                        })}
                      </Rows>
                    </View>
                  );
                })}
              </View>)}
          </View>

          {!!freeSessions.length && (<View>
              <SectionHeader title={t("diary.freeSessions")} />
              <Rows role="list">
                {freeSessions.map((s) => (
                  <View key={s.id} role="listitem">
                    <Link to={`/sessions/${s.id}`} style={styles.rowBetween2}>
                      <Text style={styles.smallMedium}>{s.snapshot?.taskTitle ?? t("logPage.free")}</Text>
                      {sessionLabel(s.marks) && <Text style={styles.numericXsPrimary}>{sessionLabel(s.marks)}</Text>}
                    </Link>
                  </View>
                ))}
              </Rows>
            </View>)}

          {isToday && !!carryoverTasks?.length && (<View>
              <SectionHeader
                title={t("diary.unfinished")}
                action={<Text style={styles.numericXsMuted}>{t("diary.fromLastDays", { count: carryoverDays })}</Text>} />
              {carryoverTasks.length > 1 && <CarryoverBatchActions tasks={carryoverTasks} todayKey={todayKey} selectedIds={selectedCarryIds} onSelectionChange={setSelectedCarryIds} />}
              <Rows role="list">
                {carryPager.pageItems.map((task) => {
                  const subject = subjectMap.get(task.subjectId);
                  return (
                    <View key={task.id} style={[styles.row6, wide && styles.paddedWide2]} role="listitem">
                      <Checkbox
                        checked={task.id !== undefined && selectedCarryIds.includes(task.id)}
                        aria-label={t("diary.selectTask", { title: task.title })}
                        onCheckedChange={(checked) => {
                          const id = task.id;
                          if (id === undefined) return;
                          setSelectedCarryIds((previous) => (checked ? [...previous.filter((value) => value !== id), id] : previous.filter((value) => value !== id)));
                        }} />
                      <View style={styles.grow}>
                        <Text style={styles.smallMedium2}>{task.title}</Text>
                        <View style={styles.rowWrap}>
                          {dot(subject)}
                          <Text style={styles.numericXsMuted2}>{formatDate(task.date, lang, "short", true)}</Text>
                          {planTempoLabel(task.plan) && <Text style={styles.numericXsMuted2}>{planTempoLabel(task.plan)}</Text>}
                        </View>
                      </View>
                      <Button
                        size="sm"
                        variant="outline"
                        aria-label={t("diary.moveToToday")}
                        onPress={async () => {
                          if (!task.id) return;
                          await tasksService.carryOver(task, todayKey);
                          toast.success(t("toast.movedToToday"));
                        }} style={wide && styles.sizedWide}>
                        <CarryOverIcon /> {t("common.today")}
                      </Button>
                      <Button
                        size="icon"
                        variant="ghost"
                        aria-label={t("common.ignore")}
                        onPress={async () => {
                          if (!task.id) return;
                          await tasksService.skip(task.id);
                          toast(t("toast.ignored"));
                        }}>
                        <HideIcon />
                      </Button>
                    </View>
                  );
                })}
              </Rows>
              <Pager page={carryPager.page} totalPages={carryPager.totalPages} onChange={carryPager.setPage} />
            </View>)}

          {isToday && !!ignoredTasks?.length && (<Details style={styles.ruled}>
              <Summary style={styles.row7} marker={false} textStyle={styles.smallMuted2}>
                <HideIcon /> {t("diary.ignored", { count: ignoredTasks.length })}
              </Summary>
              <Rows style={styles.spaced3} role="list">
                {ignoredPager.pageItems.map((task) => (
                  <View key={task.id} style={styles.row6} role="listitem">
                    <View style={styles.grow}>
                      <Text style={styles.smallMedium2}>{task.title}</Text>
                      <Text style={styles.numericXsMuted}>
                        {formatDate(task.date, lang, "short", true)}
                        {planTempoLabel(task.plan) && <> · {planTempoLabel(task.plan)}</>}
                      </Text>
                    </View>
                    <Button
                      size="sm"
                      aria-label={t("diary.unignore")}
                      onPress={async () => {
                        if (!task.id) return;
                        await tasksService.unskip(task.id);
                        toast.success(t("toast.restored"));
                      }} style={!wide && styles.sizedPhone}>
                      <ResetIcon /> {t("diary.unignore")}
                    </Button>
                  </View>
                ))}
              </Rows>
              <Pager page={ignoredPager.page} totalPages={ignoredPager.totalPages} onChange={ignoredPager.setPage} />
            </Details>)}
        </View>

        <View style={[styles.stack3, big && styles.stack2]}>
          {streak > 0 && (<View>
              <Text style={styles.smallMediumMuted} role="heading" aria-level={2}>{t("diary.continuity")}</Text>
              <View style={styles.row8}>
                <Text style={styles.numericDisplaySemibold}>{t("common.daysShort", { count: streak })}</Text>
                {bestStreak > streak && <Text style={styles.xsMuted2}>· {t("diary.bestStreak", { count: bestStreak })}</Text>}
              </View>
              <Link to="/analytics" style={styles.row9} textStyle={styles.smallMediumPrimary}>
                {t("nav.progress")} <ArrowRightIcon size={14} />
              </Link>
            </View>)}

          {showHeroQuote && (<View style={styles.ruled2}>
              <Text style={styles.serifDisplayFaint}>«{heroQuote.text}»</Text>
              <Text style={styles.xsMuted3}>{heroQuote.author}</Text>
            </View>)}
        </View>
      </Grid>

      {completed && (<CompletionBar
          key={completed.task.id}
          task={completed.task}
          focusUndo={completed.viaKeyboard}
          onClose={() => setCompleted(null)}
          onUndo={() => void undoComplete()}
          onLog={() => { const id = completed.task.id; setCompleted(null); navigate(`/log?task=${id}`); }} />)}

      {selecting && (<FloatingActions
          role="toolbar"
          aria-label={t("diary.selectionBar")} style={styles.stack6}>
          <Text style={styles.small}><Text style={styles.numericSemibold}>{t("diary.selectedCount", { count: picked.length })}</Text></Text>
          <View style={styles.row10}>
            <Button size="sm" variant="ghost" onPress={() => setPickedIds((filteredTasks ?? []).flatMap((x) => (x.id === undefined ? [] : [x.id])))}>{t("common.all")}</Button>
            <Button size="sm" variant="ghost" onPress={() => setPickedIds([])}>{t("common.none")}</Button>
          </View>
          <View style={styles.rowWrap2}>
            <Button size="sm" disabled={bulkBusy || !picked.length} onPress={() => runBulk((ids) => tasksService.bulkSetDone(ids, true), pickedOpen, "toast.tasksBulkDone")}>
              <Check />{t("diary.bulkComplete")}
            </Button>
            <Button size="sm" variant="outline" disabled={bulkBusy || !picked.length} onPress={() => runBulk((ids) => tasksService.bulkMove(ids, tomorrow), pickedOpen, "diary.bulkMoved")}>
              <CarryOverIcon />{t("diary.bulkTomorrow")}
            </Button>
            <Button size="sm" variant="outline" disabled={bulkBusy || !picked.length} onPress={() => runBulk(tasksService.bulkSkip, picked, "toast.ignored")}>
              <HideIcon />{t("diary.bulkArchive")}
            </Button>
            <Button size="sm" variant="outline" disabled={bulkBusy || !picked.length} onPress={() => setConfirmBulkDelete(true)} textStyle={styles.destructive}>
              <Trash2 />{t("common.delete")}
            </Button>
          </View>
        </FloatingActions>)}

      {practiceTask && (<PracticeMode
          task={practiceTask}
          onClose={() => setPracticeTask(null)}
          onFinish={({ marks, clips, durationMs }) => {
            navigate(`/log?task=${practiceTask.id}&from=practice`, { state: { prefill: { marks, clips, durationMs } } });
            setPracticeTask(null);
          }}
          onShowAnswers={practiceTask.itemId && answeredItemIds.has(practiceTask.itemId)
              ? () => setAnswersFor({ itemId: practiceTask.itemId!, title: practiceTask.title })
              : undefined} />)}
      {tunerOpen && <Tuner onClose={() => setTunerOpen(false)} />}
      {answersFor && (<TeacherAnswersSheet
          open={answersFor !== null}
          onOpenChange={(o) => { if (!o) setAnswersFor(null); }}
          itemId={answersFor.itemId}
          itemTitle={answersFor.title} />)}
      <ConfirmDialog open={confirmBulkDelete} onOpenChange={setConfirmBulkDelete} title={t("diary.bulkDeleteTitle")} description={t("diary.bulkDeleteDesc")}
        onConfirm={() => runBulk(tasksService.bulkRemove, picked, "diary.bulkRemoved")} />
      <ConfirmDialog open={confirmUncomplete !== null} onOpenChange={(o) => { if (!o) setConfirmUncomplete(null); }} title={t("dialog.markNotDone")} description={t("dialog.markNotDoneDesc")} confirmLabel={t("dialog.reopen")}
        onConfirm={async () => {
          if (confirmUncomplete?.id === undefined) return;
          await sessionsService.deleteByTask(confirmUncomplete.id);
          toast.success(t("toast.taskReopened"));
        }} />
    </View>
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
  const wide = useWide();
  const subject = subjects.find((s) => s.id === rec.subjectId);
  // Resume only this slot's lesson; any other lesson in progress is reached through the shell's chip.
  const path = liveLessonPath({ recurrenceId: rec.id, date: today() });
  const resume = useLiveLesson() === path;
  return (
    <View style={[styles.panel5, wide && styles.paddedWide3]}>
      <Text style={styles.smallSemiboldInfo} role="heading" aria-level={2}>
        {rec.teacher ? t("diary.lessonTodayWith", { teacher: rec.teacher }) : t("diary.lessonToday")}
      </Text>
      {(subject || slot) && (<Text style={styles.smallInfo}>
          {subject?.name}{subject && slot ? " · " : ""}{slot ? slot.startTime : ""}
        </Text>)}
      <Button to={path} style={[shared.start, styles.spaced3]}>
          {t(resume ? "lessonLive.resume" : "lessonLive.title")} <ArrowRightIcon size={14} />
        </Button>
      <LessonExtraActions subjectId={rec.subjectId} />
    </View>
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
  const wide = useWide();
  return (
    <View style={styles.panelRowBetween}>
      <View style={styles.row2}>
        <SessionIcon size={20} color={colors.success} />
        <Text style={styles.smallMediumSuccess}>{t("toast.tasksBulkDone", { count })}</Text>
      </View>
      <Button size="sm" variant="ghost" onPress={() => navigate("/history")} style={!wide && styles.sizedPhone} textStyle={styles.success}>
        {t("diary.viewHistory")} <ArrowRightIcon style={styles.spaced4} size={14} />
      </Button>
    </View>
  );
}

const styles = StyleSheet.create({
  box: { height: 10, width: 10, borderRadius: radius.full },
  padded: { paddingBottom: 96 },
  boxPhone: { flexShrink: 1, paddingHorizontal: 12 },
  stack: { marginBottom: 24, gap: 16 },
  spaced: { marginBottom: 24 },
  spacedWide: { marginTop: -12 },
  stack2: { gap: 32 },
  stack3: { gap: 24 },
  panelRow: { alignItems: "center", borderRadius: radius.lg, backgroundColor: colors.warningSubtle, padding: 12, flexDirection: "row", gap: 12 },
  smallMediumWarning: { fontWeight: "500", color: colors.warning, ...sizes.sm },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], flex: 1 },
  numeric2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  sizedPhone: { minHeight: 44 },
  spaced2: { marginLeft: "auto" },
  row: { marginBottom: 8, alignItems: "center", flexDirection: "row" },
  panel: { marginBottom: 12, height: 6, width: "100%", overflow: "hidden", borderRadius: radius.full, borderWidth: 0, backgroundColor: colors.secondary },
  stack4: { gap: 8 },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 80 },
  smallMuted: { textAlign: "center", color: colors.mutedForeground, ...sizes.sm, paddingVertical: 24 },
  rowBetween: { marginBottom: 4, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  row2: { alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl, flexShrink: 1 },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
  panelPhone: { height: 32, width: 32, borderRadius: radius.full, minHeight: 0, minWidth: 0, borderColor: colors.transparent, backgroundColor: colors.primary },
  primaryForegroundPhone: { color: colors.primaryForeground },
  padded2: { paddingVertical: 12 },
  paddedWide: { paddingVertical: 16 },
  rail: { alignItems: "center", gap: 12 },
  box2: { marginVertical: 6, height: 20, width: 20 },
  spacedWide2: { marginTop: 4 },
  bordered: { height: 32, width: 32, alignItems: "center", justifyContent: "center", borderRadius: radius.full, borderWidth: 2, borderColor: colors.border },
  boxWide: { marginTop: 2, height: 24, width: 24 },
  panel3: { borderColor: colors.success, backgroundColor: colors.success },
  box3: { borderColor: colors.mutedForeground },
  rowWide: { marginVertical: -10, flexDirection: "row", gap: 4 },
  panelPhone2: { height: 32, width: 32, borderRadius: radius.full, minHeight: 0, minWidth: 0, backgroundColor: colors.secondary },
  baseMedium: { textAlign: "left", fontWeight: "500", fontSize: 16, lineHeight: 22 },
  muted: { color: colors.mutedForeground, textDecorationLine: "line-through" },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  row3: { alignItems: "center", flexDirection: "row", gap: 8 },
  panel4: { height: 4, maxWidth: 96, flex: 1, overflow: "hidden", borderRadius: radius.full, borderWidth: 0, backgroundColor: colors.secondary },
  row4: { flexWrap: "wrap", justifyContent: "flex-end", marginLeft: "auto", alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
  row5: { minHeight: 44, alignSelf: "flex-start", alignItems: "center", flexDirection: "row", gap: 6 },
  xsMediumPrimary: { fontWeight: "500", color: colors.primary, ...sizes.xs },
  rowBetween2: { minHeight: 44, alignItems: "center", justifyContent: "space-between", paddingVertical: 12, flexDirection: "row", gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  numericXsPrimary: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.primary, ...sizes.xs },
  row6: { alignItems: "center", paddingVertical: 12, flexDirection: "row", gap: 12 },
  paddedWide2: { paddingVertical: 14 },
  grow: { flex: 1 },
  smallMedium2: { fontWeight: "500", ...sizes.sm },
  rowWrap: { marginTop: 2, flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 12 },
  numericXsMuted2: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
  sizedWide: { minHeight: 0 },
  ruled: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 16 },
  row7: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8 },
  smallMuted2: { color: colors.mutedForeground, ...sizes.sm },
  spaced3: { marginTop: 12 },
  smallMediumMuted: { fontFamily: fonts.sans, fontWeight: "500", color: colors.mutedForeground, ...sizes.sm, marginBottom: 4 },
  row8: { alignItems: "baseline", flexDirection: "row", gap: 8 },
  numericDisplaySemibold: { fontFamily: fonts.numeric, fontWeight: "600", fontVariant: ["tabular-nums"], ...sizes.xl, flexShrink: 1 },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  row9: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 6, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  ruled2: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 20 },
  serifDisplayFaint: { fontFamily: fonts.serif, fontStyle: "italic", color: alpha(colors.foreground, 0.8), fontSize: 20, lineHeight: 27.5 },
  xsMuted3: { color: colors.mutedForeground, ...sizes.xs, marginTop: 6 },
  stack6: { maxWidth: 760, flexWrap: "wrap", paddingHorizontal: 14, paddingVertical: 10, gap: 8 },
  small: { ...sizes.sm },
  numericSemibold: { fontFamily: fonts.numeric, fontWeight: "600", fontVariant: ["tabular-nums"] },
  row10: { flexDirection: "row", gap: 4 },
  rowWrap2: { flexWrap: "wrap", flexDirection: "row", gap: 6 },
  destructive: { color: colors.destructive },
  panel5: { borderRadius: radius.lg, backgroundColor: colors.infoSubtle, padding: 16, boxShadow: shadows.soft },
  paddedWide3: { padding: 24 },
  smallSemiboldInfo: { fontFamily: fonts.sans, fontWeight: "600", color: colors.info, ...sizes.sm },
  smallInfo: { color: colors.info, ...sizes.sm, marginTop: 4 },
  panelRowBetween: { flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", borderRadius: radius.lg, backgroundColor: colors.successSubtle, paddingHorizontal: 16, paddingVertical: 12, flexDirection: "row", columnGap: 16, rowGap: 8 },
  smallMediumSuccess: { fontWeight: "500", color: colors.success, ...sizes.sm, flexShrink: 1 },
  success: { color: colors.success },
  spaced4: { marginLeft: 4 },
});
