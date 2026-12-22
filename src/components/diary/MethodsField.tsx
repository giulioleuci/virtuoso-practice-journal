import { useMemo } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { Check, Plus } from "@/ui/icons";
import type { SegmentMark } from "@/domain/entities/common";
import { usePagination } from "@/hooks/usePagination";
import { Pager } from "@/components/shared/Pager";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { ScrollList } from "@/components/shared/ScrollList";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { useI18n } from "@/lib/i18n";
import { Details, Press, Summary, Text, OpenChevron } from "@/ui/elements";
import { alpha, colors, fonts, radius, shared, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";
import { Checkbox } from "@/components/ui/checkbox";

type Patch = Pick<SegmentMark, "methods" | "assisted">;
interface Props { options?: string[]; methods?: string[]; assisted?: boolean; showError?: boolean; onChange: (patch: Patch) => void }

/** The subject's methods, then any selected name since removed from its list, which stays visible while selected. */
const useAllMethods = (options: string[], methods: string[]) =>
  useMemo(() => [...options, ...methods.filter((m) => !options.some((o) => o.toLowerCase() === m.toLowerCase()))], [options, methods]);
const patchFor = (next: string[], assisted?: boolean): Patch => ({ methods: next.length ? next : undefined, assisted: next.length ? assisted : undefined });

/** Every method as a toggle: tap one when you start using it, tap again to drop it. Several can be on at once.
 *  `compact` (practice mode, where height is scarce): one row that scrolls sideways with only the `planned` methods and those picked, ending in a button that picks more from `options`.
 *  Otherwise (session log): a collapsed accordion headed by the count in use, with checkboxes five to a page. */
export function MethodChips({ options = [], methods = [], assisted, compact = false, planned = [], onChange }: Props & { compact?: boolean; planned?: string[] }) {
  const { t } = useI18n();
  const all = useAllMethods(options, methods);
  const pager = usePagination(all, 5);
  const more = options.filter((name) => !planned.includes(name));
  const shown = compact ? [...planned, ...methods.filter((name) => !planned.includes(name))] : all;
  if (compact ? !shown.length && !more.length : !all.length) return null;
  const toggle = (name: string) => onChange(patchFor(methods.includes(name) ? methods.filter((x) => x !== name) : [...methods, name], assisted));
  if (!compact) return (
    <Details style={styles.ruled}>
      <Summary style={styles.rowBetween} marker={false} textStyle={styles.smallMedium}>
        <Text style={styles.box}>{t("methods.title")}{methods.length > 0 && <Text style={styles.numericMuted}>  {methods.length}</Text>}</Text>
        <OpenChevron />
      </Summary>
      <View role="group">
        <Text style={shared.srOnly}>{t("methods.title")}</Text>
        {pager.pageItems.map((name) => (
          <LabelRow key={name} style={styles.borderedRow} textStyle={styles.small}>
            <Checkbox checked={methods.includes(name)} onCheckedChange={() => toggle(name)} style={styles.sized} />
            {name}
          </LabelRow>
        ))}
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} style={styles.padded} />
      </View>
    </Details>
  );
  return (
    <ScrollView role="group" aria-label={t("methods.title")} horizontal showsHorizontalScrollIndicator={false} keyboardShouldPersistTaps="handled" style={styles.scroller} contentContainerStyle={styles.row}>
      <Text style={styles.xsMedium}>{t("methods.title")}</Text>
      {shown.map((name) => {
        const on = methods.includes(name);
        return (
          <Press key={name} aria-pressed={on} onPress={() => toggle(name)}
            style={[styles.borderedRow2, on ? styles.panel : styles.card]} hitSlop={8} textStyle={[styles.xsMedium, on ? styles.foreground : styles.muted]}>
            {on && <Check size={14} />}<Text style={styles.box}>{name}</Text>
          </Press>
        );
      })}
      {!!more.length && (<Popover>
          <PopoverTrigger>
            <Press style={styles.borderedRow3} hitSlop={8} textStyle={styles.xsMediumMuted}>
              <Plus size={14} />{t("methods.add")}
            </Press>
          </PopoverTrigger>
          <PopoverContent align="end" aria-label={t("methods.title")} width={384} style={styles.padded2}>
            <ScrollList>
              {more.map((name) => (
                <LabelRow key={name} style={styles.row2} textStyle={styles.small}>
                  <Checkbox checked={methods.includes(name)} onCheckedChange={() => toggle(name)} style={styles.sized} />
                  {name}
                </LabelRow>
              ))}
            </ScrollList>
          </PopoverContent>
        </Popover>)}
    </ScrollView>
  );
}

