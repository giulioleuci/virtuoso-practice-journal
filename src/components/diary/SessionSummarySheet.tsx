import { StyleSheet, View } from "react-native";
import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { convertTempo } from "@/domain/logic/tempo";
import type { SummaryRow } from "@/domain/logic/sessionSummary";
import { CompleteIcon, TrendIcon } from "@/lib/icons";
import { useI18n } from "@/lib/i18n";
import { Rows, Text } from "@/ui/elements";
import { Tween } from "@/ui/motion";
import { useReducedMotion } from "@/ui/overlay";
import { colors, fonts, radius, sizes } from "@/ui/theme";

function Row({ row }: { row: SummaryRow }) {
  const { t } = useI18n();
  const reduced = useReducedMotion();
  const { tempo, previous, targetPct } = row;
  const delta = previous && Math.round(tempo.bpm - convertTempo(previous, tempo.noteVal));
  return (
    <View style={styles.stack} role="listitem">
      <Text style={styles.medium}>{row.label}</Text>
      <View style={styles.rowWrap}>
        {previous && <Text style={styles.numericMuted}>{NOTE_GLYPH[previous.noteVal]} {previous.bpm} →</Text>}
        <Text style={styles.numericLarge}>{NOTE_GLYPH[tempo.noteVal]} {tempo.bpm}</Text>
        {!!delta && <Text style={[styles.numericSmall, delta > 0 ? styles.success : styles.muted]}>{delta > 0 ? `+${delta}` : delta}</Text>}
      </View>
      {targetPct !== undefined && (<View style={styles.row}>
          <View role="img" aria-label={t("summary.ofTarget", { pct: targetPct })} style={styles.panel}><Tween ms={reduced ? 0 : 600} style={(p) => ({ ...StyleSheet.flatten(styles.panel2), width: `${Math.min(100, targetPct)}%`, transformOrigin: "left", transform: [{ scaleX: p }] })} /></View>
          <Text style={styles.numericXsMuted}>{targetPct}%</Text>
        </View>)}
      <View style={styles.rowWrap2}>
        {row.reachedTarget && <View style={styles.row2}><CompleteIcon size={14} color={colors.success} /><Text style={styles.xsSuccess}>{t("summary.targetReached")}</Text></View>}
        {row.record && <View style={styles.row2}><TrendIcon size={14} color={colors.success} /><Text style={styles.xsSuccess}>{t("summary.personalBest")}</Text></View>}
        {!previous && <Text style={styles.xsMuted}>{t("summary.first")}</Text>}
      </View>
    </View>
  );
}

/** What changed since the last time, shown right after saving. */
export function SessionSummarySheet({ open, rows, onClose, onOpenSession, onDontShow }: { open: boolean; rows: SummaryRow[]; onClose: () => void; onOpenSession: () => void; onDontShow: () => void }) {
  const { t } = useI18n();
  return (
    <ResponsiveSheet open={open} onOpenChange={(o) => { if (!o) onClose(); }} title={t("summary.title")} footer={<View style={styles.rowWrap3}>
        <Button variant="ghost" onPress={onDontShow}>{t("summary.dontShow")}</Button>
        <Button variant="outline" onPress={onOpenSession}>{t("toast.openSession")}</Button>
        <Button onPress={onClose}>{t("summary.continue")}</Button>
      </View>}>
      <Rows role="list">{rows.map((row) => <Row key={row.key} row={row} />)}</Rows>
    </ResponsiveSheet>
  );
}

const styles = StyleSheet.create({
  stack: { paddingVertical: 12, gap: 6 },
  medium: { fontWeight: "500" },
  rowWrap: { flexWrap: "wrap", alignItems: "baseline", flexDirection: "row", columnGap: 8 },
  numericMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, flexShrink: 1 },
  numericLarge: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.lg, flexShrink: 1 },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, flexShrink: 1 },
  success: { color: colors.success },
  muted: { color: colors.mutedForeground },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  panel: { height: 6, flex: 1, borderRadius: radius.full, backgroundColor: colors.muted },
  panel2: { height: "100%", borderRadius: radius.full, backgroundColor: colors.primary },
  numericXsMuted: { textAlign: "right", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, width: 40 },
  rowWrap2: { flexWrap: "wrap", flexDirection: "row", columnGap: 16 },
  row2: { alignItems: "center", flexDirection: "row", gap: 4, flexShrink: 1 },
  xsSuccess: { color: colors.success, ...sizes.xs, flexShrink: 1 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  rowWrap3: { width: "100%", flexWrap: "wrap", justifyContent: "flex-end", flexDirection: "row", gap: 8 },
});
