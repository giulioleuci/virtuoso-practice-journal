import { createContext, useContext, useState, type ReactNode } from "react";
import { StyleSheet, View, type ViewProps } from "react-native";

import { Press, Text, type PressProps, type TextProps } from "@/ui/elements";
import { ChevronDown, ChevronUp } from "@/ui/icons";
import { colors, sizes } from "@/ui/theme";

const AccordionCtx = createContext<{ open: string[]; toggle: (value: string) => void }>({ open: [], toggle: () => undefined });
const ItemCtx = createContext("");

export function Accordion({ single, defaultValue, style, children }: ViewProps & { /** Opening one item closes the others. */ single?: boolean; defaultValue?: string | string[]; children: ReactNode }) {
  const [open, setOpen] = useState<string[]>(() => defaultValue === undefined ? [] : [defaultValue].flat());
  const toggle = (value: string) => setOpen((now) => now.includes(value) ? now.filter((v) => v !== value) : single ? [value] : [...now, value]);
  return <AccordionCtx.Provider value={{ open, toggle }}><View style={style}>{children}</View></AccordionCtx.Provider>;
}

export function AccordionItem({ value, style, ...props }: ViewProps & { value: string }) {
  return <ItemCtx.Provider value={value}><View style={[styles.item, style]} {...props} /></ItemCtx.Provider>;
}

export function AccordionTrigger({ style, textStyle, children, ...props }: PressProps) {
  const { open, toggle } = useContext(AccordionCtx);
  const value = useContext(ItemCtx);
  const on = open.includes(value);
  const Chevron = on ? ChevronUp : ChevronDown;
  return (
    <Press aria-expanded={on} onPress={() => toggle(value)} style={[styles.trigger, style]} textStyle={[styles.text, textStyle]} {...props}>
      {children}
      <Chevron />
    </Press>
  );
}

/** Whether the item around is open, for text shortened while it is not. */
const useItemOpen = () => useContext(AccordionCtx).open.includes(useContext(ItemCtx));
export const Preview = ({ lines, ...props }: TextProps & { /** Shown while closed. */ lines: number }) => <Text numberOfLines={useItemOpen() ? undefined : lines} {...props} />;

export function AccordionContent({ style, ...props }: ViewProps) {
  const { open } = useContext(AccordionCtx);
  const value = useContext(ItemCtx);
  if (!open.includes(value)) return null;
  return <View style={[styles.content, style]} {...props} />;
}

const styles = StyleSheet.create({
  item: { borderBottomWidth: 1, borderColor: colors.border },
  trigger: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", paddingVertical: 16 },
  text: { ...sizes.base, fontWeight: "500", flexShrink: 1 },
  content: { paddingBottom: 16 },
});
