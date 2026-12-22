import { useMemo, useState } from "react";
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
import { underlineTab, underlineTabList } from "@/components/ui/tabs";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { WeekdayDots } from "@/components/shared/WeekdayDots";
import { TaskCalendarView } from "@/components/diary/TaskCalendarView";
import { Link, useNavigate, useSearchParams } from "@/ui/router";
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
import { Div, Button as HtmlButton, Ul, Li, H2, Span, P } from "@/ui/html";

const PAGE_SIZE = 8;
type Tab = "tasks" | "series" | "routines" | "calendar";
const TABS: Tab[] = ["tasks", "series", "routines", "calendar"];

export default function Tasks() {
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
    <Div className="pb-24">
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

      <Div role="tablist" className={underlineTabList}>
        {TABS.map((id) => (
          <HtmlButton
            key={id}
            role="tab"
            aria-selected={tab === id}
            onClick={() => setTab(id)}
            className={underlineTab}
          >
            {t(`plan.tab.${id}`)}
          </HtmlButton>
        ))}
      </Div>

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
          <Ul className="divide-y divide-border border-t border-border">
            {routines.map((r) => (
              <Li key={r.id} className="flex items-center gap-3 py-3 min-[700px]:py-4">
                <Div className="min-w-0 flex-1">
                  <H2 className="wrap-break-word text-base font-medium leading-snug">{r.name ?? subjectName(r.subjectId)}</H2>
                  <Div className="mt-1 flex flex-wrap items-center gap-x-3 text-xs text-muted-foreground tabular-nums">
                    <SubjectDot subject={subjectOf(r.subjectId)} />
                    <Span>{r.groups.length} {t("studyRoutine.groupsLabel", { count: r.groups.length })}</Span>
                    <WeekdayDots days={routineDays(r.matrix)} lang={lang} />
                  </Div>
                </Div>
                <Button size="sm" variant="outline" onClick={() => handleRegenerate(r)} disabled={regeneratingId === r.id}>
                  <RefreshCw className={regeneratingId === r.id ? "animate-spin" : ""} />
                  <Span className="max-[699px]:sr-only">{t("studyRoutine.regenerate")}</Span>
                </Button>
                <Button size="icon" variant="ghost" className="h-11 w-11" aria-label={`${t("common.edit")} ${r.name ?? ""}`} onClick={() => navigate(`/tasks/routines/edit/${r.id}`)}><Pencil /></Button>
                <DropdownMenu>
                  <DropdownMenuTrigger asChild><Button size="icon" variant="ghost" className="h-11 w-11" aria-label={t("routine.more", { name: r.name ?? subjectName(r.subjectId) })}><MoreVertical /></Button></DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    <DropdownMenuItem className="min-h-11" onSelect={() => void applicationCommands.routineFiles.export(r.id)}>{t("routine.export")}</DropdownMenuItem>
                    <DropdownMenuItem className="min-h-11 text-destructive focus:text-destructive" onSelect={() => setDelRoutineId(r.id)}>{t("common.delete")}</DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>
              </Li>
            ))}
          </Ul>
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
            <Ul className="divide-y divide-border border-t border-border">
              {pageItems.map((task) => (
                <Li key={task.id} className="flex items-center gap-1 py-3 min-[700px]:py-3.5">
                  <Div className="mr-2 min-w-0 flex-1">
                    <P className={`wrap-break-word text-base font-medium leading-snug ${task.done ? "text-muted-foreground line-through" : ""}`}>{task.title}</P>
                    <Div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-0.5 text-xs text-muted-foreground tabular-nums">
                      <SubjectDot subject={subjectOf(task.subjectId)} />
                      {task.done && <Span className="inline-flex items-center gap-1 text-primary"><Check className="h-3.5 w-3.5" />{t("plan.done")}</Span>}
                      <Span>{task.recurrence ? t("tasks.fromDate", { date: formatDate(task.date, lang) }) : formatDate(task.date, lang, "medium")}</Span>
                      {task.recurrence?.kind === "weekdays" && <WeekdayDots days={task.recurrence.days ?? []} lang={lang} />}
                      {task.recurrence && summarizeRecurrence(task.recurrence, t, lang) && <Span>{summarizeRecurrence(task.recurrence, t, lang)}</Span>}
                      {firstTempo(task.plan) && <Span>{NOTE_GLYPH[firstTempo(task.plan)!.noteVal ?? "quarter"]} = {firstTempo(task.plan)!.bpm}</Span>}
                    </Div>
                  </Div>
                  <Button asChild size="icon" variant="ghost" className="h-11 w-11"><Link to={`/tasks/edit/${task.id}`} aria-label={t("plan.editTask", { title: task.title })}><Pencil /></Link></Button>
                  <Button size="icon" variant="ghost" className="h-11 w-11 hover:text-destructive" aria-label={t("plan.deleteTask", { title: task.title })} onClick={() => askDelete(task)}><Trash2 /></Button>
                </Li>
              ))}
            </Ul>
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
          <Span className="block space-y-2">
            <Span>{t("tasks.partOfSeries")}</Span>
            <Span className="flex gap-2 mt-2">
              {(["one", "series"] as const).map((mode) => (
                <HtmlButton
                  key={mode}
                  onClick={() => setDelMode(mode)}
                  aria-pressed={delMode === mode}
                  className={`min-h-11 text-xs px-3 py-1 rounded-full border ${delMode === mode ? "bg-primary text-primary-foreground border-primary" : "border-border"}`}
                >{t(mode === "one" ? "tasks.justThisOne" : "tasks.entireSeries")}</HtmlButton>
              ))}
            </Span>
          </Span>
        ) : t("tasks.cannotBeUndone")}
        onConfirm={confirmDelete}
      />
    </Div>
  );
}
