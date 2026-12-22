import { StyleSheet, View } from "react-native";
import { Minus, Plus } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Text } from "@/ui/elements";
import { fonts, sizes } from "@/ui/theme";

/** Minus, value, plus. The value is an `<output>` so assistive technology reads the count the buttons change. */
export function NumberStepper({ value, min = 0, max, onChange, label, lessLabel, moreLabel }: {
  value: number;
  min?: number;
  max: number;
  onChange: (value: number) => void;
  label: string;
  lessLabel: string;
  moreLabel: string;
}) {
  return (
    <View style={styles.row}>
      <Button size="icon" variant="outline" disabled={value <= min} aria-label={lessLabel} onPress={() => onChange(value - 1)}><Minus /></Button>
      <Text style={styles.numericSmall} aria-label={label} role="status">{value}</Text>
      <Button size="icon" variant="outline" disabled={value >= max} aria-label={moreLabel} onPress={() => onChange(value + 1)}><Plus /></Button>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  numericSmall: { textAlign: "center", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, minWidth: 36, flexShrink: 1 },
});
