import { type ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { Sheet, SheetBody, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from "@/components/ui/sheet";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { colors, fonts, radius, sizes, useWide } from "@/ui/theme";

interface ResponsiveSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: ReactNode;
  description?: ReactNode;
  footer?: ReactNode;
  children: ReactNode;
}

/** Adaptive container: a bottom drawer on phones, a dialog on wide screens. */
export function ResponsiveSheet({ open, onOpenChange, title, description, footer, children }: ResponsiveSheetProps) {
  const wide = useWide();

  if (!wide) {
    return (
      <Sheet open={open} onOpenChange={onOpenChange}>
        <SheetContent scroll={false} style={styles.flush}>
          <View style={styles.handle} />
          <SheetHeader style={styles.header}>
            <SheetTitle style={styles.title}>{title}</SheetTitle>
            {description ? <SheetDescription>{description}</SheetDescription> : null}
          </SheetHeader>
          <SheetBody style={styles.body} last={!footer}>{children}</SheetBody>
          {footer ? <SheetFooter style={styles.footer}>{footer}</SheetFooter> : null}
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle style={styles.title}>{title}</DialogTitle>
          {description ? <DialogDescription>{description}</DialogDescription> : null}
        </DialogHeader>
        <View style={styles.wideBody}>{children}</View>
        {footer ? <DialogFooter>{footer}</DialogFooter> : null}
      </DialogContent>
    </Dialog>
  );
}

const styles = StyleSheet.create({
  handle: { alignSelf: "center", marginTop: 16, height: 8, width: 100, borderRadius: radius.full, backgroundColor: colors.muted },
  flush: { gap: 0 },
  header: { paddingHorizontal: 16, paddingTop: 12, paddingBottom: 8, gap: 6 },
  title: { fontFamily: fonts.serif, ...sizes.xl2 },
  body: { paddingHorizontal: 16, paddingBottom: 16, gap: 16 },
  footer: { paddingHorizontal: 16 },
  wideBody: { gap: 16 },
});
