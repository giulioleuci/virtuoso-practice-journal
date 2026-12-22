import { useContext } from "react";
import { View } from "react-native";

import { cn } from "@/lib/utils";
import { buttonVariants } from "@/components/ui/button-variants";
import { Dialog, DialogCtx } from "@/components/ui/dialog";
import { Overlay } from "@/ui/overlay";
import { Button as HtmlButton, Div, H2, P, type ButtonHtmlProps, type HtmlProps } from "@/ui/html";

export const AlertDialog = Dialog;

export function AlertDialogContent({ className, children, ...props }: HtmlProps) {
  const { open, setOpen } = useContext(DialogCtx);
  if (!open) return null;
  return (
    <Overlay onClose={() => setOpen(false)} onPressOutside={null}>
      <View className="flex-1 items-center justify-center px-2" pointerEvents="box-none">
        <View role="alertdialog" aria-modal className="w-full max-w-lg rounded-lg border border-border bg-background shadow-raised">
          <Div className={cn("flex flex-col gap-3 p-4 min-[700px]:gap-4 min-[700px]:p-6", className)} {...props}>{children}</Div>
        </View>
      </View>
    </Overlay>
  );
}

export const AlertDialogHeader = ({ className, ...props }: HtmlProps) => <Div className={cn("flex flex-col gap-2 text-center", className)} {...props} />;
export const AlertDialogFooter = ({ className, ...props }: HtmlProps) => <Div className={cn("flex flex-col-reverse gap-2 sm:flex-row sm:justify-end", className)} {...props} />;
export const AlertDialogTitle = ({ className, ...props }: HtmlProps) => <H2 className={cn("font-sans text-lg font-semibold", className)} {...props} />;
export const AlertDialogDescription = ({ className, ...props }: HtmlProps) => <P className={cn("text-sm text-muted-foreground", className)} {...props} />;

function Closing({ className, onClick, ...props }: ButtonHtmlProps) {
  const { setOpen } = useContext(DialogCtx);
  return <HtmlButton type="button" className={className} onClick={(e) => { onClick?.(e); if (!e.defaultPrevented) setOpen(false); }} {...props} />;
}

export const AlertDialogAction = ({ className, ...props }: ButtonHtmlProps) => <Closing className={cn(buttonVariants(), className)} {...props} />;
export const AlertDialogCancel = ({ className, ...props }: ButtonHtmlProps) => <Closing className={cn(buttonVariants({ variant: "outline" }), className)} {...props} />;
