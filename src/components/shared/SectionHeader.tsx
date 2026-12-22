import type { ReactNode } from "react";
import { type StyleProp, type ViewStyle, StyleSheet, View } from "react-native";
import { Slot, Text } from "@/ui/elements";
import { fonts, sizes } from "@/ui/theme";

interface Props {
  title: string;
  action?: ReactNode;
  style?: StyleProp<ViewStyle>;
  color?: string;
}

export function SectionHeader({ title, action, style, color }: Props) {
  return (
    <View style={[styles.rowBetween, style]}>
      <Text style={[styles.serifDisplay, color !== undefined && { color }]} role="heading" aria-level={2}>{title}</Text>
      {action && <View style={styles.rowWrap}><Slot>{action}</Slot></View>}
    </View>
  );
}

const styles = StyleSheet.create({
  rowBetween: { marginBottom: 12, flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", flexDirection: "row", columnGap: 16, rowGap: 8 },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl2, flexShrink: 1 },
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 4, flexShrink: 1 },
});
