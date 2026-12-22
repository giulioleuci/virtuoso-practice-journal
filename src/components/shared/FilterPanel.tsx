import { useId, useRef, useState, type ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import type { TextInput } from "react-native";
import type { ComponentRef } from "react";
import { ArrowUpDown, RotateCcw, Search, SlidersHorizontal, X } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { DateField, Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { useI18n } from "@/lib/i18n";
import { FullRow, Grid, Slot, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes, vh } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

export interface ActiveFilter {
  key: string;
  label: string;
  onRemove: () => void;
}

interface SearchProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
}

/** A controlled toolbar: pages own their criteria and filtering logic. */
export function FilterPanel({ children, sorting, lead, search, filters = [], onReset, resultCount }: {
  children?: ReactNode;
  lead?: ReactNode;
  sorting?: ReactNode;
  search?: SearchProps;
  filters?: ActiveFilter[];
  onReset?: () => void;
  resultCount?: number;
}) {
  const { t } = useI18n();
  const [open, setOpen] = useState<"filters" | "sort" | null>(null);
  const hasCriteria = filters.length > 0 || !!search?.value;
  return (
    <View style={[styles.stack, lead && styles.spaced, !lead && (search ? styles.spaced2 : styles.spaced3)]}>
      <View style={[styles.row, !search && !lead && styles.end]}>
        {search && <SearchField {...search} />}
        {lead && <View style={styles.rowWrap}><Slot style={styles.smallMuted}>{lead}</Slot></View>}
        {[
          { key: "filters" as const, label: t("common.filters"), content: children, Icon: SlidersHorizontal },
          { key: "sort" as const, label: t("link.sortBy"), content: sorting, Icon: ArrowUpDown },
        ].map(({ key, label, content, Icon }) => content && <Popover key={key} open={open === key} onOpenChange={value => setOpen(value ? key : null)}>
          <PopoverTrigger>
            <Button size="icon" variant={open === key ? "secondary" : "ghost"} aria-label={key === "filters" && filters.length ? `${label} (${filters.length})` : label}>
              <Icon />
              {key === "filters" && filters.length > 0 && <View aria-hidden style={styles.floatingPanelRow}><Text style={styles.numericTinyPrimaryForeground}>{filters.length}</Text></View>}
            </Button>
          </PopoverTrigger>
          <PopoverContent align="end" aria-label={label} width={576} style={styles.sized}>
            <Text style={styles.smallMedium}>{label}</Text>
            <View style={styles.stack2}><Slot>{content}</Slot></View>
          </PopoverContent>
        </Popover>)}
      </View>
      {(filters.length > 0 || (hasCriteria && (resultCount !== undefined || onReset))) && <View style={styles.rowWrap2}>
        {filters.length > 0 && <View role="group" style={styles.rowWrap3} aria-label={t("common.filtersActive")}>
          {filters.map(filter => <Button key={filter.key} variant="secondary" size="sm" aria-label={t("common.removeItem", { label: filter.label })} onPress={() => { filter.onRemove(); }} style={styles.padded} textStyle={styles.text}>
            <Text style={styles.box}>{filter.label}</Text><X />
          </Button>)}
        </View>}
        {hasCriteria && resultCount !== undefined && <Text role="status" style={styles.numericXsMuted}>{t("filters.results", { count: resultCount })}</Text>}
        {hasCriteria && onReset && <Button size="icon" variant="ghost" aria-label={t("states.clearFilters")} onPress={() => { onReset(); }} style={styles.spaced4}><RotateCcw /></Button>}
      </View>}
    </View>
  );
}

function SearchField({ value, onChange, placeholder }: SearchProps) {
  const { t } = useI18n();
  const ref = useRef<ComponentRef<typeof TextInput>>(null);
  const clear = () => { onChange(""); ref.current?.focus(); };
  return <View style={styles.grow}>
    <Search style={styles.floating} size={16} color={colors.mutedForeground} />
    <Input ref={ref} value={value} placeholder={placeholder ?? t("common.search")} aria-label={placeholder ?? t("common.search")} search onChangeText={onChange} style={[styles.padded2, value ? styles.text2 : styles.text3]} />
    {value && <Button variant="ghost" size="icon" aria-label={t("filters.clearSearch")} onPress={clear} style={styles.floating2}><X /></Button>}
  </View>;
}

/** Labelled filter with page-specific options; values remain owned by its caller. */
export function FilterSelect<T extends string>({ label, value, onChange, options }: {
  label: string;
  value: T;
  onChange: (value: NoInfer<T>) => void;
  options: { value: NoInfer<T>; label: string }[];
}) {
  const id = useId();
  return <View style={styles.stack3}>
    <LabelRow htmlFor={id} textStyle={styles.xsMedium}>{label}</LabelRow>
    <Select value={value} onValueChange={v => onChange(v as T)}>
      <SelectTrigger id={id} aria-label={label} style={styles.sized2}><SelectValue /></SelectTrigger>
      <SelectContent>{options.map(option => <SelectItem key={option.value} value={option.value}>{option.label}</SelectItem>)}</SelectContent>
    </Select>
  </View>;
}

export function FilterDateRange({ from, to, onFromChange, onToChange }: {
  from: string;
  to: string;
  onFromChange: (value: string) => void;
  onToChange: (value: string) => void;
}) {
  const { t } = useI18n();
  return <FullRow><Grid columns={2} gap={12}>
    <LabelRow style={styles.stack3} textStyle={styles.xsMedium}>{t("common.from")}<DateField value={from} max={to || undefined} onChange={onFromChange} /></LabelRow>
    <LabelRow style={styles.stack3} textStyle={styles.xsMedium}>{t("common.to")}<DateField value={to} min={from || undefined} onChange={onToChange} /></LabelRow>
  </Grid></FullRow>;
}

const styles = StyleSheet.create({
  stack: { gap: 8 },
  spaced: { marginBottom: 8 },
  spaced2: { marginBottom: 16 },
  spaced3: { marginBottom: 8 },
  row: { alignItems: "center", flexDirection: "row", gap: 6 },
  end: { justifyContent: "flex-end" },
  rowWrap: { flex: 1, flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 12 },
  smallMuted: { color: colors.mutedForeground, fontSize: 13, lineHeight: 19.5 },
  floatingPanelRow: { position: "absolute", zIndex: 1, right: 0, top: 0, minHeight: 16, minWidth: 16, alignItems: "center", justifyContent: "center", borderRadius: radius.full, backgroundColor: colors.primary, paddingHorizontal: 4, flexDirection: "row", flexShrink: 1 },
  numericTinyPrimaryForeground: { color: colors.primaryForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], fontSize: 10, lineHeight: 16, flexShrink: 1 },
  sized: { maxHeight: vh(70) },
  smallMedium: { fontWeight: "500", ...sizes.sm, marginBottom: 12 },
  stack2: { gap: 12 },
  rowWrap2: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 8, rowGap: 4 },
  rowWrap3: { flexBasis: "100%", flexWrap: "wrap", flexDirection: "row", gap: 6, flexShrink: 1 },
  padded: { paddingHorizontal: 8, paddingVertical: 6 },
  text: { textAlign: "left" },
  box: { flexShrink: 1 },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  spaced4: { marginLeft: "auto" },
  grow: { flex: 1 },
  floating: { position: "absolute", zIndex: 1, left: 12, top: 14 },
  padded2: { paddingLeft: 40 },
  text2: { paddingRight: 48 },
  text3: { paddingRight: 12 },
  floating2: { position: "absolute", zIndex: 1, right: 0, top: 0 },
  stack3: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  sized2: { height: 44 },
});
