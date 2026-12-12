import { useMemo, useState } from "react";
import type { Task } from "@/domain/entities/task";
import type { StudyRoutine } from "@/domain/entities/studyRoutine";
import { useActiveTasks, useStudyRoutines, useSubjects } from "@/presentation/hooks/useEntities";
import { useI18n } from "@/lib/i18n";
import { formatDate, today } from "@/lib/date";
import type { Lang } from "@/domain/entities/common";
import { studyRoutinesService, tasksService } from "@/lib/services";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { Check, MoreVertical, Pencil, Plus, RefreshCw, SearchX, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { applicationCommands } from "@/lib/applicationCommands";
import { ROUTINE_TEMPLATES } from "@/lib/routineTemplates";
import type { RoutineFile } from "@/application/useCases/routineFile";
import { underlineTab, underlineTabList } from "@/components/ui/tabs";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { WeekdayDots } from "@/components/shared/WeekdayDots";
import { TaskCalendarView } from "@/components/diary/TaskCalendarView";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { toast } from "sonner";
import { ListSkeleton } from "@/components/shared/Loading";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { Pager } from "@/components/shared/Pager";
import { firstTempo } from "@/domain/logic/plan";
import { usePagination } from "@/hooks/usePagination";

const PAGE_SIZE = 8;
type Tab = "tasks" | "series" | "routines" | "calendar";
const TABS: Tab[] = ["tasks", "series", "routines", "calendar"];

function summarizeRecurrence(
  rec: NonNullable<Task["recurrence"]>,
  t: (key: string, vars?: Record<string, string | number>) => string,
  lang: Lang,
): string {
  // weekday series draw their days with WeekdayDots
  const parts: string[] = rec.kind === "weekdays" ? [] : [t("recurrence.summaryEvery", { count: rec.everyXDays ?? 1 })];
  if (rec.endDate) parts.push(t("recurrence.summaryUntil", { date: formatDate(rec.endDate, lang) }));
  else if (rec.occurrences) parts.push(t("recurrence.summaryOccurrences", { count: rec.occurrences }));
  return parts.join(" · ");
}

export default function Tasks() {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const tasks = useActiveTasks();
  const subjects = useSubjects();
  const routines = useStudyRoutines() ?? [];
  const deleteWithUndo = useDeleteWithUndo();

  const [params, setParams] = useSearchParams();
  const tab: Tab = TABS.find((x) => x === params.get("tab")) ?? "tasks";
  const [filter, setFilter] = useState<"all" | "active" | "done">("active");
  const [upcomingOnly, setUpcomingOnly] = useState(true);
  const [subjectFilter, setSubjectFilter] = useState<string>("all");
  const [q, setQ] = useState("");

  const [delRoutineId, setDelRoutineId] = useState<number | null>(null);
  const [regeneratingId, setRegeneratingId] = useState<number | null>(null);
  const [delId, setDelId] = useState<number | null>(null);
  const [delMode, setDelMode] = useState<"one" | "series">("one");

  const filtered = useMemo(() => {
    let arr = (tasks ?? []).filter((task) => tab !== "series" || !!task.recurrence);
    // a series root is dated at its start, so "from today" would hide every running series
    if (upcomingOnly) arr = arr.filter((task) => task.recurrence || task.date >= today());
    if (filter === "active") arr = arr.filter((task) => !task.done);
    if (filter === "done") arr = arr.filter((task) => task.done);
    if (subjectFilter !== "all") arr = arr.filter((task) => task.subjectId === Number(subjectFilter));
    if (q.trim()) {
      const needle = q.trim().toLowerCase();
      arr = arr.filter((task) => task.title.toLowerCase().includes(needle));
    }
    return [...arr].sort((a, b) => {
      if (a.done !== b.done) return a.done ? 1 : -1;
      if (a.done) return b.date.localeCompare(a.date);
      return a.date.localeCompare(b.date);
    });
  }, [tasks, tab, filter, upcomingOnly, subjectFilter, q]);

  const { page, setPage, totalPages, pageItems } = usePagination(filtered, PAGE_SIZE);

  const subjectOf = (id: number) => subjects?.find((s) => s.id === id);
  const subjectName = (id: number) => subjectOf(id)?.name ?? "—";
  const delTarget = tasks?.find((task) => task.id === delId);

  const askDelete = async (task: Task) => {
    if (!task.id) return;
    const isSeries = !!(task.recurrence || task.recurrenceTaskId);
    if (isSeries) {
      // Series delete always needs a dialog (one vs. all choice)
      setDelId(task.id);
      setDelMode("one");
      return;
    }
    if (await tasksService.hasSessions(task.id)) {
      // Has sessions → will be archived (soft delete) — keep dialog so user knows data is preserved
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
      const seriesId = delTarget.recurrence ? delTarget.id : delTarget.recurrenceTaskId;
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
  const routineDays = (matrix: StudyRoutine["matrix"]) =>
    Object.keys(matrix).map(Number).filter((d) => Object.values(matrix[String(d)] ?? {}).some((c) => c > 0));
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
    <div className="pb-24">
      <PageHeader
        title={t("nav.plan")}
        actions={<>
          {tab !== "routines" && <Button asChild variant="outline"><Link to="/tasks/bulk">{t("plan.fromLibrary")}</Link></Button>}
          {tab === "routines" && <DropdownMenu>
            <DropdownMenuTrigger asChild><Button variant="outline">{t("routine.import")}</Button></DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem className="min-h-11" onSelect={() => void importFromFile()}>{t("routine.fromFile")}</DropdownMenuItem>
              <DropdownMenuSeparator />
              {ROUTINE_TEMPLATES.map((template) => <DropdownMenuItem key={template.id} className="min-h-11" onSelect={() => startImport(template.file(t))}>{t(`template.${template.id}`)}</DropdownMenuItem>)}
            </DropdownMenuContent>
          </DropdownMenu>}
          <Button onClick={() => navigate(tab === "routines" ? "/tasks/routines/new" : "/tasks/new")}>
            <Plus /> {tab === "routines" ? t("plan.newRoutine") : t("tasks.newTask")}
          </Button>
        </>}
      />

      <div role="tablist" className={underlineTabList}>
        {TABS.map((id) => (
          <button
            key={id}
            role="tab"
            aria-selected={tab === id}
            onClick={() => setTab(id)}
            className={underlineTab}
          >
            {t(`plan.tab.${id}`)}
          </button>
        ))}
      </div>

      {tab === "calendar" ? (
        tasks !== undefined && <TaskCalendarView subjects={subjects ?? []} />
      ) : tab === "routines" ? (
        routines.length === 0 ? (
          <EmptyState
            title={t("plan.noRoutines")}
            hint={t("plan.noRoutinesHint")}
            cta={{ label: t("plan.createRoutine"), onClick: () => navigate("/tasks/routines/new") }}
          />
        ) : (
          <ul className="divide-y divide-border border-t border-border">
            {routines.map((r) => (
              <li key={r.id} className="flex items-center gap-3 py-4">
                <div className="min-w-0 flex-1">
                  <h3 className="break-words text-base font-medium leading-snug">{r.name ?? subjectName(r.subjectId)}</h3>
                  <div className="mt-1 flex flex-wrap items-center gap-x-3 text-xs text-muted-foreground tabular-nums">
                    <SubjectDot subject={subjectOf(r.subjectId)} />
                    <span>{r.groups.length} {t("studyRoutine.groupsLabel", { count: r.groups.length })}</span>
                    <WeekdayDots days={routineDays(r.matrix)} lang={lang} />
                  </div>
                </div>
                <Button size="sm" variant="outline" onClick={() => handleRegenerate(r)} disabled={regeneratingId === r.id}>
                  <RefreshCw className={regeneratingId === r.id ? "animate-spin" : ""} />
                  <span className="max-[699px]:sr-only">{t("studyRoutine.regenerate")}</span>
                </Button>
                <Button size="icon" variant="ghost" className="h-11 w-11" aria-label={`${t("common.edit")} ${r.name ?? ""}`} onClick={() => navigate(`/tasks/routines/edit/${r.id}`)}><Pencil /></Button>
                <DropdownMenu>
                  <DropdownMenuTrigger asChild><Button size="icon" variant="ghost" className="h-11 w-11" aria-label={t("routine.more", { name: r.name ?? subjectName(r.subjectId) })}><MoreVertical /></Button></DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    <DropdownMenuItem className="min-h-11" onSelect={() => void applicationCommands.routineFiles.export(r.id)}>{t("routine.export")}</DropdownMenuItem>
                    <DropdownMenuItem className="min-h-11 text-destructive focus:text-destructive" onSelect={() => setDelRoutineId(r.id)}>{t("common.delete")}</DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>
              </li>
            ))}
          </ul>
        )
      ) : (
        <>
          <FilterPanel
            search={{ value: q, onChange: value => { setQ(value); setPage(0); }, placeholder: t("tasks.searchByTitle") }}
            filters={[
              ...(upcomingOnly ? [{ key: "upcoming", label: t("plan.fromToday"), onRemove: () => { setUpcomingOnly(false); setPage(0); } }] : []),
              ...(subjectFilter !== "all" ? [{ key: "subject", label: `${t("common.subject")}: ${subjectName(Number(subjectFilter))}`, onRemove: () => { setSubjectFilter("all"); setPage(0); } }] : []),
              ...(filter !== "all" ? [{ key: "status", label: t(filter === "active" ? "plan.statusOpen" : "common.done"), onRemove: () => { setFilter("all"); setPage(0); } }] : []),
            ]}
            onReset={() => { setQ(""); setSubjectFilter("all"); setFilter("all"); setUpcomingOnly(false); setPage(0); }}
            resultCount={tasks === undefined ? undefined : filtered.length}
          >
            <FilterSelect label={t("common.subject")} value={subjectFilter} onChange={value => { setSubjectFilter(value); setPage(0); }} options={[{ value: "all", label: t("library.allSubjects") }, ...(subjects ?? []).map(s => ({ value: String(s.id), label: s.name }))]} />
            <FilterSelect label={t("plan.period")} value={upcomingOnly ? "upcoming" : "all"} onChange={value => { setUpcomingOnly(value === "upcoming"); setPage(0); }} options={[{ value: "upcoming", label: t("plan.fromToday") }, { value: "all", label: t("common.all") }]} />
            <FilterSelect label={t("plan.status")} value={filter} onChange={value => { setFilter(value); setPage(0); }} options={[{ value: "all", label: t("common.all") }, { value: "active", label: t("plan.statusOpen") }, { value: "done", label: t("common.done") }]} />
          </FilterPanel>

          {tasks === undefined ? (
            <ListSkeleton />
          ) : pageItems.length === 0 ? (
            <EmptyState icon={SearchX} title={t("plan.noMatch")} hint={t("plan.noMatchHint")} />
          ) : (
            <ul className="divide-y divide-border border-t border-border">
              {pageItems.map((task) => (
                <li key={task.id} className="flex items-center gap-1 py-3.5">
                  <div className="mr-2 min-w-0 flex-1">
                    <p className={`break-words text-base font-medium leading-snug ${task.done ? "text-muted-foreground line-through" : ""}`}>{task.title}</p>
                    <div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-0.5 text-xs text-muted-foreground tabular-nums">
                      <SubjectDot subject={subjectOf(task.subjectId)} />
                      {task.done && <span className="inline-flex items-center gap-1 text-primary"><Check className="h-3.5 w-3.5" />{t("plan.done")}</span>}
                      <span>{task.recurrence ? t("tasks.fromDate", { date: formatDate(task.date, lang) }) : formatDate(task.date, lang, "medium")}</span>
                      {task.recurrence?.kind === "weekdays" && <WeekdayDots days={task.recurrence.days ?? []} lang={lang} />}
                      {task.recurrence && summarizeRecurrence(task.recurrence, t, lang) && <span>{summarizeRecurrence(task.recurrence, t, lang)}</span>}
                      {firstTempo(task.plan) && <span>{NOTE_GLYPH[firstTempo(task.plan)!.noteVal ?? "quarter"]} = {firstTempo(task.plan)!.bpm}</span>}
                    </div>
                  </div>
                  <Button asChild size="icon" variant="ghost" className="h-11 w-11"><Link to={`/tasks/edit/${task.id}`} aria-label={t("plan.editTask", { title: task.title })}><Pencil /></Link></Button>
                  <Button size="icon" variant="ghost" className="h-11 w-11 hover:text-destructive" aria-label={t("plan.deleteTask", { title: task.title })} onClick={() => askDelete(task)}><Trash2 /></Button>
                </li>
              ))}
            </ul>
          )}

          <Pager page={page} totalPages={totalPages} onChange={setPage} />
        </>
      )}

      <ResponsiveSheet open={!!pendingFile} onOpenChange={(o) => { if (!o) setPendingFile(undefined); }} title={t("routine.importSubject")}
        footer={<Button className="min-h-11" disabled={importSubject === undefined} onClick={() => { if (pendingFile && importSubject !== undefined) { void runImport(pendingFile, importSubject); setPendingFile(undefined); } }}>{t("routine.import")}</Button>}>
        <SubjectSelect subjects={subjects} value={importSubject} onChange={setImportSubject} aria-label={t("common.subject")} className="bg-card" />
      </ResponsiveSheet>

      <ConfirmDialog open={delRoutineId !== null} onOpenChange={(o) => { if (!o) setDelRoutineId(null); }} title={t("dialog.deleteRoutine")} description={t("dialog.deleteRoutineDesc")} onConfirm={confirmDeleteRoutine} />

      <ConfirmDialog
        open={delId !== null}
        onOpenChange={(o) => { if (!o) setDelId(null); }}
        title={t("dialog.deleteTask")}
        description={delTarget?.recurrence || delTarget?.recurrenceTaskId ? (
          <span className="block space-y-2">
            <span>{t("tasks.partOfSeries")}</span>
            <span className="flex gap-2 mt-2">
              {(["one", "series"] as const).map((mode) => (
                <button
                  key={mode}
                  onClick={() => setDelMode(mode)}
                  aria-pressed={delMode === mode}
                  className={`min-h-11 text-xs px-3 py-1 rounded-full border ${delMode === mode ? "bg-primary text-primary-foreground border-primary" : "border-border"}`}
                >{t(mode === "one" ? "tasks.justThisOne" : "tasks.entireSeries")}</button>
              ))}
            </span>
          </span>
        ) : t("tasks.cannotBeUndone")}
        onConfirm={confirmDelete}
      />
    </div>
  );
}
