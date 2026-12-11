import type { ReactNode } from "react";
import { useBusyAction } from "@/hooks/useBusyAction";
import { useI18n } from "@/lib/i18n";
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent,
  AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { buttonVariants } from "@/components/ui/button-variants";

/** Asks before an action, a delete unless told otherwise. Locked while `onConfirm` runs and closed once it succeeds;
 *  a failure toasts and leaves the dialog open to retry. `children` sit between the question and the buttons. */
export function ConfirmDialog({ open, onOpenChange, title, description, children, confirmLabel, destructive = true, onConfirm }: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: ReactNode;
  description: ReactNode;
  children?: ReactNode;
  confirmLabel?: string;
  destructive?: boolean;
  onConfirm: () => unknown;
}) {
  const { t } = useI18n();
  const [busy, run] = useBusyAction();
  return (
    <AlertDialog open={open} onOpenChange={(next) => { if (!busy) onOpenChange(next); }}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          <AlertDialogDescription>{description}</AlertDialogDescription>
        </AlertDialogHeader>
        {children}
        <AlertDialogFooter>
          <AlertDialogCancel disabled={busy}>{t("common.cancel")}</AlertDialogCancel>
          <AlertDialogAction
            disabled={busy}
            className={destructive ? buttonVariants({ variant: "destructive" }) : undefined}
            onClick={(event) => { event.preventDefault(); void run(onConfirm).then((ok) => { if (ok) onOpenChange(false); }); }}
          >
            {confirmLabel ?? t("common.delete")}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  );
}
