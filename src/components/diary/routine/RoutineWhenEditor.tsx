import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { Copy } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { MonthPreview } from "@/components/schedule/MonthPreview";
import { NumberStepper } from "@/components/schedule/NumberStepper";
import { WeekdayPicker } from "@/components/schedule/WeekdayPicker";
import { addDays, dayKey, parseDayKey } from "@/lib/date";
import { DAYS, MAX_PER_CELL, WEEKDAYS, type RoutineDraft } from "./useRoutineDraft";
import { Grid, Press, Text } from "@/ui/elements";
import { colors, fonts, sizes, shared } from "@/ui/theme";

/** Sheet content: the study days, how many of each group per day, and the days that result. */
export function RoutineWhenEditor({ d }: { d: RoutineDraft }) {
  const { t, groups, activeDays, activeDay, perDay, single, regular, firstDay } = d;
  const dates = useMemo(() => {
    const out = new Set<string>(), start = parseDayKey(d.startDate);
    for (let i = 0; i < d.weeks * 7; i++) { const day = addDays(start, i); if (activeDays.includes(day.getDay())) out.add(dayKey(day)); }
    return out;
  }, [d.startDate, d.weeks, activeDays]);

  return (
    <>
      <WeekdayPicker label={t("routine.studyDays")} days={activeDays} onToggle={d.setDayOn} />
      <View style={styles.rowWrap}>
        <Button size="sm" variant="outline" onPress={() => DAYS.forEach((day) => d.setDayOn(day, WEEKDAYS.includes(day)))}>{t("quick.repeat.weekdays")}</Button>
      </View>
      <Text style={styles.xsMuted}>{t("routine.dayHint")}</Text>

      {perDay !== undefined ? (<View style={styles.rowWrap2}>
          <Text style={styles.smallMedium}>{t("routine.perDay")}</Text>
          <NumberStepper value={perDay} min={1} max={MAX_PER_CELL} label={t("routine.perDay")} lessLabel={t("routine.lessOne", { group: single!.name })} moreLabel={t("routine.moreOne", { group: single!.name })} onChange={d.setPerDay} />
        </View>) : regular ? (<Text style={styles.numericSmall}>{t("routine.perDayFixed", { n: d.dayTotal(firstDay) })}</Text>) : activeDays.length > 0 && (<View style={styles.stack}>
          <Text style={styles.smallMuted}>{t("routine.irregularWeek")}</Text>
          <View role="list">{activeDays.map((day) => <Text key={day} style={styles.numericSmall} role="listitem">{d.dayName(day)}: {d.dayTotal(day)}</Text>)}</View>
          <Button style={shared.start} size="sm" variant="outline" onPress={() => d.setUniformOpen(true)}>{t("routine.uniformize")}</Button>
        </View>)}

      <View style={styles.ruledStack}>
        <Text style={styles.serifDisplaySemibold} role="heading" aria-level={3}>{t("routine.customizeWeek")}</Text>
        <Grid role="tablist" aria-label={t("routine.dayTabs")} style={styles.bordered} columns={7} gap={2}>
          {DAYS.map((day) => (
            <Press key={day} role="tab" id={`day-tab-${day}`} aria-selected={activeDay === day} aria-controls={`day-panel-${day}`} onPress={() => d.setActiveDay(day)}
              style={[styles.bordered2, activeDay === day ? styles.box : styles.box2]} textStyle={[styles.xs, activeDay === day ? styles.primary : styles.muted]}>
              <Text>{d.short(day)}</Text>
              <Text style={styles.numericXs}>{d.dayTotal(day) || ""}</Text>
            </Press>
          ))}
        </Grid>
        <View role="tabpanel" id={`day-panel-${activeDay}`} aria-labelledby={`day-tab-${activeDay}`}>
          {groups.map((g) => (
            <View key={g.id} style={styles.borderedRowBetween}>
              <Text style={styles.small}>{g.name}</Text>
              <NumberStepper value={d.count(activeDay, g.id)} max={MAX_PER_CELL} label={`${g.name} ${d.dayName(activeDay)}`} lessLabel={t("routine.lessOne", { group: g.name })} moreLabel={t("routine.moreOne", { group: g.name })} onChange={(n) => d.setCount(activeDay, g.id, n)} />
            </View>
          ))}
          {d.dayTotal(activeDay) === 0 && <Text style={styles.xsMuted2}>{t("routine.dayRest", { day: d.dayName(activeDay) })}</Text>}
          <View style={styles.rowWrap3}>
            <Button size="sm" variant="outline" onPress={() => d.copyDay(activeDay, WEEKDAYS)}><Copy />{t("routine.copyWeekdays")}</Button>
            <Button size="sm" variant="outline" onPress={() => d.copyDay(activeDay, DAYS)}>{t("routine.copyAll")}</Button>
            <Button size="sm" variant="outline" onPress={() => d.setDayOn(activeDay, false)}>{t("routine.rest")}</Button>
          </View>
        </View>
      </View>

      {d.warnings.length > 0 && (<View aria-label={t("routine.warningsTitle")} style={styles.stack2} role="list">
          {d.warnings.filter((w, i) => d.warnings.findIndex((x) => x.groupName === w.groupName) === i).map((w, i) => (
            <Text key={i} style={styles.xsWarning} role="listitem">{w.kind === "dayExceedsPool" ? t("routine.warnDayExceedsPool", { day: d.dayName(w.day ?? 0), group: w.groupName }) : t("routine.warnCapTooLow", { group: w.groupName })}</Text>
          ))}
        </View>)}

      {activeDays.length > 0 && <MonthPreview dates={dates} anchor={d.startDate} />}
    </>
  );
}

const styles = StyleSheet.create({
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  rowWrap2: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
  stack: { gap: 8 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 16, gap: 12 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl },
  bordered: { borderBottomWidth: 1, borderColor: colors.border },
  bordered2: { marginBottom: -1, minHeight: 48, justifyContent: "center", alignItems: "center", borderBottomWidth: 2, paddingVertical: 6, borderColor: colors.border },
  box: { borderColor: colors.primary },
  box2: { borderColor: colors.transparent },
  xs: { ...sizes.xs },
  primary: { color: colors.primary },
  muted: { color: colors.mutedForeground },
  numericXs: { fontFamily: fonts.numeric, ...sizes.xs, height: 16 },
  borderedRowBetween: { alignItems: "center", justifyContent: "space-between", borderBottomWidth: 1, borderColor: colors.border, paddingVertical: 10, flexDirection: "row", gap: 12 },
  small: { ...sizes.sm, flexShrink: 1 },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs, marginTop: 8 },
  rowWrap3: { marginTop: 12, flexWrap: "wrap", flexDirection: "row", gap: 6 },
  stack2: { gap: 4 },
  xsWarning: { color: colors.warning, ...sizes.xs },
});
