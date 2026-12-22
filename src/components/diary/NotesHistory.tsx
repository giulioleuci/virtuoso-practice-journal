import type { Session } from "@/domain/entities/session";
import { snapshotLabel } from "@/domain/logic/plan";
import { usePagination } from "@/hooks/usePagination";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Pager } from "@/components/shared/Pager";
import { Ul, Li, P, Span } from "@/ui/html";

/** Paged history of session and section notes, opened from the practice menu. */
export function NotesHistory({ sessions, open, onOpenChange }: { sessions: Session[]; open: boolean; onOpenChange: (open: boolean) => void }) {
  const { t, lang } = useI18n();
  const pager = usePagination(sessions, 5);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent aria-describedby={undefined}>
        <DialogHeader><DialogTitle>{t("practice.notesHistory")}</DialogTitle></DialogHeader>
        <Ul className="divide-y divide-border">
          {pager.pageItems.map((s) => (
            <Li key={s.id} className="space-y-1 py-3 first:pt-0">
              <P className="text-sm font-medium tabular-nums">{formatDate(s.date, lang, "weekdayShort")}</P>
              {s.notes && <P className="whitespace-pre-line wrap-break-word text-sm">{s.notes}</P>}
              {s.marks.filter((m) => m.notes).map((m, i) => {
                const label = snapshotLabel(m, s.snapshot?.segments);
                return (
                  <P key={m.segmentId ?? i} className="whitespace-pre-line wrap-break-word text-xs text-muted-foreground">
                    {label && <Span className="font-medium text-foreground">{label}: </Span>}{m.notes}
                  </P>
                );
              })}
            </Li>
          ))}
        </Ul>
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      </DialogContent>
    </Dialog>
  );
}
