import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { ChevronLeft, ChevronRight } from "@/ui/icons";
import { LANG_LOCALE, addDays, dayKey, getDefaultWeekStartsOn, parseDayKey, startOfWeek } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { useTasksInRange } from "@/presentation/hooks/useEntities";
import { Grid, Press, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

/** The week of the selected date, full width; a dot marks days that already have tasks. */
export function WeekStrip({ date, onSelect }: {
  date: string;
  onSelect: (date: string) => void;
}) {
  const { t, lang } = useI18n();
  const days = useMemo(() => {
    const start = startOfWeek(parseDayKey(date), getDefaultWeekStartsOn(lang));
    const locale = LANG_LOCALE[lang];
    return Array.from({ length: 7 }, (_, i) => {
      const d = dayKey(addDays(start, i)), dt = parseDayKey(d);
      return { d, num: dt.getDate(), short: dt.toLocaleDateString(locale, { weekday: "short" }), long: dt.toLocaleDateString(locale, { weekday: "long", day: "numeric", month: "long" }) };
    });
  }, [date, lang]);
  const tasks = useTasksInRange(days[0].d, days[6].d);
  const withTasks = useMemo(() => new Set((tasks ?? []).map((task) => task.date)), [tasks]);
  const shift = (n: number) => onSelect(dayKey(addDays(parseDayKey(date), n)));

  return (
    <View style={styles.row} role="group" aria-label={t("week.label")}>
      <Press onPress={() => shift(-7)} aria-label={t("week.prev")} style={styles.centered} hitSlop={8} textStyle={styles.muted}>
        <ChevronLeft />
      </Press>
      <Grid style={styles.grow} columns={7} gap={4}>
        {days.map(({ d, num, short, long }) => {
          const active = d === date;
          return (
            <Press
              key={d}
              onPress={() => onSelect(d)}
              aria-current={active}
              aria-label={`${long}${withTasks.has(d) ? `, ${t("week.hasTasks")}` : ""}`}
              style={[styles.centered2, active && styles.panel]} textStyle={[styles.xs, active ? styles.primaryForeground : styles.muted]}>
              <Text style={styles.text}>{short}</Text>
              <Text style={[styles.numericBaseMedium, !active && styles.foreground]}>{num}</Text>
              <View style={[styles.box, active ? styles.panel2 : styles.panel, !withTasks.has(d) && styles.none]} />
            </Press>
          );
        })}
      </Grid>
      <Press onPress={() => shift(7)} aria-label={t("week.next")} style={styles.centered} hitSlop={8} textStyle={styles.muted}>
        <ChevronRight />
      </Press>
    </View>
  );
}

const styles = StyleSheet.create({
  none: { opacity: 0 },
  row: { width: "100%", alignItems: "center", flexDirection: "row" },
  centered: { height: 48, width: 32, alignItems: "center", justifyContent: "center", borderRadius: radius.lg },
  muted: { color: colors.mutedForeground },
  grow: { flex: 1 },
  centered2: { minHeight: 48, borderRadius: radius.lg, paddingVertical: 4, alignItems: "center", justifyContent: "center" },
  panel: { backgroundColor: colors.primary },
  xs: { textAlign: "center", ...sizes.xs },
  primaryForeground: { color: colors.primaryForeground },
  text: { textTransform: "capitalize" },
  numericBaseMedium: { fontFamily: fonts.numeric, fontWeight: "500", fontSize: 16, lineHeight: 20 },
  foreground: { color: colors.foreground },
  box: { marginTop: 2, height: 4, width: 4, borderRadius: radius.full, alignSelf: "center" },
  panel2: { backgroundColor: colors.primaryForeground },
});
