import { StyleSheet, View } from "react-native";
import { Heart, Star, type IconType } from "@/ui/icons";
import { colors, keyColors } from "@/ui/theme";

/** Five symbols filled in proportion to `value` (0-5), fractions included: stars for confidence, hearts for relaxation. */
export function StarMeter({ value, label, icon: Icon = Star, tone = colors.primary }: { value: number; label: string; icon?: IconType; tone?: string }) {
  const row = (color: string) => [0, 1, 2, 3, 4].map((i) => <Icon key={i} size={12} color={color} filled />);
  return (
    <View role="img" aria-label={label} style={styles.row}>
      {row(colors.border)}
      <View style={[styles.floatingRow, { width: `${Math.min(5, Math.max(0, value)) * 20}%` }]}>{row(tone)}</View>
    </View>
  );
}

/** Relaxation of a task, as hearts. */
export const HeartMeter = ({ value, label }: { value: number; label: string }) => <StarMeter value={value} label={label} icon={Heart} tone={keyColors.sage} />;

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignSelf: "flex-start" },
  floatingRow: { position: "absolute", zIndex: 1, top: 0, bottom: 0, left: 0, overflow: "hidden", flexDirection: "row" },
});
