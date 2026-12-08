import { useMemo } from "react";
import { snapshotLabel } from "@/domain/logic/plan";
import { usePagination } from "@/hooks/usePagination";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Pager } from "@/components/shared/Pager";

/** Sessions of a library item that carry a session or section note, newest first. */
export function useNoteSessions(itemId?: number) {
  const all = usePresentationRead("sessions.segmentHistory", [itemId]);
  return useMemo(
    () => (all ?? []).filter((s) => s.notes || s.marks.some((m) => m.notes)).sort((a, b) => b.date.localeCompare(a.date) || b.createdAt - a.createdAt),
    [all],
  );
}

/** Paged history of session and section notes, opened from the practice menu. */
export function NotesHistory({ sessions, open, onOpenChange }: { sessions: ReturnType<typeof useNoteSessions>; open: boolean; onOpenChange: (open: boolean) => void }) {
  const { t, lang } = useI18n();
  const pager = usePagination(sessions, 5);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent aria-describedby={undefined}>
        <DialogHeader><DialogTitle>{t("practice.notesHistory")}</DialogTitle></DialogHeader>
        <ul className="divide-y divide-border">
          {pager.pageItems.map((s) => (
            <li key={s.id} className="space-y-1 py-3 first:pt-0">
              <p className="text-sm font-medium tabular-nums">{formatDate(s.date, lang, "weekdayShort")}</p>
              {s.notes && <p className="whitespace-pre-line break-words text-sm">{s.notes}</p>}
              {s.marks.filter((m) => m.notes).map((m, i) => {
                const label = snapshotLabel(m, s.snapshot?.segments);
                return (
                  <p key={m.segmentId ?? i} className="whitespace-pre-line break-words text-xs text-muted-foreground">
                    {label && <span className="font-medium text-foreground">{label}: </span>}{m.notes}
                  </p>
                );
              })}
            </li>
          ))}
        </ul>
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      </DialogContent>
    </Dialog>
  );
}
