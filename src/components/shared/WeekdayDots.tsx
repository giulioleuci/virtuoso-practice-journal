import { StyleSheet, View } from "react-native";
import { weekdayName } from "@/components/schedule/weekday";
import { Text } from "@/ui/elements";
import { alpha, colors, radius } from "@/ui/theme";

const WEEK = [1, 2, 3, 4, 5, 6, 0];

/** Seven weekday initials, Monday first: the chosen days are inked, the rest faint. Replaces a comma list of day names. */
export function WeekdayDots({ days, lang }: { days: number[]; lang: string }) {
  const on = new Set(days);
  return (
    <View role="img" aria-label={WEEK.filter(d => on.has(d)).map(d => weekdayName(d, lang, "long")).join(", ")} style={styles.row}>
      {WEEK.map(d => (
        <View key={d} aria-hidden style={[styles.centered, on.has(d) && styles.panel]}>
          <Text style={[styles.tinySemiboldCaps, on.has(d) ? styles.primary : styles.faint]}>{weekdayName(d, lang, "narrow")}</Text>
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", gap: 2 },
  centered: { height: 16, width: 16, alignItems: "center", justifyContent: "center", borderRadius: radius.full },
  panel: { backgroundColor: alpha(colors.primary, 0.15) },
  tinySemiboldCaps: { fontWeight: "600", textTransform: "uppercase", fontSize: 10, lineHeight: 10 },
  primary: { color: colors.primary },
  faint: { color: alpha(colors.mutedForeground, 0.5) },
});
