import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { covers } from "@/domain/logic/plan";
import { Link } from "@/ui/router";
import type { NoteVal } from "@/domain/entities/common";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { MarkResult } from "./MarkResult";
import { BpmTimelineChart } from "@/components/library/BpmTimelineChart";
import { EmptyState } from "@/components/shared/EmptyState";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

/**
 * Chronological history of every session that rated one section of a library item
 * (via the session mark with that `segmentId`): tempo chart plus one row per session.
 */
export function SegmentHistory({ itemId, segmentId, targetBpm, targetNoteVal }: { itemId: number; segmentId: number; targetBpm?: number; targetNoteVal?: NoteVal }) {
  const { t, lang } = useI18n();
  const all = usePresentationRead("sessions.segmentHistory", [itemId]);
  const sessions = useMemo(
    () => (all ?? []).filter((s) => s.marks.some((m) => covers(m, segmentId))).sort((a, b) => b.date.localeCompare(a.date)),
    [all, segmentId],
  );

  if (all === undefined) return <View style={styles.panel} />;

  return (
    <View style={styles.stack}>
      {sessions.some((s) => s.marks.some((m) => covers(m, segmentId) && m.bpm)) && (<View>
          <SectionHeader title={t("segment.tempo")} />
          <BpmTimelineChart sessions={sessions} segmentId={segmentId} targetBpm={targetBpm} targetNoteVal={targetNoteVal} />
        </View>)}

      <View>
        <SectionHeader title={t("segment.ratings")} action={<Text style={styles.numericXsMuted}>{t("segment.observations", { count: sessions.length })}</Text>} />
        {sessions.length === 0 ? (<EmptyState title={t("segment.emptyTitle")} hint={t("segment.emptyHint")} />) : (<Rows style={styles.ruled} role="list">
            {sessions.map((s) => {
              const m = s.marks.find((mark) => covers(mark, segmentId))!;
              const historical = s.snapshot?.segments?.find(segment => segment.id === String(segmentId));
              return (
                <View key={s.id} style={styles.padded} role="listitem">
                  <MarkResult mark={m} lead={<Link to={`/sessions/${s.id}`} style={styles.grow} hitSlop={8} textStyle={styles.numericSmallMedium}>{formatDate(s.date, lang, "weekdayShort")}</Link>}>
                    {historical?.barStart !== undefined && <Text style={styles.xsMuted}>{historical.label} · {t("segments.bars", { start: historical.barStart, end: historical.barEnd! })}</Text>}
                  </MarkResult>
                </View>
              );
            })}
          </Rows>)}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  stack: { gap: 32 },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  padded: { paddingVertical: 14 },
  grow: { flex: 1 },
  numericSmallMedium: { fontWeight: "500", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
});
