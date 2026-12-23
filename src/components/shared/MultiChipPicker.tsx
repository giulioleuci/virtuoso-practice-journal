import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Check, ChevronDown, X } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { ScrollList } from "./ScrollList";
import { useI18n } from "@/lib/i18n";
import { Press, Rows, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

interface Option<T extends string | number> {
  value: T;
  label: string;
}

interface Props<T extends string | number> {
  selectionSummary?: boolean;
  label?: string;
  options: Option<T>[];
  value: T[];
  onChange: (next: T[]) => void;
  emptyHint?: string;
  placeholder?: string;
}

export function MultiChipPicker<T extends string | number>({
  label, options, value, onChange, emptyHint, placeholder, selectionSummary = false,
}: Props<T>) {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  const toggle = (v: T) =>
    onChange(value.includes(v) ? value.filter((x) => x !== v) : [...value, v]);
  const remove = (v: T) => onChange(value.filter((x) => x !== v));

  const effectivePlaceholder = placeholder ?? `${t("common.select")}…`;
  const selectedOpts = options.filter((o) => value.includes(o.value));
  const summary =
    selectedOpts.length === 0
      ? effectivePlaceholder
      : selectedOpts.length <= 2
      ? selectedOpts.map((o) => o.label).join(", ")
      : t("common.selected", { count: selectedOpts.length });

  return (
    <View style={styles.stack}>
      {label && (<Label textStyle={styles.xsMediumForeground}>
          {label}
        </Label>)}
      {options.length === 0 ? (<Text style={styles.xsMuted}>{emptyHint ?? t("common.noneDefinedYet")}</Text>) : (<>
          <View style={styles.row}>
          <Popover open={open} onOpenChange={setOpen}>
            <PopoverTrigger style={styles.grow}>
              <Press
                aria-label={label ?? effectivePlaceholder}
                style={styles.panelRowBetween} textStyle={[styles.small, selectedOpts.length === 0 && styles.muted]}>
                <Text style={styles.text} numberOfLines={1}>{selectionSummary ? effectivePlaceholder : summary}</Text>
                <ChevronDown style={styles.box} />
              </Press>
            </PopoverTrigger>
            <PopoverContent align="start" width={384} style={styles.padded}>
              <View style={styles.row2}>
                <Button size="sm" variant="ghost" onPress={() => onChange(options.map((o) => o.value))}>{t("common.selectAll")}</Button>
                <Button size="sm" variant="ghost" onPress={() => onChange([])}>{t("common.removeAll")}</Button>
              </View>
              <ScrollList><View style={styles.stack2} role="list">
                {options.map((o) => {
                  const active = value.includes(o.value);
                  return (
                    <View key={String(o.value)} role="listitem">
                      <Press
                        role="checkbox"
                        aria-checked={active}
                        onPress={() => toggle(o.value)}
                        style={styles.row3} textStyle={[styles.small2, active && styles.foreground]}>
                        <View
                          style={[styles.borderedRow, active ? styles.panel : styles.panel2]}>
                          {active && <Check size={12} color={active ? colors.primaryForeground : undefined} />}
                        </View>
                        <Text style={styles.box2} numberOfLines={1}>{o.label}</Text>
                      </Press>
                    </View>
                  );
                })}
              </View></ScrollList>
            </PopoverContent>
          </Popover>
          {selectionSummary && <Popover>
            <PopoverTrigger>
              <Press disabled={!selectedOpts.length} aria-label={`${label ?? effectivePlaceholder}: ${t("common.selected", { count: selectedOpts.length })}`} style={styles.borderedRow2} textStyle={styles.numericSmall}>{selectedOpts.length}</Press>
            </PopoverTrigger>
            <PopoverContent align="end" aria-label={label} width={384} style={styles.padded2}>
              <ScrollList><Rows role="list">{selectedOpts.map(o => <Text key={String(o.value)} style={styles.small3} role="listitem">{o.label}</Text>)}</Rows></ScrollList>
            </PopoverContent>
          </Popover>}
          </View>

          {!selectionSummary && selectedOpts.length > 0 && (<View style={styles.rowWrap}>
              {selectedOpts.map((o) => (
                <Button
                  key={String(o.value)}
                  variant="secondary"
                  size="sm"
                  onPress={() => remove(o.value)}
                  aria-label={t("common.removeItem", { label: o.label })} style={styles.padded3} textStyle={styles.text2}>
                  <Text style={styles.box2}>{o.label}</Text><X />
                </Button>
              ))}
            </View>)}
        </>)}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 8 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs },
  grow: { flex: 1 },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  panelRowBetween: { minHeight: 44, alignItems: "center", justifyContent: "space-between", paddingHorizontal: 12, paddingVertical: 8, borderTopLeftRadius: 8, borderTopRightRadius: 8, borderBottomLeftRadius: 0, borderBottomRightRadius: 0, borderTopWidth: 0, borderRightWidth: 0, borderBottomWidth: 2, borderLeftWidth: 0, borderColor: colors.input, backgroundColor: colors.muted, flexDirection: "row", gap: 8 },
  small: { ...sizes.sm },
  muted: { color: colors.mutedForeground },
  text: { textAlign: "left", flexShrink: 1 },
  box: { opacity: 0.6 },
  padded: { padding: 4 },
  row2: { marginBottom: 4, flexDirection: "row", gap: 4 },
  stack2: { gap: 2 },
  row3: { width: "100%", minHeight: 44, alignItems: "center", paddingHorizontal: 8, paddingVertical: 6, borderRadius: radius.sm, flexDirection: "row", gap: 8 },
  small2: { textAlign: "left", ...sizes.sm },
  foreground: { color: colors.foreground },
  borderedRow: { height: 16, width: 16, borderRadius: radius.sm, borderWidth: 2, alignItems: "center", justifyContent: "center", flexDirection: "row", borderColor: colors.border },
  panel: { backgroundColor: colors.primary, borderColor: colors.primary },
  panel2: { borderColor: colors.mutedForeground, backgroundColor: colors.background },
  box2: { flexShrink: 1 },
  borderedRow2: { height: 44, minWidth: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.md, borderWidth: 1, borderColor: colors.input, flexDirection: "row" },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
  padded2: { padding: 8 },
  small3: { ...sizes.sm, padding: 8 },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 6 },
  padded3: { paddingHorizontal: 8, paddingVertical: 6 },
  text2: { textAlign: "left" },
});
