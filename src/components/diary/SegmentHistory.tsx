import { useMemo } from "react";
import { covers } from "@/domain/logic/plan";
import { Link } from "@/ui/router";
import type { NoteVal } from "@/domain/entities/common";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { MarkResult } from "./MarkResult";
import { BpmTimelineChart } from "@/components/library/BpmTimelineChart";
import { EmptyState } from "@/components/shared/EmptyState";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { Div, Section, Span, Ul, Li, P } from "@/ui/html";

/**
 * Chronological history of every session that rated one section of a library item
 * (via the session mark with that `segmentId`): tempo chart plus one row per session.
 */
export function SegmentHistory({ itemId, segmentId, targetBpm, targetNoteVal }: { itemId: number; segmentId: number; targetBpm?: number; targetNoteVal?: NoteVal }) {
  const { t, lang } = useI18n();
  const all = usePresentationRead("sessions.segmentHistory", [itemId]);
  const sessions = useMemo(
    () => (all ?? []).filter((s) => s.marks.some((m) => covers(m, segmentId))).sort((a, b) => b.date.localeCompare(a.date)),
    [all, segmentId],
  );

  if (all === undefined) return <Div className="paper-skeleton h-40 w-full" />;

  return (
    <Div className="space-y-8">
      {sessions.some((s) => s.marks.some((m) => covers(m, segmentId) && m.bpm)) && (
        <Section>
          <SectionHeader title={t("segment.tempo")} />
          <BpmTimelineChart sessions={sessions} segmentId={segmentId} targetBpm={targetBpm} targetNoteVal={targetNoteVal} />
        </Section>
      )}

      <Section>
        <SectionHeader title={t("segment.ratings")} action={<Span className="text-xs tabular-nums text-muted-foreground">{t("segment.observations", { count: sessions.length })}</Span>} />
        {sessions.length === 0 ? (
          <EmptyState title={t("segment.emptyTitle")} hint={t("segment.emptyHint")} />
        ) : (
          <Ul className="divide-y divide-border border-t border-border">
            {sessions.map((s) => {
              const m = s.marks.find((mark) => covers(mark, segmentId))!;
              const historical = s.snapshot?.segments?.find(segment => segment.id === String(segmentId));
              return (
                <Li key={s.id} className="py-3.5">
                  <MarkResult mark={m} lead={<Link to={`/sessions/${s.id}`} className="tap-44 flex-1 text-sm font-medium tabular-nums hover:underline underline-offset-4">{formatDate(s.date, lang, "weekdayShort")}</Link>}>
                    {historical?.barStart !== undefined && <P className="text-xs text-muted-foreground">{historical.label} · {t("segments.bars", { start: historical.barStart, end: historical.barEnd! })}</P>}
                  </MarkResult>
                </Li>
              );
            })}
          </Ul>
        )}
      </Section>
    </Div>
  );
}
