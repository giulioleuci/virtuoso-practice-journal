import { convertTempo } from "@/domain/logic/tempo";
import { covers } from "@/domain/logic/plan";
import { useMemo, useState } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { PlotChart } from "@/components/shared/PlotChart";
import type { NoteVal } from "@/domain/entities/common";
import type { Session } from "@/domain/entities/session";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { meanConfidence, topMark } from "@/domain/logic/sessionMetrics";
import { Slider } from "@/components/ui/slider";
import { useOnChange } from "@/hooks/useOnChange";
import { Text, Rows } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

interface Props {
  sessions: Session[];
  targetBpm?: number;
  targetNoteVal?: NoteVal;
  /** Chart only the marks of this section. */
  segmentId?: number;
}

/**
 * Interactive tempo timeline for a single piece: a BPM line over time with a
 * scrubber that reveals the confidence and notes logged on that date.
 */
export function BpmTimelineChart({ sessions, targetBpm, targetNoteVal, segmentId }: Props) {
  const { t, lang } = useI18n();
  const commonNote = targetNoteVal ?? "quarter";

  const points = useMemo(
    () =>
      sessions
        .toSorted((a, b) => a.date.localeCompare(b.date) || a.createdAt - b.createdAt)
        .flatMap((session) => {
          const marks = segmentId === undefined ? session.marks : session.marks.filter((m) => covers(m, segmentId));
          return [...new Set(marks.filter(m => m.bpm !== undefined && m.noteVal !== undefined).map(m => m.noteVal!))].flatMap(figure => {
            const top = topMark(marks.filter(m => m.noteVal === figure));
            return top?.bpm ? [{ date: session.date, bpm: convertTempo({ bpm: top.bpm,noteVal: top.noteVal! },commonNote), originalBpm: top.bpm, noteVal: top.noteVal, confidence: meanConfidence(marks), label: formatDate(session.date, lang, "dayMonth"), session }] : [];
          });
        }),
    [sessions, lang, segmentId, commonNote],
  );

  const [index, setIndex] = useState(0);

  useOnChange([points.length], () => setIndex(points.length ? points.length - 1 : 0));

  if (points.length === 0) {
    return <Text style={styles.smallMuted}>{t("drilldown.noBpmData")}</Text>;
  }

  const active = points[Math.min(index, points.length - 1)];
  const first = points[0];
  const comparable = true;
  const target = targetBpm !== undefined && targetNoteVal ? convertTempo({ bpm: targetBpm,noteVal: targetNoteVal },commonNote) : undefined;
  const sameTargetFigure = target !== undefined;
  const mixedFigures = new Set(points.map(p => p.noteVal ?? "quarter")).size > 1;
  const delta = active.bpm - first.bpm;
  const maxBpm = Math.max(target ?? 0, ...points.map((point) => point.bpm));
  const chartPoints = points.map((point, position) => ({ ...point, position }))
    .filter((_, position) => position % Math.ceil(points.length / 200) === 0 || position === points.length - 1 || position === index);

  return (
    <View style={styles.stack}>
      {targetBpm !== undefined && <Text style={styles.xsMuted}>{t("library.targetTempo")}: {tempoLabel(targetNoteVal, targetBpm)}</Text>}
      <Text style={styles.xsMuted}>{t("tempo.reference",{ note: t(`note.${commonNote}`) })}</Text>
      {mixedFigures && <ScrollView style={styles.sized} nestedScrollEnabled role="list"><Rows>{points.map(point => <View key={`${point.session.id}:${point.noteVal ?? "quarter"}`} style={styles.rowBetween} role="listitem"><Text style={styles.numericSmall}>{formatDate(point.date, lang, "medium")}</Text><Text style={styles.numericSmall}>{tempoLabel(point.noteVal, point.originalBpm)}</Text></View>)}</Rows></ScrollView>}
      <View style={styles.sized2} aria-hidden>
        <PlotChart domain={[0, Math.ceil((maxBpm + 10) / 10) * 10]} xMax={Math.max(1, points.length - 1)} xLabel={(x) => points[x]?.label ?? ""}
          data={chartPoints.map((point) => ({ x: point.position, y: point.bpm }))}
          refY={targetBpm && sameTargetFigure ? target : undefined} refX={Math.min(index, points.length - 1)} />
      </View>

      {points.length > 1 && (<Slider
          value={[Math.min(index, points.length - 1)]}
          min={0}
          max={points.length - 1}
          step={1}
          onValueChange={([value]) => setIndex(value)}
          aria-label={t("drilldown.scrub")}
          aria-valuetext={`${formatDate(active.date, lang, "medium")}: ${tempoLabel(active.noteVal, active.originalBpm)}${active.confidence === undefined ? "" : ` · ${confidenceLabel(active.confidence)}`}`} />)}

      <View style={styles.borderedStack} aria-live="polite">
        <View style={styles.rowBetween2}>
          <Text style={styles.smallMedium}>{formatDate(active.date, lang, "medium")}</Text>
          <Text style={styles.numericSmallMedium}>
            {tempoLabel(active.noteVal, active.originalBpm)}
          </Text>
        </View>
        <Text style={styles.numericXsMuted}>{tempoLabel(commonNote,active.bpm)} ·
          {comparable ? t("drilldown.sinceStart", { delta: `${delta >= 0 ? "+" : ""}${delta}` }) : ""}
          {targetBpm && sameTargetFigure ? ` · ${t("drilldown.ofTarget", { pct: Math.round((active.bpm / target!) * 100) })}` : ""}
        </Text>
        {active.confidence !== undefined && <Text style={styles.numericXs}>{confidenceLabel(active.confidence)}</Text>}
        {active.session.notes ? (<Text style={styles.xsMuted}>{active.session.notes}</Text>) : (<Text style={styles.xsMuted2}>{t("drilldown.noNotes")}</Text>)}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  stack: { gap: 12 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  sized: { maxHeight: 256 },
  rowBetween: { justifyContent: "space-between", paddingVertical: 8, flexDirection: "row", gap: 12 },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, flexShrink: 1 },
  sized2: { height: 160 },
  borderedStack: { borderRadius: radius.lg, borderWidth: 1, borderColor: colors.border, padding: 12, gap: 6 },
  rowBetween2: { alignItems: "baseline", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  smallMedium: { fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  numericSmallMedium: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs },
  numericXs: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs },
  xsMuted2: { color: colors.mutedForeground, fontStyle: "italic", ...sizes.xs },
});
