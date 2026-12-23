/** The few pieces React Native leaves to the app: themed text, press feedback, grids, ruled lists and disclosures. */
import { Children, cloneElement, createContext, Fragment, isValidElement, useContext, useState, type ComponentRef, type ReactNode, type Ref } from "react";
import { Pressable, StyleSheet, Text as NativeText, View, type GestureResponderEvent, type Insets, type PressableProps, type StyleProp, type TextProps as NativeTextProps, type TextStyle, type ViewProps, type ViewStyle } from "react-native";
import { useIdRef } from "./focus";
import { ChevronDown, ChevronRight } from "./icons";
import { colors, fonts, radius, sizes } from "./theme";

/** What a control sets for the text and icons handed to it: React Native inherits text styles only inside a `<Text>`. */
export const TextStyleCtx = createContext<{ style?: StyleProp<TextStyle>; iconSize?: number }>({});
const InTextCtx = createContext(false);

export interface TextProps extends NativeTextProps { ref?: Ref<ComponentRef<typeof NativeText>>; "aria-level"?: number }

export function Text({ style, children, id, ref, ...props }: TextProps) {
  const nested = useContext(InTextCtx);
  const around = useContext(TextStyleCtx);
  const setRef = useIdRef(id, ref);
  return (
    <NativeText ref={setRef} nativeID={id} style={nested ? style : [styles.text, around.style, style]} {...props}>
      <InTextCtx.Provider value={true}>{children}</InTextCtx.Provider>
    </NativeText>
  );
}

const isWords = (node: ReactNode) => typeof node === "string" || typeof node === "number";
const flatten = (children: ReactNode): ReactNode[] =>
  Children.toArray(children).flatMap((child) => isValidElement<{ children?: ReactNode }>(child) && child.type === Fragment
    // Each fragment numbers its children from zero: keep them apart.
    ? flatten(child.props.children).map((inner) => isValidElement(inner) ? cloneElement(inner, { key: `${child.key}${inner.key}` }) : inner)
    : [child]);

/** Children that may be plain words, which a native view cannot hold: words get a `<Text>`, elements pass through. `style` reaches every text inside, as it would be inherited on the web. */
export function Slot({ children, style, numberOfLines }: { children?: ReactNode; style?: StyleProp<TextStyle>; numberOfLines?: number }) {
  const inText = useContext(InTextCtx);
  const around = useContext(TextStyleCtx);
  if (inText) return <>{children}</>;
  const out: ReactNode[] = [];
  let run: ReactNode[] = [];
  const flush = () => { if (run.length) out.push(<Text key={`words-${out.length}`} numberOfLines={numberOfLines}>{run}</Text>); run = []; };
  for (const child of flatten(children)) {
    if (!isWords(child)) { flush(); out.push(child); } else if (run.length || String(child).trim()) run.push(child);
  }
  flush();
  return style ? <TextStyleCtx.Provider value={{ ...around, style: [around.style, style] }}>{out}</TextStyleCtx.Provider> : <>{out}</>;
}

export interface PressProps extends Omit<PressableProps, "style" | "children" | "hitSlop"> {
  style?: StyleProp<ViewStyle>;
  /** For the text and icons inside. */
  textStyle?: StyleProp<TextStyle>;
  iconSize?: number;
  hitSlop?: number | Insets;
  children?: ReactNode;
  ref?: Ref<ComponentRef<typeof View>>;
  "aria-pressed"?: boolean;
  "aria-current"?: boolean | "page" | "step";
}

/** A `Pressable` that dims while pressed or disabled and is announced as a button. */
export function Press({ style, textStyle, iconSize = 16, id, ref, children, disabled, ...props }: PressProps) {
  const setRef = useIdRef(id, ref);
  const on = props["aria-pressed"] ?? (props["aria-current"] ? true : undefined);
  return (
    <Pressable ref={setRef} role="button" nativeID={id} disabled={disabled} aria-disabled={disabled || undefined} aria-selected={on}
      style={({ pressed }) => [style, disabled ? styles.disabled : pressed && styles.pressed]} {...props}>
      <TextStyleCtx.Provider value={{ style: [styles.control, textStyle], iconSize }}><Slot>{children}</Slot></TextStyleCtx.Provider>
    </Pressable>
  );
}

/** A column as wide as given, as its content (`auto`), or a share of what is left (`fr`). */
export type Column = number | "auto" | { fr: number };

export interface GridProps extends ViewProps { columns: number | Column[]; gap?: number; rowGap?: number; align?: ViewStyle["alignItems"]; /** From this child on, each takes a row of its own; `FullRow` does it for one. */ wholeFrom?: number; children?: ReactNode }

