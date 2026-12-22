import { StyleSheet, View } from "react-native";
import { ArrowDown, ArrowUp } from "@/ui/icons";
import { SUBTASK_ORDERS, type SubtaskOrder } from "@/domain/entities/task";
import { subtaskOrderLabel } from "@/lib/constants";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { NativeSelect, Option } from "@/components/ui/select";
import { sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

export function SubtaskOrderSelect({ value, onChange }: { value: SubtaskOrder; onChange: (order: SubtaskOrder) => void }) {
  const { t } = useI18n();
  return (
    <LabelRow style={styles.stack} textStyle={styles.xsMedium}>
      {t("tasks.subtaskOrder")}
      <NativeSelect value={value} onValueChange={(value) => onChange(SUBTASK_ORDERS.find(order => order === value) ?? "library")}>
        {SUBTASK_ORDERS.map(order => <Option key={order} value={order}>{t(subtaskOrderLabel[order])}</Option>)}
      </NativeSelect>
    </LabelRow>
  );
}

export function SubtaskMoveButtons({ label, index, count, onMove }: { label: string; index: number; count: number; onMove: (index: number) => void }) {
  const { t } = useI18n();
  return (
    <View style={styles.row}>
      <Button variant="ghost" size="icon" aria-disabled={index === 0} aria-label={`${t("segments.moveUp")}: ${label}`} onPress={() => index > 0 && onMove(index - 1)}><ArrowUp /></Button>
      <Button variant="ghost" size="icon" aria-disabled={index === count - 1} aria-label={`${t("segments.moveDown")}: ${label}`} onPress={() => index < count - 1 && onMove(index + 1)}><ArrowDown /></Button>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  row: { flexDirection: "row" },
});
