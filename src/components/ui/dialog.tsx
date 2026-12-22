import { cloneElement, createContext, useContext, useState, type ReactElement, type ReactNode } from "react";
import { ScrollView, View, useWindowDimensions } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { X } from "@/ui/icons";
import { Overlay } from "@/ui/overlay";
import { Button as HtmlButton, Div, H2, P, type HtmlProps } from "@/ui/html";

interface DialogState { open: boolean; setOpen: (open: boolean) => void }
export const DialogCtx = createContext<DialogState>({ open: false, setOpen: () => undefined });

export function Dialog({ open, defaultOpen, onOpenChange, children }: { open?: boolean; defaultOpen?: boolean; onOpenChange?: (open: boolean) => void; children: ReactNode }) {
  const [own, setOwn] = useState(!!defaultOpen);
  const value = open ?? own;
  const setOpen = (next: boolean) => { setOwn(next); onOpenChange?.(next); };
  return <DialogCtx.Provider value={{ open: value, setOpen }}>{children}</DialogCtx.Provider>;
}

export function DialogTrigger({ children }: { asChild?: boolean; children: ReactElement<{ onClick?: (e: unknown) => void }> }) {
  const { setOpen } = useContext(DialogCtx);
  return cloneElement(children, { onClick: (e: unknown) => { children.props.onClick?.(e); setOpen(true); } });
}

export const CloseButton = ({ onPress }: { onPress: () => void }) => {
  const { t } = useI18n();
  return (
    <HtmlButton type="button" aria-label={t("common.close")} onClick={onPress} className="absolute right-2 top-2 h-11 w-11 items-center justify-center rounded-full opacity-70">
      <X className="h-4 w-4" />
    </HtmlButton>
  );
};

export function DialogContent({ className, children, ...props }: HtmlProps) {
  const { open, setOpen } = useContext(DialogCtx);
  const { height } = useWindowDimensions();
  const insets = useSafeAreaInsets();
  if (!open) return null;
  return (
    <Overlay onClose={() => setOpen(false)}>
      <View className="flex-1 items-center justify-center px-2" pointerEvents="box-none" style={{ paddingTop: insets.top, paddingBottom: insets.bottom }}>
        <View role="dialog" aria-modal className="w-full max-w-lg shrink rounded-lg border border-border bg-background shadow-raised" style={{ maxHeight: height - insets.top - insets.bottom - 32 }}>
          <Div className={cn("flex flex-col gap-3 overflow-y-auto p-4 min-[700px]:gap-4 min-[700px]:p-6", className?.replace(/max-h-\S+/g, ""))} {...props}>
            {children}
          </Div>
          <CloseButton onPress={() => setOpen(false)} />
        </View>
      </View>
    </Overlay>
  );
}

export const DialogHeader = ({ className, ...props }: HtmlProps) => <Div className={cn("flex flex-col gap-1.5 px-8 text-center", className)} {...props} />;
export const DialogFooter = ({ className, ...props }: HtmlProps) => <Div className={cn("flex flex-col-reverse gap-2 sm:flex-row sm:justify-end", className)} {...props} />;
export const DialogTitle = ({ className, ...props }: HtmlProps) => <H2 className={cn("font-sans text-lg font-semibold leading-none", className)} {...props} />;
export const DialogDescription = ({ className, ...props }: HtmlProps) => <P className={cn("text-sm text-muted-foreground", className)} {...props} />;

/** A screen-filling dialog: practice mode and the tuner. Only the back button or its own controls close it. */
export function DialogScreen({ label, children }: { label: string; children: ReactNode }) {
  const { open, setOpen } = useContext(DialogCtx);
  const insets = useSafeAreaInsets();
  if (!open) return null;
  return (
    <Overlay scrim="solid" onClose={() => setOpen(false)}>
      <ScrollView role="dialog" aria-modal aria-label={label} className="flex-1 bg-background" keyboardShouldPersistTaps="handled" contentContainerStyle={{ flexGrow: 1, paddingTop: insets.top, paddingBottom: insets.bottom }}>
        {children}
      </ScrollView>
    </Overlay>
  );
}
