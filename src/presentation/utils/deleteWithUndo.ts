import { toast } from "sonner";
import { useI18n } from "@/lib/i18n";

export interface UndoToast {
  (message: string, options: { action: { label: string; onClick: () => void }; duration?: number }): void;
}

type DeleteWithUndoOptions = {
  remove: () => Promise<unknown>;
  restore: () => Promise<unknown>;
  message: string;
  undoLabel: string;
  toast: UndoToast;
  onError: (error: unknown) => void;
  duration?: number;
};

/** Runs a UI delete command and exposes its compensating action through a toast. */
export async function deleteWithUndo(options: DeleteWithUndoOptions): Promise<void> {
  try { await options.remove(); }
  catch (error) { options.onError(error); return; }
  options.toast(options.message, {
    action: { label: options.undoLabel, onClick: () => void options.restore().catch(options.onError) },
    duration: options.duration ?? 6000,
  });
}

/** `deleteWithUndo` on the app's toasts: an Undo action, and "could not save" unless `onError` says otherwise. */
export function useDeleteWithUndo() {
  const { t } = useI18n();
  return ({ onError, ...options }: Pick<DeleteWithUndoOptions, "remove" | "restore" | "message"> & { onError?: DeleteWithUndoOptions["onError"] }) =>
    deleteWithUndo({ ...options, undoLabel: t("common.undo"), toast: toast.success, onError: onError ?? (() => toast.error(t("errors.couldNotSave"))) });
}
