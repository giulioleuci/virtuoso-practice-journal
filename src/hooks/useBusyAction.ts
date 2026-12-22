import { useRef, useState } from "react";
import { toast } from "@/ui/toast";
import { useI18n } from "@/lib/i18n";

/** One write at a time: `busy` while an action runs, a "could not save" toast when it fails. `run` resolves whether it succeeded. */
export function useBusyAction() {
  const { t } = useI18n();
  const [busy, setBusy] = useState(false);
  const pending = useRef(false);
  const run = async (action: () => unknown) => {
    if (pending.current) return false;
    pending.current = true;
    setBusy(true);
    try { await action(); return true; }
    catch { toast.error(t("errors.couldNotSave")); return false; }
    finally { pending.current = false; setBusy(false); }
  };
  return [busy, run] as const;
}
