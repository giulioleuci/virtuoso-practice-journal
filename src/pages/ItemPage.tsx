import { useMemo, useState } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "@/ui/router";
import { ChevronLeft, History, Pencil, ListPlus } from "@/ui/icons";
import type { Session } from "@/domain/entities/session";
import { meanConfidence, topBpm } from "@/domain/logic/sessionMetrics";
import { sessionLabel, tempoLabel } from "@/lib/format";
import { formatDate, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useAllCollections, useCollectionLinksByItem, useItem, useSegmentsByItem, useTechniques } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger, underlineTab, underlineTabList } from "@/components/ui/tabs";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { ItemAnalysis } from "@/components/library/ItemAnalysis";
import { ItemQuestions } from "@/components/library/ItemHelpSheet";
import { NewLibraryItemSheet } from "@/components/library/NewLibraryItemSheet";
import { BpmTimelineChart } from "@/components/library/BpmTimelineChart";
import { Div, Ul, Li, Span, Section, Dl, Dt, Dd, Button as HtmlButton, Aside, H3, P } from "@/ui/html";

const TABS = ["overview", "segments", "sessions", "analysis", "questions"] as const;
type Tab = (typeof TABS)[number];

/** One library item: overview, sections, sessions, analysis and teacher questions on a single page. */
export default function ItemPage() {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const { id } = useParams();
  const itemId = Number(id);
  const [params, setParams] = useSearchParams();
  const tab: Tab = TABS.find((x) => x === params.get("tab")) ?? "overview";

  const item = useItem(itemId);
  const segments = useSegmentsByItem(itemId) ?? [];
  const techniques = useTechniques();
  const collections = useAllCollections();
  const links = useCollectionLinksByItem(itemId);
  const sessions = usePresentationRead("sessions.segmentHistory", [itemId]);
  const help = usePresentationRead("helpRequests.item", [itemId]);

  const [editOpen, setEditOpen] = useState(false);

  const sorted = useMemo(() => (sessions ?? []).toSorted((a, b) => b.date.localeCompare(a.date)), [sessions]);
  const last = sorted[0];
  const lastTempo = sorted.find(s => s.marks.some(m => m.bpm))?.marks;

  if (item === undefined || sessions === undefined) return <Div className="paper-skeleton h-40 w-full" />;
  if (!item || item.deletedAt) return <EmptyState title={t("item.notFound")} cta={{ label: t("item.back"), icon: ChevronLeft, onClick: () => navigate("/library") }} />;

  const openQuestions = (help ?? []).filter((h) => !h.resolved).length;
  const itemCollections = (links ?? []).map((l) => collections?.find((c) => c.id === l.collectionId)).filter((c) => !!c);
  const techNames = (item.techniqueIds ?? []).map((tid) => techniques?.find((x) => x.id === tid)?.name).filter(Boolean) as string[];
  const study = (segmentIds?: number[]) =>
    navigate("/tasks/new", { state: { date: today(), prefill: { itemId: item.id, itemTitle: item.title, itemSubjectId: item.subjectId, segmentIds } } });
  const setTab = (next: Tab) => setParams(next === "overview" ? {} : { tab: next }, { replace: true });
  const isTheory = item.kind === "theory";

  const sessionRows = (list: Session[]) => (
    <Ul className="divide-y divide-border border-t border-border">
      {list.map((s) => (
        <Li key={s.id}>
          <Link to={`/sessions/${s.id}`} className="flex w-full items-start gap-3 py-3 text-left hover:bg-secondary/30">
            <Span className="w-10 shrink-0 text-center font-serif text-xl leading-none tabular-nums">{meanConfidence(s.marks)?.toFixed(1).replace(/\.0$/, "") ?? "—"}</Span>
            <Span className="min-w-0 flex-1">
              <Span className="flex flex-wrap items-center justify-between gap-x-3 text-sm font-medium">
                {formatDate(s.date, lang, "weekdayShort")}
                <Span className="flex gap-3 text-xs font-normal tabular-nums text-muted-foreground">
                  {sessionLabel(s.marks)}
                </Span>
              </Span>
              {s.notes && <Span className="line-clamp-2 text-xs text-muted-foreground">{s.notes}</Span>}
            </Span>
          </Link>
        </Li>
      ))}
    </Ul>
  );

  const studyBtn = <Button onClick={() => study()}><ListPlus />{t("library.practiceThis")}</Button>;

  return (
    <Div className="pb-24">
      <Div className="[&_h1]:max-w-[260px]">
        <Div className="mb-5 flex flex-wrap items-center justify-between gap-3 border-b border-border pb-4">
          <Link to={`/library`} className="inline-flex min-h-11 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
            <ChevronLeft className="h-4 w-4" />{t("item.back")}
          </Link>
          <Button variant="outline" onClick={() => setEditOpen(true)}><Pencil />{t("common.edit")}</Button>
        </Div>
        <PageHeader title={item.title} />
      </Div>

      <Tabs value={tab} onValueChange={value => setTab(value as Tab)}>
      <TabsList aria-label={item.title} className={underlineTabList}>
        {TABS.map((id2) => {
          const count = id2 === "segments" ? segments.length : id2 === "sessions" ? sorted.length : id2 === "questions" ? openQuestions : 0;
          return (
            <TabsTrigger key={id2} value={id2}
              className={underlineTab}>
              {t(`item.tab.${id2}`)}{count > 0 && <Span className="font-numeric text-xs tabular-nums">{count}</Span>}
            </TabsTrigger>
          );
        })}
      </TabsList>
      <TabsContent value={tab}>

      {tab === "overview" && (
        <Div className="grid gap-6 min-[901px]:grid-cols-[minmax(0,1fr)_260px] min-[1151px]:grid-cols-[minmax(0,1fr)_340px] min-[1151px]:gap-8">
          <Div className="min-w-0 space-y-8">
            <Section>
              <SectionHeader title={t("item.studyTitle")} action={studyBtn} />
              <Dl className="grid grid-cols-2 gap-x-6 gap-y-3 min-[700px]:flex min-[700px]:flex-wrap min-[700px]:gap-x-10">
                <Div><Dt className="text-xs text-muted-foreground">{t("item.sessionsStat")}</Dt><Dd className="font-numeric text-xl tabular-nums">{sorted.length}</Dd></Div>
                {!isTheory && <Div><Dt className="text-xs text-muted-foreground">{t("item.lastTempo")}</Dt><Dd className="font-numeric text-xl tabular-nums">{lastTempo ? sessionLabel(lastTempo.map(mark => ({ ...mark, confidence: undefined }))) : "—"}</Dd></Div>}
                {!isTheory && !!item.targetBpm && <Div><Dt className="text-xs text-muted-foreground">{t("library.targetTempo")}</Dt><Dd className="font-numeric text-xl tabular-nums">{tempoLabel(item.noteVal, item.targetBpm)}</Dd></Div>}
                <Div><Dt className="text-xs text-muted-foreground">{t("item.lastSession")}</Dt><Dd className="font-numeric text-xl tabular-nums">{last ? formatDate(last.date, lang, "dayMonth") : "—"}</Dd></Div>
              </Dl>
            </Section>

            {!isTheory && sorted.some((s) => topBpm(s.marks)) && (
              <Section>
                <SectionHeader title={t("item.tempoTrend")} action={<HtmlButton type="button" onClick={() => setTab("analysis")} className="min-h-11 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">{t("item.fullAnalysis")}</HtmlButton>} />
                <BpmTimelineChart sessions={sorted} targetBpm={item.targetBpm} targetNoteVal={item.noteVal} />
              </Section>
            )}

            <Section>
              <SectionHeader title={t("item.recentSessions")} action={<HtmlButton type="button" onClick={() => setTab("sessions")} className="min-h-11 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">{t("item.allSessions")}</HtmlButton>} />
              {sorted.length ? sessionRows(sorted.slice(0, 3)) : <EmptyState title={t("item.noSessions")} hint={t("item.noSessionsHint")} />}
            </Section>
          </Div>

          <Aside className="min-w-0 space-y-6 wrap-anywhere">
            <Section>
              <H3 className="mb-2 text-sm font-semibold">{t("item.context")}</H3>
              <P className="text-xs text-muted-foreground">{t("item.collections")}</P>
              <P className="mb-3 text-sm">
                {itemCollections.length ? itemCollections.map((c) => <Link key={c!.id} to={`/library/collections/${c!.id}`} className="mr-3 inline-block font-medium text-primary hover:underline underline-offset-4">{c!.name}</Link>) : t("item.noCollection")}
              </P>
              <P className="text-xs text-muted-foreground">{t("item.techniques")}</P>
              <P className="mb-3 text-sm">{techNames.length ? techNames.join(", ") : t("item.noTechniques")}</P>
              {item.notes && <><P className="text-xs text-muted-foreground">{t("library.stableNotes")}</P><P className="whitespace-pre-line wrap-break-word text-sm">{item.notes}</P></>}

            </Section>
          </Aside>
        </Div>
      )}

      {tab === "segments" && (
        <Section>
          <SectionHeader title={t("item.segmentsTitle")} action={<Button variant="outline" onClick={() => setEditOpen(true)}><Pencil />{t("item.manageSegments")}</Button>} />
          {segments.length === 0 ? (
            <EmptyState title={t("item.noSegments")} hint={t("item.noSegmentsHint")} cta={{ label: t("item.manageSegments"), icon: Pencil, onClick: () => setEditOpen(true) }} />
          ) : (
            <Ul className="divide-y divide-border border-t border-border">
              {segments.map((s) => (
                <Li key={s.id} className="flex items-center gap-1 py-4">
                  <Div className="mr-2 min-w-0 flex-1">
                    <H3 className="text-base font-medium wrap-anywhere">{s.label}</H3>
                    {s.barStart !== undefined && <P className="text-xs text-muted-foreground">{t("segments.bars", { start: s.barStart, end: s.barEnd! })}</P>}
                    <Div className="mt-1 flex flex-wrap gap-x-3 text-xs tabular-nums text-muted-foreground wrap-anywhere">
                      {(s.targetBpm ?? item.targetBpm) && <Span>{tempoLabel(s.targetBpm !== undefined ? s.noteVal : item.noteVal, (s.targetBpm ?? item.targetBpm)!)} · {t(s.targetBpm !== undefined ? "segments.specific" : "segments.inherited")}</Span>}
                      {s.notes && <Span>{s.notes}</Span>}
                      {s.layers.map((l) => <Span key={l}>{l}</Span>)}
                      {(s.techniqueIds ?? []).map((tid) => <Span key={tid}>{techniques?.find((x) => x.id === tid)?.name}</Span>)}
                    </Div>
                  </Div>
                  <Button asChild size="icon" variant="ghost" className="h-11 w-11 shrink-0"><Link to={`/library/item/${itemId}/segment/${s.id}`} aria-label={`${t("item.segmentHistory")}: ${s.label}`} title={t("item.segmentHistory")}><History /></Link></Button>
                  <Button size="icon" variant="outline" className="h-11 w-11 shrink-0" onClick={() => study([s.id])} aria-label={`${t("library.practiceThis")}: ${s.label}`} title={t("library.practiceThis")}><ListPlus /></Button>
                </Li>
              ))}
            </Ul>
          )}
        </Section>
      )}

      {tab === "sessions" && (
        <Section>
          <SectionHeader title={t("item.pathTitle")} action={studyBtn} />
          {sorted.length ? sessionRows(sorted) : <EmptyState title={t("item.noSessions")} hint={t("item.noSessionsHint")} cta={{ label: t("library.practiceThis"), icon: ListPlus, onClick: () => study() }} />}
        </Section>
      )}

      {tab === "analysis" && <ItemAnalysis itemId={itemId} />}
      {tab === "questions" && <ItemQuestions itemId={itemId} />}
      </TabsContent>
      </Tabs>

      <NewLibraryItemSheet open={editOpen} onOpenChange={setEditOpen} kind={item.kind} item={item} />
    </Div>
  );
}
