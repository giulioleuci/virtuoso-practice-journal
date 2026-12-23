import { matchesSearch } from "@/lib/domain/listFilters";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link, TextLink, useSearchParams } from "@/ui/router";
import { Flag, ChevronLeft, MoreVertical, BookmarkCheck, Pencil, ListPlus, Plus, Trash2 } from "@/ui/icons";
import { usePerformanceEvents, usePerformanceLinks, useRepertoire } from "@/presentation/hooks/useEntities";
import { useReadiness } from "@/presentation/hooks/useReadiness";
import type { LibraryItem } from "@/domain/entities/library";
import type { PerformanceEvent } from "@/domain/entities/performance";

import { useI18n } from "@/lib/i18n";
import { formatDate, parseDayKey, today } from "@/lib/date";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { EvidenceCoverage } from "@/components/library/EvidenceCoverage";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { EmptyState } from "@/components/shared/EmptyState";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { PageHeader } from "@/components/shared/PageHeader";
import { PerformanceEventSheet } from "@/components/library/PerformanceEventSheet";
import { performancesService, repertoireService } from "@/lib/services";
import { toast } from "@/ui/toast";
import { Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes, useWide, shared } from "@/ui/theme";

type Tab = "repertoire" | "performances";

export default function Repertoire() {
  const wide = useWide();
  const { t, lang } = useI18n();
  const deleteWithUndo = useDeleteWithUndo();
  const todayKey = today();

  const items = useRepertoire();
  const events = usePerformanceEvents();
  const links = usePerformanceLinks();
  const { ready, itemsById, evidenceFor } = useReadiness([...(items ?? []).map((item) => item.id), ...(links ?? []).map((link) => link.itemId)]);

  const [params] = useSearchParams();
  const [tab, setTab] = useState<Tab>(params.get("tab") === "performances" ? "performances" : "repertoire");
  const [search, setSearch] = useState("");
  const [composer, setComposer] = useState("all");
  const [period, setPeriod] = useState("all");
  const [eventKind, setEventKind] = useState("all");
  const [eventSheet, setEventSheet] = useState<{ open: boolean; event: PerformanceEvent | null }>({ open: false, event: null });
  const [deletingEvent, setDeletingEvent] = useState<PerformanceEvent | null>(null);

  const sortedItems = useMemo(
    () => (items ?? []).filter(i => (composer === "all" || i.composer === composer) && matchesSearch(search, i.title, i.composer, i.catalog)).sort((a, b) => a.title.localeCompare(b.title)),
    [items, search, composer]
  );
  const sortedEvents = useMemo(
    () => (events ?? []).filter(event => (eventKind === "all" || event.kind === eventKind) &&
      (period === "all" || (period === "upcoming" ? event.date >= todayKey : event.date < todayKey)) &&
      matchesSearch(search, event.name, event.venue))
      .sort((a, b) => a.date.localeCompare(b.date)),
    [events, search, eventKind, period, todayKey]
  );

  const removeFromRepertoire = async (item: LibraryItem) => {
    if (item.id === undefined) return;
    await deleteWithUndo({ remove: () => repertoireService.setInRepertoire(item.id!, false), restore: () => repertoireService.setInRepertoire(item.id!, true), message: t("repertoire.removed") });
  };

  const deleteEvent = async () => {
    if (deletingEvent?.id === undefined) return;
    await performancesService.removeEvent(deletingEvent.id);
    toast.success(t("toast.deleted"));
  };

  if (items === undefined || events === undefined || links === undefined || !ready) return <View style={styles.panel} />;

  return (
    <View style={styles.padded}>
      <Link to="/library" style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft /> {t("item.back")}
      </Link>
      <PageHeader
        title={t("repertoire.title")}
        actions={tab === "performances" && <Button onPress={() => setEventSheet({ open: true, event: null })}><Plus /> {t("performances.new")}</Button>} />

      <Tabs value={tab} onValueChange={value => { setTab(value as Tab); setSearch(""); }}>
      <TabsList aria-label={t("repertoire.title")}>
        {(["repertoire", "performances"] as Tab[]).map((key) => (
          <TabsTrigger
            key={key}
            value={key}>
            {key === "repertoire" ? t("repertoire.tab") : t("performances.tab")}
          </TabsTrigger>
        ))}
      </TabsList>
      <TabsContent value={tab}>

      <FilterPanel search={{ value: search, onChange: setSearch, placeholder: tab === "repertoire" ? t("library.searchTitleComposer") : t("filters.searchEvents") }}
        filters={tab === "repertoire" ? (composer === "all" ? [] : [{ key: "composer", label: `${t("collection.author")}: ${composer}`, onRemove: () => setComposer("all") }]) : [
          ...(eventKind !== "all" ? [{ key: "kind", label: t(`performances.kind.${eventKind}`), onRemove: () => setEventKind("all") }] : []),
          ...(period !== "all" ? [{ key: "period", label: t(period === "upcoming" ? "filters.upcoming" : "performances.past"), onRemove: () => setPeriod("all") }] : []),
        ]} onReset={() => { setSearch(""); setComposer("all"); setEventKind("all"); setPeriod("all"); }} resultCount={tab === "repertoire" ? (items === undefined ? undefined : sortedItems.length) : (events === undefined ? undefined : sortedEvents.length)}>
        {tab === "repertoire" ? <FilterSelect label={t("collection.author")} value={composer} onChange={setComposer} options={[{ value: "all", label: t("collection.allAuthors") }, ...Array.from(new Set((items ?? []).map(i => i.composer).filter((v): v is string => !!v))).sort((a, b) => a.localeCompare(b, lang)).map(value => ({ value, label: value }))]} /> : <>
          <FilterSelect label={t("link.filterByKind")} value={eventKind} onChange={setEventKind} options={[{ value: "all", label: t("common.all") }, ...Array.from(new Set((events ?? []).map(event => event.kind))).map(value => ({ value, label: t(`performances.kind.${value}`) }))]} />
          <FilterSelect label={t("analytics.pdfPeriod")} value={period} onChange={setPeriod} options={[{ value: "all", label: t("common.all") }, { value: "upcoming", label: t("filters.upcoming") }, { value: "past", label: t("performances.past") }]} />
        </>}
      </FilterPanel>

      {tab === "repertoire" && (
        sortedItems.length === 0 && !!items?.length ? <EmptyState title={t("common.noResults")} /> : sortedItems.length === 0 ? (
          <EmptyState icon={BookmarkCheck} title={t("repertoire.emptyTitle")} hint={t("repertoire.emptyBody")} />
        ) : (
          <Rows style={styles.ruled} role="list">
            {sortedItems.map((item) => {
              const ev = evidenceFor(item);
              return (
                <View key={item.id} style={styles.stack} role="listitem">
                  <View style={styles.row2}>
                    <View style={styles.grow}>
                      <Text style={styles.serifDisplay} role="heading" aria-level={2}>{item.title}</Text>
                      {item.composer && <Text style={styles.smallMuted}>{item.composer}</Text>}
                    </View>
                    <DropdownMenu>
                      <DropdownMenuTrigger>
                        <Press style={styles.row3} hitSlop={2} aria-label={`${t("common.more")}: ${item.title}`} textStyle={styles.muted}>
                          <MoreVertical size={18} />
                        </Press>
                      </DropdownMenuTrigger>
                      <DropdownMenuContent align="end">
                        <DropdownMenuItem onPress={() => removeFromRepertoire(item)} textStyle={styles.destructive}>
                          <Trash2 /> {t("repertoire.remove")}
                        </DropdownMenuItem>
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </View>

                  <Button style={shared.start} size="sm" variant="outline" to="/tasks/new" state={{ date: todayKey, prefill: { itemId: item.id, itemTitle: item.title, itemSubjectId: item.subjectId } }}><ListPlus />{t("library.practiceThis")}</Button>

                  <Text style={styles.numericXsMuted}>
                    <EvidenceCoverage evidence={ev} />{ev.toDo.length ? ` · ${t("evidence.programmeToDo", { count: ev.toDo.length })}` : ""}
                  </Text>
                </View>
              );
            })}
          </Rows>
        )
      )}

      {tab === "performances" && (
        sortedEvents.length === 0 && !!events?.length ? <EmptyState title={t("common.noResults")} /> : sortedEvents.length === 0 ? (
          <EmptyState icon={Flag} title={t("performances.emptyTitle")} hint={t("performances.emptyBody")} cta={{ label: t("performances.new"), onPress: () => setEventSheet({ open: true, event: null }) }} />
        ) : (
          <Rows style={styles.ruled} role="list">
            {sortedEvents.map((event) => {
              const pieces = (links ?? []).filter((link) => link.eventId === event.id).flatMap((link) => {
                const item = itemsById.get(link.itemId);
                return item ? [evidenceFor(item)] : [];
              });
              const toDo = pieces.reduce((sum, ev) => sum + ev.toDo.length, 0);
              const daysLeft = Math.round((parseDayKey(event.date).getTime() - parseDayKey(todayKey).getTime()) / 86_400_000);
              return (
                <View key={event.id} style={styles.rowWrap} role="listitem">
                  <View style={[styles.grow, !wide && styles.sizedPhone]}>
                    <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>
                      <TextLink to={`/library/events/${event.id}`}>{event.name}</TextLink>
                    </Text>
                    <Text style={styles.xsMuted}>
                      {t(`performances.kind.${event.kind}`)} · {formatDate(event.date, lang, "medium")}{event.venue ? ` · ${event.venue}` : ""} · {t("performances.pieces", { count: pieces.length })}
                    </Text>
                    <View style={styles.row4}>
                      <Text style={styles.numericXsMuted2}>
                        {daysLeft >= 0 ? t("performances.daysLeft", { days: daysLeft }) : t("performances.past")}
                      </Text>
                      <Text style={styles.numericXs}>{t("evidence.programmeToDo", { count: toDo })}</Text>
                    </View>
                  </View>
                  <Button size="sm" variant="outline" to={`/library/events/${event.id}`}>{t("event.preparation")}</Button>
                  <DropdownMenu>
                    <DropdownMenuTrigger>
                      <Press style={styles.row5} hitSlop={2} aria-label={`${t("common.more")}: ${event.name}`} textStyle={styles.muted}>
                        <MoreVertical size={18} />
                      </Press>
                    </DropdownMenuTrigger>
                    <DropdownMenuContent align="end">
                      <DropdownMenuItem onPress={() => setEventSheet({ open: true, event })}><Pencil /> {t("common.edit")}</DropdownMenuItem>
                      <DropdownMenuItem onPress={() => setDeletingEvent(event)} textStyle={styles.destructive}><Trash2 /> {t("common.delete")}</DropdownMenuItem>
                    </DropdownMenuContent>
                  </DropdownMenu>
                </View>
              );
            })}
          </Rows>
        )
      )}
      </TabsContent>
      </Tabs>

      <PerformanceEventSheet
        open={eventSheet.open}
        onOpenChange={(open) => setEventSheet((current) => ({ ...current, open }))}
        event={eventSheet.event}
        programme={(links ?? []).filter((link) => link.eventId === eventSheet.event?.id).map((link) => link.itemId)} />
      <ConfirmDialog open={deletingEvent !== null} onOpenChange={open => { if (!open) setDeletingEvent(null); }} title={t("event.deleteTitle")} description={t("event.deleteDesc")} onConfirm={deleteEvent} />
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  stack: { paddingVertical: 16, gap: 10 },
  row2: { alignItems: "flex-start", flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  serifDisplay: { fontFamily: fonts.serif, fontSize: 20, lineHeight: 25 },
  smallMuted: { color: colors.mutedForeground, fontStyle: "italic", ...sizes.sm },
  row3: { height: 44, width: 44, marginRight: -6, marginTop: -4, alignItems: "center", justifyContent: "center", borderRadius: radius.full, flexDirection: "row" },
  muted: { color: colors.mutedForeground },
  destructive: { color: colors.destructive },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
  rowWrap: { flexWrap: "wrap", alignItems: "center", paddingVertical: 16, flexDirection: "row", columnGap: 16, rowGap: 8 },
  sizedPhone: { flexBasis: "100%" },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 20, lineHeight: 25 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, marginTop: 2 },
  row4: { marginTop: 8, alignItems: "center", flexDirection: "row", gap: 12 },
  numericXsMuted2: { ...sizes.xs, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, flexShrink: 1 },
  numericXs: { ...sizes.xs, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], flexShrink: 1 },
  row5: { height: 44, width: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.full, flexDirection: "row" },
});
