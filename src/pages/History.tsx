import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { useMemo, useState } from "react";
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
import { rowClass } from "@/components/schedule/EditSection";
import { cn } from "@/lib/utils";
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
import { Div, H2, Span, Ul, Li, Button } from "@/ui/html";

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
    <Div className="pb-24">
      <PageHeader title={t("nav.progress")} actions={<SessionFAB />} />
      <ProgressTabs />

      {/* These tabs regroup the list below and own no panel, so they must not point at one. */}
      <Tabs className="mb-4" value={groupBy} onValueChange={value => { setGroupBy(value as HistoryGrouping); setPage(0); }}>
        <TabsList className="flex h-auto w-full flex-wrap">
          <TabsTrigger value="day" aria-controls={undefined} className="min-h-11 flex-1">{t("history.groupDay")}</TabsTrigger>
          <TabsTrigger value="task" aria-controls={undefined} className="min-h-11 flex-1">{t("history.groupTask")}</TabsTrigger>
          <TabsTrigger value="item" aria-controls={undefined} className="min-h-11 flex-1">{t("history.groupItem")}</TabsTrigger>
          <TabsTrigger value="segment" aria-controls={undefined} className="min-h-11 flex-1">{t("history.groupSegment")}</TabsTrigger>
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
      {sessions === undefined ? (
        <ListSkeleton />
      ) : pageGroups.length === 0 ? (
        <EmptyState icon={SearchX} title={t("history.noSessionsMatch")} />
      ) : (
        <>
        <H2 className="sr-only">{t("nav.history")}</H2>
        <Accordion type="multiple" className="border-b border-border">
          {pageGroups.map((g) => (
            // Keyed by the group itself, so paging or filtering never opens a different group.
            <AccordionItem key={g.key} value={g.key} className="border-b-0 border-t border-border">
              <AccordionTrigger className="min-h-14 py-3 hover:no-underline gap-3">
                <Div className="flex items-start justify-between gap-2 flex-1 min-w-0 text-left">
                  <Div className="min-w-0 flex-1">
                    <Div className="font-serif text-xl leading-snug wrap-break-word flex items-center gap-2 flex-wrap">
                      {(groupBy === "task" && titles.get(g.sessions[0].taskId)) || g.label}
                      {g.subjectIds.map((sid) => {
                        const subj = subjectMap.get(sid);
                        return (
                          <Span
                            key={sid}
                            role="img"
                            aria-label={subj?.name}
                            className="h-2 w-2 rounded-full shrink-0 inline-block"
                            style={{ backgroundColor: subjectColorCss(subj?.color, subj?.type, subj?.customColor) }}
                            title={subj?.name}
                          />
                        );
                      })}
                    </Div>
                    {g.sub && <Div className="text-xs text-muted-foreground wrap-break-word">{g.sub}</Div>}
                  </Div>
                  <Span className="font-numeric text-xs text-muted-foreground shrink-0 mt-1.5">
                    {t("history.sessions", { count: g.sessions.length })}
                  </Span>
                </Div>
              </AccordionTrigger>
              <AccordionContent className="pb-2">
                <Ul>
                  {(expanded.has(g.key) ? g.sessions : g.sessions.slice(0, 6)).map((s) => {
                    const subj = s.subjectId != null ? subjectMap.get(s.subjectId) : undefined;
                    return (
                      <Li key={s.id}>
                        <Link
                          to={`/sessions/${s.id}`}
                          className={cn(rowClass, "min-h-12 gap-2 py-2 text-muted-foreground")}
                        >
                          <Span
                            className="h-2 w-2 rounded-full shrink-0 mt-1.5"
                            style={{ backgroundColor: subjectColorCss(subj?.color, subj?.type, subj?.customColor) }}
                          />
                          <Div className="flex flex-col gap-0.5 flex-1 min-w-0">
                            <Span className="text-sm wrap-break-word text-foreground">{groupBy === "day" ? titles.get(s.taskId) ?? s.snapshot?.taskTitle : formatDate(s.date, lang)}</Span>
                            {sessionLabel(s.marks) && <Span className="text-xs tabular-nums">{sessionLabel(s.marks)}</Span>}
                          </Div>
                          <ChevronRight aria-hidden className="h-4 w-4 shrink-0" />
                        </Link>
                      </Li>
                    );
                  })}
                  {g.sessions.length > 6 && !expanded.has(g.key) && (
                    <Li>
                      <Button type="button" onClick={() => setExpanded((all) => new Set(all).add(g.key))} className="min-h-11 border-t border-border w-full text-left text-xs font-medium text-primary hover:underline underline-offset-4">
                        {t("history.more", { count: g.sessions.length - 6 })}
                      </Button>
                    </Li>
                  )}
                </Ul>
              </AccordionContent>
            </AccordionItem>
          ))}
        </Accordion>
        </>
      )}

      <Pager page={page} totalPages={totalPages} onChange={setPage} />

    </Div>
  );
}
