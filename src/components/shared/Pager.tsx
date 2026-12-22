import { type StyleProp, type ViewStyle, StyleSheet, View } from "react-native";
import { Button } from "@/components/ui/button";
import { ChevronLeft, ChevronRight } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";

/** Single pagination control. 0-based page index. Renders nothing for a single page. */
export function Pager({
  page,
  totalPages,
  onChange,
  style,
}: {
  page: number;
  totalPages: number;
  onChange: (page: number) => void;
  style?: StyleProp<ViewStyle>;
}) {
  const { t } = useI18n();
  if (totalPages <= 1) return null;
  return (
    <View style={[styles.row, style]}>
      <Button size="icon" variant="ghost" disabled={page <= 0} onPress={() => onChange(page - 1)} aria-label={t("pager.previous")}>
        <ChevronLeft />
      </Button>
      <Text style={styles.numericXsMuted}>
        {page + 1} / {totalPages}
      </Text>
      <Button size="icon" variant="ghost" disabled={page >= totalPages - 1} onPress={() => onChange(page + 1)} aria-label={t("pager.next")}>
        <ChevronRight />
      </Button>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { alignItems: "center", justifyContent: "center", paddingTop: 8, flexDirection: "row", gap: 12 },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
});
