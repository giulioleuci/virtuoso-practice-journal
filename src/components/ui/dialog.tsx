import { cloneElement, createContext, useContext, useState, type ReactElement, type ReactNode } from "react";
import { ScrollView, StyleSheet, View, useWindowDimensions, type ViewProps } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { useI18n } from "@/lib/i18n";
import { Press, Text, type TextProps } from "@/ui/elements";
import { X } from "@/ui/icons";
import { Overlay } from "@/ui/overlay";
import { colors, radius, shadows, sizes, useWide } from "@/ui/theme";

interface DialogState { open: boolean; setOpen: (open: boolean) => void }
export const DialogCtx = createContext<DialogState>({ open: false, setOpen: () => undefined });

export function Dialog({ open, defaultOpen, onOpenChange, children }: { open?: boolean; defaultOpen?: boolean; onOpenChange?: (open: boolean) => void; children: ReactNode }) {
  const [own, setOwn] = useState(!!defaultOpen);
  const value = open ?? own;
  const setOpen = (next: boolean) => { setOwn(next); onOpenChange?.(next); };
  return <DialogCtx.Provider value={{ open: value, setOpen }}>{children}</DialogCtx.Provider>;
}

export function DialogTrigger({ children }: { children: ReactElement<{ onPress?: (e: unknown) => void }> }) {
  const { setOpen } = useContext(DialogCtx);
  return cloneElement(children, { onPress: (e: unknown) => { children.props.onPress?.(e); setOpen(true); } });
}

export const CloseButton = ({ onPress }: { onPress: () => void }) => {
  const { t } = useI18n();
  return <Press aria-label={t("common.close")} onPress={onPress} style={styles.close}><X /></Press>;
};

/** The panel of a dialog and of an alert, centred over the page. */
export function CenteredPanel({ role, style, children, close, ...props }: Omit<ViewProps, "role"> & { role: "dialog" | "alertdialog"; close?: ReactNode }) {
  const { height } = useWindowDimensions();
  const insets = useSafeAreaInsets();
  const wide = useWide();
  return (
    <View style={[styles.center, { paddingTop: insets.top, paddingBottom: insets.bottom }]} pointerEvents="box-none">
      <View role={role} aria-modal style={[styles.panel, { maxHeight: height - insets.top - insets.bottom - 32 }]} {...props}>
        <ScrollView style={styles.scroll} contentContainerStyle={[styles.content, wide && styles.contentWide, style]} keyboardShouldPersistTaps="handled">{children}</ScrollView>
        {close}
      </View>
    </View>
  );
}

export function DialogContent({ children, ...props }: Omit<ViewProps, "role"> & { children?: ReactNode }) {
  const { open, setOpen } = useContext(DialogCtx);
  if (!open) return null;
  return (
    <Overlay onClose={() => setOpen(false)}>
      <CenteredPanel role="dialog" close={<CloseButton onPress={() => setOpen(false)} />} {...props}>{children}</CenteredPanel>
    </Overlay>
  );
}

export const DialogHeader = ({ style, ...props }: ViewProps) => <View style={[styles.header, style]} {...props} />;
export function DialogFooter({ style, ...props }: ViewProps) {
  const wide = useWide();
  return <View style={[styles.footer, wide && styles.footerWide, style]} {...props} />;
}
export const DialogTitle = ({ style, ...props }: TextProps) => <Text role="heading" aria-level={2} style={[styles.title, styles.centered, style]} {...props} />;
export const DialogDescription = ({ style, ...props }: TextProps) => <Text style={[styles.description, styles.centered, style]} {...props} />;

/** A screen-filling dialog: practice mode and the tuner. Only the back button or its own controls close it. */
export function DialogScreen({ label, children }: { label: string; children: ReactNode }) {
  const { open, setOpen } = useContext(DialogCtx);
  const insets = useSafeAreaInsets();
  if (!open) return null;
  return (
    <Overlay scrim="solid" onClose={() => setOpen(false)}>
      <ScrollView role="dialog" aria-modal aria-label={label} style={styles.screen} keyboardShouldPersistTaps="handled" contentContainerStyle={{ flexGrow: 1, paddingTop: insets.top, paddingBottom: insets.bottom }}>
        {children}
      </ScrollView>
    </Overlay>
  );
}


const styles = StyleSheet.create({
  close: { position: "absolute", right: 8, top: 8, zIndex: 1, width: 44, height: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.full },
  center: { flex: 1, alignItems: "center", justifyContent: "center", paddingHorizontal: 8 },
  panel: { width: "100%", maxWidth: 512, flexShrink: 1, borderRadius: radius.lg, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.background, boxShadow: shadows.raised },
  scroll: { flexGrow: 0, flexShrink: 1 },
  content: { gap: 12, padding: 16 },
  contentWide: { gap: 16, padding: 24 },
  header: { gap: 6, paddingHorizontal: 32 },
  footer: { flexDirection: "column-reverse", gap: 8 },
  footerWide: { flexDirection: "row", justifyContent: "flex-end" },
  title: { ...sizes.lg, fontWeight: "600" },
  centered: { textAlign: "center" },
  description: { ...sizes.sm, color: colors.mutedForeground },
  screen: { flex: 1, backgroundColor: colors.background },
});