/** Rows of aligned columns. */
export function Grid({ columns, gap = 0, rowGap = gap, align, wholeFrom = Infinity, style, children, ...props }: GridProps) {
  const tracks: Column[] = typeof columns === "number" ? Array.from({ length: columns }, () => ({ fr: 1 })) : columns;
  const cell = (track: Column): ViewStyle => typeof track === "object" ? { flex: track.fr } : { width: track };
  const rows: ReactNode[] = [];
  let row: ReactNode[] = [];
  const close = () => {
    if (!row.length) return;
    for (let i = row.length; i < tracks.length; i++) row.push(<View key={`pad-${i}`} style={cell(tracks[i])} />);
    rows.push(<View key={`row-${rows.length}`} style={{ flexDirection: "row", columnGap: gap, alignItems: align }}>{row}</View>);
    row = [];
  };
  flatten(children).forEach((child, index) => {
    if (tracks.length === 1 || index >= wholeFrom || (isValidElement(child) && child.type === FullRow)) { close(); rows.push(child); return; }
    row.push(<View key={isValidElement(child) ? child.key ?? index : index} style={cell(tracks[row.length])}><Slot>{child}</Slot></View>);
    if (row.length === tracks.length) close();
  });
  close();
  return <View style={[{ rowGap }, style]} {...props}>{rows}</View>;
}

/** A grid child that takes a row of its own. */
export const FullRow = ({ children, style }: { children?: ReactNode; style?: StyleProp<ViewStyle> }) => <View style={style}>{children}</View>;

/** Children separated by thin rules, `horizontal` as equal columns; with `pad`, also by that much space on both sides of each rule and none at the ends. */
export function Rows({ horizontal, line = colors.border, pad = 0, children, ...props }: ViewProps & { horizontal?: boolean; line?: string; pad?: number; children?: ReactNode }) {
  const rule: ViewStyle = horizontal ? { flex: 1, borderLeftWidth: 1, borderColor: line } : { borderTopWidth: 1, borderColor: line, paddingTop: pad, marginTop: pad };
  return (
    <View {...props}>
      {flatten(children).map((child, i) => i ? <View key={isValidElement(child) ? child.key ?? i : i} style={rule}>{child}</View> : child)}
    </View>
  );
}

const DetailsCtx = createContext<{ open: boolean; toggle: () => void }>({ open: false, toggle: () => undefined });

/** Content folded behind its `<Summary>`; it stays mounted, so what was typed inside is kept. */
export function Details({ open: initial, onToggle, children, ...props }: ViewProps & { open?: boolean; onToggle?: (open: boolean) => void; children?: ReactNode }) {
  const [state, setState] = useState({ from: initial, open: !!initial });
  if (state.from !== initial) setState({ from: initial, open: !!initial });
  const toggle = () => { const open = !state.open; setState({ from: initial, open }); onToggle?.(open); };
  const items = flatten(children);
  const isSummary = (node: ReactNode) => isValidElement(node) && node.type === Summary;
  return (
    <View {...props}>
      <DetailsCtx.Provider value={{ open: state.open, toggle }}>
        {items.find(isSummary)}
        <View style={state.open ? undefined : styles.folded}>{items.filter((node) => !isSummary(node))}</View>
      </DetailsCtx.Provider>
    </View>
  );
}

export function Summary({ children, style, marker = true, onPress, ...props }: PressProps & { /** Draws the ▸ / ▾ in front. */ marker?: boolean }) {
  const { open, toggle } = useContext(DetailsCtx);
  return (
    <Press aria-expanded={open} style={[marker && styles.summary, style]} onPress={(event: GestureResponderEvent) => { onPress?.(event); toggle(); }} {...props}>
      {marker ? <Text aria-hidden style={styles.marker}>{open ? "▼" : "▶"}</Text> : null}
      {children}
    </Press>
  );
}

/** The arrow of a summary without a marker: it turns down while open. */
export const OpenChevron = () => {
  const { open } = useContext(DetailsCtx);
  return open ? <ChevronDown size={16} color={colors.mutedForeground} /> : <ChevronRight size={16} color={colors.mutedForeground} />;
};

/** A thin bar filled in proportion to `value`. */
export function Progress({ value, max, color = colors.primary, style, ...props }: ViewProps & { value: number; max: number; color?: string }) {
  return (
    <View role="progressbar" aria-valuenow={value} aria-valuemin={0} aria-valuemax={max} style={[styles.progress, style]} {...props}>
      <View style={{ height: "100%", width: `${Math.min(Math.max(value / max, 0), 1) * 100}%`, backgroundColor: color }} />
    </View>
  );
}

const styles = StyleSheet.create({
  text: { fontFamily: fonts.sans, ...sizes.base, color: colors.foreground },
  control: { fontFamily: fonts.control, flexShrink: 1 },
  pressed: { opacity: 0.8 },
  disabled: { opacity: 0.5 },
  folded: { display: "none" },
  progress: { height: 4, overflow: "hidden", borderRadius: radius.full, backgroundColor: colors.secondary },
  marker: { fontSize: 13, lineHeight: 16 },
  summary: { flexDirection: "row", alignItems: "center", gap: 6 },
});
