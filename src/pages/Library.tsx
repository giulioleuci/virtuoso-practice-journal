import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { useMemo, useState } from "react";
import { Link, useNavigate } from "@/ui/router";
import { LIBRARY_QUOTES, pickQuote } from "@/lib/quotes";
import type { LibraryKind } from "@/domain/entities/common";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { LIBRARY_KINDS } from "@/lib/constants";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { today } from "@/lib/date";
import { SearchX, Plus, Pencil, Trash2, MessageCircleQuestion, MoreVertical, FolderOpen, Flag, Layers, LineChart, ListPlus, Star, BookmarkCheck } from "@/ui/icons";
import { filterLibrary, matchesSearch, sortLibrary, type LibrarySort } from "@/lib/domain/listFilters";
import { isPerformable } from "@/domain/logic/repertoireReview";
import { repertoireService } from "@/lib/services";

import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Tabs, TabsContent, TabsList, TabsTrigger, underlineTab, underlineTabList } from "@/components/ui/tabs";


import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { NewLibraryItemSheet } from "@/components/library/NewLibraryItemSheet";
import { ItemHelpSheet } from "@/components/library/ItemHelpSheet";
import { BpmSparkline } from "@/components/library/BpmSparkline";
import { ListSkeleton } from "@/components/shared/Loading";
import { EmptyState } from "@/components/shared/EmptyState";
import { Pager } from "@/components/shared/Pager";
import { PageHeader } from "@/components/shared/PageHeader";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { useCollectionLinks, useCollections, useHelpRequests, useLibraryByKind, useSegments, useTechniques } from "@/presentation/hooks/useEntities";
import { libraryService } from "@/lib/services";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { toast } from "@/ui/toast";
import { useOnChange } from "@/hooks/useOnChange";
import { Li, Div, H2, Span, Button as HtmlButton, Section, P, Ul, Label } from "@/ui/html";

