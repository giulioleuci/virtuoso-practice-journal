import { Children, createContext, isValidElement, useContext, useRef, useState, type ComponentRef, type ReactElement, type ReactNode } from "react";
import { StyleSheet, View, type StyleProp, type TextStyle, type ViewStyle } from "react-native";

import { Anchored, type Anchor } from "@/components/ui/popover";
import { LabelCtx } from "@/ui/context";
import { Press, Slot, type PressProps } from "@/ui/elements";
import { labelledBy, useLabelPress } from "@/ui/focus";
import { Check, ChevronDown } from "@/ui/icons";
import { colors, radius, sizes } from "@/ui/theme";

interface SelectState { value?: string; open: boolean; disabled?: boolean; setOpen: (open: boolean) => void; pick: (value: string) => void; label: ReactNode; anchor: Anchor }
const SelectCtx = createContext<SelectState>({ open: false, setOpen: () => undefined, pick: () => undefined, label: null, anchor: { current: null } });

/** The label of the item holding `value`, read from the element tree: items are unmounted while closed. */
function labelOf(children: ReactNode, value: string | undefined): ReactNode {
  for (const child of Children.toArray(children)) {
    if (!isValidElement<{ value?: string; children?: ReactNode }>(child)) continue;
    if (child.type === SelectItem) { if (child.props.value === value) return child.props.children; continue; }
    const found = labelOf(child.props.children, value);
    if (found !== null) return found;
  }
  return null;
}

export function Select({ value, defaultValue, onValueChange, disabled, children }: { value?: string; defaultValue?: string; onValueChange?: (value: string) => void; disabled?: boolean; children: ReactNode }) {
  const [own, setOwn] = useState(defaultValue);
  const [open, setOpen] = useState(false);
  const anchor = useRef<ComponentRef<typeof View> | null>(null);
  const current = value ?? own;
  const pick = (next: string) => { setOwn(next); setOpen(false); if (next !== current) onValueChange?.(next); };
  return <SelectCtx.Provider value={{ value: current, open, setOpen, disabled, pick, label: labelOf(children, current), anchor }}>{children}</SelectCtx.Provider>;
}

export function SelectValue({ placeholder, children }: { placeholder?: ReactNode; children?: ReactNode }) {
  const { label } = useContext(SelectCtx);
  return <Slot numberOfLines={1} style={[styles.value, label === null && !children && styles.placeholder]}>{children ?? label ?? placeholder}</Slot>;
}

/** `style` lays the field out in its row; `fieldStyle` changes the field itself. An invalid one looks focused: Android gives no focus to a select on touch. */
export function SelectTrigger({ style, fieldStyle, textStyle, children, id, "aria-label": name, "aria-invalid": invalid, ...props }: PressProps & { fieldStyle?: StyleProp<ViewStyle>; "aria-invalid"?: boolean }) {
  const { open, setOpen, disabled, anchor } = useContext(SelectCtx);
  const named = useContext(LabelCtx);
  useLabelPress(id, () => { if (!disabled) setOpen(true); });
  return (
    <View ref={anchor} collapsable={false} style={[styles.anchor, style]}>
      <Press id={id} role="combobox" aria-expanded={open} aria-invalid={invalid} aria-label={name ?? named} aria-labelledby={labelledBy(id, name ?? named)} disabled={disabled} onPress={() => setOpen(true)}
        style={[styles.trigger, (open || invalid) && styles.open, fieldStyle]} textStyle={[styles.triggerText, textStyle]} {...props}>
        {children}
        <ChevronDown color={colors.mutedForeground} />
      </Press>
    </View>
  );
}

export function SelectContent({ children }: { children?: ReactNode }) {
  const { open, setOpen, anchor } = useContext(SelectCtx);
  if (!open) return null;
  return <Anchored anchor={anchor} onClose={() => setOpen(false)} role="listbox" align="start" style={styles.list}>{children}</Anchored>;
}

export function SelectItem({ value, children, disabled }: { value: string; children?: ReactNode; disabled?: boolean }) {
  const select = useContext(SelectCtx);
  const on = select.value === value;
  return (
    <Press role="option" testID={value} aria-selected={on} disabled={disabled} onPress={() => select.pick(value)} style={[styles.item, on && styles.itemOn]} textStyle={styles.itemText}>
      <View style={styles.mark}>{on && <Check />}</View>
      {children}
    </Press>
  );
}

/** A choice of a `<NativeSelect>`. */
export function Option(_: { value: string | number; children?: ReactNode }) {
  return null;
}

/** The whole select from a flat list of `<Option>`. */
export function NativeSelect({ value, onValueChange, disabled, style, textStyle, children, id, "aria-label": name }: { value?: string | number; onValueChange?: (value: string) => void; disabled?: boolean; id?: string; style?: StyleProp<ViewStyle>; textStyle?: StyleProp<TextStyle>; children?: ReactNode; "aria-label"?: string }) {
  const options = Children.toArray(children).filter(isValidElement) as ReactElement<{ value: string | number; children?: ReactNode }>[];
  return (
    <Select value={String(value ?? "")} disabled={disabled} onValueChange={onValueChange}>
      <SelectTrigger id={id} aria-label={name} style={style} textStyle={textStyle}><SelectValue /></SelectTrigger>
      <SelectContent>
        {options.map((option) => <SelectItem key={option.props.value} value={String(option.props.value)}>{option.props.children}</SelectItem>)}
      </SelectContent>
    </Select>
  );
}

const styles = StyleSheet.create({
  anchor: { width: "100%", flexShrink: 1 },
  trigger: { height: 44, flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: 8, borderTopLeftRadius: 8, borderTopRightRadius: 8, borderBottomWidth: 2, borderColor: colors.input, backgroundColor: colors.muted, paddingHorizontal: 12 },
  open: { borderColor: colors.primary },
  triggerText: { fontSize: 13, lineHeight: 19.5 },
  value: { flexShrink: 1 },
  placeholder: { color: colors.mutedForeground },
  list: { minWidth: 192, padding: 4 },
  item: { minHeight: 44, flexDirection: "row", alignItems: "center", borderRadius: radius.sm, paddingVertical: 6, paddingLeft: 32, paddingRight: 8 },
  itemOn: { backgroundColor: colors.accent },
  itemText: { ...sizes.sm, flexShrink: 1 },
  mark: { position: "absolute", left: 8, width: 16, height: 16, alignItems: "center", justifyContent: "center" },
});
