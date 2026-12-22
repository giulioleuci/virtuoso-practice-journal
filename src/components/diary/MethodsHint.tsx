import { useState } from "react";
import { type StyleProp, type ViewStyle, StyleSheet, View } from "react-native";
import { toast } from "@/ui/toast";
import { Layers } from "@/ui/icons";
import type { Task } from "@/domain/entities/task";
import { emptyEntry, entryKey, entryLabel, withHintedMethods, type MethodHint } from "@/domain/logic/plan";
import { studyRoutinesService, tasksService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useBusyAction } from "@/hooks/useBusyAction";
import { Button } from "@/components/ui/button";
import { Text } from "@/ui/elements";
import { alpha, colors, radius, sizes } from "@/ui/theme";

/** The last time this series or routine was studied, methods were added on the fly: offers them as the default from now on
 *  (a routine: in its pool, from tomorrow on; a recurrence: in the following occurrences). Gone once the plan holds them or a later run skips them. */
export function MethodsHint({ task, hints, style, onApplied }: { task: Task; hints?: MethodHint[]; style?: StyleProp<ViewStyle>; onApplied?: (hints: MethodHint[]) => void }) {
  const { t } = useI18n();
  const sections = usePresentationRead("library.segments", [task.itemId]);
  const [busy, run] = useBusyAction();
  const [hidden, setHidden] = useState(false);
  if (task.done || hidden || !hints?.length) return null;
  const lines = hints.map((hint) => ({ key: entryKey(hint), where: task.plan.length > 1 ? entryLabel(hint, sections ?? []) : undefined, names: hint.methods.join(", ") }));
  const apply = () => run(async () => {
    const plan = withHintedMethods(task.plan.length ? task.plan : [emptyEntry()], hints);
    await tasksService.update(task.id!, { plan, subjectId: task.subjectId, itemId: task.itemId, collectionId: task.collectionId }, undefined, task.studyRoutineId === undefined);
    if (task.studyRoutineId !== undefined) await studyRoutinesService.addMethods(task.studyRoutineId, hints, task.itemId);
    onApplied?.(hints);
    toast.success(t(task.studyRoutineId !== undefined ? "methods.hintAppliedRoutine" : "methods.hintApplied"));
  });
  return (
    <View role="status" style={[styles.panelRow, style]}>
      <Layers style={styles.spaced} size={14} color={colors.primary} />
      <View style={styles.stack}>
        <Text style={styles.xsMedium}>{t("methods.hintAdded")}</Text>
        {lines.map((line) => <Text key={line.key} style={styles.xs}>{line.where && <Text style={styles.muted}>{line.where}: </Text>}{line.names}</Text>)}
        <View style={styles.rowWrap}>
          <Button size="sm" disabled={busy} onPress={() => void apply()}>{t("methods.hintApply")}</Button>
          <Button size="sm" variant="ghost" disabled={busy} onPress={() => setHidden(true)}>{t("wholeHint.ignore")}</Button>
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  panelRow: { alignItems: "flex-start", borderRadius: radius.md, borderWidth: 1, borderColor: alpha(colors.primary, 0.3), backgroundColor: alpha(colors.primary, 0.05), paddingHorizontal: 12, paddingVertical: 8, flexDirection: "row", gap: 8 },
  spaced: { marginTop: 2 },
  stack: { flex: 1, gap: 4 },
  xsMedium: { ...sizes.xs, fontWeight: "500" },
  xs: { ...sizes.xs },
  muted: { color: colors.mutedForeground },
  rowWrap: { flexWrap: "wrap", paddingTop: 4, flexDirection: "row", gap: 8 },
});
