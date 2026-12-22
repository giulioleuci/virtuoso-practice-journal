import { StyleSheet } from "react-native";
import { getDefaultWeekStartsOn } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { weekdayName } from "./weekday";
import { Grid, Press } from "@/ui/elements";
import { colors, radius, sizes } from "@/ui/theme";

/** Seven toggles, week start by language (0 = Sunday). Shared by the repeat sheet and the routine's "when" sheet. */
export function WeekdayPicker({ days, onToggle, label }: {
  days: readonly number[];
  onToggle: (day: number, on: boolean) => void;
  label: string;
}) {
  const { lang } = useI18n();
  const order = getDefaultWeekStartsOn(lang) === 1 ? [1, 2, 3, 4, 5, 6, 0] : [0, 1, 2, 3, 4, 5, 6];
  return (
    <Grid role="group" aria-label={label} columns={7} gap={4}>
      {order.map((day) => {
        const on = days.includes(day);
        return (
          <Press key={day} aria-pressed={on} aria-label={weekdayName(day, lang, "long")} onPress={() => onToggle(day, !on)}
            style={[styles.bordered, on ? styles.panel : styles.panel2]} textStyle={[styles.xsMedium, on ? styles.primaryForeground : styles.muted]}>
            {weekdayName(day, lang)}
          </Press>
        );
      })}
    </Grid>
  );
}

const styles = StyleSheet.create({
  bordered: { minHeight: 48, borderRadius: radius.md, borderWidth: 1, paddingHorizontal: 2, borderColor: colors.border, alignItems: "center", justifyContent: "center" },
  panel: { borderColor: colors.primary, backgroundColor: colors.primary },
  panel2: { borderColor: colors.input, backgroundColor: colors.background },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  primaryForeground: { color: colors.primaryForeground },
  muted: { color: colors.mutedForeground },
});
