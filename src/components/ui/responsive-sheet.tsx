import { type ReactNode } from "react";
import { useWindowDimensions } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useIsMobile } from "@/hooks/use-mobile";
import { Div } from "@/ui/html";
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from "@/components/ui/sheet";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";

/** Adaptive container: a bottom drawer on phones, a dialog on wide screens. */
interface ResponsiveSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: ReactNode;
  description?: ReactNode;
  footer?: ReactNode;
  children: ReactNode;
}

export function ResponsiveSheet({ open, onOpenChange, title, description, footer, children }: ResponsiveSheetProps) {
  const isMobile = useIsMobile();
  const insets = useSafeAreaInsets();
  const { height } = useWindowDimensions();

  if (isMobile) {
    return (
      <Sheet open={open} onOpenChange={onOpenChange}>
        <SheetContent side="bottom" className="p-0 gap-0 overflow-hidden" style={{ maxHeight: height * 0.92, paddingBottom: 0 }}>
          <Div className="mx-auto mt-4 h-2 w-[100px] rounded-full bg-muted" />
          <SheetHeader className="px-4 pt-3 pb-2 gap-1.5">
            <SheetTitle className="font-serif text-2xl">{title}</SheetTitle>
            {description ? <SheetDescription>{description}</SheetDescription> : null}
          </SheetHeader>
          <Div className="shrink overflow-y-auto px-4 pb-4 space-y-4" style={{ paddingBottom: footer ? 16 : 16 + insets.bottom }}>
            {children}
          </Div>
          {footer ? <Div className="flex flex-col gap-2 border-t border-border px-4 pt-4" style={{ paddingBottom: 16 + insets.bottom }}>{footer}</Div> : null}
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle className="font-serif text-2xl">{title}</DialogTitle>
          {description ? <DialogDescription>{description}</DialogDescription> : null}
        </DialogHeader>
        <Div className="flex flex-col space-y-4">{children}</Div>
        {footer ? <DialogFooter>{footer}</DialogFooter> : null}
      </DialogContent>
    </Dialog>
  );
}
