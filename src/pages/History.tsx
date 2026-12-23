import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useAllCollections, useLibrary, useSegments, useSessionCount, useSessionDays, useSessionsInRange, useTasksByIds } from "@/presentation/hooks/useEntities";
import { useLastLoaded } from "@/hooks/useLastLoaded";
import { Link, useSearchParams } from "@/ui/router";

import type { LibraryKind } from "@/domain/entities/common";
import { subjectColorCss } from "@/lib/subjectColors";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { groupSessions, type HistoryGrouping, type SortDirection } from "@/lib/domain/historyGroups";

import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";

import { ChevronRight, SearchX } from "@/ui/icons";
import { Accordion, AccordionItem, AccordionTrigger, AccordionContent } from "@/components/ui/accordion";


import { PageHeader } from "@/components/shared/PageHeader";
import { FilterPanel, FilterDateRange, FilterSelect } from "@/components/shared/FilterPanel";
import { ProgressTabs } from "@/components/shared/ProgressTabs";
import { SessionFAB } from "@/components/diary/SessionFAB";
import { ListSkeleton } from "@/components/shared/Loading";
import { EmptyState } from "@/components/shared/EmptyState";
import { Pager } from "@/components/shared/Pager";

import { sessionLabel } from "@/lib/format";
import { useOnChange } from "@/hooks/useOnChange";
import { Press, Text } from "@/ui/elements";
import { colors, fonts, radius, shared, sizes } from "@/ui/theme";

const PAGE_SIZE = 15;
const KINDS: ("all" | LibraryKind)[] = ["all", "piece", "study", "technique", "exercise", "theory"];

