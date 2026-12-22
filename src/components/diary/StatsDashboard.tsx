import { alpha, colors, fonts, radius, sizes, useWide } from "@/ui/theme";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import type { Session } from "@/domain/entities/session";
import { useI18n } from "@/lib/i18n";
import { formatDate, getDefaultWeekStartsOn, today } from "@/lib/date";
import { sessionActivity } from "@/lib/domain/analytics";
import { practiceStats, shareBy } from "@/domain/logic/practiceStats";
import { useProfile } from "@/presentation/hooks/useEntities";
import { ChartData } from "@/components/shared/ChartData";
import Svg, { Path, Circle } from "react-native-svg";
import { Grid, Press, Rows, Text } from "@/ui/elements";

interface Props {
  from?: string;
  to?: string;
  /** At least the days drawn: the last 12 weeks, or the last 90 days of the range. */
  sessions: Session[];
  /** Sessions of the whole period, when `sessions` holds only its last days. */
  total?: number;
}

export function StatsDashboard({ from, to, sessions, total }: Props) {
  const wide = useWide();
  const { t, lang } = useI18n();
  const hasRange = !!(from || to);
  const profile = useProfile();
  const [shareKind, setShareKind] = useState<"subject" | "item">("subject");
  const { daily, recent: spark, weeks: heatmap, thisWeek: totalWeek, total: rangeCount, span } = useMemo(() => sessionActivity(sessions, from, to, today()), [sessions, from, to]);

  const stats = useMemo(() => practiceStats(sessions, span.from, span.to), [sessions, span]);
  const share = useMemo(() => shareBy(sessions.filter((s) => s.date >= span.from && s.date <= span.to),
    (s) => { const name = shareKind === "subject" ? s.snapshot?.subjectName : s.snapshot?.itemTitle; return name ? { key: name, label: name } : undefined; }), [sessions, span, shareKind]);
  const weekStart = profile?.weekStartsOn ?? getDefaultWeekStartsOn(lang);
  const weekdays = Array.from({ length: 7 }, (_, i) => (weekStart + i) % 7);
  const weekdayMax = Math.max(1, ...stats.weekdays);
  const shareTotal = share.reduce((n, row) => n + row.sessions, 0);
  const minutes = stats.minutes;
  const max = Math.max(1, ...spark.map(day => day.count));
  const width = 220, height = 36, step = width / Math.max(1, spark.length - 1);
  const path = spark.map((day, index) => `${index === 0 ? "M" : "L"}${(index * step).toFixed(1)},${(height - (Math.max(0, day.count) / max) * height).toFixed(1)}`).join(" ");
  const heatColor = (count: number) => count < 0 ? "transparent" : count === 0 ? colors.muted : alpha(colors.primary, 0.25 + Math.min(1, count / 4) * 0.65);
  const sparkLabel = hasRange ? t("stats.daysWindow", { count: spark.length }) : t("stats.last14Days");
  const heatLabel = hasRange ? t("stats.daysWindow", { count: daily.length }) : t("stats.last12Weeks");

  return (
    <View style={styles.ruledStack}>
      <View style={styles.stack}>
        <View style={styles.first}><Stat label={t("stats.thisWeek")} value={totalWeek} sub={t("stats.sessions")} /></View>
        <View style={styles.second}><Stat label={t(hasRange ? "stats.inRange" : "stats.allTime")} value={total ?? rangeCount} /></View>
      </View>
      <Grid style={styles.column} columns={wide ? 3 : 2} gap={16}>
        <Stat label={t("stats.perActiveDay")} value={stats.sessionsPerActiveDay?.toFixed(1) ?? "—"} />
        <Stat label={t("stats.bestDay")} value={stats.bestDay?.sessions ?? "—"} sub={stats.bestDay && formatDate(stats.bestDay.date, lang, "medium")} />
        {minutes && <>
          <Stat label={t("stats.minutes")} value={Math.round(minutes.total)} />
          <Stat label={t("stats.minutesPerDay")} value={Math.round(minutes.perDay)} />
          <Stat label={t("stats.minutesPerActiveDay")} value={Math.round(minutes.perActiveDay)} />
        </>}
      </Grid>
      <View>
        <Text style={styles.xsMutedCaps}>{sparkLabel}</Text>
        <View aria-hidden style={styles.sized}>
        <Svg width="100%" height="100%" viewBox={`0 0 ${width} ${height}`} preserveAspectRatio="none">
          <Path d={path} fill="none" stroke={colors.primary} strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
          {spark.map((day, index) => <Circle key={day.key} cx={index * step} cy={height - (Math.max(0, day.count) / max) * height} r={day.count > 0 ? 1.6 : 0} fill={colors.primary} />)}
        </Svg>
        </View>
      </View>
      <View>
        <Text style={styles.xsMutedCaps}>{heatLabel}</Text>
        <View style={styles.row} aria-hidden>
          {heatmap.map((column, index) => <View key={index} style={styles.stack2}>
            {column.map((cell, row) => <View key={cell?.key ?? row} style={[styles.box, { backgroundColor: heatColor(cell?.count ?? -1) }]} />)}
          </View>)}
        </View>
        <ChartData label={heatLabel} valueLabel={t("stats.sessions")} points={daily.filter(day => day.count >= 0).map(day => ({ label: formatDate(day.key, lang, "medium"), y: day.count, href: `/history?from=${day.key}&to=${day.key}` }))} />
      </View>
      <View>
        <Text style={styles.xsMutedCaps2}>{t("stats.byWeekday")}</Text>
        <View style={styles.row2} aria-hidden>
          {weekdays.map((day) => <View key={day} style={styles.row3}><View style={[styles.panel, { height: `${(stats.weekdays[day] / weekdayMax) * 100}%`, minHeight: stats.weekdays[day] ? 2 : 0 }]} /></View>)}
        </View>
        <View style={styles.row4} aria-hidden>{weekdays.map((day) => <Text key={day} style={styles.tinyMuted} numberOfLines={1}>{t(`weekday.${day}`).slice(0, 3)}</Text>)}</View>
        <ChartData label={t("stats.byWeekday")} valueLabel={t("stats.sessions")} points={weekdays.map((day) => ({ label: t(`weekday.${day}`), y: stats.weekdays[day] }))} />
      </View>
      {!!share.length && <View>
        <View style={styles.rowBetween}>
          <Text style={styles.xsMutedCaps3}>{t("stats.share")}</Text>
          <View style={styles.row5}>
            {(["subject", "item"] as const).map((kind) => (
              <Press key={kind} aria-pressed={shareKind === kind} onPress={() => setShareKind(kind)}
                style={[styles.centered, shareKind === kind && styles.panel2]} textStyle={[styles.xs, shareKind === kind ? styles.mediumForeground : styles.muted]}>
                {t(kind === "subject" ? "stats.bySubject" : "stats.byItem")}
              </Press>
            ))}
          </View>
        </View>
        <Rows role="list">
          {share.map((row) => (
            <View key={row.key} style={styles.stack3} role="listitem">
              <View style={styles.rowBetween2}><Text style={styles.small} numberOfLines={1}>{row.key === "other" ? t("stats.other") : row.label}</Text><Text style={styles.numericSmallMuted}>{row.sessions} · {Math.round(row.sessions / shareTotal * 100)}%</Text></View>
              <View style={styles.panel3}><View style={[styles.panel4, { width: `${row.sessions / shareTotal * 100}%` }]} /></View>
            </View>
          ))}
        </Rows>
      </View>}
    </View>
  );
}

