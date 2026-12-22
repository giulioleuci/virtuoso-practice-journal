import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import type { SegmentMark } from "@/domain/entities/common";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { useTechniques } from "@/presentation/hooks/useEntities";
import { Slot, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

/** What one session recorded for a subtask: tempo, confidence, methods, techniques, notes. `lead` opens the header row, `children` follow it. */
export function MarkResult({ mark: m, lead, children }: { mark: SegmentMark; lead?: ReactNode; children?: ReactNode }) {
  const { t } = useI18n();
  const techniques = useTechniques();
  return (
    <>
      <View style={styles.rowWrap}>
        <Slot>{lead}</Slot>
        {m.bpm != null && <Text style={styles.numericSmallMedium}>{tempoLabel(m.noteVal, m.bpm)}</Text>}
        {m.assisted && <Text style={styles.xsMedium}>{t("methods.assisted")}</Text>}
        {m.click && m.click !== "all" && <Text style={styles.xsMuted}>{t(`click.${m.click}`)}</Text>}
        {m.mood != null && <Text style={styles.numericXsMuted}>{t("rating.mood")} {m.mood}</Text>}
        {m.focus != null && <Text style={styles.numericXsMuted}>{t("rating.focus")} {m.focus}</Text>}
        {m.relaxation != null && <Text style={styles.numericXsMuted}>{t("rating.relaxation")} {m.relaxation}</Text>}
        {m.confidence != null && <Text style={styles.numericXsMuted}>{confidenceLabel(m.confidence)}</Text>}
      </View>
      <Slot>{children}</Slot>
      {m.targetBpm !== undefined && <Text style={styles.xsMuted2}>{t("library.targetTempo")}: {tempoLabel(m.targetNoteVal, m.targetBpm)}</Text>}
      {!!m.methods?.length && <Text style={styles.xsMuted2}>{t("methods.used", { names: m.methods.join(", ") })}</Text>}
      {(!!m.layers.length || !!m.techniques.length) && (<View style={styles.rowWrap2}>
          {m.layers.map((l) => <Text key={l} style={styles.xsMuted}>{l}</Text>)}
          {m.techniques.map((tid) => {
            const n = techniques?.find((x) => x.id === tid)?.name;
            return n ? <Text key={tid} style={styles.xsMuted}>{n}</Text> : null;
          })}
        </View>)}
      {m.notes && <Text style={styles.xsMuted3}>{m.notes}</Text>}
      {m.confidence != null && (<View style={styles.panel} aria-hidden>
          <View style={[styles.box, m.confidence >= 4 && styles.panel2, !(m.confidence >= 4) && m.confidence >= 2 ? styles.panel3 : styles.panel4, { width: `${m.confidence * 20}%` }]} />
        </View>)}
    </>
  );
}

const styles = StyleSheet.create({
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 16, rowGap: 4 },
  numericSmallMedium: { fontWeight: "500", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, flexShrink: 1 },
  xsMedium: { fontWeight: "500", ...sizes.xs, flexShrink: 1 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs },
  rowWrap2: { marginTop: 4, flexWrap: "wrap", flexDirection: "row", columnGap: 12 },
  xsMuted3: { color: colors.mutedForeground, ...sizes.xs, marginTop: 4 },
  panel: { marginTop: 8, height: 6, width: "100%", maxWidth: 320, overflow: "hidden", borderRadius: radius.full, backgroundColor: colors.secondary },
  box: { height: "100%", borderRadius: radius.full },
  panel2: { backgroundColor: colors.primary },
  panel3: { backgroundColor: alpha(colors.primary, 0.5) },
  panel4: { backgroundColor: alpha(colors.mutedForeground, 0.4) },
});
