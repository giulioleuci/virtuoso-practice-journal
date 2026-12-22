import { useMemo } from "react";
import { Link, useNavigate, useParams } from "@/ui/router";
import { ChevronLeft, ChevronRight } from "@/ui/icons";
import { EvidenceCoverage } from "@/components/library/EvidenceCoverage";
import { meanConfidence, topMark } from "@/domain/logic/sessionMetrics";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { useReadiness } from "@/presentation/hooks/useReadiness";
import { useHelpRequests, usePerformanceEvents, usePerformanceLinks } from "@/presentation/hooks/useEntities";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { BpmTimelineChart } from "@/components/library/BpmTimelineChart";
import { Div, P, Section, Ul, Li, Span } from "@/ui/html";


/** What the log holds for one programme piece: coverage, latest ratings and tempi with dates, sessions and questions. */
export default function ReadinessPage() {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const params = useParams();
  const eventId = Number(params.id);
  const itemId = Number(params.itemId);
  const { ready, itemsById, sessionsOf, evidenceFor } = useReadiness([itemId]);
  const help = useHelpRequests();
  const events = usePerformanceEvents();
  const links = usePerformanceLinks();

  const item = itemsById.get(itemId);
  const ordered = useMemo(() => sessionsOf(itemId).toSorted((a, b) => b.date.localeCompare(a.date)), [sessionsOf, itemId]);

  if (!ready || help === undefined || events === undefined || links === undefined) return <Div className="paper-skeleton h-40 w-full" />;
  if (!item || item.deletedAt || !events.some(event => event.id === eventId) || !links.some(link => link.eventId === eventId && link.itemId === itemId)) return <EmptyState title={t("readiness.notFound")} cta={{ label: t("event.back"), icon: ChevronLeft, onClick: () => navigate("/library/repertoire?tab=performances") }} />;

  const ev = evidenceFor(item);

  const itemHelp = help.filter((h) => h.itemId === itemId);

  return (
    <Div className="pb-24">
      <Link to={`/library/events/${eventId}`} className="mb-4 inline-flex min-h-11 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
        <ChevronLeft className="h-4 w-4" />{t("readiness.back")}
      </Link>
      <PageHeader title={t("readiness.title", { title: item.title })}  />

      <P className="mb-8 text-sm tabular-nums text-muted-foreground"><EvidenceCoverage evidence={ev} /></P>

      <Div className="space-y-10">
        <Section>
          <SectionHeader title={t("drilldown.timeline")} />
          <BpmTimelineChart sessions={ordered} targetBpm={item.targetBpm} targetNoteVal={item.noteVal} />
        </Section>

        <Section>
          <SectionHeader title={t("drilldown.masterySources")} />
          {ev.total === 0 ? (
            <P className="border-t border-border py-4 text-sm text-muted-foreground">{t("drilldown.noSegments")}</P>
          ) : (
            <Ul className="divide-y divide-border border-t border-border">
              {ev.sections.map((s) => (
                <Li key={s.segmentId}>
                  <Link to={`/library/item/${itemId}/segment/${s.segmentId}`} className="flex min-h-12 items-center gap-3 py-3 hover:bg-secondary/30">
                    <Div className="min-w-0 flex-1">
                      <P className="wrap-break-word text-sm font-medium">{s.label}</P>
                      <P className="text-xs tabular-nums text-muted-foreground">
                        {s.lastConfidence
                          ? t("drilldown.lastRated", { value: s.lastConfidence.value, date: formatDate(s.lastConfidence.date, lang, "dayMonth") })
                          : s.lastStudied ? t("evidence.noRating") : t("evidence.never")}
                        {s.lastTempo ? ` · ${t("evidence.lastTempo", { tempo: tempoLabel(s.lastTempo.noteVal, s.lastTempo.bpm), date: formatDate(s.lastTempo.date, lang, "dayMonth") })}` : ""}
                      </P>
                      {s.lastAssisted && <P className="text-xs tabular-nums text-muted-foreground">
                        {t("methods.withMethodsResult", { tempo: tempoLabel(s.lastAssisted.noteVal, s.lastAssisted.bpm) })} · {formatDate(s.lastAssisted.date, lang, "dayMonth")}{s.lastAssisted.methods.length ? ` · ${s.lastAssisted.methods.join(", ")}` : ""}
                      </P>}
                    </Div>
                    <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground" />
                  </Link>
                </Li>
              ))}
            </Ul>
          )}
        </Section>

        <Section>
          <SectionHeader title={t("evidence.best")} />
          <Ul className="divide-y divide-border border-t border-border text-sm tabular-nums">
            {ev.best.length === 0 ? <Li className="py-3 text-muted-foreground">—</Li> : ev.best.map((b) => (
              <Li key={b.noteVal} className="py-3">{tempoLabel(b.noteVal, b.bpm)} · {formatDate(b.date, lang, "medium")}</Li>
            ))}
          </Ul>
          {item.targetBpm ? <P className="mt-2 text-xs text-muted-foreground">{t("evidence.target", { tempo: tempoLabel(item.noteVal, item.targetBpm) })}</P> : null}
        </Section>

        <Section>
          <SectionHeader title={t("drilldown.sessions", { count: ordered.length })} />
          {ordered.length === 0 ? (
            <P className="border-t border-border py-4 text-sm text-muted-foreground">{t("drilldown.noSessions")}</P>
          ) : (
            <Ul className="divide-y divide-border border-t border-border">
              {ordered.slice(0, 20).map((s) => (
                <Li key={s.id}>
                  <Link to={`/sessions/${s.id}`} className="flex min-h-12 items-center gap-3 py-3 hover:bg-secondary/30">
                    <Div className="min-w-0 flex-1">
                      <Div className="flex items-baseline justify-between gap-2 text-sm">
                        <Span className="tabular-nums">{formatDate(s.date, lang, "medium")}</Span>
                        {topMark(s.marks)?.bpm ? <Span className="text-xs tabular-nums">{tempoLabel(topMark(s.marks)!.noteVal, topMark(s.marks)!.bpm!)}</Span> : null}
                      </Div>
                      <P className="text-xs text-muted-foreground">
                        {meanConfidence(s.marks) !== undefined ? confidenceLabel(meanConfidence(s.marks)!) : t("drilldown.noConfidence")}
                      </P>
                      {s.notes && <P className="line-clamp-2 text-xs text-muted-foreground">{s.notes}</P>}
                    </Div>
                    <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground" />
                  </Link>
                </Li>
              ))}
            </Ul>
          )}
        </Section>

        <Section>
          <SectionHeader title={t("drilldown.helpRequests", { count: itemHelp.length })} />
          {itemHelp.length === 0 ? (
            <P className="border-t border-border py-4 text-sm text-muted-foreground">{t("drilldown.noHelpRequests")}</P>
          ) : (
            <Ul className="divide-y divide-border border-t border-border">
              {itemHelp.map((q) => (
                <Li key={q.id} className="py-3">
                  <P className="wrap-break-word text-sm">{q.question}</P>
                  {q.answer && <P className="mt-1 whitespace-pre-line wrap-break-word text-xs text-muted-foreground">{q.answer}</P>}
                </Li>
              ))}
            </Ul>
          )}
          <Link to={`/library/item/${itemId}?tab=questions`} className="mt-3 inline-flex min-h-11 items-center text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">{t("readiness.openQuestions")}</Link>
        </Section>
      </Div>
    </Div>
  );
}
