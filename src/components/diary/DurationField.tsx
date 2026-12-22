import { StyleSheet, View } from "react-native";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useI18n } from "@/lib/i18n";
import { Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";

/** Practice time in minutes. Empty means "not timed" (missing is not zero); an untouched value keeps its exact ms. */
export function DurationField({ value, onChange }: { value?: number; onChange: (ms?: number) => void }) {
  const { t } = useI18n();
  return (
    <View style={styles.stack}>
      <Label htmlFor="session-duration" textStyle={styles.xsMediumForeground}>{t("session.duration")}</Label>
      <Input id="session-duration" value={value === undefined ? "" : Math.round(value / 60000)} number onChangeText={(value) => onChange(value === "" ? undefined : Math.min(600, Math.max(0, Math.round(Number(value)))) * 60000)} style={styles.numeric} />
      <Text style={styles.xsMuted}>{t("session.durationHint")}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 6 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], width: 112 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
});
