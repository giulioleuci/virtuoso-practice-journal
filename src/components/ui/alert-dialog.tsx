import { useContext, type ReactNode } from "react";
import { StyleSheet, View, type GestureResponderEvent, type ViewProps } from "react-native";

import { Button, type ButtonProps } from "@/components/ui/button";
import { CenteredPanel, Dialog, DialogCtx, DialogDescription, DialogFooter, DialogTitle } from "@/components/ui/dialog";
import { Overlay } from "@/ui/overlay";

export const AlertDialog = Dialog;
export const AlertDialogFooter = DialogFooter;
export const AlertDialogTitle = DialogTitle;
export const AlertDialogDescription = DialogDescription;

/** Stays open on a tap outside: it asks for an answer. */
export function AlertDialogContent({ children, ...props }: Omit<ViewProps, "role"> & { children?: ReactNode }) {
  const { open, setOpen } = useContext(DialogCtx);
  if (!open) return null;
  return <Overlay onClose={() => setOpen(false)} onPressOutside={null}><CenteredPanel role="alertdialog" {...props}>{children}</CenteredPanel></Overlay>;
}

export const AlertDialogHeader = ({ style, ...props }: ViewProps) => <View style={[styles.header, style]} {...props} />;

/** A button that closes the dialog after its own work, unless `keepOpen` leaves that to the caller. */
export function AlertDialogAction({ onPress, keepOpen, ...props }: ButtonProps & { keepOpen?: boolean }) {
  const { setOpen } = useContext(DialogCtx);
  return <Button onPress={(event: GestureResponderEvent) => { onPress?.(event); if (!keepOpen) setOpen(false); }} {...props} />;
}
export const AlertDialogCancel = (props: ButtonProps) => <AlertDialogAction variant="outline" {...props} />;

const styles = StyleSheet.create({ header: { gap: 8 } });
