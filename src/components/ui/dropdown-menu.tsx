import { createContext, useContext, type ReactNode } from "react";
import { StyleSheet, View, type GestureResponderEvent, type StyleProp, type ViewStyle, type Role } from "react-native";

import { Anchored, Popover, PopoverCtx, PopoverTrigger, type AnchoredProps } from "@/components/ui/popover";
import { Press, Text, type PressProps } from "@/ui/elements";
import { Check } from "@/ui/icons";
import { colors, radius, sizes } from "@/ui/theme";

export const DropdownMenu = Popover;
export const DropdownMenuTrigger = PopoverTrigger;

export function DropdownMenuContent({ style, ...props }: AnchoredProps) {
  const { open, setOpen, anchor } = useContext(PopoverCtx);
  if (!open) return null;
  return <Anchored anchor={anchor} onClose={() => setOpen(false)} role="menu" style={[styles.menu, style]} {...props} />;
}

type ItemProps = PressProps & { /** Leaves the menu open, for settings tried one after the other. */ keepOpen?: boolean };

export function DropdownMenuItem({ style, textStyle, keepOpen, onPress, ...props }: ItemProps) {
  const { setOpen } = useContext(PopoverCtx);
  return (
    <Press role="menuitem" style={[styles.item, style]} textStyle={[styles.text, textStyle]} {...props}
      onPress={(event: GestureResponderEvent) => { onPress?.(event); if (!keepOpen) setOpen(false); }} />
  );
}

const Mark = ({ on, boxed }: { on: boolean; boxed?: boolean }) => <View style={[styles.mark, boxed && styles.box]}>{on && <Check size={boxed ? 12 : 16} />}</View>;

export function DropdownMenuCheckboxItem({ children, checked, onCheckedChange, style, ...props }: ItemProps & { checked?: boolean; onCheckedChange?: (checked: boolean) => void }) {
  return (
    <DropdownMenuItem role={"menuitemcheckbox" as Role} aria-checked={!!checked} style={[styles.marked, style]} onPress={() => onCheckedChange?.(!checked)} {...props}>
      <Mark on={!!checked} boxed />
      {children}
    </DropdownMenuItem>
  );
}

const RadioCtx = createContext<{ value?: string; onValueChange?: (value: string) => void }>({});

export function DropdownMenuRadioGroup({ value, onValueChange, style, children }: { style?: StyleProp<ViewStyle>; value?: string; onValueChange?: (value: string) => void; children?: ReactNode }) {
  return <RadioCtx.Provider value={{ value, onValueChange }}><View role="group" style={style}>{children}</View></RadioCtx.Provider>;
}

export function DropdownMenuRadioItem({ value, children, style, ...props }: ItemProps & { value: string }) {
  const group = useContext(RadioCtx);
  const on = group.value === value;
  return (
    <DropdownMenuItem role={"menuitemradio" as Role} aria-checked={on} style={[styles.marked, style]} textStyle={on && styles.chosen} onPress={() => group.onValueChange?.(value)} {...props}>
      <Mark on={on} />
      {children}
    </DropdownMenuItem>
  );
}

export const DropdownMenuLabel = ({ children }: { children?: ReactNode }) => <Text style={styles.label}>{children}</Text>;
export const DropdownMenuSeparator = ({ style }: { style?: StyleProp<ViewStyle> }) => <View style={[styles.separator, style]} />;

const styles = StyleSheet.create({
  menu: { minWidth: 128, padding: 4 },
  item: { minHeight: 44, flexDirection: "row", alignItems: "center", gap: 8, borderRadius: radius.sm, paddingHorizontal: 8, paddingVertical: 6 },
  text: { ...sizes.sm, flexShrink: 1 },
  marked: { paddingLeft: 32 },
  chosen: { fontWeight: "500", color: colors.primary },
  mark: { position: "absolute", left: 8, width: 16, height: 16, alignItems: "center", justifyContent: "center" },
  box: { borderRadius: radius.sm, borderWidth: 2, borderColor: colors.mutedForeground },
  label: { paddingHorizontal: 8, paddingVertical: 6, ...sizes.xs, color: colors.mutedForeground },
  separator: { marginHorizontal: -4, marginVertical: 4, height: 1, backgroundColor: colors.muted },
});
