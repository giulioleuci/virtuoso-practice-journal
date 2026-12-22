import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link } from "@/ui/router";
import { useI18n } from "@/lib/i18n";
import { Details, Summary, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";

/** A readable alternative to a chart, mounted only when requested. */
export function ChartData({ points, label, valueLabel = label }: { points: { label: string; y: number | null; href?: string }[]; label: string; valueLabel?: string }) {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  return <Details onToggle={setOpen}>
    <Summary style={styles.box} textStyle={styles.xsPrimary}>{t("analysis.dataTable")}: {label}</Summary>
    {open && <View aria-label={label} style={styles.sized} role="table">
      <View role="rowgroup"><View style={styles.row} role="row"><Text style={styles.numericXsSemibold} role="columnheader">{t("common.date")}</Text><Text style={styles.numericXsSemibold} role="columnheader">{valueLabel}</Text></View></View>
      <View role="rowgroup">{points.map((point, index) => <View key={index} style={styles.ruledRow} role="row"><View style={styles.grow} role="cell">{point.href ? <Link style={styles.row2} to={point.href} textStyle={styles.primary}>{point.label}</Link> : <Text style={styles.numericXs}>{point.label}</Text>}</View><Text style={styles.numericXs2} role="cell">{point.y ?? "—"}</Text></View>)}</View>
    </View>}
  </Details>;
}

const styles = StyleSheet.create({
  box: { minHeight: 44, paddingVertical: 12 },
  xsPrimary: { color: colors.primary, ...sizes.xs },
  sized: { width: "100%" },
  row: { flexDirection: "row" },
  numericXsSemibold: { textAlign: "left", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, fontWeight: "600", flex: 1, paddingVertical: 8 },
  ruledRow: { borderTopWidth: 1, borderColor: colors.border, flexDirection: "row" },
  grow: { flex: 1, paddingVertical: 8 },
  row2: { minHeight: 44, alignItems: "center", flexDirection: "row", alignSelf: "flex-start" },
  primary: { color: colors.primary },
  numericXs: { textAlign: "left", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs },
  numericXs2: { textAlign: "left", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flex: 1, paddingVertical: 8 },
});
