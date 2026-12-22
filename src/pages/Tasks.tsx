import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import type { Task } from "@/domain/entities/task";
import type { StudyRoutine } from "@/domain/entities/studyRoutine";
import { useStudyRoutines, useSubjects } from "@/presentation/hooks/useEntities";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useI18n } from "@/lib/i18n";
import { formatDate, today } from "@/lib/date";
import { studyRoutinesService, tasksService } from "@/lib/services";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { Check, MoreVertical, Pencil, Plus, RefreshCw, SearchX, Trash2 } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { applicationCommands } from "@/lib/applicationCommands";
import { ROUTINE_TEMPLATES } from "@/lib/routineTemplates";
import type { RoutineFile } from "@/application/useCases/routineFile";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { WeekdayDots } from "@/components/shared/WeekdayDots";
import { TaskCalendarView } from "@/components/diary/TaskCalendarView";
import { useNavigate, useSearchParams } from "@/ui/router";
import { toast } from "@/ui/toast";
import { ListSkeleton } from "@/components/shared/Loading";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { Pager } from "@/components/shared/Pager";
import { summarizeRecurrence } from "@/components/schedule/recurrenceSummary";
import { firstTempo, seriesRootId } from "@/domain/logic/plan";
import { filterPlan } from "@/lib/domain/listFilters";
import { routineDays } from "@/lib/domain/studyRoutineGenerator";
import { usePagination } from "@/hooks/usePagination";
import { Press, Rows, Text } from "@/ui/elements";
import { colors, fonts, radius, shared, sizes, useWide } from "@/ui/theme";
import { Tab, TabsList } from "@/components/ui/tabs";

const PAGE_SIZE = 8;
type Tab = "tasks" | "series" | "routines" | "calendar";
const TABS: Tab[] = ["tasks", "series", "routines", "calendar"];

