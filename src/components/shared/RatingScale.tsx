import { StyleSheet, View } from "react-native";
import { Star, X, type IconType } from "@/ui/icons";
import { Press, Text } from "@/ui/elements";
import { colors, radius, sizes, keyColors } from "@/ui/theme";

/**
 * Five symbols (stars, or hearts for relaxation) for one 1-5 rating. The meaning of the chosen star (or the scale, before any choice) is spelled out,
 * so state never relies on colour. A visible button clears the choice, for a slip of the finger or a change of mind.
 */
export function RatingScale({ label, name = label, labels, value, onChange, unanswered, scaleHint, clearLabel, required = false, showError = false, compact = false, icon: Icon = Star, tone = keyColors.gold }: {
  label: string;
  /** Accessible name of the scale when the visible question is worded differently. */
  name?: string;
  /** Five labels; index 0 is value 1. */
  labels: string[];
  value: number | undefined;
  onChange: (value: number | undefined) => void;
  unanswered: string;
  /** Spells out both ends of the scale, e.g. "1 = Very low · 5 = Very high". */
  scaleHint: string;
  /** Accessible start of the button that clears the choice; the scale's label is appended. */
  clearLabel: string;
  required?: boolean;
  showError?: boolean;
  /** One row: the question, the symbols and a clear button, no scale text. */
  compact?: boolean;
  icon?: IconType;
  /** Colour of the filled symbols. */
  tone?: string;
}) {
  const invalid = required && showError && value === undefined;
  const buttons = labels.map((text, i) => {
    const n = i + 1;
    const filled = value !== undefined && n <= value;
    return (
      <Press key={n} id={invalid && n === 1 ? "invalid-rating" : undefined} aria-pressed={value === n} aria-label={`${n} — ${text}`} onPress={() => onChange(n)}
        style={[styles.centered, compact ? styles.sized : styles.sized2]} textStyle={{ color: filled ? tone : colors.mutedForeground }}>
        <Icon size={compact ? 20 : 24} filled={filled} />
      </Press>
    );
  });
  if (compact) return (
    <View role="group" aria-label={name} aria-invalid={invalid || undefined} style={styles.rowBetween}>
      <Text style={styles.smallMedium}>{label}</Text>
      <View style={styles.row}>
        {buttons}
        <Press aria-label={`${clearLabel}: ${name}`} disabled={value === undefined} onPress={() => onChange(undefined)}
          style={styles.centered2} textStyle={styles.muted}>
          {value !== undefined && <X />}
        </Press>
      </View>
      {invalid && <Text style={styles.xsMediumDestructive}>{unanswered}</Text>}
    </View>
  );
  return (
    <View style={styles.stack} role="group">
      <Text style={styles.xsMediumForeground}>{label}</Text>
      <View role="group" aria-label={label} style={styles.row2} aria-invalid={invalid || undefined}>
        {buttons}
      </View>
      <View style={styles.rowBetween2}>
        <Text aria-live="polite" style={[styles.xs, invalid ? styles.mediumDestructive : styles.muted]}>
          {value === undefined ? `${required ? `${unanswered} · ` : ""}${scaleHint}` : labels[value - 1]}
        </Text>
        {value !== undefined && (<Press aria-label={`${clearLabel}: ${label}`} onPress={() => onChange(undefined)}
            style={styles.row3} textStyle={styles.xsMediumMuted}>
            <X size={14} />{clearLabel}
          </Press>)}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  centered: { alignItems: "center", justifyContent: "center", borderRadius: radius.md },
  sized: { height: 44, width: 32 },
  sized2: { height: 48, width: 48 },
  muted: { color: colors.mutedForeground },
  rowBetween: { flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", flexDirection: "row" },
  smallMedium: { fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  row: { alignItems: "center", flexDirection: "row" },
  centered2: { height: 44, width: 28, alignItems: "center", justifyContent: "center", borderRadius: radius.md },
  xsMediumDestructive: { fontWeight: "500", color: colors.destructive, ...sizes.xs, width: "100%" },
  stack: { gap: 6 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  row2: { flexDirection: "row", gap: 4 },
  rowBetween2: { minHeight: 48, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  xs: { ...sizes.xs, flexShrink: 1 },
  mediumDestructive: { fontWeight: "500", color: colors.destructive },
  row3: { minHeight: 48, alignItems: "center", borderRadius: radius.md, paddingHorizontal: 8, flexDirection: "row", gap: 4 },
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs },
});
