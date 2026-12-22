import { StyleSheet, View } from "react-native";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { useI18n } from "@/lib/i18n";
import type { SkipLevels, SkipSettings } from "@/domain/logic/skipAlert";
import { Grid, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/**
 * Settings of the skipped-task notice: three thresholds (skipped occurrences in a row) for the severity levels,
 * and the look-back days of the soft "sometimes skipped" notice. `inherit`: empty `value` means "use the Settings values".
 */
export function SkipLevelsFields({ value, onChange, fallback, inherit = false }: {
  value: SkipSettings; onChange: (value: SkipSettings) => void; fallback: Required<SkipSettings>; inherit?: boolean;
}) {
  const { t } = useI18n();
  const custom = !inherit || value.skipLevels !== undefined || value.skipWindow !== undefined || value.skipRunDays !== undefined;
  const levels = value.skipLevels ?? fallback.skipLevels;
  const days = value.skipWindow ?? fallback.skipWindow;
  const runDays = value.skipRunDays ?? fallback.skipRunDays;
  const shown: Required<SkipSettings> = { skipLevels: levels, skipWindow: days, skipRunDays: runDays };
  return (
    <View style={styles.stack}>
      <View style={styles.rowBetween}>
        <View style={styles.box}>
          <Text style={styles.smallMedium}>{t("skip.title")}</Text>
          <Text style={styles.xsMuted}>{t(inherit ? "skip.hintSeries" : "skip.hint")}</Text>
        </View>
        {inherit && <Switch aria-label={t("skip.custom")} checked={custom} onCheckedChange={(on) => onChange(on ? fallback : {})} />}
      </View>
      {custom && (<>
          <Grid columns={3} gap={12}>
            {levels.map((n, i) => (
              <LabelRow key={i} style={styles.stack2} textStyle={styles.small}>{t("skip.level", { n: i + 1 })}
                <Input value={n} number onChangeText={(value) => { const v = parseFloat(value); if (Number.isInteger(v) && v >= 1) onChange({ ...shown, skipLevels: levels.map((x, j) => (j === i ? v : x)) as SkipLevels }); }} style={styles.numeric} />
              </LabelRow>
            ))}
          </Grid>
          <LabelRow style={styles.stack2} textStyle={styles.small}>{t("skip.runDays")}
            <Input value={runDays} number onChangeText={(value) => { const v = parseFloat(value); if (Number.isInteger(v) && v >= 1) onChange({ ...shown, skipRunDays: v }); }} style={styles.numeric2} />
            <Text style={styles.xsMuted}>{t("skip.runDaysHint")}</Text>
          </LabelRow>
          <LabelRow style={styles.stack2} textStyle={styles.small}>{t("skip.window")}
            <Input value={days} number onChangeText={(value) => { const v = parseFloat(value); if (Number.isInteger(v) && v >= 0) onChange({ ...shown, skipWindow: v }); }} style={styles.numeric2} />
            <Text style={styles.xsMuted}>{t("skip.windowHint")}</Text>
          </LabelRow>
        </>)}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { marginTop: 24, gap: 12 },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  box: { flexShrink: 1 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  stack2: { gap: 6 },
  small: { ...sizes.sm },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  numeric2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], width: 96 },
});
