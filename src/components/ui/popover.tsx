import { cloneElement, createContext, useContext, useRef, useState, type ReactElement, type ReactNode , type ComponentRef } from "react";
import { View, useWindowDimensions } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { cn } from "@/lib/utils";
import { Overlay } from "@/ui/overlay";
import { Div, type HtmlProps } from "@/ui/html";

type Rect = { x: number; y: number; width: number; height: number };
interface PopoverState { open: boolean; setOpen: (open: boolean) => void; anchor: { current: ComponentRef<typeof View> | null } }
export const PopoverCtx = createContext<PopoverState>({ open: false, setOpen: () => undefined, anchor: { current: null } });

export function Popover({ open, onOpenChange, children }: { open?: boolean; onOpenChange?: (open: boolean) => void; modal?: boolean; children: ReactNode }) {
  const [own, setOwn] = useState(false);
  const anchor = useRef<ComponentRef<typeof View> | null>(null);
  const setOpen = (next: boolean) => { setOwn(next); onOpenChange?.(next); };
  return <PopoverCtx.Provider value={{ open: open ?? own, setOpen, anchor }}>{children}</PopoverCtx.Provider>;
}

export function PopoverTrigger({ children }: { asChild?: boolean; children: ReactElement<any> }) {
  const { open, setOpen, anchor } = useContext(PopoverCtx);
  return (
    <View ref={anchor} collapsable={false} className={/(?:^| )flex-1(?: |$)/.test(children.props.className ?? "") ? "flex-1" : undefined}>
      {cloneElement(children, { "aria-expanded": open, onClick: (e: unknown) => { children.props.onClick?.(e); setOpen(!open); } })}
    </View>
  );
}

export interface AnchoredProps extends HtmlProps {
  align?: "start" | "center" | "end";
  side?: "top" | "bottom";
  sideOffset?: number;
}

/** A panel placed against its trigger and kept on screen. */
export function Anchored({ anchor, onClose, className, align = "center", side = "bottom", sideOffset = 4, children, role, ...props }: AnchoredProps & { anchor: { current: ComponentRef<typeof View> | null }; onClose: () => void }) {
  const window = useWindowDimensions();
  const insets = useSafeAreaInsets();
  const [rect, setRect] = useState<Rect | null>(null);
  const [size, setSize] = useState<{ width: number; height: number } | null>(null);
  const measure = () => anchor.current?.measureInWindow?.((x, y, width, height) => setRect({ x, y, width, height }));
  const width = /(?:^| )w-\[min\((\d+)rem,/.exec(className ?? "")?.[1];
  const panelWidth = width ? Math.min(Number(width) * 16, window.width - 32) : undefined;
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
      <View className="absolute" onLayout={measure} style={position ?? { opacity: 0, left: 0, top: 0, maxHeight: window.height * 0.7 }}>
        <View role={(role ?? "dialog") as never} onLayout={(e) => { setSize(e.nativeEvent.layout); measure(); }}
          className="shrink rounded-lg border border-border bg-popover shadow-raised" style={{ width: panelWidth, maxWidth: window.width - 16 }} {...(props as object)}>
          <Div className={cn("w-72 overflow-y-auto p-4", className?.replace(/(?:^| )(?:max-)?[wh]-\[\S+\]/g, ""), panelWidth !== undefined && "w-full")}>{children}</Div>
        </View>
      </View>
    </Overlay>
  );
}

export function PopoverContent(props: AnchoredProps) {
  const { open, setOpen, anchor } = useContext(PopoverCtx);
  if (!open) return null;
  return <Anchored anchor={anchor} onClose={() => setOpen(false)} {...props} />;
}
