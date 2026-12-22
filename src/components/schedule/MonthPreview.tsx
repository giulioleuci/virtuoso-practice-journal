import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { ChevronLeft, ChevronRight } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { addDays, dayKey, getDefaultWeekStartsOn, parseDayKey, startOfWeek, today as todayKey } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { weekdayName } from "./weekday";
import { Grid, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

/** One month with the days that get an activity marked; previous and next month are plain buttons. */
export function MonthPreview({ dates, anchor }: { dates: ReadonlySet<string>; anchor: string }) {
  const { t, lang } = useI18n();
  const [offset, setOffset] = useState(0);
  const base = parseDayKey(anchor);
  const first = new Date(base.getFullYear(), base.getMonth() + offset, 1);
  const weekStart = getDefaultWeekStartsOn(lang);
  const cells: Date[] = [];
  for (let day = startOfWeek(first, weekStart); cells.length < 42; day = addDays(day, 1)) {
    if (cells.length % 7 === 0 && day.getMonth() !== first.getMonth() && day > first) break;
    cells.push(day);
  }
  const today = todayKey();
  const heads = cells.slice(0, 7);
  return (
    <View role="group" aria-label={t("schedule.monthPreview")}>
      <View style={styles.rowBetween}>
        <Button size="icon" variant="ghost" aria-label={t("schedule.prevMonth")} onPress={() => setOffset(offset - 1)}><ChevronLeft /></Button>
        <Text style={styles.smallMedium} aria-live="polite">{first.toLocaleDateString(lang, { month: "long", year: "numeric" })}</Text>
        <Button size="icon" variant="ghost" aria-label={t("schedule.nextMonth")} onPress={() => setOffset(offset + 1)}><ChevronRight /></Button>
      </View>
      <Grid columns={7} gap={4}>
        {heads.map((d) => <Text key={d.getDay()} aria-hidden style={styles.xsMuted}>{weekdayName(d.getDay(), lang).slice(0, 2)}</Text>)}
        {cells.map((d) => {
          const key = dayKey(d), marked = dates.has(key), inMonth = d.getMonth() === first.getMonth();
          return (
            <View key={key} aria-label={marked ? d.toLocaleDateString(lang, { weekday: "long", day: "numeric", month: "long" }) : undefined}
              style={[styles.centered, !inMonth && styles.box, marked && styles.panel, key === today && !marked && styles.box2]}>
              <Text style={[styles.numericXs, marked ? styles.primaryForeground : styles.foreground]}>{d.getDate()}</Text>
            </View>
          );
        })}
      </Grid>
    </View>
  );
}

const styles = StyleSheet.create({
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  smallMedium: { fontWeight: "500", textTransform: "capitalize", ...sizes.sm, flexShrink: 1 },
  xsMuted: { textAlign: "center", ...sizes.xs, color: colors.mutedForeground, paddingBottom: 4 },
  centered: { height: 36, width: 36, alignItems: "center", justifyContent: "center", borderRadius: radius.full, alignSelf: "center" },
  box: { opacity: 0.3 },
  panel: { backgroundColor: colors.primary },
  box2: { outlineWidth: 1, outlineColor: colors.primary },
  numericXs: { textAlign: "center", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs },
  primaryForeground: { color: colors.primaryForeground },
  foreground: { color: colors.foreground },
});
