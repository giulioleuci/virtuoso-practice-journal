import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { Link } from "@/ui/router";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import type { SegmentMark } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { meanConfidence } from "@/domain/logic/sessionMetrics";
import { today } from "@/lib/date";
import { Press, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

interface Props {
  task: Task;
  /** Offers to restart the log form from the last result's tempo, layers and techniques. */
  onRestart: (marks: SegmentMark[]) => void;
}

/** The last recorded session of the same item/task; the log page shows it inside a sheet opened from a chip. */
export function LastSessionStrip({ task, onRestart }: Props) {
  const { t } = useI18n();
  const todayKey = today();

  const lastSession = usePresentationRead("sessions.lastForTask", [task.id, task.itemId, todayKey]);
  const segmentBreakdown = useMemo(() => {
    const segs = lastSession?.snapshot?.segments;
    if (!segs?.length || !lastSession) return null;
    const rows = segs
      .map(({ id, label, barStart, barEnd }) => ({ id, label: barStart === undefined ? label : `${label} · ${t("segments.bars", { start: barStart, end: barEnd! })}`, m: lastSession.marks.find((mark) => String(mark.segmentId) === id) }))
      .filter((r) => !!r.m);
    return rows.length ? rows : null;
  }, [lastSession, t]);

  if (!lastSession) return null;
  const confidence = meanConfidence(lastSession.marks);

  return (
    <View style={styles.stack}>
      {confidence !== undefined && <Text style={styles.numericSmallMuted}>{confidenceLabel(confidence)}</Text>}

      <Press onPress={() => onRestart(lastSession.marks)} style={styles.row} textStyle={styles.smallMediumPrimary}>
        {t("logPage.restartFrom")}
      </Press>

      {segmentBreakdown && (<View style={styles.ruledStack}>
          <View style={styles.stack2} role="list">
            {segmentBreakdown.map(({ id, label, m }) => {
              const numericId = typeof id === "string" ? Number(id) : id;
              const canDrill = !!task.itemId && Number.isFinite(numericId);
              return (
                <View key={id} role="listitem">
                  <Link
                    to={canDrill ? `/library/item/${task.itemId}/segment/${numericId}` : "#"}
                    aria-disabled={!canDrill}
                    style={styles.row2}
                    aria-label={canDrill ? t("session.segmentHistory") : undefined} textStyle={styles.xs}>
                    <Text style={styles.faint} numberOfLines={1}>{label}</Text>
                    <View style={styles.row3}>
                      {m!.bpm != null && <Text style={styles.numericMuted}>{tempoLabel(m!.noteVal, m!.bpm)}</Text>}
                      {m!.confidence != null && <Text style={styles.numericMuted}>★{m!.confidence}</Text>}
                    </View>
                  </Link>
                </View>
              );
            })}
          </View>
        </View>)}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 8 },
  numericSmallMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.sm },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  ruledStack: { paddingTop: 8, marginTop: 4, borderTopWidth: 1, borderColor: alpha(colors.border, 0.4), gap: 4 },
  stack2: { gap: 4 },
  row2: { minHeight: 44, width: "100%", alignItems: "center", borderRadius: radius.md, padding: 4, marginHorizontal: -4, flexDirection: "row", gap: 8 },
  xs: { textAlign: "left", ...sizes.xs },
  faint: { color: alpha(colors.foreground, 0.8), flex: 1 },
  row3: { alignItems: "center", flexDirection: "row", gap: 6 },
  numericMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, flexShrink: 1 },
});
