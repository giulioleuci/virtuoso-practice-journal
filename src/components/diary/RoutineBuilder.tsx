import { useState } from "react";
import { focusById } from "@/ui/focus";
import { Check } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { tempoRuleSchema } from "@/lib/schemas";
import type { StudyRoutine } from "@/domain/entities/studyRoutine";
import { today } from "@/lib/date";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { ApplyScopeSection } from "@/components/schedule/ApplyScopeSection";
import { EditSection } from "@/components/schedule/EditSection";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { nativeSelect } from "./WhenFields";
import { RoutineAdvancedEditor } from "./routine/RoutineAdvancedEditor";
import { RoutineGroupsEditor } from "./routine/RoutineGroupsEditor";
import { RoutineMaterialsEditor } from "./routine/RoutineMaterialsEditor";
import { RoutineWhenEditor } from "./routine/RoutineWhenEditor";
import { useRoutineDraft } from "./routine/useRoutineDraft";
import { Form, Div, Label, P, Ul, Li } from "@/ui/html";

/** Routine editor: a summary of four rows, each opening one sheet (groups, materials, when, advanced). */
export function RoutineBuilder({ initial, onDone, onCancel }: {
  initial?: StudyRoutine;
  onDone: () => void;
  onCancel: () => void;
}) {
  const d = useRoutineDraft(initial);
  const { t, missing } = d;
  const [attempted, setAttempted] = useState(false);

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    if (d.submitting) return;
    if (d.errors.length || !d.tempoValid || d.subject === undefined) {
      setAttempted(true);
      const first = missing.groups.length ? "routine-groups" : missing.materials.length ? "routine-materials" : missing.when.length ? "routine-when" : "routine-scope";
      requestAnimationFrame(() => focusById(first));
      return;
    }
    if (d.tempoRule) tempoRuleSchema.parse(d.tempoRule);
    if (await d.save()) {
      toast.success(t(d.isEdit ? "toast.routineUpdated" : "toast.routineCreated"));
      onDone();
    } else toast.error(t("quick.failed"));
  };

  const hint = (list: string[]) => list.length ? list.join(" · ") : undefined;
  const groupNames = d.groups.map((g) => g.name || t("routine.groupFallback")).join(", ");

  return (
    <>
    <Form onSubmit={save} className="min-w-0 max-w-[920px] rounded-lg bg-card p-4 shadow-soft sm:p-6">
      <Div className="grid gap-4 sm:grid-cols-2">
        <Label className="grid gap-1.5 text-xs font-medium">
          {t("studyRoutine.name")}
          <Input value={d.name} onChange={(e) => d.setName(e.target.value)} maxLength={100} placeholder={d.suggestedName} />
        </Label>
        <Label className="grid gap-1.5 text-xs font-medium">
          {t("common.subject")}
          <SubjectSelect subjects={d.subjects} value={d.subject} onChange={d.changeSubject} className={nativeSelect} />
        </Label>
      </Div>

      <Div className="mt-6">
        <EditSection id="routine-groups" label={t("routine.groups")} summary={groupNames || "—"} hint={hint(missing.groups)}>
          <RoutineGroupsEditor d={d} />
        </EditSection>
        <EditSection id="routine-materials" label={t("routine.materials")} summary={t("routine.previewPool", { count: d.poolSize })} hint={hint(missing.materials)}>
          <RoutineMaterialsEditor d={d} />
        </EditSection>
        <EditSection id="routine-when" label={t("routine.when")}
          summary={d.activeDays.length ? `${d.activeDays.map(d.short).join(", ")} · ${d.regular ? t("routine.perDayFixed", { n: d.dayTotal(d.firstDay) }) : t("routine.irregularWeek")}` : "—"}
          hint={hint(missing.when) ?? (d.warnings.length ? t("routine.warningsTitle") : undefined)}>
          <RoutineWhenEditor d={d} />
        </EditSection>
        <EditSection id="routine-advanced" label={t("schedule.advanced")}
          summary={[t("routine.optionsSummary", { weeks: d.weeks, cap: d.cap }), t(`studyRoutine.adaptivity${d.adaptivity[0].toUpperCase()}${d.adaptivity.slice(1)}`), d.tempoRule?.enabled && t("tempo.title")].filter(Boolean).join(" · ")}
          title={t("routine.options")}>
          <RoutineAdvancedEditor d={d} />
        </EditSection>
        {d.isEdit && <ApplyScopeSection id="routine-scope" scope={d.scope} onChange={d.setScope} day={today()} />}
        <Div className="border-t border-border" />
      </Div>

      <P className="mt-4 text-sm tabular-nums">{t("routine.previewMax", { n: d.perWeek * d.weeks, weeks: d.weeks })}</P>
      <P className="mt-1 text-xs text-muted-foreground">{t("routine.previewNote")}</P>
      {attempted && d.errors.length > 0 && <P role="alert" className="mt-4 text-sm text-warning">{t("routine.errorsTitle")}</P>}

      <FloatingActions className="flex-wrap [&>button]:h-auto [&>button]:min-h-11 [&>button]:min-w-0 [&>button]:whitespace-normal">
        <Button type="button" variant="ghost" onClick={onCancel}>{t("common.cancel")}</Button>
        <Button type="submit" disabled={d.submitting}><Check />{t(d.isEdit ? "routine.save" : "routine.create")}</Button>
      </FloatingActions>
    </Form>

    <ConfirmDialog open={d.uniformOpen} onOpenChange={d.setUniformOpen} title={t("routine.uniformize")} description={t("routine.uniformizeDesc", { day: d.firstDay === undefined ? "" : d.dayName(d.firstDay) })}
        confirmLabel={t("common.confirm")} destructive={false} onConfirm={() => d.copyDay(d.firstDay, d.activeDays)}>
        <Ul className="text-sm tabular-nums">{d.uniformChanges.map((c) => <Li key={c}>{c}</Li>)}</Ul>
    </ConfirmDialog>
    </>
  );
}
