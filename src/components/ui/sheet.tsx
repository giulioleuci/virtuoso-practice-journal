import { useContext, useEffect, useState, type ReactNode } from "react";
import { Animated, ScrollView, StyleSheet, View, useWindowDimensions, type StyleProp, type ViewProps, type ViewStyle } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { CloseButton, Dialog, DialogCtx } from "@/components/ui/dialog";
import { useKeyboardInset } from "@/hooks/useKeyboardInset";
import { Text, type TextProps } from "@/ui/elements";
import { Overlay, useReducedMotion } from "@/ui/overlay";
import { colors, fonts, radius, shadows, sizes } from "@/ui/theme";

export const Sheet = Dialog;

/** Buttons under a sheet's content, above the system bar. */
export function SheetFooter({ style, ...props }: ViewProps) {
  const insets = useSafeAreaInsets();
  return <View style={[styles.footer, { paddingBottom: 16 + insets.bottom }, style]} {...props} />;
}

/** Slides its child up from the bottom edge. */
function SlideUp({ children }: { children: ReactNode }) {
  const reduced = useReducedMotion();
  const [offset] = useState(() => new Animated.Value(1));
  useEffect(() => { Animated.timing(offset, { toValue: 0, duration: reduced ? 0 : 250, useNativeDriver: true }).start(); }, [offset, reduced]);
  const { height } = useWindowDimensions();
  return <Animated.View style={{ transform: [{ translateY: offset.interpolate({ inputRange: [0, 1], outputRange: [0, height] }) }] }}>{children}</Animated.View>;
}

/**
 * A drawer from the bottom edge, as tall as its content or `height` (a share of the window).
 * Its content scrolls unless `scroll` is off: then the sheet lays out its own header, scroller and footer.
 */
export function SheetContent({ height: share, scroll = true, style, children, ...props }: ViewProps & { height?: number; scroll?: boolean; children?: ReactNode }) {
  const { open, setOpen } = useContext(DialogCtx);
  const { height } = useWindowDimensions();
  const insets = useSafeAreaInsets();
  const keyboard = useKeyboardInset();
  if (!open) return null;
  return (
    <Overlay onClose={() => setOpen(false)}>
      <View style={styles.bottom} pointerEvents="box-none">
        <SlideUp>
          <View role="dialog" aria-modal style={[styles.sheet, { maxHeight: height - keyboard - insets.top - 16, height: share && height * share }]} {...props}>
            {scroll
              ? <ScrollView style={styles.scroll} contentContainerStyle={[styles.content, { paddingBottom: 24 + insets.bottom }, style]} keyboardShouldPersistTaps="handled">{children}</ScrollView>
              : <View style={[styles.scroll, styles.column, style]}>{children}</View>}
            <CloseButton onPress={() => setOpen(false)} />
          </View>
        </SlideUp>
      </View>
    </Overlay>
  );
}

/** The part of a `scroll={false}` sheet that scrolls between its header and its footer. */
export function SheetBody({ style, last, children }: { style?: StyleProp<ViewStyle>; /** No footer under it: it clears the system bar itself. */ last?: boolean; children?: ReactNode }) {
  const insets = useSafeAreaInsets();
  return <ScrollView style={styles.scroller} contentContainerStyle={[style, last && { paddingBottom: 16 + insets.bottom }]} keyboardShouldPersistTaps="handled">{children}</ScrollView>;
}

export const SheetHeader = ({ style, ...props }: ViewProps) => <View style={[styles.header, style]} {...props} />;
export const SheetTitle = ({ style, ...props }: TextProps) => <Text role="heading" aria-level={2} style={[styles.title, style]} {...props} />;
export const SheetDescription = ({ style, ...props }: TextProps) => <Text style={[styles.description, style]} {...props} />;

const styles = StyleSheet.create({
  bottom: { flex: 1, justifyContent: "flex-end" },
  sheet: { width: "100%", maxWidth: 760, alignSelf: "center", borderTopLeftRadius: radius.lg, borderTopRightRadius: radius.lg, borderTopWidth: 1, borderColor: colors.border, backgroundColor: colors.background, boxShadow: shadows.raised },
  scroll: { flexGrow: 1, flexShrink: 1 },
  column: { gap: 16 },
  scroller: { flexGrow: 0, flexShrink: 1 },
  content: { gap: 16, padding: 24 },
  header: { gap: 8 },
  footer: { gap: 8, borderTopWidth: 1, borderColor: colors.border, backgroundColor: colors.background, paddingTop: 16 },
  title: { fontFamily: fonts.serif, ...sizes.lg, fontWeight: "600", paddingRight: 40 },
  description: { ...sizes.sm, color: colors.mutedForeground },
});
