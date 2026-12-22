import { cloneElement, createContext, useContext, useRef, useState, type ComponentRef, type ReactElement, type ReactNode } from "react";
import { ScrollView, StyleSheet, View, useWindowDimensions, type StyleProp, type ViewStyle, type Role } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { Overlay } from "@/ui/overlay";
import { colors, radius, shadows } from "@/ui/theme";

type Rect = { x: number; y: number; width: number; height: number };
export type Anchor = { current: ComponentRef<typeof View> | null };
interface PopoverState { open: boolean; setOpen: (open: boolean) => void; anchor: Anchor }
export const PopoverCtx = createContext<PopoverState>({ open: false, setOpen: () => undefined, anchor: { current: null } });

export function Popover({ open, onOpenChange, children }: { open?: boolean; onOpenChange?: (open: boolean) => void; children: ReactNode }) {
  const [own, setOwn] = useState(false);
  const anchor = useRef<ComponentRef<typeof View> | null>(null);
  const setOpen = (next: boolean) => { setOwn(next); onOpenChange?.(next); };
  return <PopoverCtx.Provider value={{ open: open ?? own, setOpen, anchor }}>{children}</PopoverCtx.Provider>;
}

/** `style` lays out the trigger in its row; the panel is placed against it. */
export function PopoverTrigger({ children, style }: { children: ReactElement<{ onPress?: (event: never) => void; "aria-expanded"?: boolean }>; style?: StyleProp<ViewStyle> }) {
  const { open, setOpen, anchor } = useContext(PopoverCtx);
  return (
    <View ref={anchor} collapsable={false} style={style}>
      {cloneElement(children, { "aria-expanded": open, onPress: (e: never) => { children.props.onPress?.(e); setOpen(!open); } })}
    </View>
  );
}

export interface AnchoredProps {
  align?: "start" | "center" | "end";
  side?: "top" | "bottom";
  sideOffset?: number;
  /** Kept inside the window; by default as wide as the content. */
  width?: number;
  role?: "dialog" | "menu" | "listbox";
  style?: StyleProp<ViewStyle>;
  children?: ReactNode;
  "aria-label"?: string;
}

/** A panel placed against its trigger and kept on screen. */
export function Anchored({ anchor, onClose, align = "center", side = "bottom", sideOffset = 4, width, role = "dialog", style, children, "aria-label": label }: AnchoredProps & { anchor: Anchor; onClose: () => void }) {
  const window = useWindowDimensions();
  const insets = useSafeAreaInsets();
  const [rect, setRect] = useState<Rect | null>(null);
  const [size, setSize] = useState<{ width: number; height: number } | null>(null);
  const measure = () => anchor.current?.measureInWindow?.((x, y, w, h) => setRect({ x, y, width: w, height: h }));
  let position: { left: number; top: number; maxHeight: number } | null = null;
  if (rect && size) {
    const above = rect.y - insets.top - sideOffset - 8;
    const below = window.height - insets.bottom - rect.y - rect.height - sideOffset - 8;
    const up = side === "top" ? above >= size.height || above > below : below < size.height && above > below;
    const room = up ? above : below;
    const height = Math.min(size.height, room);
    const left = align === "start" ? rect.x : align === "end" ? rect.x + rect.width - size.width : rect.x + (rect.width - size.width) / 2;
    position = {
      left: Math.max(8, Math.min(left, window.width - size.width - 8)),
      top: up ? rect.y - sideOffset - height : rect.y + rect.height + sideOffset,
      maxHeight: room,
    };
  }
  return (
    <Overlay onClose={onClose} scrim="clear">
      <View style={[styles.place, position ?? { opacity: 0, left: 0, top: 0, maxHeight: window.height * 0.7 }]} onLayout={measure}>
        <View role={role as Role} aria-label={label} style={[styles.panel, { maxWidth: window.width - 16, width: width && Math.min(width, window.width - 32) }]} onLayout={(e) => { setSize(e.nativeEvent.layout); measure(); }}>
          <ScrollView style={styles.scroll} contentContainerStyle={style} keyboardShouldPersistTaps="handled">{children}</ScrollView>
        </View>
      </View>
    </Overlay>
  );
}

export function PopoverContent({ style, width = 288, ...props }: AnchoredProps) {
  const { open, setOpen, anchor } = useContext(PopoverCtx);
  if (!open) return null;
  return <Anchored anchor={anchor} onClose={() => setOpen(false)} width={width} style={[styles.content, style]} {...props} />;
}

const styles = StyleSheet.create({
  place: { position: "absolute" },
  panel: { flexShrink: 1, borderRadius: radius.lg, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.popover, boxShadow: shadows.raised },
  scroll: { flexGrow: 0, flexShrink: 1 },
  content: { padding: 16 },
});