export default function History() {
  const { t, lang } = useI18n();
  const [groupBy, setGroupBy] = useState<HistoryGrouping>("day");
  const [sortDir, setSortDir] = useState<SortDirection>("newest");
  const [subjectFilter, setSubjectFilter] = useState<string>("all");
  const [kindFilter, setKindFilter] = useState<"all" | LibraryKind>("all");
  const [searchParams, setSearchParams] = useSearchParams();
  const [from, setFrom] = useState(searchParams.get("from") ?? "");
  const [to, setTo] = useState(searchParams.get("to") ?? "");
  // Groups showing all their sessions instead of the first six.
  const [expanded, setExpanded] = useState<Set<string>>(new Set());

  const [requestedPage, setPage] = useState(0);
  // By day and unfiltered, a page is known from the days alone: only its sessions are read, not the whole history.
  const byDay = groupBy === "day" && subjectFilter === "all" && kindFilter === "all";
  const days = useSessionDays(from || undefined, to || undefined);
  const dayCount = useSessionCount(from || undefined, to || undefined);
  const dayPages = Math.max(1, Math.ceil((days?.length ?? 0) / PAGE_SIZE));
  const dayPage = Math.min(requestedPage, dayPages - 1);
  const pageDays = useMemo(() => (sortDir === "newest" ? (days ?? []).toReversed() : days ?? []).slice(dayPage * PAGE_SIZE, (dayPage + 1) * PAGE_SIZE).map((day) => day.date).sort(), [days, sortDir, dayPage]);
  // No day to show, or none known yet: "0" matches nothing, where no range would read every session.
  const read = useSessionsInRange(byDay ? pageDays[0] ?? "0" : from || undefined, byDay ? pageDays.at(-1) ?? "0" : to || undefined);
  const sessions = useLastLoaded(byDay && !days ? undefined : read);
  const items = useLibrary();
  const segments = useSegments();
  const { subjects, subjectMap } = useSubjectIndex();
  const collections = useAllCollections();

  const names = useMemo(() => ({
    items: new Map((items ?? []).map((item) => [item.id, item])),
    segments: new Map((segments ?? []).map((segment) => [segment.id, segment])),
    collections: new Map((collections ?? []).map((collection) => [collection.id, collection])),
  }), [items, segments, collections]);

  const filteredSessions = useMemo(() => (sessions ?? []).filter((s) =>
    (subjectFilter === "all" || s.subjectId === Number(subjectFilter)) &&
    (kindFilter === "all" || (s.itemId ? names.items.get(s.itemId)?.kind : undefined) === kindFilter)), [sessions, subjectFilter, kindFilter, names]);

  const groups = useMemo(() => groupSessions(filteredSessions, groupBy, sortDir, names, t, lang), [filteredSessions, groupBy, sortDir, names, t, lang]);

  const totalPages = byDay ? dayPages : Math.max(1, Math.ceil(groups.length / PAGE_SIZE));
  const page = Math.min(requestedPage, totalPages - 1);
  const pageGroups = byDay ? groups : groups.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE);
  // A renamed task shows its current title; only the titles on screen are looked up.
  const shownTasks = useTasksByIds(groupBy === "day" ? pageGroups.flatMap((g) => g.sessions.flatMap((s) => s.taskId ?? [])) : groupBy === "task" ? pageGroups.flatMap((g) => g.sessions[0].taskId ?? []) : []);
  const titles = useMemo(() => new Map((shownTasks ?? []).map((task) => [task.id, task.title])), [shownTasks]);

  useOnChange([searchParams], () => {
    setFrom(searchParams.get("from") ?? "");
    setTo(searchParams.get("to") ?? "");
    setPage(0);
  });

  const changeDate = (field: "from" | "to", value: string) => {
    if (field === "from") setFrom(value); else setTo(value);
    setPage(0);
    setSearchParams(params => { const next = new URLSearchParams(params); if (value) next.set(field, value); else next.delete(field); return next; });
  };
  const resetFilters = () => {
    setFrom(""); setTo(""); setSubjectFilter("all"); setKindFilter("all"); setPage(0);
    setSearchParams(params => { const next = new URLSearchParams(params); next.delete("from"); next.delete("to"); return next; });
  };

  return (
    <View style={styles.padded}>
      <PageHeader title={t("nav.progress")} actions={<SessionFAB />} />
      <ProgressTabs />

      {/* These tabs regroup the list below and own no panel, so they must not point at one. */}
      <Tabs value={groupBy} onValueChange={value => { setGroupBy(value as HistoryGrouping); setPage(0); }} style={styles.spaced}>
        <TabsList boxed style={styles.rowWrap}>
          <TabsTrigger boxed value="day" style={styles.grow}>{t("history.groupDay")}</TabsTrigger>
          <TabsTrigger boxed value="task" style={styles.grow}>{t("history.groupTask")}</TabsTrigger>
          <TabsTrigger boxed value="item" style={styles.grow}>{t("history.groupItem")}</TabsTrigger>
          <TabsTrigger boxed value="segment" style={styles.grow}>{t("history.groupSegment")}</TabsTrigger>
        </TabsList>
      </Tabs>
      <FilterPanel filters={[
        ...(subjectFilter !== "all" ? [{ key: "subject", label: `${t("common.subject")}: ${subjectMap.get(Number(subjectFilter))?.name ?? subjectFilter}`, onRemove: () => { setSubjectFilter("all"); setPage(0); } }] : []),
        ...(kindFilter !== "all" ? [{ key: "kind", label: t(`library.kind.${kindFilter}`), onRemove: () => { setKindFilter("all"); setPage(0); } }] : []),
        ...(from ? [{ key: "from", label: `${t("common.from")}: ${formatDate(from, lang)}`, onRemove: () => changeDate("from", "") }] : []),
        ...(to ? [{ key: "to", label: `${t("common.to")}: ${formatDate(to, lang)}`, onRemove: () => changeDate("to", "") }] : []),
      ]} onReset={resetFilters} resultCount={byDay ? dayCount : sessions === undefined ? undefined : filteredSessions.length}
        sorting={<FilterSelect label={t("link.sortBy")} value={sortDir} onChange={value => { setSortDir(value); setPage(0); }} options={[{ value: "newest", label: t("history.newestFirst") }, { value: "oldest", label: t("history.oldestFirst") }]} />}>
        <FilterSelect label={t("common.subject")} value={subjectFilter} onChange={value => { setSubjectFilter(value); setPage(0); }} options={[{ value: "all", label: t("history.allSubjects") }, ...(subjects ?? []).map(s => ({ value: String(s.id), label: s.name }))]} />
        <FilterSelect label={t("link.filterByKind")} value={kindFilter} onChange={value => { setKindFilter(value); setPage(0); }} options={KINDS.map(k => ({ value: k, label: k === "all" ? t("history.allKinds") : t(`library.kind.${k}`) }))} />
        <FilterDateRange from={from} to={to} onFromChange={value => changeDate("from", value)} onToChange={value => changeDate("to", value)} />
      </FilterPanel>
      {sessions === undefined ? (<ListSkeleton />) : pageGroups.length === 0 ? (<EmptyState icon={SearchX} title={t("history.noSessionsMatch")} />) : (<>
        <Text style={shared.srOnly} role="heading" aria-level={2}>{t("nav.history")}</Text>
        <Accordion style={styles.bordered}>
          {pageGroups.map((g) => (
            // Keyed by the group itself, so paging or filtering never opens a different group.
            <AccordionItem key={g.key} value={g.key} style={styles.ruled}>
              <AccordionTrigger style={styles.stack}>
                <View style={styles.rowBetween}>
                  <View style={styles.grow2}>
                    <View style={styles.rowWrap2}>
                      <Text style={styles.serifDisplay}>{(groupBy === "task" && titles.get(g.sessions[0].taskId)) || g.label}</Text>
                      {g.subjectIds.map((sid) => {
                        const subj = subjectMap.get(sid);
                        return (
                          <View
                            key={sid}
                            role="img"
                            aria-label={subj?.name}
                            style={[styles.box, { backgroundColor: subjectColorCss(subj?.color, subj?.type, subj?.customColor) }]} />
                        );
                      })}
                    </View>
                    {g.sub && <Text style={styles.xsMuted}>{g.sub}</Text>}
                  </View>
                  <Text style={styles.numericXsMuted}>
                    {t("history.sessions", { count: g.sessions.length })}
                  </Text>
                </View>
              </AccordionTrigger>
              <AccordionContent style={styles.padded2}>
                <View role="list">
                  {(expanded.has(g.key) ? g.sessions : g.sessions.slice(0, 6)).map((s) => {
                    const subj = s.subjectId != null ? subjectMap.get(s.subjectId) : undefined;
                    return (
                      <View key={s.id} role="listitem">
                        <Link
                          to={`/sessions/${s.id}`}
                          style={styles.ruledRow} textStyle={styles.muted}>
                          <View
                            style={[styles.box2, { backgroundColor: subjectColorCss(subj?.color, subj?.type, subj?.customColor) }]} />
                          <View style={styles.stack2}>
                            <Text style={styles.smallForeground}>{groupBy === "day" ? titles.get(s.taskId) ?? s.snapshot?.taskTitle : formatDate(s.date, lang)}</Text>
                            {sessionLabel(s.marks) && <Text style={styles.numericXs}>{sessionLabel(s.marks)}</Text>}
                          </View>
                          <ChevronRight />
                        </Link>
                      </View>
                    );
                  })}
                  {g.sessions.length > 6 && !expanded.has(g.key) && (<View role="listitem">
                      <Press onPress={() => setExpanded((all) => new Set(all).add(g.key))} style={styles.ruled2} textStyle={styles.xsMediumPrimary}>
                        {t("history.more", { count: g.sessions.length - 6 })}
                      </Press>
                    </View>)}
                </View>
              </AccordionContent>
            </AccordionItem>
          ))}
        </Accordion>
        </>)}

      <Pager page={page} totalPages={totalPages} onChange={setPage} />

    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  spaced: { marginBottom: 16 },
  rowWrap: { width: "100%", height: "auto", flexWrap: "wrap", flexDirection: "row" },
  grow: { minHeight: 44, flex: 1 },
  bordered: { borderBottomWidth: 1, borderColor: colors.border },
  ruled: { borderBottomWidth: 0, borderTopWidth: 1, borderColor: colors.border },
  stack: { minHeight: 56, paddingVertical: 12, gap: 12 },
  rowBetween: { alignItems: "flex-start", justifyContent: "space-between", flex: 1, flexDirection: "row", gap: 8 },
  grow2: { flex: 1 },
  rowWrap2: { alignItems: "center", flexWrap: "wrap", flexDirection: "row", gap: 8 },
  serifDisplay: { textAlign: "left", fontFamily: fonts.serif, fontSize: 20, lineHeight: 27.5, flexShrink: 1 },
  box: { height: 8, width: 8, borderRadius: radius.full },
  xsMuted: { textAlign: "left", fontFamily: fonts.serif, color: colors.mutedForeground, ...sizes.xs },
  numericXsMuted: { textAlign: "left", fontFamily: fonts.numeric, color: colors.mutedForeground, ...sizes.xs, marginTop: 6 },
  padded2: { paddingBottom: 8 },
  ruledRow: { width: "100%", alignItems: "center", borderTopWidth: 1, borderColor: colors.border, minHeight: 48, paddingVertical: 8, flexDirection: "row", gap: 8 },
  muted: { textAlign: "left", color: colors.mutedForeground },
  box2: { height: 8, width: 8, borderRadius: radius.full, marginTop: 6 },
  stack2: { flex: 1, gap: 2 },
  smallForeground: { color: colors.foreground, ...sizes.sm },
  numericXs: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs },
  ruled2: { minHeight: 44, borderTopWidth: 1, borderColor: colors.border, width: "100%" },
  xsMediumPrimary: { textAlign: "left", fontWeight: "500", color: colors.primary, ...sizes.xs },
});
