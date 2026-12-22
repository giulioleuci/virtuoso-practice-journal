import { colors, fonts, keyColors, radius, sizes, useWide } from "@/ui/theme";
import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { useItem, useProfile } from "@/presentation/hooks/useEntities";
import type { Lang } from "@/domain/entities/common";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useI18n } from "@/lib/i18n";
import { BpmTimelineChart } from "./BpmTimelineChart";
import { meanConfidence } from "@/domain/logic/sessionMetrics";
import { TrendIcon } from "@/lib/icons";
import { ChartData } from "@/components/shared/ChartData";
import { EmptyState } from "@/components/shared/EmptyState";
import { weeklySessionCounts } from "@/lib/domain/analytics";
import { formatDate, getDefaultWeekStartsOn } from "@/lib/date";
import Svg, { Line, Path, Circle } from "react-native-svg";
import { Grid, Text } from "@/ui/elements";


interface ChartPoint { x: number; y: number; label: string }

function formatDay(date: string, lang: Lang): string {
  return formatDate(date, lang, "medium");
}


function LineChart({ points, target, color }: { points: ChartPoint[]; target: number; color: string }) {
  const w = 320, h = 80;
  const allValues = [...points.map((p) => p.y), target];
  const lo = Math.min(...allValues) * 0.95;
  const hi = Math.max(...allValues) * 1.05;
  const range = Math.max(1, hi - lo);
  const xStep = points.length > 1 ? w / (points.length - 1) : w / 2;

  const toX = (i: number) => i * xStep;
  const toY = (v: number) => h - ((v - lo) / range) * (h - 4) - 2;

  const path = points.map((p, i) => `${i === 0 ? "M" : "L"}${toX(i).toFixed(1)},${toY(p.y).toFixed(1)}`).join(" ");
  const targetY = toY(target);
  const plotted = points.map((point, index) => ({ point, index })).filter(({ index }) => index % Math.ceil(points.length / 200) === 0 || index === points.length - 1);

  return (
    <Svg aria-hidden viewBox={`0 0 ${w} ${h}`} width="100%" height={h} preserveAspectRatio="none">
      <Line x1={0} y1={targetY} x2={w} y2={targetY} stroke={colors.mutedForeground} strokeWidth={1} strokeDasharray="4 3" />
      <Path d={path} fill="none" stroke={color} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
      {plotted.map(({ point, index }) => (
        <Circle key={index} cx={toX(index)} cy={toY(point.y)} r={3} fill={color} />
      ))}
    </Svg>
  );
}

function BarChart({ data }: { data: { label: string; count: number; color: string }[] }) {
  const wide = useWide();
  const max = Math.max(1, ...data.map((d) => d.count));
  return (
    <View style={[styles.row, wide && styles.stackWide]} aria-hidden>
      {data.map((d, i) => (
        <View key={i} style={styles.stack}>
          <View
            style={[styles.box, {
              height: Math.max(2, (d.count / max) * 48),
              backgroundColor: d.color,
              opacity: d.count === 0 ? 0.2 : 1,
            }]} />
          <Text style={[styles.tinyMuted, wide && styles.xsWide]}>{d.label}</Text>
        </View>
      ))}
    </View>
  );
}

/** Charts for one library item (BPM, confidence, quality, weekly volume or theory layers). */
export function ItemAnalysis({ itemId }: { itemId: number }) {
  const big = useWide(900);
  const { t, lang } = useI18n();
  const item = useItem(itemId);
  const profile = useProfile();
  const sessions = usePresentationRead("sessions.segmentHistory", [itemId]);

  const isTheory = item?.kind === "theory";

  const confidencePoints = useMemo((): ChartPoint[] => {
    const points: ChartPoint[] = [];
    for (const s of (sessions ?? []).toSorted((a, b) => a.date.localeCompare(b.date) || a.createdAt - b.createdAt)) {
      const confidence = meanConfidence(s.marks);
      if (confidence == null) continue;
      points.push({ x: points.length, y: confidence, label: formatDay(s.date, lang) });
    }
    return points;
  }, [sessions, lang]);

  const sessionsPerWeek = useMemo((): ChartPoint[] => {
    if (!sessions?.length) return [];
    const weekStartsOn = profile?.weekStartsOn ?? (profile ? getDefaultWeekStartsOn(profile.lang) : 1);
    return weeklySessionCounts(sessions, 12, weekStartsOn).map(({ weekKey, count }, i) => ({
      x: i,
      y: count,
      label: formatDay(weekKey, lang),
    }));
  }, [sessions, lang, profile]);

  if (!item) return <Text style={styles.muted}>{t("common.loading")}</Text>;


  if ((sessions?.length ?? 0) === 0) {
    return <EmptyState title={t("analysis.noData")} />;
  }

  return (
    <Grid style={big && styles.stack2} columns={big ? 2 : 1} gap={24}>
      {!isTheory && sessions?.some(s => s.marks.some(m => m.bpm !== undefined)) && (<View style={styles.ruledStack}>
          <View style={styles.row2}>
            <TrendIcon size={16} color={colors.primary} />
            <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>{t("analysis.bpmTrend")}</Text>
          </View>
          <BpmTimelineChart sessions={sessions ?? []} targetBpm={item.targetBpm} targetNoteVal={item.noteVal} />
        </View>)}

      {confidencePoints.length > 0 && (<View style={styles.ruledStack}>
          <Text style={styles.serifDisplaySemibold2} role="heading" aria-level={2}>{t("analysis.confidenceTrend")}</Text>
          <LineChart points={confidencePoints} target={5} color={keyColors.plum} />
          <View style={styles.rowBetween}>
            <Text style={styles.xsMuted}>{confidencePoints[0]?.label}</Text>
            <Text style={styles.xsMuted}>{confidencePoints[confidencePoints.length - 1]?.label}</Text>
          </View>
          <ChartData points={confidencePoints} label={t("analysis.confidenceTrend")} />
        </View>)}

      {sessionsPerWeek.length > 1 && (<View style={styles.ruledStack}>
          <Text style={styles.serifDisplaySemibold2} role="heading" aria-level={2}>{t("analysis.sessionsPerWeek")}</Text>
          <BarChart data={sessionsPerWeek.map((p) => ({ label: p.label.split(" ")[0] ?? "", count: p.y, color: keyColors.sage }))} />
          <ChartData points={sessionsPerWeek} label={t("analysis.sessionsPerWeek")} />
        </View>)}
    </Grid>
  );
}

const styles = StyleSheet.create({
  row: { alignItems: "flex-end", height: 56, flexDirection: "row", gap: 4 },
  stackWide: { gap: 8 },
  stack: { alignItems: "center", flex: 1, gap: 4 },
  box: { width: "100%", borderTopLeftRadius: radius.sm, borderTopRightRadius: radius.sm },
  tinyMuted: { color: colors.mutedForeground, fontSize: 10, lineHeight: 15 },
  xsWide: { ...sizes.xs },
  muted: { color: colors.mutedForeground },
  stack2: { columnGap: 32, gap: 24 },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 16, gap: 12 },
  row2: { alignItems: "center", flexDirection: "row", gap: 8 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl, flexShrink: 1 },
  serifDisplaySemibold2: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row" },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
});