/** Dropdown picker for planning, where the list can be long and nothing is toggled mid-play. */
export function MethodsPicker({ options = [], methods = [], assisted, onChange }: Props) {
  const { t } = useI18n();
  const all = useAllMethods(options, methods).map((value) => ({ value, label: value }));
  return <MultiChipPicker label={t("methods.title")} options={all} value={methods} emptyHint={t("methods.noneDefined")}
    onChange={(next) => onChange(patchFor(next, assisted))} />;
}

/** Whether the logged tempo and confidence were reached with or without the methods: no default, so readiness never grows by distraction. */
export function AssistedChoice({ methods = [], assisted, showError = false, compact = false, onChange }: Props & { compact?: boolean }) {
  const { t } = useI18n();
  if (!methods.length) return null;
  const invalid = showError && assisted === undefined;
  return (
    <View role="group" aria-label={t("methods.playedAs")} aria-invalid={invalid || undefined} style={compact ? styles.stack : styles.stack2}>
      <View style={compact ? styles.row3 : styles.stack3}>
        <Text style={styles.xsMedium}>{t(compact ? "methods.playedShort" : "methods.playedAs")}</Text>
        <View style={styles.row4}>
          {([[false, "methods.without"], [true, "methods.with"]] as const).map(([value, label]) => (
            <Press key={label} id={invalid && !value ? "invalid-rating" : undefined} aria-pressed={assisted === value} onPress={() => onChange({ methods, assisted: value })}
              style={[styles.borderedRow4, compact ? styles.sized2 : styles.stack4, assisted === value ? styles.panel : styles.card]} hitSlop={8} textStyle={[styles.medium, compact ? styles.xs : styles.small, assisted === value ? styles.foreground : styles.muted]}>
              {assisted === value && <Check size={14} />}<Text style={styles.box} numberOfLines={1}>{t(label)}</Text>
            </Press>
          ))}
        </View>
      </View>
      {invalid && <Text style={styles.xsMediumDestructive}>{t("methods.unanswered")}</Text>}
    </View>
  );
}

const styles = StyleSheet.create({
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  rowBetween: { minHeight: 48, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  box: { flexShrink: 1 },
  numericMuted: { fontFamily: fonts.numeric, color: colors.mutedForeground },
  borderedRow: { minHeight: 48, alignItems: "center", borderBottomWidth: 1, borderColor: colors.border, paddingVertical: 8, flexDirection: "row", gap: 12 },
  small: { ...sizes.sm },
  sized: { height: 20, width: 20 },
  padded: { paddingTop: 4 },
  scroller: { flexGrow: 0, marginVertical: -6 },
  row: { alignItems: "center", paddingVertical: 6, flexDirection: "row", gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  borderedRow2: { height: 32, alignItems: "center", borderRadius: radius.full, borderWidth: 1, paddingHorizontal: 12, flexDirection: "row", gap: 4, borderColor: colors.border },
  panel: { borderColor: colors.primary, backgroundColor: alpha(colors.primary, 0.1) },
  card: { borderColor: colors.border, backgroundColor: colors.card },
  foreground: { color: colors.foreground },
  muted: { color: colors.mutedForeground },
  borderedRow3: { height: 32, alignItems: "center", borderRadius: radius.full, borderWidth: 1, borderStyle: "dashed", borderColor: colors.border, paddingHorizontal: 12, flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs },
  padded2: { padding: 4 },
  row2: { minHeight: 48, alignItems: "center", padding: 8, flexDirection: "row", gap: 12 },
  stack: { gap: 4 },
  stack2: { paddingTop: 8, gap: 6 },
  row3: { alignItems: "center", flexDirection: "row", gap: 8 },
  stack3: { gap: 6 },
  row4: { flex: 1, flexDirection: "row", gap: 8 },
  borderedRow4: { flex: 1, alignItems: "center", justifyContent: "center", borderRadius: radius.full, borderWidth: 1, paddingHorizontal: 8, flexDirection: "row", gap: 4, borderColor: colors.border },
  sized2: { height: 32 },
  stack4: { minHeight: 48, paddingHorizontal: 12, gap: 6 },
  medium: { fontWeight: "500" },
  xs: { ...sizes.xs },
  xsMediumDestructive: { fontWeight: "500", color: colors.destructive, ...sizes.xs },
});
