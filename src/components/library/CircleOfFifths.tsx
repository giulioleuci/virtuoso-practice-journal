import { StyleSheet, View } from "react-native";
import { keyInfo, MAJOR_CIRCLE, MINOR_CIRCLE, type Pitch } from "@/domain/constants/keys";
import { useI18n } from "@/lib/i18n";
import { Press, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

/** Ring radius as % of the box: keeps 44px keys clear of each other and of the edge down to ~250px wide. */
const RADIUS = 40;

/** Twelve keys on a ring; the middle names the signature of the chosen key. */
export function CircleOfFifths({ value, minor, onChange }: { value?: Pitch; minor: boolean; onChange: (pitch: Pitch) => void }) {
  const { t } = useI18n();
  const info = value && keyInfo(value, minor);
  return (
    <View role="radiogroup" aria-label={t("technique.circle")} style={styles.column}>
      <View style={styles.floatingRow} aria-hidden>
        {info && (info.signature === 0 ? <Text style={styles.numericLargeMuted}>0</Text> : <Text style={styles.numericLargeMuted}>{t(info.signature > 0 ? "technique.sharps" : "technique.flats", { count: Math.abs(info.signature) })}</Text>)}
      </View>
      {(minor ? MINOR_CIRCLE : MAJOR_CIRCLE).map((pitch, i) => {
        const angle = (i / 12) * 2 * Math.PI;
        const selected = pitch === value;
        const relative = !minor && keyInfo(pitch, false)!.relative;
        return (
          <Press key={pitch} role="radio" aria-checked={selected} aria-label={`${t(`pitch.${pitch}`)}${minor ? "m" : ""}`} onPress={() => onChange(pitch)}
            style={[styles.floatingBordered, selected ? styles.panel : styles.card, { left: `${50 + RADIUS * Math.sin(angle)}%`, top: `${50 - RADIUS * Math.cos(angle)}%` }]} textStyle={[styles.small, selected && styles.primaryForeground]}>
            <Text>{t(`pitch.${pitch}`)}{minor && "m"}</Text>
            {relative && <Text style={[styles.tiny, selected ? styles.faint : styles.muted]}>{t(`pitch.${relative}`)}m</Text>}
          </Press>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  column: { aspectRatio: 1, width: "100%", maxWidth: 272, alignSelf: "center" },
  floatingRow: { position: "absolute", zIndex: 1, top: 0, left: 0, right: 0, bottom: 0, alignItems: "center", justifyContent: "center", flexDirection: "row" },
  numericLargeMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.lg, flexShrink: 1 },
  floatingBordered: { position: "absolute", zIndex: 1, height: 44, width: 44, marginLeft: -22, marginTop: -22, alignItems: "center", justifyContent: "center", borderRadius: radius.full, borderWidth: 1, borderColor: colors.border },
  panel: { borderColor: colors.primary, backgroundColor: colors.primary },
  card: { borderColor: colors.input, backgroundColor: colors.card },
  small: { fontSize: 14, lineHeight: 14 },
  primaryForeground: { color: colors.primaryForeground },
  tiny: { fontSize: 10, lineHeight: 15, marginTop: 2 },
  faint: { color: alpha(colors.primaryForeground, 0.8) },
  muted: { color: colors.mutedForeground },
});
