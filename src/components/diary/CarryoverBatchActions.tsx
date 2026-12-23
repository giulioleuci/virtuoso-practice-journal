import { useLock } from "@/hooks/useLock";
import { StyleSheet, View } from "react-native";
import type { Task } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { tasksService } from "@/lib/services";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { CarryOverIcon, HideIcon } from "@/lib/icons";
import { toast } from "@/ui/toast";
import { colors, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

export function CarryoverBatchActions({ tasks, todayKey, selectedIds, onSelectionChange }: {
  tasks: Task[];
  todayKey: string;
  selectedIds: number[];
  onSelectionChange: (ids: number[]) => void;
}) {
  const wide = useWide();
  const { t } = useI18n();
  const [busy, setBusy] = useLock();
  const ids = tasks.flatMap(task => task.id === undefined ? [] : [task.id]);
  const selected = tasks.filter(task => task.id !== undefined && selectedIds.includes(task.id));
  const allSelected = ids.length > 0 && selected.length === ids.length;
  const apply = async (archive: boolean) => {
    if (busy || !selected.length) return;
    if (!setBusy(true)) return;
    const completed: number[] = [];
    try {
      for (const task of selected) {
        if (task.id === undefined) continue;
        if (archive) await tasksService.skip(task.id);
        else await tasksService.carryOver(task, todayKey);
        completed.push(task.id);
      }
      toast.success(t(archive ? "toast.ignored" : "toast.movedToToday"));
    } catch {
      toast.error(t("diary.batchError"));
    } finally {
      onSelectionChange(selectedIds.filter(id => !completed.includes(id)));
      setBusy(false);
    }
  };
  return (
    <View style={styles.ruledStack} aria-busy={busy}>
      <LabelRow style={styles.row} textStyle={styles.small}>
        <Checkbox checked={allSelected ? true : selected.length ? "indeterminate" : false}
          disabled={busy} onCheckedChange={() => onSelectionChange(allSelected ? [] : ids)} />
        {t("diary.selectAll", { count: ids.length })}
      </LabelRow>
      {!!selected.length && <View style={styles.rowWrap}>
        <Button size="sm" disabled={busy} onPress={() => apply(false)} style={!wide && styles.sizedPhone}>
          <CarryOverIcon />{t("diary.moveSelected", { count: selected.length })}
        </Button>
        <Button size="sm" variant="outline" disabled={busy} onPress={() => apply(true)} style={!wide && styles.sizedPhone}>
          <HideIcon />{t("diary.archiveSelected")}
        </Button>
      </View>}
    </View>
  );
}

const styles = StyleSheet.create({
  ruledStack: { marginBottom: 12, borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border, paddingVertical: 12, gap: 8 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8, alignSelf: "flex-start" },
  small: { ...sizes.sm },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  sizedPhone: { minHeight: 44 },
});
