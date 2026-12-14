import { useState, type ReactNode } from "react";
import { Pencil } from "lucide-react";
import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";

/**
 * One row of a schedule editor and the sheet it opens. The row shows what is set now and a pencil; the sheet holds
 * the controls for that one job and edits the page's draft live, so "done" only closes it.
 */
export function EditSection({ id, label, summary, hint, title = label, description, className, children }: {
  id?: string;
  label: string;
  summary: ReactNode;
  /** What is still missing, shown under the summary. */
  hint?: ReactNode;
  title?: string;
  description?: ReactNode;
  className?: string;
  children: ReactNode;
}) {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  return (
    <>
      <button type="button" id={id} onClick={() => setOpen(true)}
        className={cn("flex min-h-14 w-full items-center gap-3 border-t border-border py-3 text-left focus-visible:outline-none focus-visible:ring-[3px] focus-visible:ring-ring", className)}>
        <span className="min-w-0 flex-1">
          <span className="block text-xs font-medium text-muted-foreground">{label}</span>
          <span className="mt-0.5 block text-sm font-medium [overflow-wrap:anywhere]">{summary}</span>
          {hint && <span className="mt-1 block text-xs text-warning [overflow-wrap:anywhere]">{hint}</span>}
        </span>
        <span aria-hidden="true" className="grid h-11 w-11 shrink-0 place-items-center rounded-md border border-input bg-background text-foreground"><Pencil className="h-4 w-4" /></span>
        <span className="sr-only">{t("common.edit")}</span>
      </button>
      <ResponsiveSheet open={open} onOpenChange={setOpen} title={title} description={description}
        footer={<Button type="button" className="min-h-11 w-full" onClick={() => setOpen(false)}>{t("schedule.done")}</Button>}>
        {children}
      </ResponsiveSheet>
    </>
  );
}
