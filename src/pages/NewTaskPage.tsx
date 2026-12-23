import { useLock } from "@/hooks/useLock";
import { SkipLevelsFields } from "@/components/diary/SkipLevelsFields";
import { focusById } from "@/ui/focus";
import { useSkipFallback } from "@/presentation/hooks/useSkipFallback";
import type { SkipSettings } from "@/domain/logic/skipAlert";
import { TempoProgressionFields } from "@/components/diary/TempoProgressionFields";
import type { TempoProgressionRule } from "@/domain/entities/tempoProgression";
import { tempoRuleSchema } from "@/lib/schemas";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useCollection, useItem, useLessons, useRecurrences, useSegmentsByIds, useSubjects } from "@/presentation/hooks/useEntities";
import { useLocation } from "@/ui/router";
import type { SubtaskOrder, TaskImportance, TaskLinkType } from "@/domain/entities/task";
import { nextLessonDate } from "@/lib/domain/lessonSchedule";
import { useI18n } from "@/lib/i18n";
import { today } from "@/lib/date";
import { DateField, Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { PlanEditor } from "@/components/diary/PlanEditor";
import { TaskDetailsFields, TaskFormActions, TaskSubjectField } from "@/components/diary/TaskDetailsFields";
import { useGoBack } from "@/hooks/useGoBack";
import { useTaskPlan } from "@/components/diary/useTaskPlan";
import { LinkTargetFields } from "@/components/diary/LinkTargetFields";
import { RecurrenceFields } from "@/components/diary/RecurrenceFields";
import { EditSection } from "@/components/schedule/EditSection";
import { recurrenceErrors, taskErrors } from "@/lib/domain/formErrors";
import { buildRecurrence, linkedTitle, type RecurrenceState } from "@/lib/domain/taskForm";
import { PageHeader } from "@/components/shared/PageHeader";
import { tasksService, lessonsService } from "@/lib/services";
import { toast } from "@/ui/toast";
import { useOnChange } from "@/hooks/useOnChange";
import { Grid } from "@/ui/elements";
import { colors, radius, shadows, sizes, useWide } from "@/ui/theme";

interface LocationState {
  date?: string;
  prefill?: {
    subjectId?: number;
    title?: string;
    assignmentId?: number;
    collectionId?: number;
    itemId?: number;
    itemTitle?: string;
    itemSubjectId?: number;
    segmentIds?: number[];
  };
}

export default function NewTaskPage() {
  const wide = useWide();
  const { t } = useI18n();

  const location = useLocation();
  const state = (location.state as LocationState) ?? {};
  const date = state.date ?? today();
  const prefill = state.prefill;

  const subjects = useSubjects();

  const [subjectId, setSubjectId] = useState<number | undefined>(prefill?.itemSubjectId ?? prefill?.subjectId);
  const [linkType, setLinkType] = useState<TaskLinkType>(prefill?.collectionId ? "collection" : "item");
  const [itemId, setItemId] = useState<number | undefined>(prefill?.itemId);
  const [segmentIds, setSegmentIds] = useState<number[]>(prefill?.segmentIds ?? []);
  const [collectionId, setCollectionId] = useState<number | undefined>(prefill?.collectionId);
  const [importance, setImportance] = useState<TaskImportance>("medium");
  const [title, setTitle] = useState(prefill?.itemTitle ?? prefill?.title ?? "");
  // Once the musician types a title, picking material or sections no longer rewrites it.
  const [titleTouched, setTitleTouched] = useState(false);
  const [executionNotes, setExecutionNotes] = useState("");
  const [subtaskOrder, setSubtaskOrder] = useState<SubtaskOrder>("library");

  const [rec, setRecState] = useState<RecurrenceState>({
    enabled: false,
    kind: "weekdays",
    days: [new Date(date).getDay()],
    everyX: 2,
    startDate: date,
    endMode: "never",
    endDate: "",
    occurrences: 10,
  });
  const setRec = (patch: Partial<RecurrenceState>) => setRecState((s) => ({ ...s, ...patch }));

  const selectedItem = useItem(itemId);
  const selectedSegments = useSegmentsByIds(segmentIds);
  const selectedCollection = useCollection(collectionId);

  const selectedSubject = useMemo(
    () => subjects?.find((s) => s.id === subjectId),
    [subjects, subjectId]
  );
  const [plan, setPlan] = useTaskPlan([], { linkType, itemId, segmentIds }, selectedItem, selectedSegments, selectedSubject);

  // Auto-fill title from item or segments selection
  const segmentIdsKey = segmentIds.join(",");
  useOnChange([linkType, itemId, segmentIdsKey, selectedItem, selectedSegments, titleTouched, t], () => {
    if (titleTouched || linkType !== "item" || !selectedItem) return;
    setTitle(linkedTitle(selectedItem, selectedSegments ?? [], t));
  });

  // Auto-fill title from collection
  useOnChange([linkType, collectionId, selectedCollection, titleTouched], () => {
    if (titleTouched || linkType !== "collection" || !selectedCollection) return;
    setTitle(selectedCollection.name);
  });

  const lessons = useLessons();
  const lessonRecurrences = useRecurrences();
  const nextLessonDateValue = useMemo(() => {
    if (!subjectId) return undefined;
    return nextLessonDate(lessonRecurrences ?? [], {
      subjectId,
      after: rec.startDate,
      lessons: lessons ?? [],
    });
  }, [lessons, lessonRecurrences, subjectId, rec.startDate]);

  const recurrence = useMemo(() => buildRecurrence(rec, nextLessonDateValue), [rec, nextLessonDateValue]);

  const errors = useMemo(() => [
    ...taskErrors({ subjectId, linkType, itemId, collectionId, title, date: rec.startDate, plan }, t),
    ...recurrenceErrors(rec, nextLessonDateValue, t),
  ], [subjectId, linkType, itemId, collectionId, title, plan, rec, nextLessonDateValue, t]);

  const handleCancel = useGoBack();

  // Problems are listed only after a save attempt, then focused so the musician sees what is missing.
  const [tempoRule,setTempoRule] = useState<TempoProgressionRule>();
  const [skip,setSkip] = useState<SkipSettings>({});
  const skipFallback = useSkipFallback();
  const [tempoValid,setTempoValid] = useState(true);
  const [saving, setSaving] = useLock();
  const [attempted, setAttempted] = useState(false);
  const save = async () => {
    if (saving) return;
    if (errors.length || (rec.enabled && !tempoValid) || subjectId === undefined) {
      setAttempted(true);
      const first = !subjectId ? "task-subject" : !title.trim() ? "task-title" : "task-errors";
      requestAnimationFrame(() => focusById(first));
      return;
    }
    const baseTask = {
      subjectId,
      linkType,
      itemId: linkType === "item" ? itemId : undefined,
      collectionId: linkType === "collection" ? collectionId : undefined,
      title: title.trim(),
      plan,
      importance,
      executionNotes: executionNotes.trim() || undefined,
    };
    if (!setSaving(true)) return;
    try {
      if (recurrence && tempoRule) tempoRuleSchema.parse(tempoRule);
      const firstId = await tasksService.create({
        ...baseTask,
        date: recurrence ? recurrence.startDate : rec.startDate,
        recurrence,
        ...(recurrence && { subtaskOrder }),
        tempoRule: recurrence ? tempoRule : undefined,
        ...(recurrence && skip),
      });
      if (prefill?.assignmentId) {
        await lessonsService.linkTask(prefill.assignmentId, firstId);
      }
      toast.success(recurrence ? t("toast.recurringTaskCreated") : t("toast.taskAdded"));
      handleCancel();
    } catch (err) {
      toast.error((err as Error).message);
    } finally { setSaving(false); }
  };


  return (
    <View style={styles.padded}>
      <PageHeader
        title={t("tasks.newTask")} />

      <View
        style={[styles.card, wide && styles.paddedWide]}>
        <Grid columns={wide ? 2 : 1} gap={16}>
          <TaskSubjectField subjects={subjects} value={subjectId} attempted={attempted}
            onChange={(id) => { setSubjectId(id); setItemId(undefined); setSegmentIds([]); setCollectionId(undefined); }} />
        </Grid>

        <View style={styles.ruled}>
          <LinkTargetFields
            subjectId={subjectId}
            linkType={linkType}
            setLinkType={setLinkType}
            itemId={itemId}
            setItemId={setItemId}
            segmentIds={segmentIds}
            setSegmentIds={setSegmentIds}
            collectionId={collectionId}
            setCollectionId={setCollectionId} />
        </View>

        <Grid style={styles.ruled} columns={wide ? 2 : 1} gap={16}>
          <View style={styles.stack}>
            <Label htmlFor="task-title" textStyle={styles.xsMedium}>{t("common.title")}</Label>
            <Input id="task-title" value={title} placeholder={t("tasks.taskTitle")}
              aria-invalid={(attempted && !title.trim()) || undefined} aria-describedby={attempted && !title.trim() ? "task-errors" : undefined} onChangeText={(value) => { setTitleTouched(true); setTitle(value); }} onSubmit={() => void save()} />
          </View>
          <View style={styles.stack}>
            <Label htmlFor="task-date" textStyle={styles.xsMedium}>{t(rec.enabled ? "teacher.startDate" : "common.date")}</Label>
            <DateField id="task-date" value={rec.startDate} onChange={(value) => setRec({ startDate: value })} />
          </View>
        </Grid>

        {plan.length > 0 && (<View style={styles.ruled}>
            <PlanEditor plan={plan} onChange={setPlan} sections={selectedSegments} subject={selectedSubject}
              order={rec.enabled ? subtaskOrder : undefined} onOrderChange={setSubtaskOrder} />
          </View>)}

        <TaskDetailsFields importance={importance} onImportance={setImportance} notes={executionNotes} onNotes={setExecutionNotes} />

        <View style={styles.spaced}>
          <RecurrenceFields state={rec} setState={setRec} nextLessonDate={nextLessonDateValue} />
          {rec.enabled && (<EditSection label={t("schedule.advanced")} summary={[tempoRule?.enabled && t("tempo.title"), skip.skipLevels && t("skip.title")].filter(Boolean).join(" · ") || t("schedule.defaults")}>
              <TempoProgressionFields value={tempoRule} onChange={setTempoRule} onValidityChange={setTempoValid} disabled={saving} />
              <SkipLevelsFields inherit value={skip} onChange={setSkip} fallback={skipFallback} />
            </EditSection>)}
          <View style={styles.ruled2} />
        </View>
        <TaskFormActions errors={attempted ? errors : []} onCancel={handleCancel} onSubmit={() => void save()}
          disabled={saving || (rec.enabled && !tempoValid)} submitLabel={t("tasks.addTask")} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  card: { maxWidth: 920, borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft },
  paddedWide: { padding: 24 },
  ruled: { marginTop: 24, borderTopWidth: 1, borderColor: colors.border, paddingTop: 24 },
  stack: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  spaced: { marginTop: 24 },
  ruled2: { borderTopWidth: 1, borderColor: colors.border },
});
