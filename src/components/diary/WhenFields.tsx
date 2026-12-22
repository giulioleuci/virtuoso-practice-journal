import { StyleSheet, View } from "react-native";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { REPEAT_PRESETS, type RepeatPreset, type When } from "@/lib/domain/taskPresets";
import { useI18n } from "@/lib/i18n";
import { DateField, Radio } from "@/components/ui/input";
import { Text } from "@/ui/elements";
import { shared, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";


/** "When" and "Repeat" controls shared by quick add and bulk add. */
export function WhenFields({ when, custom, repeat, onWhen, onCustom, onRepeat }: {
  when: When;
  custom: string;
  repeat: RepeatPreset;
  onWhen: (when: When) => void;
  onCustom: (date: string) => void;
  onRepeat: (preset: RepeatPreset) => void;
}) {
  const { t } = useI18n();
  return (
    <>
      <View style={styles.rowWrap} role="group">
        <Text style={shared.srOnly}>{t("quick.when")}</Text>
        {(["today", "tomorrow", "custom"] as const).map((w) => (
          <LabelRow key={w} style={styles.row} textStyle={styles.small}>
            <Radio checked={when === w} onChange={() => onWhen(w)} />
            {t(w === "today" ? "common.today" : w === "tomorrow" ? "quick.tomorrow" : "quick.pickDate")}
          </LabelRow>
        ))}
        {when === "custom" && (<DateField value={custom} aria-label={t("quick.dateLabel")} onChange={onCustom} />)}
      </View>
      <LabelRow style={styles.stack} textStyle={styles.xsMedium}>
        {t("quick.repeat")}
        <Select value={repeat} onValueChange={(value) => onRepeat(value as RepeatPreset)}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent>
          {REPEAT_PRESETS.map((p) => <SelectItem key={p} value={String(p)}>{t(`quick.repeat.${p}`)}</SelectItem>)}
        </SelectContent></Select>
      </LabelRow>
    </>
  );
}

const styles = StyleSheet.create({
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 16, rowGap: 8 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
  small: { fontSize: 13, lineHeight: 19.5 },
  stack: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
});
