import { useState, type ReactNode } from "react";
import { Pencil, type LucideIcon } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { Span, Button as HtmlButton, Div, type ButtonHtmlProps } from "@/ui/html";

/** Look shared by every settings-style row: a rule above, 56px tall, text left, a 44px tail on the right. */
export const rowClass = "flex min-h-14 w-full items-center gap-3 border-t border-border py-3 text-left";

/** Row text: a small label over what is set now; without a summary the label is the main line (an action row). */
export function RowBody({ label, summary, hint }: { label: ReactNode; summary?: ReactNode; hint?: ReactNode }) {
  return (
    <Span className="min-w-0 flex-1">
      <Span className={cn("block wrap-anywhere", summary === undefined ? "text-sm font-medium" : "text-xs font-medium text-muted-foreground")}>{label}</Span>
      {summary !== undefined && <Span className="mt-0.5 block text-sm font-medium wrap-anywhere">{summary}</Span>}
      {hint && <Span className="mt-1 block text-xs text-warning wrap-anywhere">{hint}</Span>}
    </Span>
  );
}

/** The 44px square at the end of a row; the pencil says "edit", any other icon says what the row does. */
export function RowTail({ icon: Icon = Pencil, destructive }: { icon?: LucideIcon; destructive?: boolean }) {
  return <Span aria-hidden="true" className={cn("grid h-11 w-11 shrink-0 place-items-center rounded-md border bg-background", destructive ? "border-destructive/40 text-destructive" : "border-input text-foreground")}><Icon className="h-4 w-4" /></Span>;
}

/** A tappable row: label, optional summary, and a tail icon. */
export function RowButton({ label, summary, hint, icon, destructive, className, ...props }: {
  label: ReactNode; summary?: ReactNode; hint?: ReactNode; icon?: LucideIcon; destructive?: boolean;
} & Omit<ButtonHtmlProps, "type" | "children">) {
  const { t } = useI18n();
  return (
    <HtmlButton type="button" {...props} className={cn(rowClass, destructive && "text-destructive", className)}>
      <RowBody label={label} summary={summary} hint={hint} />
      <RowTail icon={icon} destructive={destructive} />
      {!icon && !props["aria-label"] && <Span className="sr-only">{t("common.edit")}</Span>}
    </HtmlButton>
  );
}

/** A row that holds its own control (switch, select, number) on the right instead of opening anything. */
export function SettingRow({ label, children }: { label: ReactNode; children: ReactNode }) {
  return (
    <Div className="flex min-h-14 w-full items-center justify-between gap-3 border-t border-border py-2">
      <Span className="min-w-0 flex-1 text-sm font-medium wrap-anywhere">{label}</Span>
      <Span className="shrink-0">{children}</Span>
    </Div>
  );
}

/**
 * One row of a schedule editor and the sheet it opens. The row shows what is set now and a pencil; the sheet holds
 * the controls for that one job and edits the page's draft live, so "done" only closes it.
 */
export function EditSection({ id, label, summary, hint, title = label, description, children }: {
  id?: string;
  label: string;
  summary: ReactNode;
  /** What is still missing, shown under the summary. */
  hint?: ReactNode;
  title?: string;
  description?: ReactNode;
  children: ReactNode;
}) {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  return (
    <>
      <RowButton id={id} label={label} summary={summary} hint={hint} onClick={() => setOpen(true)} />
      <ResponsiveSheet open={open} onOpenChange={setOpen} title={title} description={description}
        footer={<Button type="button" className="min-h-11 w-full" onClick={() => setOpen(false)}>{t("schedule.done")}</Button>}>
        {children}
      </ResponsiveSheet>
    </>
  );
}
