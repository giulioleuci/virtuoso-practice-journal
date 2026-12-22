import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ChevronLeft, Pencil, Trash2 } from "lucide-react";
import { toast } from "sonner";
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

  if (events === undefined || links === undefined || !ready) return <div className="paper-skeleton h-40 w-full" />;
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
    <div className="pb-24">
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

      <section className="mb-10">
        <SectionHeader title={t("event.programme")} />
        <p className="mb-4 max-w-[72ch] text-sm text-muted-foreground">{t("event.programmeHint")}</p>
        {rows.length === 0 ? (
          <EmptyState title={t("event.emptyProgramme")} hint={t("event.emptyProgrammeHint")} cta={{ label: t("event.editProgramme"), icon: Pencil, onClick: () => setEditOpen(true) }} />
        ) : (
          <ul className="divide-y divide-border border-t border-border">
            {rows.map(({ item, ev }) => (
              <li key={item.id} className="grid gap-x-6 gap-y-2 py-4 wrap-anywhere min-[900px]:grid-cols-[minmax(0,1.3fr)_minmax(0,2fr)]">
                <Link to={`/library/events/${eventId}/item/${item.id}`} className="min-w-0 hover:underline underline-offset-4">
                  <strong className="block wrap-break-word font-serif text-xl font-semibold leading-tight">{item.title}</strong>
                  {item.composer && <small className="text-xs italic text-muted-foreground">{item.composer}</small>}
                </Link>
                <div className="min-w-0 space-y-1 text-sm">
                  <p className="tabular-nums"><EvidenceCoverage evidence={ev} /></p>
                  {ev.toDo.length > 0 && <p className="text-muted-foreground">{t("evidence.toDo", { list: ev.toDo.join(", ") })}</p>}
                  {ev.lowConfidence.length > 0 && <p className="font-medium text-destructive">{t("evidence.lowConfidence", { list: ev.lowConfidence.map((l) => l || t("evidence.whole")).join(", ") })}</p>}
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>

      <PerformanceEventSheet open={editOpen} onOpenChange={setEditOpen} event={event} programme={programme.map((l) => l.itemId)} />
      <ConfirmDialog open={confirmDelete} onOpenChange={setConfirmDelete} title={t("event.deleteTitle")} description={t("event.deleteDesc")} onConfirm={remove} />
    </div>
  );
}
