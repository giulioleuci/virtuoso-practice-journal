import { useState } from "react";
import { StyleSheet, View } from "react-native";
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
import { Grid, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes, useWide } from "@/ui/theme";

/** One concert, exam or audition: programme readiness per piece, with a link to the sources of each score. */
export default function EventPage() {
  const big = useWide(900);
  const { t } = useI18n();
  const navigate = useNavigate();
  const { id } = useParams();
  const eventId = Number(id);
  const events = usePerformanceEvents();
  const links = usePerformanceLinks();
  const { ready, itemsById, evidenceFor } = useReadiness(links?.filter((l) => l.eventId === eventId).map((l) => l.itemId));
  const [editOpen, setEditOpen] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);

  if (events === undefined || links === undefined || !ready) return <View style={styles.panel} />;
  const event = events.find((e) => e.id === eventId);
  if (!event) return <EmptyState title={t("event.notFound")} cta={{ label: t("event.back"), icon: ChevronLeft, onPress: () => navigate("/library/repertoire?tab=performances") }} />;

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
    <View style={styles.padded}>
      <Link to="/library/repertoire?tab=performances" style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft />{t("event.back")}
      </Link>
      <PageHeader
        title={event.name}

        actions={<>
            <Button variant="outline" onPress={() => setEditOpen(true)}><Pencil />{t("event.editProgramme")}</Button>
            <Button size="icon" variant="ghost" aria-label={t("common.delete")} onPress={() => setConfirmDelete(true)}><Trash2 /></Button>
          </>} />

      <View style={styles.spaced}>
        <SectionHeader title={t("event.programme")} />
        <Text style={styles.smallMuted}>{t("event.programmeHint")}</Text>
        {rows.length === 0 ? (<EmptyState title={t("event.emptyProgramme")} hint={t("event.emptyProgrammeHint")} cta={{ label: t("event.editProgramme"), icon: Pencil, onPress: () => setEditOpen(true) }} />) : (<Rows style={styles.ruled} role="list">
            {rows.map(({ item, ev }) => (
              <Grid key={item.id} style={[styles.padded2, big && styles.stackBig]} columns={big ? [{ fr: 1.3 }, { fr: 2 }] : 1} gap={8} role="listitem">
                <Link to={`/library/events/${eventId}/item/${item.id}`}>
                  <Text style={styles.serifDisplaySemibold}>{item.title}</Text>
                  {item.composer && <Text style={styles.xsMuted}>{item.composer}</Text>}
                </Link>
                <View style={styles.stack}>
                  <Text style={styles.numericSmall}><EvidenceCoverage evidence={ev} /></Text>
                  {ev.toDo.length > 0 && <Text style={styles.smallMuted2}>{t("evidence.toDo", { list: ev.toDo.join(", ") })}</Text>}
                  {ev.lowConfidence.length > 0 && <Text style={styles.smallMediumDestructive}>{t("evidence.lowConfidence", { list: ev.lowConfidence.map((l) => l || t("evidence.whole")).join(", ") })}</Text>}
                </View>
              </Grid>
            ))}
          </Rows>)}
      </View>

      <PerformanceEventSheet open={editOpen} onOpenChange={setEditOpen} event={event} programme={programme.map((l) => l.itemId)} />
      <ConfirmDialog open={confirmDelete} onOpenChange={setConfirmDelete} title={t("event.deleteTitle")} description={t("event.deleteDesc")} onConfirm={remove} />
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  spaced: { marginBottom: 40 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, marginBottom: 16, maxWidth: 560 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  padded2: { paddingVertical: 16 },
  stackBig: { columnGap: 24, gap: 8 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 20, lineHeight: 25 },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs },
  stack: { gap: 4 },
  numericSmall: { ...sizes.sm, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  smallMuted2: { ...sizes.sm, color: colors.mutedForeground },
  smallMediumDestructive: { ...sizes.sm, fontWeight: "500", color: colors.destructive },
});
