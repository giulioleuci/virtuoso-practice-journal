import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { useCallback, useMemo, useState } from "react";
import { planSegmentIds } from "@/domain/logic/plan";
import { useAllCollections, useLibrary, useSegments, useAllTasks, useSessionsInRange } from "@/presentation/hooks/useEntities";
import { Link, useSearchParams } from "react-router-dom";

import type { LibraryKind } from "@/domain/entities/common";
import type { Session } from "@/domain/entities/session";
import { subjectColorCss } from "@/lib/subjectColors";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";


import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";

import { ChevronRight, SearchX } from "lucide-react";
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
import { usePagination } from "@/hooks/usePagination";
import { useOnChange } from "@/hooks/useOnChange";

type GroupKey = "task" | "day" | "item" | "segment";
type SortDir = "newest" | "oldest";
const PAGE_SIZE = 15;
const KINDS: ("all" | LibraryKind)[] = ["all", "piece", "study", "technique", "exercise", "theory"];

export default function History() {
  const { t, lang } = useI18n();
  const [groupBy, setGroupBy] = useState<GroupKey>("day");
  const [sortDir, setSortDir] = useState<SortDir>("newest");
  const [subjectFilter, setSubjectFilter] = useState<string>("all");
  const [kindFilter, setKindFilter] = useState<"all" | LibraryKind>("all");
  const [searchParams, setSearchParams] = useSearchParams();
  const [from, setFrom] = useState(searchParams.get("from") ?? "");
  const [to, setTo] = useState(searchParams.get("to") ?? "");
  // Groups showing all their sessions instead of the first six.
  const [expanded, setExpanded] = useState<Set<string>>(new Set());

  // Scope session reads by date range when set — avoids loading the entire table
  const sessions = useSessionsInRange(from || undefined, to || undefined);
  const tasks = useAllTasks();
  const items = useLibrary();
  const segments = useSegments();
  const { subjects, subjectMap } = useSubjectIndex();
  const collections = useAllCollections();

  const taskById = useMemo(() => new Map((tasks ?? []).map((task) => [task.id, task])), [tasks]);
  const itemById = useMemo(() => new Map((items ?? []).map((i) => [i.id, i])), [items]);
  const segById = useMemo(() => new Map((segments ?? []).map((s) => [s.id, s])), [segments]);
  const collectionById = useMemo(() => new Map((collections ?? []).map((c) => [c.id, c])), [collections]);

  const taskOf = useCallback((s: Session) => (s.taskId === undefined ? undefined : taskById.get(s.taskId)), [taskById]);
  const sessionSortKey = (s: Session) => `${s.date}|${String(s.createdAt).padStart(16, "0")}`;

  const filteredSessions = useMemo(() => {
    return (sessions ?? []).filter((s) => {
      if (from && s.date < from) return false;
      if (to && s.date > to) return false;
      if (subjectFilter !== "all" && s.subjectId !== Number(subjectFilter)) return false;
      if (kindFilter !== "all") {
        const it = s.itemId ? itemById.get(s.itemId) : undefined;
        if (it?.kind !== kindFilter) return false;
      }
      return true;
    });
  }, [sessions, from, to, subjectFilter, kindFilter, itemById]);

  const groups = useMemo(() => {
    const map = new Map<string, { key: string; sortKey: string; label: string; sub?: string; sessions: Session[]; subjectIds: number[] }>();
    for (const s of filteredSessions) {
      const task = taskOf(s);
      const item = s.itemId ? itemById.get(s.itemId) : undefined;
      const collection = s.collectionId ? collectionById.get(s.collectionId) : undefined;
      const segIds = planSegmentIds(s.marks);
      // A deleted material is no longer among the active items: its snapshot keeps the name.
      const itemTitle = item?.title ?? s.snapshot?.itemTitle;
      const place = (key: string, label: string, sub?: string) => {
        let g = map.get(key);
        if (!g) {
          g = { key, sortKey: "", label, sub, sessions: [], subjectIds: [] };
          map.set(key, g);
        }
        // A subtitle names the material only while every session of the group shares it.
        else if (g.sub !== sub) g.sub = undefined;
        g.sessions.push(s);
        if (s.subjectId != null && !g.subjectIds.includes(s.subjectId)) g.subjectIds.push(s.subjectId);
      };
      switch (groupBy) {
        case "task":
          place(`t:${s.taskId ?? `s${s.id}`}`, task?.title ?? s.snapshot?.taskTitle ?? t("history.untitled"), itemTitle ?? collection?.name);
          break;
        case "day":
          place(`d:${s.date}`, formatDate(s.date, lang, "weekdayMedium"));
          break;
        case "item":
          if (collection) place(`c:${collection.id}`, collection.name, t("history.collection"));
          else place(`i:${s.itemId ?? "none"}`, itemTitle ?? t("history.noItem"));
          break;
        case "segment":
          // A session counts under every section it marked, as on the section's own page.
          if (!segIds.length) place("s:none", t("history.noSegment"), itemTitle ?? collection?.name);
          for (const id of segIds) place(`s:${id}`, s.snapshot?.segments?.find((segment) => segment.id === String(id))?.label ?? segById.get(id)?.label ?? t("history.noSegment"), itemTitle ?? collection?.name);
          break;
      }
    }
    const cmp = (a: string, b: string) => sortDir === "newest" ? b.localeCompare(a) : a.localeCompare(b);
    for (const g of map.values()) {
      g.sessions.sort((a, b) => cmp(sessionSortKey(a), sessionSortKey(b)));
      g.sortKey = sessionSortKey(g.sessions[sortDir === "newest" ? 0 : g.sessions.length - 1]);
    }
    return Array.from(map.values()).sort((a, b) => cmp(a.sortKey, b.sortKey));
  }, [filteredSessions, taskOf, itemById, segById, collectionById, groupBy, sortDir, lang, t]);

  const { page, setPage, totalPages, pageItems: pageGroups } = usePagination(groups, PAGE_SIZE);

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
    <div className="pb-24">
      <PageHeader title={t("nav.progress")} actions={<SessionFAB />} />
      <ProgressTabs />

      {/* These tabs regroup the list below and own no panel, so they must not point at one. */}
      <Tabs className="mb-4" value={groupBy} onValueChange={value => { setGroupBy(value as GroupKey); setPage(0); }}>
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
      ]} onReset={resetFilters} resultCount={sessions === undefined ? undefined : filteredSessions.length}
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
        <h2 className="sr-only">{t("nav.history")}</h2>
        <Accordion type="multiple" className="border-b border-border">
          {pageGroups.map((g) => (
            // Keyed by the group itself, so paging or filtering never opens a different group.
            <AccordionItem key={g.key} value={g.key} className="border-b-0 border-t border-border">
              <AccordionTrigger className="min-h-14 py-3 hover:no-underline gap-3">
                <div className="flex items-start justify-between gap-2 flex-1 min-w-0 text-left">
                  <div className="min-w-0 flex-1">
                    <div className="font-serif text-xl leading-snug wrap-break-word flex items-center gap-2 flex-wrap">
                      {g.label}
                      {g.subjectIds.map((sid) => {
                        const subj = subjectMap.get(sid);
                        return (
                          <span
                            key={sid}
                            role="img"
                            aria-label={subj?.name}
                            className="h-2 w-2 rounded-full shrink-0 inline-block"
                            style={{ backgroundColor: subjectColorCss(subj?.color, subj?.type, subj?.customColor) }}
                            title={subj?.name}
                          />
                        );
                      })}
                    </div>
                    {g.sub && <div className="text-xs text-muted-foreground wrap-break-word">{g.sub}</div>}
                  </div>
                  <span className="font-numeric text-xs text-muted-foreground shrink-0 mt-1.5">
                    {t("history.sessions", { count: g.sessions.length })}
                  </span>
                </div>
              </AccordionTrigger>
              <AccordionContent className="pb-2">
                <ul>
                  {(expanded.has(g.key) ? g.sessions : g.sessions.slice(0, 6)).map((s) => {
                    const task = taskOf(s);
                    const subj = s.subjectId != null ? subjectMap.get(s.subjectId) : undefined;
                    return (
                      <li key={s.id}>
                        <Link
                          to={`/sessions/${s.id}`}
                          className={cn(rowClass, "min-h-12 gap-2 py-2 text-muted-foreground")}
                        >
                          <span
                            className="h-2 w-2 rounded-full shrink-0 mt-1.5"
                            style={{ backgroundColor: subjectColorCss(subj?.color, subj?.type, subj?.customColor) }}
                          />
                          <div className="flex flex-col gap-0.5 flex-1 min-w-0">
                            <span className="text-sm wrap-break-word text-foreground">{groupBy === "day" ? task?.title ?? s.snapshot?.taskTitle : formatDate(s.date, lang)}</span>
                            {sessionLabel(s.marks) && <span className="text-xs tabular-nums">{sessionLabel(s.marks)}</span>}
                          </div>
                          <ChevronRight aria-hidden className="h-4 w-4 shrink-0" />
                        </Link>
                      </li>
                    );
                  })}
                  {g.sessions.length > 6 && !expanded.has(g.key) && (
                    <li>
                      <button type="button" onClick={() => setExpanded((all) => new Set(all).add(g.key))} className="min-h-11 border-t border-border w-full text-left text-xs font-medium text-primary hover:underline underline-offset-4">
                        {t("history.more", { count: g.sessions.length - 6 })}
                      </button>
                    </li>
                  )}
                </ul>
              </AccordionContent>
            </AccordionItem>
          ))}
        </Accordion>
        </>
      )}

      <Pager page={page} totalPages={totalPages} onChange={setPage} />

    </div>
  );
}
