import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { Slot, Text } from "@/ui/elements";
import { fonts, useWide } from "@/ui/theme";

/** Shared page title and actions. */
export function PageHeader({ title, actions, narrow }: { title: string; actions?: ReactNode; narrow?: boolean }) {
  const wide = useWide();
  return (
    <View style={[styles.rowBetween, wide && styles.spacedWide]}>
      <View style={styles.grow}>
        <Text style={[styles.serifDisplaySemibold, wide && styles.displayWide, narrow && styles.narrow]} role="heading" aria-level={1}>{title}</Text>
      </View>
      {actions && <View style={styles.rowWrap}><Slot>{actions}</Slot></View>}
    </View>
  );
}

const styles = StyleSheet.create({
  rowBetween: { marginBottom: 16, flexWrap: "wrap", alignItems: "flex-start", justifyContent: "space-between", flexDirection: "row", columnGap: 16, rowGap: 12 },
  spacedWide: { marginBottom: 24 },
  grow: { minWidth: 152, flex: 1 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 28, lineHeight: 32.2, letterSpacing: -0.7 },
  displayWide: { fontSize: 36, lineHeight: 41.4, letterSpacing: -0.9 },
  narrow: { maxWidth: 260 },
  rowWrap: { marginTop: 6, flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
});
