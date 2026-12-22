import { Link } from "@/ui/router";
import { entryKey, entryLabel, members, recentRuns, snapshotLabel, type EntryRef } from "@/domain/logic/plan";
import type { Segment } from "@/domain/entities/library";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { MarkResult } from "./MarkResult";
import { Div, P, Ol, Li } from "@/ui/html";

interface Props { open: boolean; onOpenChange: (open: boolean) => void; entry: EntryRef; itemId?: number; segments?: Segment[] }

/** The last three sessions that studied this subtask, one card each. A subtask merged since shows its sections' results one by one,
 *  a section later studied inside a group shows the group's. */
export function RecentRunsSheet({ open, onOpenChange, entry, itemId, segments }: Props) {
  const { t } = useI18n();
  const title = [t("methods.lastRuns"), entryLabel(entry, segments ?? [])].filter(Boolean).join(" · ");
  return (
    <ResponsiveSheet open={open} onOpenChange={onOpenChange} title={title} footer={<Button onClick={() => onOpenChange(false)}>{t("common.close")}</Button>}>
      {open && <Runs entry={entry} itemId={itemId} />}
    </ResponsiveSheet>
  );
}

function Runs({ entry, itemId }: { entry: EntryRef; itemId?: number }) {
  const { t, lang } = useI18n();
  const sessions = usePresentationRead("sessions.studying", [itemId, members(entry)]);
  if (!sessions) return <Div className="paper-skeleton h-40 w-full" />;
  const runs = recentRuns(sessions, entry);
  if (!runs.length) return <P className="text-sm text-muted-foreground">{t("methods.lastRunsEmpty")}</P>;
  return (
    <Ol className="space-y-3">
      {runs.map(({ session, marks }) => (
        <Li key={session.id} className="space-y-3 rounded-paper border border-border bg-card px-4 py-3">
          <Link to={`/sessions/${session.id}`} className="tap-44 block text-sm font-medium tabular-nums hover:underline underline-offset-4">{formatDate(session.date, lang, "weekdayShort")}</Link>
          {marks.map((mark) => {
            const label = entryKey(mark) !== entryKey(entry) ? snapshotLabel(mark, session.snapshot?.segments) : undefined;
            return (
              <Div key={entryKey(mark)} className="space-y-0.5 border-t border-border pt-3 first:border-t-0 first:pt-0">
                <MarkResult mark={mark}>{label && <P className="text-xs font-medium">{label}</P>}</MarkResult>
              </Div>
            );
          })}
        </Li>
      ))}
    </Ol>
  );
}
