import { useState } from "react";
import { StyleSheet, View } from "react-native";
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
import { RoutineAdvancedEditor } from "./routine/RoutineAdvancedEditor";
import { RoutineGroupsEditor } from "./routine/RoutineGroupsEditor";
import { RoutineMaterialsEditor } from "./routine/RoutineMaterialsEditor";
import { RoutineWhenEditor } from "./routine/RoutineWhenEditor";
import { useRoutineDraft } from "./routine/useRoutineDraft";
import { Grid, Text } from "@/ui/elements";
import { colors, fonts, radius, shadows, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** Routine editor: a summary of four rows, each opening one sheet (groups, materials, when, advanced). */
export function RoutineBuilder({ initial, onDone, onCancel }: {
  initial?: StudyRoutine;
  onDone: () => void;
  onCancel: () => void;
}) {
  const wide = useWide();
  const d = useRoutineDraft(initial);
  const { t, missing } = d;
  const [attempted, setAttempted] = useState(false);

  const save = async () => {
    if (d.submitting) return;
    if (d.errors.length || !d.tempoValid || d.subject === undefined) {
      setAttempted(true);
      const first = missing.groups.length ? "routine-groups" : missing.materials.length ? "routine-materials" : missing.when.length ? "routine-when" : "routine-scope";
      requestAnimationFrame(() => focusById(first));
      return;
    }
    if (d.tempoRule) tempoRuleSchema.parse(d.tempoRule);
    const saved = await d.save();
    if (saved) {
      toast.success(t(d.isEdit ? "toast.routineUpdated" : "toast.routineCreated"));
      onDone();
    } else if (saved === false) toast.error(t("quick.failed"));
  };

  const hint = (list: string[]) => list.length ? list.join(" · ") : undefined;
  const groupNames = d.groups.map((g) => g.name || t("routine.groupFallback")).join(", ");

  return (
    <>
    <View style={[styles.card, wide && styles.paddedWide]}>
      <Grid columns={wide ? 2 : 1} gap={16}>
        <LabelRow style={styles.stack} textStyle={styles.xsMedium}>
          {t("studyRoutine.name")}
          <Input value={d.name} maxLength={100} placeholder={d.suggestedName} onChangeText={d.setName} onSubmit={() => void save()} />
        </LabelRow>
        <LabelRow style={styles.stack} textStyle={styles.xsMedium}>
          {t("common.subject")}
          <SubjectSelect subjects={d.subjects} value={d.subject} onChange={d.changeSubject} />
        </LabelRow>
      </Grid>

      <View style={styles.spaced}>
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
        <View style={styles.ruled} />
      </View>

      <Text style={styles.numericSmall}>{t("routine.previewMax", { n: d.perWeek * d.weeks, weeks: d.weeks })}</Text>
      <Text style={styles.xsMuted}>{t("routine.previewNote")}</Text>
      {attempted && d.errors.length > 0 && <Text role="alert" style={styles.smallWarning}>{t("routine.errorsTitle")}</Text>}

      <FloatingActions style={styles.box}>
        <Button variant="ghost" onPress={onCancel}>{t("common.cancel")}</Button>
        <Button disabled={d.submitting} onPress={() => void save()}><Check />{t(d.isEdit ? "routine.save" : "routine.create")}</Button>
      </FloatingActions>
    </View>

    <ConfirmDialog open={d.uniformOpen} onOpenChange={d.setUniformOpen} title={t("routine.uniformize")} description={t("routine.uniformizeDesc", { day: d.firstDay === undefined ? "" : d.dayName(d.firstDay) })}
        confirmLabel={t("common.confirm")} destructive={false} onConfirm={() => d.copyDay(d.firstDay, d.activeDays)}>
        <View role="list">{d.uniformChanges.map((c) => <Text key={c} style={styles.numericSmall2} role="listitem">{c}</Text>)}</View>
    </ConfirmDialog>
    </>
  );
}

const styles = StyleSheet.create({
  card: { maxWidth: 920, borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft },
  paddedWide: { padding: 24 },
  stack: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  spaced: { marginTop: 24 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, marginTop: 16 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, marginTop: 4 },
  smallWarning: { color: colors.warning, ...sizes.sm, marginTop: 16 },
  box: { flexWrap: "wrap" },
  numericSmall2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
});
