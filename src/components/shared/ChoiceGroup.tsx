import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { Press, Slot } from "@/ui/elements";
import { colors, fonts, radius } from "@/ui/theme";

export interface Choice<T extends string | number> {
  value: T;
  label: ReactNode;
  /** Accessible name when the visible label is a glyph. */
  name?: string;
  disabled?: boolean;
}

/** One-of-many choice shown as a row (or grid) of 44px buttons; the chosen one is filled. A radio group for assistive technology. */
export function ChoiceGroup<T extends string | number>({ label, value, options, onChange, columns, disabled }: {
  label: string;
  value: T;
  options: readonly Choice<T>[];
  onChange: (value: T) => void;
  columns: number;
  disabled?: boolean;
}) {
  return (
    <View role="radiogroup" aria-label={label} style={styles.rowWrap}>
      {Array.from({ length: Math.ceil(options.length / columns) }, (_, row) => (
        <View key={row} style={styles.row}>
          {Array.from({ length: columns }, (_, column) => {
            const option = options[row * columns + column];
            if (!option) return <View key={column} style={styles.grow} />;
            const checked = option.value === value;
            return (
              <Press key={option.value} role="radio" aria-checked={checked} aria-label={option.name} disabled={disabled || option.disabled} onPress={() => onChange(option.value)}
                style={[styles.bordered, checked ? styles.panel : styles.panel2]} textStyle={[styles.numericSmallMedium, checked && styles.primaryForeground]}>
                <View><Slot>{option.label}</Slot></View>
              </Press>
            );
          })}
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 6 },
  row: { width: "100%", flexDirection: "row", gap: 6 },
  grow: { flex: 1 },
  bordered: { minHeight: 44, flex: 1, borderRadius: radius.md, borderWidth: 1, paddingHorizontal: 6, paddingVertical: 4, borderColor: colors.border, alignItems: "center", justifyContent: "center" },
  panel: { borderColor: colors.primary, backgroundColor: colors.primary },
  panel2: { borderColor: colors.input, backgroundColor: colors.background },
  numericSmallMedium: { fontWeight: "500", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], fontSize: 14, lineHeight: 17.5 },
  primaryForeground: { color: colors.primaryForeground },
});
