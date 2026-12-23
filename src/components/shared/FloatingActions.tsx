import { StyleSheet, View, type ViewProps } from "react-native";
import { useOutletContext } from "@/ui/router";
import { useKeyboardInset } from "@/hooks/useKeyboardInset";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { alpha, colors, radius, shadows, useShortLandscape, useSidebarWidth, useWide } from "@/ui/theme";
import { Pinned } from "@/ui/overlay";

/**
 * Save/cancel bar that stays on screen. It sits where the app's other floating bars do: above the bottom navigation
 * and the Android system bar, on the system bar alone once the navigation hides (scroll, keyboard), above the
 * keyboard when it overlays the page, and beside the sidebar on wide screens.
 */
export function FloatingActions({ children, style, fullScreen, ...props }: ViewProps & { /** Over a screen without the bottom navigation. */ fullScreen?: boolean }) {
  const wide = useWide();
  const sidebar = useSidebarWidth();
  // Outside the app shell there is no outlet context: assume the navigation shows.
  const outlet = useOutletContext<{ navHeight?: number } | null>() ?? {};
  const navHeight = fullScreen ? 0 : outlet.navHeight ?? 72;
  const keyboard = useKeyboardInset();
  const insets = useSafeAreaInsets();
  const bottom = keyboard > 0 ? keyboard + 8 : 12 + navHeight + insets.bottom;
  // Little height: pinned, the bar would cover the page it belongs to.
  if (useShortLandscape() && fullScreen) return <View {...props} style={[styles.bar, styles.barWide, styles.barInFlow]}>{children}</View>;
  return (
    <Pinned>
      <View {...props} style={[styles.bar, wide && styles.barWide, wide && { left: sidebar + 32 }, style, { bottom }]}>{children}</View>
    </Pinned>
  );
}

const styles = StyleSheet.create({
  bar: { position: "absolute", zIndex: 60, alignItems: "center", justifyContent: "flex-end", borderRadius: radius.lg, borderWidth: 1, borderColor: alpha(colors.mutedForeground, 0.4), backgroundColor: colors.card, padding: 8, boxShadow: shadows.raised, left: 8, right: 8, flexDirection: "row", gap: 8 },
  barWide: { padding: 12, right: 32 },
  barInFlow: { position: "relative", left: 0, right: 0, marginTop: 16 },
});