export default function Tasks() {
  const wide = useWide();
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const subjects = useSubjects();
  const routines = useStudyRoutines() ?? [];
  const deleteWithUndo = useDeleteWithUndo();

  const [params, setParams] = useSearchParams();
  const tab: Tab = TABS.find((x) => x === params.get("tab")) ?? "tasks";
  const [filter, setFilter] = useState<"all" | "active" | "done">("active");
  const [upcomingOnly, setUpcomingOnly] = useState(true);
  const [subjectFilter, setSubjectFilter] = useState<string>("all");
  const tasks = usePresentationRead("tasks.plan", [tab === "series", tab !== "series" && upcomingOnly ? today() : undefined]);
  const [q, setQ] = useState("");

  const [delRoutineId, setDelRoutineId] = useState<number | null>(null);
  const [regeneratingId, setRegeneratingId] = useState<number | null>(null);
  const [delId, setDelId] = useState<number | null>(null);
  const [delMode, setDelMode] = useState<"one" | "series">("one");

  const filtered = useMemo(
    () => filterPlan(tasks ?? [], { seriesOnly: tab === "series", upcomingOnly, status: filter, subjectId: subjectFilter === "all" ? undefined : Number(subjectFilter), query: q }, today()),
    [tasks, tab, filter, upcomingOnly, subjectFilter, q],
  );

  const { page, setPage, totalPages, pageItems } = usePagination(filtered, PAGE_SIZE);

  const subjectOf = (id: number) => subjects?.find((s) => s.id === id);
  const subjectName = (id: number) => subjectOf(id)?.name ?? "—";
  const delTarget = tasks?.find((task) => task.id === delId);

  const askDelete = async (task: Task) => {
    if (!task.id) return;
    // A series asks "one or all"; a studied task is only archived, and the dialog says its data is kept.
    if (seriesRootId(task) !== undefined || await tasksService.hasSessions(task.id)) {
      setDelId(task.id);
      setDelMode("one");
      return;
    }
    // No sessions, no series → low-risk hard delete: skip dialog, offer undo
    const saved = { ...task };
    await deleteWithUndo({
      remove: () => tasksService.hardDelete(task.id),
      restore: () => tasksService.restore(saved),
      message: t("toast.taskDeleted"),
    });
  };

  const confirmDelete = async () => {
    if (!delTarget) return;
    if (delMode === "series") {
      const seriesId = seriesRootId(delTarget);
      const { soft } = seriesId
        ? await tasksService.removeSeries(seriesId)
        : await tasksService.bulkRemove([delTarget.id]);
      toast.success(soft
        ? t("toast.seriesRemoved", { count: soft })
        : t("toast.seriesDeleted"));
    } else {
      const mode = await tasksService.remove(delTarget.id);
      toast.success(mode === "soft" ? t("toast.taskArchived") : t("toast.taskDeleted"));
    }
  };

  // ── Study routine helpers ──────────────────────────────────────
  const confirmDeleteRoutine = async () => {
    await studyRoutinesService.remove(delRoutineId!);
    toast.success(t("toast.routineDeleted"));
  };

  const handleRegenerate = async (routine: StudyRoutine) => {
    if (!routine.id || regeneratingId != null) return;
    setRegeneratingId(routine.id);
    try {
      await studyRoutinesService.regenerateFromDate(routine, today());
      toast.success(t("toast.routineRegenerated"));
    } finally {
      setRegeneratingId(null);
    }
  };
  const [pendingFile, setPendingFile] = useState<RoutineFile>();
  const [importSubject, setImportSubject] = useState<number>();
  const runImport = async (file: RoutineFile, subjectId: number) => {
    try {
      const result = await applicationCommands.routineFiles.import(file, subjectId, today());
      toast(t("routine.imported", result));
      navigate(`/tasks/routines/edit/${result.routineId}`);
    } catch (error) { toast.error(t(error instanceof Error && error.message === "routine.importEmpty" ? "routine.importEmpty" : "errors.couldNotSave")); }
  };
  const startImport = (file: RoutineFile) => {
    if (!subjects?.length) return void toast.error(t("errors.pickSubject"));
    if (subjects.length === 1) return void runImport(file, subjects[0].id);
    setImportSubject((subjects.find((s) => s.name.trim().toLowerCase() === file.routine.subjectName.trim().toLowerCase()) ?? subjects[0]).id);
    setPendingFile(file);
  };
  const importFromFile = async () => {
    let file: RoutineFile | null;
    try { file = await applicationCommands.routineFiles.pick(); } catch { return void toast.error(t("routine.importInvalid")); }
    if (file) startImport(file);
  };
  const setTab = (next: Tab) => { setParams(next === "tasks" ? {} : { tab: next }, { replace: true }); setPage(0); };

  return (
    <View style={styles.padded}>
      <PageHeader
        title={t("nav.plan")}
        actions={<>
          {tab !== "routines" && <Button variant="outline" to="/tasks/bulk">{t("plan.fromLibrary")}</Button>}
          {tab === "routines" && <DropdownMenu>
            <DropdownMenuTrigger><Button variant="outline">{t("routine.import")}</Button></DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem onPress={() => void importFromFile()}>{t("routine.fromFile")}</DropdownMenuItem>
              <DropdownMenuSeparator />
              {ROUTINE_TEMPLATES.map((template) => <DropdownMenuItem key={template.id} onPress={() => startImport(template.file(t))}>{t(`template.${template.id}`)}</DropdownMenuItem>)}
            </DropdownMenuContent>
          </DropdownMenu>}
          <Button onPress={() => navigate(tab === "routines" ? "/tasks/routines/new" : "/tasks/new")}>
            <Plus /> {tab === "routines" ? t("plan.newRoutine") : t("tasks.newTask")}
          </Button>
        </>} />

      <TabsList aria-label={t("nav.plan")}>
        {TABS.map((id) => (
          <Tab key={id} on={tab === id} onPress={() => setTab(id)}>{t(`plan.tab.${id}`)}</Tab>
        ))}
      </TabsList>

      {tab === "calendar" ? (tasks !== undefined && <TaskCalendarView subjects={subjects ?? []} />) : tab === "routines" ? (routines.length === 0 ? (<EmptyState
            title={t("plan.noRoutines")}
            hint={t("plan.noRoutinesHint")}
            cta={{ label: t("plan.createRoutine"), onPress: () => navigate("/tasks/routines/new") }} />) : (<Rows style={styles.ruled} role="list">
            {routines.map((r) => (
              <View key={r.id} style={[styles.row, wide && styles.paddedWide]} role="listitem">
                <View style={styles.grow}>
                  <Text style={styles.serifBaseMedium} role="heading" aria-level={2}>{r.name ?? subjectName(r.subjectId)}</Text>
                  <View style={styles.rowWrap}>
                    <SubjectDot subject={subjectOf(r.subjectId)} />
                    <Text style={styles.numericXsMuted}>{r.groups.length} {t("studyRoutine.groupsLabel", { count: r.groups.length })}</Text>
                    <WeekdayDots days={routineDays(r.matrix)} lang={lang} />
                  </View>
                </View>
                <Button size="sm" variant="outline" onPress={() => handleRegenerate(r)} disabled={regeneratingId === r.id}>
                  <RefreshCw />
                  <Text style={shared.srOnly}>{t("studyRoutine.regenerate")}</Text>
                </Button>
                <Button size="icon" variant="ghost" aria-label={`${t("common.edit")} ${r.name ?? ""}`} onPress={() => navigate(`/tasks/routines/edit/${r.id}`)}><Pencil /></Button>
                <DropdownMenu>
                  <DropdownMenuTrigger><Button size="icon" variant="ghost" aria-label={t("routine.more", { name: r.name ?? subjectName(r.subjectId) })}><MoreVertical /></Button></DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    <DropdownMenuItem onPress={() => void applicationCommands.routineFiles.export(r.id)}>{t("routine.export")}</DropdownMenuItem>
                    <DropdownMenuItem onPress={() => setDelRoutineId(r.id)} textStyle={styles.destructive}>{t("common.delete")}</DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>
              </View>
            ))}
          </Rows>)) : (<>
          <FilterPanel
            search={{ value: q, onChange: value => { setQ(value); setPage(0); }, placeholder: t("tasks.searchByTitle") }}
            filters={[
              ...(upcomingOnly ? [{ key: "upcoming", label: t("plan.fromToday"), onRemove: () => { setUpcomingOnly(false); setPage(0); } }] : []),
              ...(subjectFilter !== "all" ? [{ key: "subject", label: `${t("common.subject")}: ${subjectName(Number(subjectFilter))}`, onRemove: () => { setSubjectFilter("all"); setPage(0); } }] : []),
              ...(filter !== "all" ? [{ key: "status", label: t(filter === "active" ? "plan.statusOpen" : "common.done"), onRemove: () => { setFilter("all"); setPage(0); } }] : []),
            ]}
            onReset={() => { setQ(""); setSubjectFilter("all"); setFilter("all"); setUpcomingOnly(false); setPage(0); }}
            resultCount={tasks === undefined ? undefined : filtered.length}>
            <FilterSelect label={t("common.subject")} value={subjectFilter} onChange={value => { setSubjectFilter(value); setPage(0); }} options={[{ value: "all", label: t("library.allSubjects") }, ...(subjects ?? []).map(s => ({ value: String(s.id), label: s.name }))]} />
            <FilterSelect label={t("plan.period")} value={upcomingOnly ? "upcoming" : "all"} onChange={value => { setUpcomingOnly(value === "upcoming"); setPage(0); }} options={[{ value: "upcoming", label: t("plan.fromToday") }, { value: "all", label: t("common.all") }]} />
            <FilterSelect label={t("plan.status")} value={filter} onChange={value => { setFilter(value); setPage(0); }} options={[{ value: "all", label: t("common.all") }, { value: "active", label: t("plan.statusOpen") }, { value: "done", label: t("common.done") }]} />
          </FilterPanel>

          {tasks === undefined ? (<ListSkeleton />) : pageItems.length === 0 ? (<EmptyState icon={SearchX} title={t("plan.noMatch")} hint={t("plan.noMatchHint")} />) : (<Rows style={styles.ruled} role="list">
              {pageItems.map((task) => (
                <View key={task.id} style={[styles.row2, wide && styles.paddedWide2]} role="listitem">
                  <View style={styles.grow2}>
                    <Text style={[styles.baseMedium, task.done && styles.muted]}>{task.title}</Text>
                    <View style={styles.rowWrap2}>
                      <SubjectDot subject={subjectOf(task.subjectId)} />
                      {task.done && <View style={styles.row3}><Check size={14} color={colors.primary} /><Text style={styles.numericXsPrimary}>{t("plan.done")}</Text></View>}
                      <Text style={styles.numericXsMuted}>{task.recurrence ? t("tasks.fromDate", { date: formatDate(task.date, lang) }) : formatDate(task.date, lang, "medium")}</Text>
                      {task.recurrence?.kind === "weekdays" && <WeekdayDots days={task.recurrence.days ?? []} lang={lang} />}
                      {task.recurrence && summarizeRecurrence(task.recurrence, t, lang) && <Text style={styles.numericXsMuted}>{summarizeRecurrence(task.recurrence, t, lang)}</Text>}
                      {firstTempo(task.plan) && <Text style={styles.numericXsMuted}>{NOTE_GLYPH[firstTempo(task.plan)!.noteVal ?? "quarter"]} = {firstTempo(task.plan)!.bpm}</Text>}
                    </View>
                  </View>
                  <Button size="icon" variant="ghost" to={`/tasks/edit/${task.id}`} aria-label={t("plan.editTask", { title: task.title })}><Pencil /></Button>
                  <Button size="icon" variant="ghost" aria-label={t("plan.deleteTask", { title: task.title })} onPress={() => askDelete(task)}><Trash2 /></Button>
                </View>
              ))}
            </Rows>)}

          <Pager page={page} totalPages={totalPages} onChange={setPage} />
        </>)}

      <ResponsiveSheet open={!!pendingFile} onOpenChange={(o) => { if (!o) setPendingFile(undefined); }} title={t("routine.importSubject")}
        footer={<Button disabled={importSubject === undefined} onPress={() => { if (pendingFile && importSubject !== undefined) { void runImport(pendingFile, importSubject); setPendingFile(undefined); } }}>{t("routine.import")}</Button>}>
        <SubjectSelect subjects={subjects} value={importSubject} onChange={setImportSubject} aria-label={t("common.subject")} style={styles.card} />
      </ResponsiveSheet>

      <ConfirmDialog open={delRoutineId !== null} onOpenChange={(o) => { if (!o) setDelRoutineId(null); }} title={t("dialog.deleteRoutine")} description={t("dialog.deleteRoutineDesc")} onConfirm={confirmDeleteRoutine} />

      <ConfirmDialog
        open={delId !== null}
        onOpenChange={(o) => { if (!o) setDelId(null); }}
        title={t("dialog.deleteTask")}
        description={delTarget?.recurrence || delTarget?.recurrenceTaskId ? (
          <View style={styles.stack}>
            <Text>{t("tasks.partOfSeries")}</Text>
            <View style={styles.row4}>
              {(["one", "series"] as const).map((mode) => (
                <Press
                  key={mode}
                  onPress={() => setDelMode(mode)}
                  aria-pressed={delMode === mode}
                  style={[styles.bordered, delMode === mode ? styles.panel : styles.box]} textStyle={[styles.xs, delMode === mode && styles.primaryForeground]}>{t(mode === "one" ? "tasks.justThisOne" : "tasks.entireSeries")}</Press>
              ))}
            </View>
          </View>
        ) : t("tasks.cannotBeUndone")}
        onConfirm={confirmDelete} />
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  centered: { alignItems: "center", justifyContent: "center" },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  row: { alignItems: "center", paddingVertical: 12, flexDirection: "row", gap: 12 },
  paddedWide: { paddingVertical: 16 },
  grow: { flex: 1 },
  serifBaseMedium: { fontFamily: fonts.serif, fontWeight: "500", fontSize: 16, lineHeight: 22 },
  rowWrap: { marginTop: 4, flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 12 },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
  destructive: { color: colors.destructive },
  row2: { alignItems: "center", paddingVertical: 12, flexDirection: "row", gap: 4 },
  paddedWide2: { paddingVertical: 14 },
  grow2: { marginRight: 8, flex: 1 },
  baseMedium: { fontWeight: "500", fontSize: 16, lineHeight: 22 },
  muted: { color: colors.mutedForeground, textDecorationLine: "line-through" },
  rowWrap2: { marginTop: 4, flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 12, rowGap: 2 },
  row3: { alignItems: "center", flexDirection: "row", gap: 4, flexShrink: 1 },
  numericXsPrimary: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.primary, ...sizes.xs, flexShrink: 1 },
  card: { backgroundColor: colors.card },
  stack: { gap: 8 },
  row4: { marginTop: 8, flexDirection: "row", gap: 8 },
  bordered: { minHeight: 44, paddingHorizontal: 12, paddingVertical: 4, borderRadius: radius.full, borderWidth: 1, borderColor: colors.border, alignItems: "center", justifyContent: "center", flexShrink: 1 },
  panel: { backgroundColor: colors.primary, borderColor: colors.primary },
  box: { borderColor: colors.border },
  xs: { ...sizes.xs },
  primaryForeground: { color: colors.primaryForeground },
});