function Stat({ label, value, sub }: { label: string; value: number | string; sub?: string }) {
  return <View>
    <Text style={styles.numericDisplay}>{value}</Text>
    <Text style={styles.xsMutedCaps4}>{label}</Text>
    {sub && <Text style={styles.xsMuted}>{sub}</Text>}
  </View>;
}

const styles = StyleSheet.create({
  ruledStack: { borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border, paddingVertical: 20, gap: 16 },
  stack: { maxWidth: 512, paddingVertical: 12, flexDirection: "row", gap: 24 },
  first: { flex: 1, borderRightWidth: 1, borderColor: colors.border },
  second: { flex: 1, paddingLeft: 24 },
  column: { maxWidth: 512 },
  xsMutedCaps: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, marginBottom: 4 },
  sized: { height: 40, width: "100%" },
  row: { flexDirection: "row", gap: 3 },
  stack2: { flex: 1, gap: 3 },
  box: { height: 16, width: "100%", borderRadius: 2 },
  xsMutedCaps2: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, marginBottom: 8 },
  row2: { height: 64, alignItems: "flex-end", flexDirection: "row", gap: 8 },
  row3: { height: "100%", flex: 1, alignItems: "flex-end", flexDirection: "row" },
  panel: { width: "100%", borderRadius: radius.sm, backgroundColor: alpha(colors.primary, 0.7) },
  row4: { marginTop: 4, flexDirection: "row", gap: 8 },
  tinyMuted: { color: colors.mutedForeground, fontSize: 11, lineHeight: 16.5, textAlign: "center", flex: 1 },
  rowBetween: { marginBottom: 8, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  xsMutedCaps3: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, flexShrink: 1 },
  row5: { flexDirection: "row", gap: 4, flexShrink: 1 },
  centered: { minHeight: 44, borderRadius: radius.sm, paddingHorizontal: 12, alignItems: "center", justifyContent: "center", flexShrink: 1 },
  panel2: { backgroundColor: colors.secondary },
  xs: { ...sizes.xs },
  mediumForeground: { fontWeight: "500", color: colors.foreground },
  muted: { color: colors.mutedForeground },
  stack3: { paddingVertical: 8, gap: 4 },
  rowBetween2: { alignItems: "baseline", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  small: { ...sizes.sm, flexShrink: 1 },
  numericSmallMuted: { ...sizes.sm, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground },
  panel3: { height: 6, borderRadius: radius.full, backgroundColor: colors.muted },
  panel4: { height: "100%", borderRadius: radius.full, backgroundColor: alpha(colors.primary, 0.7) },
  numericDisplay: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], fontSize: 24, lineHeight: 24 },
  xsMutedCaps4: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, marginTop: 4 },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs },
});
