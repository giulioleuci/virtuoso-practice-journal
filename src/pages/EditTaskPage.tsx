import { PieceHints } from "@/components/diary/WholePieceHint";
import { ApplyScopeSection } from "@/components/schedule/ApplyScopeSection";
import { EditSection } from "@/components/schedule/EditSection";
import { DEFAULT_SCOPE, inRange, scopeProblem, scopeRange, type ApplyScope } from "@/lib/domain/applyScope";
import { SkipLevelsFields } from "@/components/diary/SkipLevelsFields";
import { useSkipFallback } from "@/presentation/hooks/useSkipFallback";
import type { SkipSettings } from "@/domain/logic/skipAlert";
import { TempoProgressionFields } from "@/components/diary/TempoProgressionFields";
import type { TempoProgressionRule } from "@/domain/entities/tempoProgression";
import { bpmSchema, tempoRuleSchema } from "@/lib/schemas";
import { useMemo, useState } from "react";
import { useCollection, useItem, useSegmentsByIds, useSubjects, useTask } from "@/presentation/hooks/useEntities";
import { useParams } from "react-router-dom";
import type { SubtaskOrder, Task, TaskImportance, TaskLinkType } from "@/domain/entities/task";
import { entryKey, entryLabel, planSegmentIds, scheduledSubtaskOrder } from "@/domain/logic/plan";
import { tasksService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { Checkbox } from "@/components/ui/checkbox";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { PlanEditor } from "@/components/diary/PlanEditor";
import { TaskDetailsFields } from "@/components/diary/TaskDetailsFields";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { useGoBack } from "@/hooks/useGoBack";
import { useTaskPlan } from "@/components/diary/useTaskPlan";
import { LinkTargetFields } from "@/components/diary/LinkTargetFields";
import { toast } from "sonner";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { FormErrors, StateNotice } from "@/components/shared/StateNotice";
import { FloatingActions } from "@/components/shared/FloatingActions";

export default function EditTaskPage() {
  const { t } = useI18n();
  const { id } = useParams<{ id: string }>();
  const task = useTask(id ? Number(id) : undefined);

  if (task === undefined) {
    return (
      <div className="space-y-4">
        <div className="paper-skeleton h-10 w-48" />
        <div className="paper-skeleton h-12 w-full" />
        <div className="paper-skeleton h-12 w-full" />
        <div className="paper-skeleton h-12 w-full" />
      </div>
    );
  }
  if (task === null) return <EmptyState title={t("tasks.notFound")} />;
  return <EditTaskForm key={task.id} task={task} />;
}

function EditTaskForm({ task }: { task: Task }) {
  const { t, lang } = useI18n();
  const subjects = useSubjects();

  const root = useTask(task.recurrenceTaskId ?? (task.recurrence ? task.id : undefined));
  const [tempoRule,setTempoRule] = useState<TempoProgressionRule | undefined>(task.tempoRule);
  const [skipEdit,setSkipEdit] = useState<SkipSettings>();
  const skipChanged = skipEdit !== undefined;
  const skipFallback = useSkipFallback();
  const [planChanged,setPlanChanged] = useState(false);
  // The activity edited is the "current day": the others reached follow the chosen scope.
  const [scope, setScope] = useState<ApplyScope>(DEFAULT_SCOPE);
  const [reordered, setReordered] = useState(false);
  const [subtaskOrder, setSubtaskOrder] = useState<SubtaskOrder>();
  const [tempoChanged,setTempoChanged] = useState(false);
  const [tempoValid,setTempoValid] = useState(true);
  const [saving,setSaving] = useState(false);
  const [saveError,setSaveError] = useState("");
  const [subjectId, setSubjectId] = useState<number | undefined>(task.subjectId);
  const [linkType, setLinkType] = useState<TaskLinkType>(task.linkType ?? (task.collectionId ? "collection" : task.itemId ? "item" : "free"));
  const [itemId, setItemId] = useState<number | undefined>(task.itemId);
  const [segmentIds, setSegmentIds] = useState<number[]>(planSegmentIds(task.plan));
  const [collectionId, setCollectionId] = useState<number | undefined>(task.collectionId);
  const [importance, setImportance] = useState<TaskImportance>(task.importance ?? "medium");
  const [title, setTitle] = useState(task.title);
  const [date, setDate] = useState(task.date);
  const [executionNotes, setExecutionNotes] = useState(task.executionNotes ?? "");

  const selectedSubject = useMemo(() => subjects?.find((s) => s.id === subjectId), [subjects, subjectId]);
  const item = useItem(itemId);
  const collection = useCollection(collectionId);
  const sections = useSegmentsByIds(segmentIds);
  const [plan, setPlan] = useTaskPlan(task.plan, { linkType, itemId, segmentIds }, item, sections, selectedSubject);
  const series = Boolean(task.recurrence || task.recurrenceTaskId !== undefined);
  const canRepeatInSeries = !!root && root.subjectId === subjectId && root.itemId === itemId && root.collectionId === collectionId &&
    task.subjectId === subjectId && task.itemId === itemId && task.collectionId === collectionId;
  // A change of target stays on this activity: the series keeps its own.
  const propagate = series && canRepeatInSeries && scope.mode !== "only";
  const range = scopeRange(scope, task.date);
  // The occurrence edited is part of the shared change unless a custom range leaves it out.
  const shared = propagate && (scope.mode !== "custom" || inRange(task.date, range));
  const scopeError = series && canRepeatInSeries ? scopeProblem(scope) : undefined;

  const errors = useMemo(() => {
    const e: string[] = [];
    if (!subjectId) e.push(t("errors.pickSubject"));
    if (!title.trim()) e.push(t("errors.titleRequired"));
    if (!date) e.push(t("errors.dateRequired"));
    if (linkType === "item" && !itemId) e.push(t("errors.pickItem"));
    if (linkType === "collection" && !collectionId) e.push(t("errors.pickCollection"));
    if (plan.some((entry) => entry.bpm !== undefined && !bpmSchema.safeParse(entry.bpm).success)) e.push(t("errors.bpmRange"));
    if (scopeError) e.push(t(`scope.${scopeError}`));
    return e;
  }, [subjectId, title, date, plan, linkType, itemId, collectionId, scopeError, t]);

  const handleCancel = useGoBack("/tasks");

  // Problems are listed only after a save attempt, then focused so the musician sees what is missing.
  const [attempted, setAttempted] = useState(false);
  const save = async () => {
    if (saving) return;
    if (!task.id || errors.length || !tempoValid || subjectId === undefined) {
      setAttempted(true);
      const first = !subjectId ? "task-subject" : !title.trim() ? "task-title" : "task-errors";
      requestAnimationFrame(() => document.getElementById(first)?.focus());
      return;
    }
    setSaving(true); setSaveError("");
    try {
    if (tempoChanged && tempoRule) tempoRuleSchema.parse(tempoRule);
    const manualChanged = planChanged || subjectId !== task.subjectId || title.trim() !== task.title || date !== task.date ||
      itemId !== task.itemId || collectionId !== task.collectionId ||
      JSON.stringify(segmentIds) !== JSON.stringify(planSegmentIds(task.plan)) || executionNotes.trim() !== (task.executionNotes ?? "") || importance !== (task.importance ?? "medium");
    const seriesOrder = series ? subtaskOrder ?? (reordered ? "custom" : undefined) : undefined;
    const sectionsTouched = planChanged || JSON.stringify(segmentIds) !== JSON.stringify(planSegmentIds(task.plan));
    await tasksService.update(task.id, (tempoChanged || skipChanged || seriesOrder !== undefined) && !manualChanged ? {
      ...(tempoChanged && { tempoRule }),
      ...(skipEdit && { skipLevels: skipEdit.skipLevels, skipWindow: skipEdit.skipWindow, skipRunDays: skipEdit.skipRunDays }),
      ...(seriesOrder && { subtaskOrder: seriesOrder }),
    } : {
      ...(tempoChanged ? { tempoRule } : {}),
      ...(skipEdit ? { skipLevels: skipEdit.skipLevels, skipWindow: skipEdit.skipWindow, skipRunDays: skipEdit.skipRunDays } : {}),
      ...(seriesOrder && { subtaskOrder: seriesOrder }),
      subjectId,
      linkType,
      itemId: linkType === "item" ? itemId : undefined,
      collectionId: linkType === "collection" ? collectionId : undefined,
      title: title.trim(), date, plan, importance,
      executionNotes: executionNotes.trim() || undefined,
      // A change applied to the series is not a one-off: the occurrence stays a template for the dates still to be written.
      // Outside the chosen days this activity stays a one-off: later changes of the series leave it alone.
      ...((task.studyRoutineId !== undefined || task.recurrenceTaskId !== undefined || task.recurrence) && manualChanged && !shared ? { customized: true } : {}),
    }, reordered ? planSegmentIds(plan) : undefined, propagate && sectionsTouched, propagate ? range : undefined);
    toast.success(t("toast.taskUpdated"));
    handleCancel();
    } catch { setSaveError(t("errors.couldNotSave")); } finally { setSaving(false); }
  };

  const sectionCls = "mt-6 border-t border-border pt-6";
  const target = (
    <LinkTargetFields subjectId={subjectId} linkType={linkType} setLinkType={setLinkType} itemId={itemId} setItemId={setItemId}
      segmentIds={segmentIds} setSegmentIds={setSegmentIds} collectionId={collectionId} setCollectionId={setCollectionId} />
  );
  const targetSummary = linkType === "item" ? item?.title ?? "—" : linkType === "collection" ? collection?.name ?? "—" : t("link.freeTask");
  const targetHint = linkType === "item" && !itemId ? t("errors.pickItem") : linkType === "collection" && !collectionId ? t("errors.pickCollection") : undefined;
  const hints = task.itemId !== undefined && <PieceHints taskId={task.id} className="mt-6" onApplied={next => { setSegmentIds(planSegmentIds(next)); setPlan(next); }} />;
  const planEditor = (
    <PlanEditor plan={plan} onChange={next => { setPlanChanged(true); setPlan(next); }} sections={sections} subject={selectedSubject}
      order={subtaskOrder ?? scheduledSubtaskOrder(task)} onOrderChange={series ? setSubtaskOrder : undefined}
      onReorder={next => { setReordered(true); setPlan(next); }} />
  );
  const details = <TaskDetailsFields importance={importance} onImportance={setImportance} notes={executionNotes} onNotes={setExecutionNotes} />;
  const labelCls = "text-xs font-medium";

  return (
    <div className="pb-24">
      <PageHeader
        title={t("tasks.editTask")}
      />

      <form
        onSubmit={(e) => { e.preventDefault(); void save(); }}
        className="min-w-0 max-w-[920px] rounded-lg bg-card p-4 shadow-soft sm:p-6 [&_input]:min-w-0 [&_textarea]:min-w-0"
      >
        <div className="grid min-w-0 gap-4 sm:grid-cols-2">
          <div className="grid min-w-0 gap-1.5">
            <Label htmlFor="task-date" className={labelCls}>{t("common.date")}</Label>
            <Input id="task-date" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
          </div>
          <div className="grid min-w-0 gap-1.5">
            <Label htmlFor="task-subject" className={labelCls}>{t("common.subject")}</Label>
            <SubjectSelect
              subjects={subjects} value={subjectId} placeholder={t("tasks.pickSubject")}
              onChange={(id) => { setSubjectId(id); setItemId(undefined); setSegmentIds([]); setCollectionId(undefined); }}
              id="task-subject" aria-invalid={(attempted && !subjectId) || undefined} aria-describedby={attempted && !subjectId ? "task-errors" : undefined}
            />
          </div>
          <div className="grid min-w-0 gap-1.5 sm:col-span-2">
            <Label htmlFor="task-title" className={labelCls}>{t("common.title")}</Label>
            <Input id="task-title" value={title} onChange={(e) => setTitle(e.target.value)} aria-invalid={(attempted && !title.trim()) || undefined} aria-describedby={attempted && !title.trim() ? "task-errors" : undefined} />
          </div>
        </div>

        {series ? (
          <div className="mt-6">
            <EditSection id="task-target" label={t("link.linkTo")} summary={targetSummary} hint={targetHint}>{target}</EditSection>
            {hints}
            {plan.length > 0 && <EditSection id="task-plan" label={t("practice.segmentsLabel")} summary={plan.map((e) => entryLabel(e, sections) ?? item?.title ?? "—").join(", ")}>{planEditor}</EditSection>}
            <EditSection id="task-details" label={t("importance.label")} summary={[t(`importance.${importance}`), executionNotes.trim()].filter(Boolean).join(" · ")}>
              <div className="[&>div:first-child]:mt-0 [&>div:first-child]:border-0 [&>div:first-child]:pt-0">{details}</div>
            </EditSection>
          </div>
        ) : (
          <>
            <div className={sectionCls}>{target}</div>
            {hints}
            {plan.length > 0 && <div className={sectionCls}>{planEditor}</div>}
            {details}
          </>
        )}

        {series && root && (
          <div>
            {canRepeatInSeries && <ApplyScopeSection id="task-scope" scope={scope} onChange={setScope} day={task.date} />}
            <EditSection label={t("schedule.advanced")} description={t("tempo.seriesRule")}
              summary={[(tempoChanged ? tempoRule : root.tempoRule)?.enabled && t("tempo.title"), (skipEdit ?? root).skipLevels && t("skip.title")].filter(Boolean).join(" · ") || t("schedule.defaults")}>
              <TempoProgressionFields key={root.id} value={tempoChanged ? tempoRule : root.tempoRule} onChange={value => { setTempoChanged(true); setTempoRule(value); }} onValidityChange={setTempoValid} disabled={saving} />
              <SkipLevelsFields inherit value={skipEdit ?? root} onChange={setSkipEdit} fallback={skipFallback} />
            </EditSection>
            <div className="border-t border-border" />
          </div>
        )}
        {saveError && <p role="alert" className="text-sm text-destructive">{saveError}</p>}
        <FormErrors id="task-errors" errors={attempted ? errors : []} className="mt-6" />

        <FloatingActions className="flex-wrap min-[700px]:max-w-[920px] [&>button]:h-auto [&>button]:min-h-11 [&>button]:min-w-0 [&>button]:whitespace-normal">
          <Button type="button" variant="ghost" onClick={handleCancel}>{t("common.cancel")}</Button>
          <Button type="submit" disabled={saving || !tempoValid}>{t("common.save")}</Button>
        </FloatingActions>
      </form>
    </div>
  );
}
