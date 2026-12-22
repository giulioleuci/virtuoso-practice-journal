/** Modal layer shared by dialogs, sheets and menus: keeps React context, hosts `fixed` elements and toasts. */
import { useEffect, useId, useState, type ReactNode } from "react";
import { AccessibilityInfo, KeyboardAvoidingView, Modal, Pressable, View } from "react-native";
import { PortalHost } from "@rn-primitives/portal";
import { FlowCtx, HostCtx, InTextCtx, TextCtx } from "./context";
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

/** `scrim`: a tap outside calls it; `null` keeps the overlay open, `false` draws no scrim at all. */
export function Overlay({ onClose, scrim = "dim", onPressOutside = onClose, animation = "fade", children }: {
  onClose: () => void; scrim?: "dim" | "clear" | "solid"; onPressOutside?: (() => void) | null; animation?: "fade" | "slide" | "none"; children: ReactNode;
}) {
  const host = useId();
  const reduced = useReducedMotion();
  return (
    <Modal visible transparent statusBarTranslucent navigationBarTranslucent animationType={reduced && animation === "slide" ? "fade" : animation} onRequestClose={onClose}>
      <HostCtx.Provider value={host}>
        <InTextCtx.Provider value={false}>
          <TextCtx.Provider value="">
            <FlowCtx.Provider value={{ parent: "block", align: "start" }}>
              <KeyboardAvoidingView behavior="padding" style={{ flex: 1 }}>
                {scrim !== "solid" && <Pressable aria-hidden accessible={false} className={scrim === "dim" ? "absolute inset-0 bg-foreground/60" : "absolute inset-0"} onPress={onPressOutside ?? undefined} />}
                <View className="flex-1" pointerEvents="box-none">{children}</View>
                <PortalHost name={host} />
                <Toaster />
              </KeyboardAvoidingView>
            </FlowCtx.Provider>
          </TextCtx.Provider>
        </InTextCtx.Provider>
      </HostCtx.Provider>
    </Modal>
  );
}
