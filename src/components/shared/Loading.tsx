import { StyleSheet, View } from "react-native";
import { useI18n } from "@/lib/i18n";
import { alpha, colors, radius } from "@/ui/theme";

/** Reusable skeleton loaders: the page structure stays put while data arrives. */
export function ListSkeleton() {
  const { t } = useI18n();
  return (
    <View style={styles.stack} aria-busy aria-label={t("common.loading")} role="list">
      {Array.from({ length: 4 }).map((_, i) => (
        <View key={i} style={styles.panel} role="listitem" />
      ))}
    </View>
  );
}

export function PageSkeleton() {
  const { t } = useI18n();
  return (
    <View role="status" aria-label={t("common.loading")} aria-busy style={styles.stack2}>
      <View style={styles.panel2} />
      <ListSkeleton />
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 8 },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 80 },
  stack2: { gap: 16 },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 96 },
});
