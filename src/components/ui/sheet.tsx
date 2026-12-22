import { useContext, useEffect, useState, type ReactNode } from "react";
import { Animated, View, useWindowDimensions, type StyleProp, type ViewStyle } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { cn } from "@/lib/utils";
import { CloseButton, Dialog, DialogCtx } from "@/components/ui/dialog";
import { Overlay, useReducedMotion } from "@/ui/overlay";
import { Div, H2, P, type HtmlProps } from "@/ui/html";

export const Sheet = Dialog;

/** Slides its child up from the bottom edge. */
function SlideUp({ children }: { children: ReactNode }) {
  const reduced = useReducedMotion();
  const [offset] = useState(() => new Animated.Value(1));
  useEffect(() => { Animated.timing(offset, { toValue: 0, duration: reduced ? 0 : 250, useNativeDriver: true }).start(); }, [offset, reduced]);
  const { height } = useWindowDimensions();
  return <Animated.View style={{ transform: [{ translateY: offset.interpolate({ inputRange: [0, 1], outputRange: [0, height] }) }] }}>{children}</Animated.View>;
}

/** Height classes in viewport units, which React Native cannot read from a class. */
export const viewportHeight = (className: string | undefined, window: number) => {
  const match = /(?:^| )h-\[(\d+)d?vh\]/.exec(className ?? "");
  return match ? (window * Number(match[1])) / 100 : undefined;
};

export function SheetContent({ side = "bottom", className, children, style, ...props }: HtmlProps & { side?: "bottom" | "right"; style?: StyleProp<ViewStyle> }) {
  const { open, setOpen } = useContext(DialogCtx);
  const { height } = useWindowDimensions();
  const insets = useSafeAreaInsets();
  if (!open) return null;
  return (
    <Overlay onClose={() => setOpen(false)}>
      <View className={cn("flex-1", side === "bottom" ? "justify-end" : "items-end")} pointerEvents="box-none">
        <SlideUp>
          <View role="dialog" aria-modal className="w-full max-w-[760px] self-center rounded-t-lg border-t border-border bg-background shadow-raised"
            style={{ maxHeight: height - insets.top - 16, height: viewportHeight(className, height) }}>
            <Div className={cn("flex flex-col gap-4 p-6", className?.replace(/(?:max-)?h-\[\S+\]/g, ""), "shrink grow overflow-y-auto")} style={[{ paddingBottom: 24 + insets.bottom }, style]} {...props}>
              {children}
            </Div>
            <CloseButton onPress={() => setOpen(false)} />
          </View>
        </SlideUp>
      </View>
    </Overlay>
  );
}

export const SheetHeader = ({ className, ...props }: HtmlProps) => <Div className={cn("flex flex-col gap-2 text-left", className)} {...props} />;
export const SheetFooter = ({ className, ...props }: HtmlProps) => <Div className={cn("flex flex-col-reverse gap-2 sm:flex-row sm:justify-end", className)} {...props} />;
export const SheetTitle = ({ className, ...props }: HtmlProps) => <H2 className={cn("pr-10 font-sans text-lg font-semibold text-foreground", className)} {...props} />;
export const SheetDescription = ({ className, ...props }: HtmlProps) => <P className={cn("text-sm text-muted-foreground", className)} {...props} />;
