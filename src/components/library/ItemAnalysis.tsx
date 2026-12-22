import { color as themeColor } from "@/ui/theme";
import { useMemo } from "react";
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
import { Div, Span, P, Section, H2 } from "@/ui/html";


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
      <Line x1={0} y1={targetY} x2={w} y2={targetY} stroke={themeColor("muted-foreground")} strokeWidth={1} strokeDasharray="4 3" />
      <Path d={path} fill="none" stroke={color} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
      {plotted.map(({ point, index }) => (
        <Circle key={index} cx={toX(index)} cy={toY(point.y)} r={3} fill={color} />
      ))}
    </Svg>
  );
}

function BarChart({ data }: { data: { label: string; count: number; color: string }[] }) {
  const max = Math.max(1, ...data.map((d) => d.count));
  return (
    <Div className="flex items-end gap-1 h-14 min-[700px]:gap-2" aria-hidden="true">
      {data.map((d, i) => (
        <Div key={i} className="flex min-w-0 flex-col items-center gap-1 flex-1">
          <Div
            className="w-full rounded-t-sm"
            style={{
              height: Math.max(2, (d.count / max) * 48),
              backgroundColor: d.color,
              opacity: d.count === 0 ? 0.2 : 1,
            }}
          />
          <Span className="text-xs text-muted-foreground max-[699px]:text-[0.625rem]">{d.label}</Span>
        </Div>
      ))}
    </Div>
  );
}

/** Charts for one library item (BPM, confidence, quality, weekly volume or theory layers). */
export function ItemAnalysis({ itemId }: { itemId: number }) {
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

  if (!item) return <P className="text-muted-foreground">{t("common.loading")}</P>;

  const panel = "space-y-3 border-t border-border pt-4";

  if ((sessions?.length ?? 0) === 0) {
    return <EmptyState title={t("analysis.noData")} />;
  }

  return (
    <Div className="grid grid-cols-1 gap-x-8 gap-y-6 min-[900px]:grid-cols-2">
      {!isTheory && sessions?.some(s => s.marks.some(m => m.bpm !== undefined)) && (
        <Section className={panel}>
          <Div className="flex items-center gap-2">
            <TrendIcon className="h-4 w-4 text-primary" />
            <H2 className="font-serif text-xl font-semibold">{t("analysis.bpmTrend")}</H2>
          </Div>
          <BpmTimelineChart sessions={sessions ?? []} targetBpm={item.targetBpm} targetNoteVal={item.noteVal} />
        </Section>
      )}

      {confidencePoints.length > 0 && (
        <Section className={panel}>
          <H2 className="font-serif text-xl font-semibold">{t("analysis.confidenceTrend")}</H2>
          <LineChart points={confidencePoints} target={5} color={themeColor("key-plum")} />
          <Div className="flex items-center justify-between text-xs text-muted-foreground">
            <Span>{confidencePoints[0]?.label}</Span>
            <Span>{confidencePoints[confidencePoints.length - 1]?.label}</Span>
          </Div>
          <ChartData points={confidencePoints} label={t("analysis.confidenceTrend")} />
        </Section>
      )}

      {sessionsPerWeek.length > 1 && (
        <Section className={panel}>
          <H2 className="font-serif text-xl font-semibold">{t("analysis.sessionsPerWeek")}</H2>
          <BarChart data={sessionsPerWeek.map((p) => ({ label: p.label.split(" ")[0] ?? "", count: p.y, color: themeColor("key-sage") }))} />
          <ChartData points={sessionsPerWeek} label={t("analysis.sessionsPerWeek")} />
        </Section>
      )}
    </Div>
  );
}
