/** Modal layer shared by dialogs, sheets and menus: keeps React context, hosts floating elements and toasts. */
import { useContext, useEffect, useId, useState, type ReactNode } from "react";
import { AccessibilityInfo, KeyboardAvoidingView, Modal, Pressable, StyleSheet, View } from "react-native";
import { Portal, PortalHost } from "@rn-primitives/portal";
import { HostCtx } from "./context";
import { TextStyleCtx } from "./elements";
import { alpha, colors } from "./theme";
import { Toaster } from "./toast";

export function useReducedMotion() {
  const [reduced, setReduced] = useState(false);
  useEffect(() => {
    void AccessibilityInfo.isReduceMotionEnabled?.().then(setReduced);
    const sub = AccessibilityInfo.addEventListener?.("reduceMotionChanged", setReduced);
    return () => sub?.remove();
  }, []);
  return reduced;
}

/** Content that stays put while the page scrolls: rendered in the nearest host, over the page. */
export function Pinned({ children }: { children: ReactNode }) {
  return <Portal name={useId()} hostName={useContext(HostCtx)}>{children}</Portal>;
}

/** `scrim`: `clear` catches taps outside without dimming, `solid` is a full screen. `onPressOutside={null}` keeps the overlay open. */
export function Overlay({ onClose, scrim = "dim", onPressOutside = onClose, animation = "fade", children }: {
  onClose: () => void; scrim?: "dim" | "clear" | "solid"; onPressOutside?: (() => void) | null; animation?: "fade" | "slide" | "none"; children: ReactNode;
}) {
  const host = useId();
  const reduced = useReducedMotion();
  return (
    <Modal visible transparent statusBarTranslucent navigationBarTranslucent animationType={reduced && animation === "slide" ? "fade" : animation} onRequestClose={onClose}>
      <HostCtx.Provider value={host}>
        <TextStyleCtx.Provider value={{}}>
          <KeyboardAvoidingView behavior="padding" style={styles.fill}>
            {scrim !== "solid" && <Pressable aria-hidden accessible={false} style={[StyleSheet.absoluteFill, scrim === "dim" && styles.dim]} onPress={onPressOutside ?? undefined} />}
            <View style={styles.fill} pointerEvents="box-none">{children}</View>
            <PortalHost name={host} />
            <Toaster />
          </KeyboardAvoidingView>
        </TextStyleCtx.Provider>
      </HostCtx.Provider>
    </Modal>
  );
}

const styles = StyleSheet.create({ fill: { flex: 1 }, dim: { backgroundColor: alpha(colors.foreground, 0.6) } });
