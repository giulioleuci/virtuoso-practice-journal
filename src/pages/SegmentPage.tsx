import { StyleSheet, View } from "react-native";
import { Link, useNavigate, useParams } from "@/ui/router";
import { ChevronLeft, ListPlus } from "@/ui/icons";
import { today } from "@/lib/date";
import { tempoLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { useItem, useSegmentsByItem } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { SegmentHistory } from "@/components/diary/SegmentHistory";
import { Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

/** History of one section of a library item. */
export default function SegmentPage() {
  const { t } = useI18n();
  const navigate = useNavigate();
  const params = useParams();
  const itemId = Number(params.id);
  const segmentId = Number(params.segmentId);
  const item = useItem(itemId);
  const segments = useSegmentsByItem(itemId);
  const segment = segments?.find((s) => s.id === segmentId);

  if (item === undefined || segments === undefined) return <View style={styles.panel} />;
  if (!item || item.deletedAt || !segment) return <EmptyState title={t("segment.notFound")} cta={{ label: t("item.back"), icon: ChevronLeft, onPress: () => navigate("/library") }} />;

  const bpm = segment.targetBpm ?? item.targetBpm;
  const noteVal = segment.targetBpm !== undefined ? segment.noteVal : item.noteVal;
  return (
    <View style={styles.padded}>
      <Link to={`/library/item/${itemId}?tab=segments`} style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft />{t("segment.back")}
      </Link>
      <PageHeader
        title={segment.label}

        actions={<Button onPress={() => navigate("/tasks/new", { state: { date: today(), prefill: { itemId, itemTitle: item.title, itemSubjectId: item.subjectId, segmentIds: [segmentId] } } })}>
            <ListPlus />{t("library.practiceThis")}
          </Button>} />
      {bpm !== undefined && <Text style={styles.numericSmallMuted}>{t("library.targetTempo")}: {tempoLabel(noteVal, bpm)} · {t(segment.targetBpm !== undefined ? "segments.specific" : "segments.inherited")}</Text>}
      <SegmentHistory itemId={itemId} segmentId={segmentId} targetBpm={bpm} targetNoteVal={noteVal} />
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  numericSmallMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, marginBottom: 24 },
});
