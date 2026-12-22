import { useState } from "react";
import { Link, useNavigate, useParams } from "@/ui/router";
import { ChevronLeft, Pencil, Trash2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { useI18n } from "@/lib/i18n";

import { performancesService } from "@/lib/services";
import { useReadiness } from "@/presentation/hooks/useReadiness";
import { usePerformanceEvents, usePerformanceLinks } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { EvidenceCoverage } from "@/components/library/EvidenceCoverage";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { PerformanceEventSheet } from "@/components/library/PerformanceEventSheet";
import { Div, Section, P, Ul, Li, Strong, Small } from "@/ui/html";

/** One concert, exam or audition: programme readiness per piece, with a link to the sources of each score. */
export default function EventPage() {
  const { t } = useI18n();
  const navigate = useNavigate();
  const { id } = useParams();
  const eventId = Number(id);
  const events = usePerformanceEvents();
  const links = usePerformanceLinks();
  const { ready, itemsById, evidenceFor } = useReadiness(links?.filter((l) => l.eventId === eventId).map((l) => l.itemId));
  const [editOpen, setEditOpen] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);

  if (events === undefined || links === undefined || !ready) return <Div className="paper-skeleton h-40 w-full" />;
  const event = events.find((e) => e.id === eventId);
  if (!event) return <EmptyState title={t("event.notFound")} cta={{ label: t("event.back"), icon: ChevronLeft, onClick: () => navigate("/library/repertoire?tab=performances") }} />;

  const programme = links.filter((l) => l.eventId === eventId);
  const rows = programme.flatMap((l) => {
    const item = itemsById.get(l.itemId);
    return item ? [{ item, ev: evidenceFor(item) }] : [];
  });
  rows.sort((a, b) => (b.ev.toDo.length + b.ev.lowConfidence.length) - (a.ev.toDo.length + a.ev.lowConfidence.length));

  const remove = async () => {
    await performancesService.removeEvent(eventId);
    toast.success(t("toast.deleted"));
    navigate("/library/repertoire?tab=performances");
  };

  return (
    <Div className="pb-24">
      <Link to="/library/repertoire?tab=performances" className="mb-4 inline-flex min-h-11 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
        <ChevronLeft className="h-4 w-4" />{t("event.back")}
      </Link>
      <PageHeader
        title={event.name}

        actions={
          <>
            <Button variant="outline" onClick={() => setEditOpen(true)}><Pencil />{t("event.editProgramme")}</Button>
            <Button size="icon" variant="ghost" className="h-11 w-11 hover:text-destructive" aria-label={t("common.delete")} onClick={() => setConfirmDelete(true)}><Trash2 /></Button>
          </>
        }
      />

      <Section className="mb-10">
        <SectionHeader title={t("event.programme")} />
        <P className="mb-4 max-w-[560px] text-sm text-muted-foreground">{t("event.programmeHint")}</P>
        {rows.length === 0 ? (
          <EmptyState title={t("event.emptyProgramme")} hint={t("event.emptyProgrammeHint")} cta={{ label: t("event.editProgramme"), icon: Pencil, onClick: () => setEditOpen(true) }} />
        ) : (
          <Ul className="divide-y divide-border border-t border-border">
            {rows.map(({ item, ev }) => (
              <Li key={item.id} className="grid gap-x-6 gap-y-2 py-4 wrap-anywhere min-[900px]:grid-cols-[minmax(0,1.3fr)_minmax(0,2fr)]">
                <Link to={`/library/events/${eventId}/item/${item.id}`} className="min-w-0 hover:underline underline-offset-4">
                  <Strong className="block wrap-break-word font-serif text-xl font-semibold leading-tight">{item.title}</Strong>
                  {item.composer && <Small className="text-xs italic text-muted-foreground">{item.composer}</Small>}
                </Link>
                <Div className="min-w-0 space-y-1 text-sm">
                  <P className="tabular-nums"><EvidenceCoverage evidence={ev} /></P>
                  {ev.toDo.length > 0 && <P className="text-muted-foreground">{t("evidence.toDo", { list: ev.toDo.join(", ") })}</P>}
                  {ev.lowConfidence.length > 0 && <P className="font-medium text-destructive">{t("evidence.lowConfidence", { list: ev.lowConfidence.map((l) => l || t("evidence.whole")).join(", ") })}</P>}
                </Div>
              </Li>
            ))}
          </Ul>
        )}
      </Section>

      <PerformanceEventSheet open={editOpen} onOpenChange={setEditOpen} event={event} programme={programme.map((l) => l.itemId)} />
      <ConfirmDialog open={confirmDelete} onOpenChange={setConfirmDelete} title={t("event.deleteTitle")} description={t("event.deleteDesc")} onConfirm={remove} />
    </Div>
  );
}
