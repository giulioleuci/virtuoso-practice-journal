import { useLock } from "@/hooks/useLock";
import { PieceHints } from "@/components/diary/WholePieceHint";
import { focusById } from "@/ui/focus";
import { ApplyScopeSection } from "@/components/schedule/ApplyScopeSection";
import { EditSection } from "@/components/schedule/EditSection";
import { DEFAULT_SCOPE, inRange, scopeProblem, scopeRange, type ApplyScope } from "@/lib/domain/applyScope";
import { SkipLevelsFields } from "@/components/diary/SkipLevelsFields";
import { useSkipFallback } from "@/presentation/hooks/useSkipFallback";
import type { SkipSettings } from "@/domain/logic/skipAlert";
import { TempoProgressionFields } from "@/components/diary/TempoProgressionFields";
import type { TempoProgressionRule } from "@/domain/entities/tempoProgression";
import { tempoRuleSchema } from "@/lib/schemas";
import { taskErrors } from "@/lib/domain/formErrors";
import { taskPatch } from "@/lib/domain/taskForm";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useCollection, useItem, useSegmentsByIds, useSubjects, useTask } from "@/presentation/hooks/useEntities";
import { useParams } from "@/ui/router";
import type { SubtaskOrder, Task, TaskImportance, TaskLinkType } from "@/domain/entities/task";
import { entryLabel, planSegmentIds, scheduledSubtaskOrder, seriesRootId } from "@/domain/logic/plan";
import { tasksService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { DateField, Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { PlanEditor } from "@/components/diary/PlanEditor";
import { TaskDetailsFields, TaskFormActions, TaskSubjectField } from "@/components/diary/TaskDetailsFields";
import { useGoBack } from "@/hooks/useGoBack";
import { useTaskPlan } from "@/components/diary/useTaskPlan";
import { LinkTargetFields } from "@/components/diary/LinkTargetFields";
import { toast } from "@/ui/toast";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { FullRow, Grid, Text } from "@/ui/elements";
import { alpha, colors, radius, shadows, sizes, useWide } from "@/ui/theme";

export default function EditTaskPage() {
  const { t } = useI18n();
  const { id } = useParams<{ id: string }>();
  const task = useTask(id ? Number(id) : undefined);

  if (task === undefined) {
    return (
      <View style={styles.stack}>
        <View style={styles.panel} />
        <View style={styles.panel2} />
        <View style={styles.panel2} />
        <View style={styles.panel2} />
      </View>
    );
  }
  if (task === null) return <EmptyState title={t("tasks.notFound")} />;
  return <EditTaskForm key={task.id} task={task} />;
}

function EditTaskForm({ task }: { task: Task }) {
  const wide = useWide();
  const { t } = useI18n();
  const subjects = useSubjects();

  const root = useTask(seriesRootId(task));
  const [tempoRule,setTempoRule] = useState<TempoProgressionRule | undefined>(task.tempoRule);
  const [skipEdit,setSkipEdit] = useState<SkipSettings>();
  const skipFallback = useSkipFallback();
  const [planChanged,setPlanChanged] = useState(false);
  // The activity edited is the "current day": the others reached follow the chosen scope.
  const [scope, setScope] = useState<ApplyScope>(DEFAULT_SCOPE);
  const [reordered, setReordered] = useState(false);
  const [subtaskOrder, setSubtaskOrder] = useState<SubtaskOrder>();
  const [tempoChanged,setTempoChanged] = useState(false);
  const [tempoValid,setTempoValid] = useState(true);
  const [saving, setSaving] = useLock();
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
  const series = seriesRootId(task) !== undefined;
  const canRepeatInSeries = !!root && root.subjectId === subjectId && root.itemId === itemId && root.collectionId === collectionId &&
    task.subjectId === subjectId && task.itemId === itemId && task.collectionId === collectionId;
  // A change of target stays on this activity: the series keeps its own.
  const propagate = series && canRepeatInSeries && scope.mode !== "only";
  const range = scopeRange(scope, task.date);
  // The occurrence edited is part of the shared change unless a custom range leaves it out.
  const shared = propagate && (scope.mode !== "custom" || inRange(task.date, range));
  const scopeError = series && canRepeatInSeries ? scopeProblem(scope) : undefined;

  const errors = useMemo(() => [
    ...taskErrors({ subjectId, linkType, itemId, collectionId, title, date, plan }, t),
    ...(scopeError ? [t(`scope.${scopeError}`)] : []),
  ], [subjectId, title, date, plan, linkType, itemId, collectionId, scopeError, t]);

  const handleCancel = useGoBack("/tasks");

  // Problems are listed only after a save attempt, then focused so the musician sees what is missing.
  const [attempted, setAttempted] = useState(false);
  const save = async () => {
    if (saving) return;
    if (!task.id || errors.length || !tempoValid || subjectId === undefined) {
      setAttempted(true);
      const first = !subjectId ? "task-subject" : !title.trim() ? "task-title" : "task-errors";
      requestAnimationFrame(() => focusById(first));
      return;
    }
    if (!setSaving(true)) return;
    setSaveError("");
    try {
      if (tempoChanged && tempoRule) tempoRuleSchema.parse(tempoRule);
      const { patch, sectionsTouched } = taskPatch(task,
        { subjectId, linkType, itemId, collectionId, title, date, plan, importance, executionNotes, segmentIds, planChanged },
        { tempo: tempoChanged ? { rule: tempoRule } : undefined, skip: skipEdit, order: series ? subtaskOrder ?? (reordered ? "custom" : undefined) : undefined },
        shared);
      await tasksService.update(task.id, patch, reordered ? planSegmentIds(plan) : undefined, propagate && sectionsTouched, propagate ? range : undefined);
      toast.success(t("toast.taskUpdated"));
      handleCancel();
    } catch { setSaveError(t("errors.couldNotSave")); } finally { setSaving(false); }
  };

  const target = (
    <LinkTargetFields subjectId={subjectId} linkType={linkType} setLinkType={setLinkType} itemId={itemId} setItemId={setItemId}
      segmentIds={segmentIds} setSegmentIds={setSegmentIds} collectionId={collectionId} setCollectionId={setCollectionId} />
  );
  const targetSummary = linkType === "item" ? item?.title ?? "—" : linkType === "collection" ? collection?.name ?? "—" : t("link.freeTask");
  const targetHint = linkType === "item" && !itemId ? t("errors.pickItem") : linkType === "collection" && !collectionId ? t("errors.pickCollection") : undefined;
  const hints = task.itemId !== undefined && <PieceHints taskId={task.id} onApplied={next => { setSegmentIds(planSegmentIds(next)); setPlan(next); }} style={styles.spaced} />;
  const planEditor = (
    <PlanEditor plan={plan} onChange={next => { setPlanChanged(true); setPlan(next); }} sections={sections} subject={selectedSubject}
      order={subtaskOrder ?? scheduledSubtaskOrder(task)} onOrderChange={series ? setSubtaskOrder : undefined}
      onReorder={next => { setReordered(true); setPlan(next); }} />
  );
  const details = <TaskDetailsFields flush={series} importance={importance} onImportance={setImportance} notes={executionNotes} onNotes={setExecutionNotes} />;

  return (
    <View style={styles.padded}>
      <PageHeader
        title={t("tasks.editTask")} />

      <View
        style={[styles.card, wide && styles.paddedWide]}>
        <Grid columns={wide ? 2 : 1} gap={16}>
          <View style={styles.stack2}>
            <Label htmlFor="task-date" textStyle={styles.xsMedium}>{t("common.date")}</Label>
            <DateField id="task-date" value={date} onChange={setDate} />
          </View>
          <TaskSubjectField subjects={subjects} value={subjectId} attempted={attempted}
            onChange={(id) => { setSubjectId(id); setItemId(undefined); setSegmentIds([]); setCollectionId(undefined); }} />
          <FullRow><View style={styles.stack2}>
            <Label htmlFor="task-title" textStyle={styles.xsMedium}>{t("common.title")}</Label>
            <Input id="task-title" value={title} aria-invalid={(attempted && !title.trim()) || undefined} aria-describedby={attempted && !title.trim() ? "task-errors" : undefined} onChangeText={setTitle} onSubmit={() => void save()} />
          </View></FullRow>
        </Grid>

        {series ? (<View style={styles.spaced}>
            <EditSection id="task-target" label={t("link.linkTo")} summary={targetSummary} hint={targetHint}>{target}</EditSection>
            {hints}
            {plan.length > 0 && <EditSection id="task-plan" label={t("practice.segmentsLabel")} summary={plan.map((e) => entryLabel(e, sections) ?? item?.title ?? "—").join(", ")}>{planEditor}</EditSection>}
            <EditSection id="task-details" label={t("importance.label")} summary={[t(`importance.${importance}`), executionNotes.trim()].filter(Boolean).join(" · ")}>
              {details}
            </EditSection>
          </View>) : (<>
            <View style={styles.ruled}>{target}</View>
            {hints}
            {plan.length > 0 && <View style={styles.ruled}>{planEditor}</View>}
            {details}
          </>)}

        {series && root && (<View>
            {canRepeatInSeries && <ApplyScopeSection id="task-scope" scope={scope} onChange={setScope} day={task.date} />}
            <EditSection label={t("schedule.advanced")} description={t("tempo.seriesRule")}
              summary={[(tempoChanged ? tempoRule : root.tempoRule)?.enabled && t("tempo.title"), (skipEdit ?? root).skipLevels && t("skip.title")].filter(Boolean).join(" · ") || t("schedule.defaults")}>
              <TempoProgressionFields key={root.id} value={tempoChanged ? tempoRule : root.tempoRule} onChange={value => { setTempoChanged(true); setTempoRule(value); }} onValidityChange={setTempoValid} disabled={saving} />
              <SkipLevelsFields inherit value={skipEdit ?? root} onChange={setSkipEdit} fallback={skipFallback} />
            </EditSection>
            <View style={styles.ruled2} />
          </View>)}
        {saveError && <Text role="alert" style={styles.smallDestructive}>{saveError}</Text>}
        <TaskFormActions errors={attempted ? errors : []} onCancel={handleCancel} onSubmit={() => void save()}
          disabled={saving || !tempoValid} submitLabel={t("common.save")} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 16 },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 40, width: 192 },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 48, width: "100%" },
  spaced: { marginTop: 24 },
  padded: { paddingBottom: 96 },
  card: { maxWidth: 920, borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft },
  paddedWide: { padding: 24 },
  stack2: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  ruled: { marginTop: 24, borderTopWidth: 1, borderColor: colors.border, paddingTop: 24 },
  ruled2: { borderTopWidth: 1, borderColor: colors.border },
  smallDestructive: { color: colors.destructive, ...sizes.sm },
});
