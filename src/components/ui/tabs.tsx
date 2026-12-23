import { createContext, useContext, useState, type ReactNode } from "react";
import { StyleSheet, useWindowDimensions, View, type StyleProp, type TextStyle, type ViewProps, type ViewStyle } from "react-native";

import { Press, type PressProps } from "@/ui/elements";
import { Link } from "@/ui/router";
import { colors, radius, sizes, useWide } from "@/ui/theme";

const TabsCtx = createContext<{ value?: string; select: (value: string) => void }>({ select: () => undefined });

export function Tabs({ value, defaultValue, onValueChange, style, children }: ViewProps & { value?: string; defaultValue?: string; onValueChange?: (value: string) => void; children: ReactNode }) {
  const [own, setOwn] = useState(defaultValue);
  const select = (next: string) => { setOwn(next); onValueChange?.(next); };
  return <TabsCtx.Provider value={{ value: value ?? own, select }}><View style={style}>{children}</View></TabsCtx.Provider>;
}

/** Underlined tabs: on phones they share the width, on wide screens they line up on the left. */
export function TabsList({ boxed, style, ...props }: ViewProps & { /** Filled segments instead of underlines. */ boxed?: boolean }) {
  const wide = useWide();
  // With enlarged system text or a narrow window a second row beats words cut in half.
  const { width, fontScale } = useWindowDimensions();
  const large = width / fontScale < 340;
  return <View role="tablist" style={[boxed ? styles.box : [styles.line, wide && styles.lineWide, large && styles.lineLarge], style]} {...props} />;
}

interface TabProps extends PressProps { on: boolean; boxed?: boolean }

/** One tab whose state is kept by the caller. */
export function Tab({ on, boxed, style, textStyle, ...props }: TabProps) {
  const wide = useWide();
  return <Press role="tab" aria-selected={on} {...tabLook(on, wide, boxed, style, textStyle)} {...props} />;
}

/** A tab that opens another screen. */
export function LinkTab({ on, to, ...props }: { on: boolean; to: string; children: ReactNode }) {
  const wide = useWide();
  return <Link to={to} aria-current={on ? "page" : undefined} {...tabLook(on, wide)} {...props} />;
}

function tabLook(on: boolean, wide: boolean, boxed?: boolean, style?: StyleProp<ViewStyle>, textStyle?: StyleProp<TextStyle>) {
  return boxed
    ? { style: [styles.segment, on && styles.segmentOn, style], textStyle: [styles.segmentText, on && styles.segmentTextOn, textStyle] }
    : { style: [styles.tab, wide && styles.tabWide, on && styles.tabOn, style], textStyle: [styles.tabText, wide && styles.tabTextWide, on && styles.tabTextOn, textStyle] };
}

export function TabsTrigger({ value, onPress, ...props }: Omit<TabProps, "on"> & { value: string }) {
  const tabs = useContext(TabsCtx);
  return <Tab on={tabs.value === value} onPress={(event) => { onPress?.(event); tabs.select(value); }} {...props} />;
}

export function TabsContent({ value, style, ...props }: ViewProps & { value: string }) {
  const tabs = useContext(TabsCtx);
  if (tabs.value !== value) return null;
  return <View role="tabpanel" style={style} {...props} />;
}

const styles = StyleSheet.create({
  line: { flexDirection: "row", columnGap: 8, marginBottom: 20, borderBottomWidth: 1, borderColor: colors.border },
  lineWide: { columnGap: 24 },
  lineLarge: { flexWrap: "wrap" },
  tab: { minHeight: 44, marginBottom: -1, flexGrow: 1, flexShrink: 1, flexDirection: "row", alignItems: "center", justifyContent: "center", columnGap: 6, borderBottomWidth: 2, borderColor: colors.transparent, paddingBottom: 6 },
  tabWide: { flexGrow: 0 },
  tabOn: { borderColor: colors.primary },
  tabText: { fontSize: 12, lineHeight: 15, fontWeight: "500", textAlign: "center", color: colors.mutedForeground },
  tabTextWide: { fontSize: 14, lineHeight: 17.5 },
  tabTextOn: { color: colors.primary },
  box: { height: 40, flexDirection: "row", alignItems: "center", justifyContent: "center", borderRadius: radius.md, backgroundColor: colors.muted, padding: 4 },
  segment: { flexDirection: "row", alignItems: "center", justifyContent: "center", borderRadius: radius.sm, paddingHorizontal: 12, paddingVertical: 6 },
  segmentOn: { backgroundColor: colors.background },
  segmentText: { ...sizes.sm, lineHeight: 17.5, fontWeight: "500", textAlign: "center", color: colors.mutedForeground },
  segmentTextOn: { color: colors.foreground },
});
