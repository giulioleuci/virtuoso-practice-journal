import { toast } from "@/ui/toast";
import { useI18n } from "@/lib/i18n";
import { useLock } from "./useLock";

/** One write at a time: `busy` while an action runs, a "could not save" toast when it fails. `run` resolves whether it succeeded. */
export function useBusyAction() {
  const { t } = useI18n();
  const [busy, setBusy] = useLock();
  const run = async (action: () => unknown) => {
    if (!setBusy(true)) return false;
    try { await action(); return true; }
    catch { toast.error(t("errors.couldNotSave")); return false; }
    finally { setBusy(false); }
  };
  return [busy, run] as const;
}