export default function Library() {
  const { t, lang } = useI18n();
  const deleteWithUndo = useDeleteWithUndo();
  const libraryQuote = useMemo(() => pickQuote(LIBRARY_QUOTES, lang), [lang]);
  const navigate = useNavigate();
  const [active, setActive] = useState<LibraryKind>("piece");
  const [sheetOpen, setSheetOpen] = useState(false);
  const [editing, setEditing] = useState<LibraryItem | null>(null);
  const [deletingId, setDeletingId] = useState<number | null>(null);
  const [helpItem, setHelpItem] = useState<LibraryItem | null>(null);

  const [search, setSearch] = useState("");
  const [subjectFilter, setSubjectFilter] = useState<string>("all");
  const [sortBy, setSortBy] = useState<LibrarySort>("recent");
  const [favoritesFirst, setFavoritesFirst] = useState(true);
  const [repertoireFirst, setRepertoireFirst] = useState(true);
  const [repertoireOnly, setRepertoireOnly] = useState(false);
  const [groupByCollection, setGroupByCollection] = useState(false);
  const [composerFilter, setComposerFilter] = useState("all");
  const [collectionFilter, setCollectionFilter] = useState("all");
  const [techniqueFilter, setTechniqueFilter] = useState("all");
  const [favoritesOnly, setFavoritesOnly] = useState(false);
  const allHelp = useHelpRequests();
  const allTechniques = useTechniques();
  const { subjects, subjectMap } = useSubjectIndex();
  const allCollections = useCollections();
  const allCollectionLinks = useCollectionLinks();

  const items = useLibraryByKind(active);
  const allSegments = useSegments();
  const segmentsByItem = (allSegments ?? []).reduce<Record<number, Segment[]>>((acc, s) => {
    (acc[s.itemId] ||= []).push(s);
    return acc;
  }, {});

  const filteredItems = useMemo(() => {
    const chosen = (value: string) => value === "all" ? undefined : value;
    const id = (value: string) => value === "all" ? undefined : Number(value);
    const found = filterLibrary(items ?? [], {
      subjectId: id(subjectFilter), composer: chosen(composerFilter), collectionId: id(collectionFilter), techniqueId: id(techniqueFilter), favoritesOnly, repertoireOnly,
    }, allCollectionLinks).filter((i) => matchesSearch(search, i.title, i.composer, i.catalog, i.notes, ...(i.tags ?? [])));
    return sortLibrary(found, sortBy, lang, { repertoire: repertoireFirst, favorites: favoritesFirst });
  }, [items, subjectFilter, search, sortBy, favoritesFirst, repertoireFirst, repertoireOnly, composerFilter, collectionFilter, techniqueFilter, favoritesOnly, allCollectionLinks, lang]);

  const PAGE_SIZE = 5;
  const [page, setPage] = useState(1);
  const [pageByGroup, setPageByGroup] = useState<Record<string, number>>({});
  useOnChange([active, subjectFilter, search, sortBy, groupByCollection, favoritesFirst, repertoireFirst, repertoireOnly, composerFilter, collectionFilter, techniqueFilter, favoritesOnly], () => { setPage(1); setPageByGroup({}); });
  const setGroupPage = (key: string, p: number) =>
    setPageByGroup((prev) => ({ ...prev, [key]: p }));

  const openCreate = () => {
    setEditing(null);
    setSheetOpen(true);
  };

  const openEdit = (it: LibraryItem) => {
    setEditing(it);
    setSheetOpen(true);
  };

  const askDeleteItem = async (it: LibraryItem) => {
    if (!it.id) return;
    if (await libraryService.hasSessions(it.id)) {
      // Has sessions — will be soft-deleted/archived; keep dialog so user knows history is preserved
      setDeletingId(it.id);
      return;
    }
    // No sessions → low-risk hard delete: skip dialog, offer undo
    const savedItem = { ...it };
    let removed: Awaited<ReturnType<typeof libraryService.hardDelete>>;
    await deleteWithUndo({
      remove: async () => { removed = await libraryService.hardDelete(it.id); },
      restore: () => libraryService.restore(savedItem, removed),
      message: t("toast.deleted"),
    });
  };

  const confirmDelete = async () => {
    const mode = await libraryService.remove(deletingId!);
    toast.success(mode === "soft" ? t("toast.archivedKeptInHistory") : t("toast.deleted"));
  };

  const toggleRepertoire = async (item: LibraryItem) => {
    if (item.id === undefined) return;
    const next = !item.inRepertoire;
    await repertoireService.setInRepertoire(item.id, next);
    toast.success(next ? t("repertoire.added") : t("repertoire.removed"));
  };


  const renderRow = (it: LibraryItem) => {
    const segs = it.id ? (segmentsByItem[it.id] ?? []) : [];
    const subject = subjectMap.get(it.subjectId);
    const itemHelp = (allHelp ?? []).filter((h) => h.itemId === it.id);
    const openHelp = itemHelp.filter((h) => !h.resolved).length;
    const techNames = (it.techniqueIds ?? [])
      .map((id) => (allTechniques ?? []).find((tech) => tech.id === id)?.name)
      .filter(Boolean) as string[];
    const hasSparkline = !!it.id && it.kind !== "theory";
    return (
      <Li key={it.id} className="grid grid-cols-1 gap-3 py-4 min-[700px]:py-5 min-[700px]:grid-cols-[minmax(0,1fr)_auto_auto] min-[700px]:items-center min-[700px]:gap-x-4">
        <Div className="min-w-0">
          <H2 className="font-serif text-xl font-semibold leading-tight wrap-break-word">
            <Link to={`/library/item/${it.id}`} className="hover:underline underline-offset-4">{it.title}</Link>
            {it.inRepertoire && <BookmarkCheck className="ml-2 inline-block h-4 w-4 fill-current align-middle text-primary" aria-label={t("repertoire.title")} />}
          </H2>
          <Div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-0.5 text-xs text-muted-foreground tabular-nums wrap-anywhere">
            <SubjectDot subject={subject} />
            {it.composer && <Span className="italic">{it.composer}</Span>}
            {it.kind === "technique" && (it.startBpm || it.targetBpm) && <Span>{it.startBpm ?? "—"} → {it.targetBpm ?? "—"} BPM</Span>}
            {it.kind !== "technique" && it.targetBpm && <Span>{it.noteVal ? NOTE_GLYPH[it.noteVal] : NOTE_GLYPH.quarter} = {it.targetBpm}</Span>}
            {segs.length > 0 && <Span>{t("library.segments", { count: segs.length })}</Span>}
            {it.catalog && <Span>{it.catalog}</Span>}
            {it.tags?.map((tag) => <Span key={`tag-${tag}`}>#{tag}</Span>)}
            {techNames.map((name) => <Span key={name}>{name}</Span>)}
          </Div>
        </Div>
        {hasSparkline && <Div className="hidden min-[700px]:block"><BpmSparkline itemId={it.id!} /></Div>}
        <Div className="flex items-center gap-1 max-[699px]:[&>button:first-child]:mr-auto">
          <Button
            size="sm"
            variant="outline"
            className="min-h-11 sm:min-h-0"
            aria-label={`${t("library.practiceThis")}: ${it.title}`}
            onClick={() => navigate("/tasks/new", { state: { date: today(), prefill: { itemId: it.id, itemTitle: it.title, itemSubjectId: it.subjectId } } })}
          >
            <ListPlus /> {t("library.plan")}
          </Button>
          <Button size="icon" variant="ghost" className="h-11 w-11 text-muted-foreground" aria-pressed={!!it.isFavorite} aria-label={`${t(it.isFavorite ? "library.removeFavorite" : "library.addFavorite")}: ${it.title}`} onClick={async () => {
            try { await libraryService.upsert({ ...it, isFavorite: !it.isFavorite }); }
            catch { toast.error(t("errors.couldNotSave")); }
          }}>
            <Star className={cn(it.isFavorite && "fill-current text-primary")} />
          </Button>
          <HtmlButton
            onClick={() => setHelpItem(it)}
            className="relative inline-flex h-11 w-11 items-center justify-center rounded-full text-muted-foreground hover:bg-secondary/40 hover:text-primary"
            aria-label={`${t("library.askTeacher")}: ${it.title}${itemHelp.length ? ` (${itemHelp.length})` : ""}`}
          >
            <MessageCircleQuestion className="h-[18px] w-[18px]" />
            {itemHelp.length > 0 && (
              <Span aria-hidden="true" className={`absolute right-1 top-1 inline-flex h-[14px] min-w-[14px] items-center justify-center rounded-full px-1 text-xs leading-none tabular-nums ${openHelp ? "bg-primary text-primary-foreground" : "bg-muted text-muted-foreground"}`}>{itemHelp.length}</Span>
            )}
          </HtmlButton>
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <HtmlButton className="inline-flex h-11 w-11 items-center justify-center rounded-full text-muted-foreground hover:bg-secondary/40 hover:text-foreground" aria-label={`${t("common.more")}: ${it.title}`}>
                <MoreVertical className="h-[18px] w-[18px]" />
              </HtmlButton>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem onClick={() => openEdit(it)}><Pencil className="mr-2 h-4 w-4" /> {t("common.edit")}</DropdownMenuItem>
              <DropdownMenuItem onClick={() => it.id && navigate(`/library/item/${it.id}?tab=analysis`)}><LineChart className="mr-2 h-4 w-4" /> {t("library.analysis.menu")}</DropdownMenuItem>
              {isPerformable(it.kind) && (
                <DropdownMenuItem onClick={() => toggleRepertoire(it)}>
                  <BookmarkCheck className={cn("mr-2 h-4 w-4", it.inRepertoire && "fill-current text-primary")} />
                  {it.inRepertoire ? t("repertoire.remove") : t("repertoire.add")}
                </DropdownMenuItem>
              )}
              <DropdownMenuItem onClick={() => askDeleteItem(it)} className="text-destructive focus:text-destructive"><Trash2 className="mr-2 h-4 w-4" /> {t("common.delete")}</DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        </Div>
      </Li>
    );
  };

  const paginate = <T,>(arr: T[], p: number) => arr.slice((p - 1) * PAGE_SIZE, p * PAGE_SIZE);

  const list = (() => {
    if (items === undefined) return <ListSkeleton />;
    if (!filteredItems.length) {
      return items.length === 0
        ? <EmptyState hint={t("library.empty")} quote={libraryQuote} cta={{ label: t("library.addToLibrary"), onClick: openCreate }} />
        : <EmptyState icon={SearchX} title={t("library.noItemsMatch")} />;
    }

    if (groupByCollection) {
      const cols = (allCollections ?? []).toSorted((a, b) => a.name.localeCompare(b.name));
      const links = allCollectionLinks ?? [];
      const filteredIds = new Set(filteredItems.map((i) => i.id));
      const inAnyCollection = new Set<number>();
      const groups = cols.map((c) => {
        const ids = links.filter((l) => l.collectionId === c.id).map((l) => l.itemId).filter((id) => filteredIds.has(id));
        ids.forEach((id) => inAnyCollection.add(id));
        const groupIds = new Set(ids);
        const groupItems = filteredItems.filter((item) => groupIds.has(item.id));
        return { key: `c-${c.id}`, title: c.name, collection: c, items: groupItems };
      });
      const uncollected = filteredItems.filter((i) => !inAnyCollection.has(i.id));
      const all = [...groups, ...(uncollected.length ? [{ key: "__uncollected", title: t("library.uncollected"), collection: undefined, items: uncollected }] : [])];
      return (
        <Div className="space-y-8">
          {all.map((g) => {
            const totalPages = Math.max(1, Math.ceil(g.items.length / PAGE_SIZE));
            const p = Math.min(pageByGroup[g.key] ?? 1, totalPages);
            return (
              <Section key={g.key}>
                <SectionHeader
                  title={g.title}
                  action={g.collection && <Link to={`/library/collections/${g.collection.id}`} className="inline-flex items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4"><FolderOpen className="h-4 w-4" />{t("library.collections")}</Link>}
                />
                {g.items.length === 0 ? (
                  <P className="border-t border-border py-4 text-xs italic text-muted-foreground">{t("library.emptyCollection")}</P>
                ) : (
                  <>
                    <Ul className="divide-y divide-border border-t border-border">{paginate(g.items, p).map(renderRow)}</Ul>
                    <Pager page={p - 1} totalPages={totalPages} onChange={(np) => setGroupPage(g.key, np + 1)} />
                  </>
                )}
              </Section>
            );
          })}
        </Div>
      );
    }

    const totalPages = Math.max(1, Math.ceil(filteredItems.length / PAGE_SIZE));
    const currentPage = Math.min(page, totalPages);
    return (
      <>
        <Ul className="divide-y divide-border border-t border-border">{paginate(filteredItems, currentPage).map(renderRow)}</Ul>
        <Pager page={currentPage - 1} totalPages={totalPages} onChange={(np) => setPage(np + 1)} />
      </>
    );
  })();

  // phones: three equal tiles, icon over label; from 700px a row of inline links
  const linkCls = "flex min-h-11 flex-col items-center justify-center gap-1 rounded-md px-1 py-2 text-center text-xs font-medium leading-tight text-muted-foreground hover:bg-secondary/40 hover:text-foreground min-[700px]:flex-row min-[700px]:gap-1.5 min-[700px]:px-3 min-[700px]:text-[0.8125rem]";

  return (
    <Div className="pb-24">
      <PageHeader
        title={t("nav.library")}

        actions={<Button onClick={openCreate}><Plus /> {t("library.add")}</Button>}
      />

      <Tabs value={active} onValueChange={value => setActive(value as LibraryKind)}>
      <Div className="mb-5 flex flex-wrap items-end justify-between gap-x-6 gap-y-2 min-[700px]:border-b min-[700px]:border-border max-[699px]:block">
        <TabsList aria-label={t("library.materials")} className={cn(underlineTabList, "mb-0 min-[700px]:-mb-px min-[700px]:shadow-none")}>
          {LIBRARY_KINDS.map(({ key, tKey }) => (
            <TabsTrigger
              key={key}
              value={key}
              className={underlineTab}
            >
              {t(tKey)}
            </TabsTrigger>
          ))}
        </TabsList>
        <Div className="grid grid-cols-3 gap-1 pb-1 max-[699px]:mt-3 max-[699px]:border-b max-[699px]:border-border max-[699px]:pb-3 min-[700px]:flex min-[700px]:flex-wrap">
          <Link to="/library/collections" className={linkCls}><FolderOpen className="h-4 w-4" />{t("library.collections")}</Link>
          <Link to="/library/repertoire" className={linkCls}><BookmarkCheck className="h-4 w-4" />{t("repertoire.tab")}</Link>
          <Link to="/library/repertoire?tab=performances" className={linkCls}><Flag className="h-4 w-4" />{t("library.events")}</Link>
        </Div>
      </Div>

      <TabsContent value={active}>
      <FilterPanel
        search={{ value: search, onChange: setSearch, placeholder: t("library.searchTitleComposer") }}
        resultCount={items === undefined ? undefined : filteredItems.length}
        filters={[
          ...(subjectFilter !== "all" ? [{ key: "subject", label: `${t("common.subject")}: ${subjectMap.get(Number(subjectFilter))?.name ?? subjectFilter}`, onRemove: () => setSubjectFilter("all") }] : []),
          ...(composerFilter !== "all" ? [{ key: "composer", label: `${t("collection.author")}: ${composerFilter}`, onRemove: () => setComposerFilter("all") }] : []),
          ...(collectionFilter !== "all" ? [{ key: "collection", label: `${t("link.collection")}: ${allCollections?.find(c => c.id === Number(collectionFilter))?.name ?? collectionFilter}`, onRemove: () => setCollectionFilter("all") }] : []),
          ...(techniqueFilter !== "all" ? [{ key: "technique", label: allTechniques?.find(tech => tech.id === Number(techniqueFilter))?.name ?? techniqueFilter, onRemove: () => setTechniqueFilter("all") }] : []),
          ...(favoritesOnly ? [{ key: "favorites", label: t("filters.favoritesOnly"), onRemove: () => setFavoritesOnly(false) }] : []),
          ...(repertoireOnly ? [{ key: "repertoire", label: t("repertoire.title"), onRemove: () => setRepertoireOnly(false) }] : []),
        ]}
        onReset={() => { setSearch(""); setSubjectFilter("all"); setComposerFilter("all"); setCollectionFilter("all"); setTechniqueFilter("all"); setFavoritesOnly(false); setRepertoireOnly(false); }}
        sorting={<>
          <FilterSelect label={t("link.sortBy")} value={sortBy} onChange={setSortBy} options={[{ value: "recent", label: t("library.sortRecent") }, { value: "title", label: t("library.sortTitle") }, { value: "titleDesc", label: t("library.sortTitleDesc") }, { value: "composer", label: t("library.sortComposer") }]} />
          <Button type="button" variant={groupByCollection ? "secondary" : "outline"} className="min-h-11" aria-pressed={groupByCollection} onClick={() => setGroupByCollection(v => !v)}><Layers />{groupByCollection ? t("library.groupedByCollection") : t("library.groupByCollection")}</Button>
          <Label className="flex min-h-11 items-center gap-2 text-sm"><Checkbox checked={favoritesFirst} onCheckedChange={on => setFavoritesFirst(on === true)} />{t("library.favoritesFirst")}</Label>
          <Label className="flex min-h-11 items-center gap-2 text-sm"><Checkbox checked={repertoireFirst} onCheckedChange={on => setRepertoireFirst(on === true)} />{t("library.repertoireFirst")}</Label>
        </>}
      >
        <FilterSelect label={t("common.subject")} value={subjectFilter} onChange={setSubjectFilter} options={[{ value: "all", label: t("library.allSubjects") }, ...(subjects ?? []).map(s => ({ value: String(s.id), label: s.name }))]} />
        <FilterSelect label={t("collection.author")} value={composerFilter} onChange={setComposerFilter} options={[{ value: "all", label: t("collection.allAuthors") }, ...Array.from(new Set((items ?? []).map(i => i.composer).filter((v): v is string => !!v))).sort((a, b) => a.localeCompare(b, lang)).map(value => ({ value, label: value }))]} />
        <FilterSelect label={t("link.filterByCollection")} value={collectionFilter} onChange={setCollectionFilter} options={[{ value: "all", label: t("link.allCollections") }, ...(allCollections ?? []).map(c => ({ value: String(c.id), label: c.name }))]} />
        <FilterSelect label={t("filters.technique")} value={techniqueFilter} onChange={setTechniqueFilter} options={[{ value: "all", label: t("common.all") }, ...(allTechniques ?? []).map(tech => ({ value: String(tech.id), label: tech.name }))]} />
        <Label className="flex min-h-11 items-center gap-2 text-sm"><Checkbox checked={favoritesOnly} onCheckedChange={on => setFavoritesOnly(on === true)} />{t("filters.favoritesOnly")}</Label>
        <Label className="flex min-h-11 items-center gap-2 text-sm"><Checkbox checked={repertoireOnly} onCheckedChange={on => setRepertoireOnly(on === true)} />{t("repertoire.title")}</Label>
      </FilterPanel>
      {list}
      </TabsContent>
      </Tabs>

      <NewLibraryItemSheet
        open={sheetOpen}
        onOpenChange={(o) => {
          setSheetOpen(o);
          if (!o) setEditing(null);
        }}
        kind={editing?.kind ?? active}
        item={editing}
      />

      {helpItem && (
        <ItemHelpSheet
          open={helpItem !== null}
          onOpenChange={(o) => !o && setHelpItem(null)}
          itemId={helpItem.id}
          itemTitle={helpItem.title}
        />
      )}

      <ConfirmDialog open={deletingId !== null} onOpenChange={(o) => { if (!o) setDeletingId(null); }} title={t("dialog.deleteItem")} description={t("dialog.deleteItemDesc")} onConfirm={confirmDelete} />

    </Div>
  );
}
