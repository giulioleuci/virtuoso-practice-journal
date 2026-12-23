import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link, TextLink, useNavigate } from "@/ui/router";
import { LIBRARY_QUOTES, pickQuote } from "@/lib/quotes";
import type { LibraryKind } from "@/domain/entities/common";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import { useI18n } from "@/lib/i18n";
import { LIBRARY_KINDS } from "@/lib/constants";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { today } from "@/lib/date";
import { SearchX, Plus, Pencil, Trash2, MessageCircleQuestion, MoreVertical, FolderOpen, Flag, Layers, LineChart, ListPlus, Star, Bookmark, BookmarkCheck } from "@/ui/icons";
import { filterLibrary, matchesSearch, sortLibrary, type LibrarySort } from "@/lib/domain/listFilters";
import { isPerformable } from "@/domain/logic/repertoireReview";
import { repertoireService } from "@/lib/services";

import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";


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
import { Grid, Press, Rows, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

export default function Library() {
  const wide = useWide();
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
      <Grid key={it.id} style={[styles.padded, wide && styles.paddedWide]} columns={wide ? [{ fr: 1 }, "auto", "auto"] : 1} gap={12} align="center" role="listitem">
        <View>
          <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>
            <TextLink to={`/library/item/${it.id}`}>{it.title}</TextLink>
            {it.inRepertoire && "  "}{it.inRepertoire && <Bookmark aria-label={t("repertoire.title")} size={16} color={colors.primary} filled />}
          </Text>
          <View style={styles.rowWrap}>
            <SubjectDot subject={subject} />
            {it.composer && <Text style={styles.numericXsMuted}>{it.composer}</Text>}
            {it.kind === "technique" && (it.startBpm || it.targetBpm) && <Text style={styles.numericXsMuted2}>{it.startBpm ?? "—"} → {it.targetBpm ?? "—"} BPM</Text>}
            {it.kind !== "technique" && it.targetBpm && <Text style={styles.numericXsMuted2}>{it.noteVal ? NOTE_GLYPH[it.noteVal] : NOTE_GLYPH.quarter} = {it.targetBpm}</Text>}
            {segs.length > 0 && <Text style={styles.numericXsMuted2}>{t("library.segments", { count: segs.length })}</Text>}
            {it.catalog && <Text style={styles.numericXsMuted2}>{it.catalog}</Text>}
            {it.tags?.map((tag) => <Text key={`tag-${tag}`} style={styles.numericXsMuted2}>#{tag}</Text>)}
            {techNames.map((name) => <Text key={name} style={styles.numericXsMuted2}>{name}</Text>)}
          </View>
        </View>
        {hasSparkline && (wide ? <View><BpmSparkline itemId={it.id!} /></View> : null)}
        <View style={styles.row}>
          <Button
            size="sm"
            variant="outline"
            aria-label={`${t("library.practiceThis")}: ${it.title}`}
            onPress={() => navigate("/tasks/new", { state: { date: today(), prefill: { itemId: it.id, itemTitle: it.title, itemSubjectId: it.subjectId } } })} style={!wide && styles.first}>
            <ListPlus /> {t("library.plan")}
          </Button>
          <Button size="icon" variant="ghost" aria-pressed={!!it.isFavorite} aria-label={`${t(it.isFavorite ? "library.removeFavorite" : "library.addFavorite")}: ${it.title}`} onPress={async () => {
            try { await libraryService.upsert({ ...it, isFavorite: !it.isFavorite }); }
            catch { toast.error(t("errors.couldNotSave")); }
          }} textStyle={styles.muted}>
            <Star color={it.isFavorite ? colors.primary : undefined} filled={it.isFavorite} />
          </Button>
          <Press
            onPress={() => setHelpItem(it)}
            style={styles.row2}
            aria-label={`${t("library.askTeacher")}: ${it.title}${itemHelp.length ? ` (${itemHelp.length})` : ""}`} textStyle={styles.muted}>
            <MessageCircleQuestion size={18} />
            {itemHelp.length > 0 && (
              <View aria-hidden style={[styles.floatingRow, openHelp ? styles.panel : styles.panel2]}><Text style={[styles.numericXs, openHelp ? styles.primaryForeground : styles.muted]}>{itemHelp.length}</Text></View>
            )}
          </Press>
          <DropdownMenu>
            <DropdownMenuTrigger>
              <Press style={styles.row3} aria-label={`${t("common.more")}: ${it.title}`} textStyle={styles.muted}>
                <MoreVertical size={18} />
              </Press>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem onPress={() => openEdit(it)}><Pencil /> {t("common.edit")}</DropdownMenuItem>
              <DropdownMenuItem onPress={() => it.id && navigate(`/library/item/${it.id}?tab=analysis`)}><LineChart /> {t("library.analysis.menu")}</DropdownMenuItem>
              {isPerformable(it.kind) && (
                <DropdownMenuItem onPress={() => toggleRepertoire(it)}>
                  <BookmarkCheck color={it.inRepertoire ? colors.primary : undefined} filled={it.inRepertoire} />
                  {it.inRepertoire ? t("repertoire.remove") : t("repertoire.add")}
                </DropdownMenuItem>
              )}
              <DropdownMenuItem onPress={() => askDeleteItem(it)} textStyle={styles.destructive}><Trash2 /> {t("common.delete")}</DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        </View>
      </Grid>
    );
  };

  const paginate = <T,>(arr: T[], p: number) => arr.slice((p - 1) * PAGE_SIZE, p * PAGE_SIZE);

  const list = (() => {
    if (items === undefined) return <ListSkeleton />;
    if (!filteredItems.length) {
      return items.length === 0
        ? <EmptyState hint={t("library.empty")} quote={libraryQuote} cta={{ label: t("library.addToLibrary"), onPress: openCreate }} />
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
        <View style={styles.stack}>
          {all.map((g) => {
            const totalPages = Math.max(1, Math.ceil(g.items.length / PAGE_SIZE));
            const p = Math.min(pageByGroup[g.key] ?? 1, totalPages);
            return (
              <View key={g.key}>
                <SectionHeader
                  title={g.title}
                  action={g.collection && <Link to={`/library/collections/${g.collection.id}`} style={styles.row4} textStyle={styles.smallMediumPrimary}><FolderOpen />{t("library.collections")}</Link>} />
                {g.items.length === 0 ? (<Text style={styles.xsMuted}>{t("library.emptyCollection")}</Text>) : (<>
                    <Rows style={styles.ruled} role="list">{paginate(g.items, p).map(renderRow)}</Rows>
                    <Pager page={p - 1} totalPages={totalPages} onChange={(np) => setGroupPage(g.key, np + 1)} />
                  </>)}
              </View>
            );
          })}
        </View>
      );
    }

    const totalPages = Math.max(1, Math.ceil(filteredItems.length / PAGE_SIZE));
    const currentPage = Math.min(page, totalPages);
    return (
      <>
        <Rows style={styles.ruled} role="list">{paginate(filteredItems, currentPage).map(renderRow)}</Rows>
        <Pager page={currentPage - 1} totalPages={totalPages} onChange={(np) => setPage(np + 1)} />
      </>
    );
  })();

  // phones: three equal tiles, icon over label; from 700px a row of inline links

  return (
    <View style={styles.padded2}>
      <PageHeader
        title={t("nav.library")}

        actions={<Button onPress={openCreate}><Plus /> {t("library.add")}</Button>} />

      <Tabs value={active} onValueChange={value => setActive(value as LibraryKind)}>
      <View style={[styles.box, !wide && styles.stackPhone, wide && styles.borderedRowBetweenWide]}>
        <TabsList aria-label={t("library.materials")} style={wide ? styles.flushWide : styles.flush}>
          {LIBRARY_KINDS.map(({ key, tKey }) => (
            <TabsTrigger
              key={key}
              value={key}>
              {t(tKey)}
            </TabsTrigger>
          ))}
        </TabsList>
        <Grid style={[styles.padded3, !wide && styles.borderedPhone, wide && styles.rowWrapWide]} columns={wide ? ["auto", "auto", "auto"] : 3} gap={4}>
          <Link to="/library/collections" style={[styles.stack2, wide && styles.rowWide]} textStyle={[styles.xsMediumMuted, wide && styles.smallWide]}><FolderOpen /><Text maxFontSizeMultiplier={1.2}>{t("library.collections")}</Text></Link>
          <Link to="/library/repertoire" style={[styles.stack2, wide && styles.rowWide]} textStyle={[styles.xsMediumMuted, wide && styles.smallWide]}><BookmarkCheck /><Text maxFontSizeMultiplier={1.2}>{t("repertoire.tab")}</Text></Link>
          <Link to="/library/repertoire?tab=performances" style={[styles.stack2, wide && styles.rowWide]} textStyle={[styles.xsMediumMuted, wide && styles.smallWide]}><Flag /><Text maxFontSizeMultiplier={1.2}>{t("library.events")}</Text></Link>
        </Grid>
      </View>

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
          <Button variant={groupByCollection ? "secondary" : "outline"} aria-pressed={groupByCollection} onPress={() => setGroupByCollection(v => !v)}><Layers />{groupByCollection ? t("library.groupedByCollection") : t("library.groupByCollection")}</Button>
          <LabelRow style={styles.row5} textStyle={styles.small}><Checkbox checked={favoritesFirst} onCheckedChange={on => setFavoritesFirst(on === true)} />{t("library.favoritesFirst")}</LabelRow>
          <LabelRow style={styles.row5} textStyle={styles.small}><Checkbox checked={repertoireFirst} onCheckedChange={on => setRepertoireFirst(on === true)} />{t("library.repertoireFirst")}</LabelRow>
        </>}>
        <FilterSelect label={t("common.subject")} value={subjectFilter} onChange={setSubjectFilter} options={[{ value: "all", label: t("library.allSubjects") }, ...(subjects ?? []).map(s => ({ value: String(s.id), label: s.name }))]} />
        <FilterSelect label={t("collection.author")} value={composerFilter} onChange={setComposerFilter} options={[{ value: "all", label: t("collection.allAuthors") }, ...Array.from(new Set((items ?? []).map(i => i.composer).filter((v): v is string => !!v))).sort((a, b) => a.localeCompare(b, lang)).map(value => ({ value, label: value }))]} />
        <FilterSelect label={t("link.filterByCollection")} value={collectionFilter} onChange={setCollectionFilter} options={[{ value: "all", label: t("link.allCollections") }, ...(allCollections ?? []).map(c => ({ value: String(c.id), label: c.name }))]} />
        <FilterSelect label={t("filters.technique")} value={techniqueFilter} onChange={setTechniqueFilter} options={[{ value: "all", label: t("common.all") }, ...(allTechniques ?? []).map(tech => ({ value: String(tech.id), label: tech.name }))]} />
        <LabelRow style={styles.row5} textStyle={styles.small}><Checkbox checked={favoritesOnly} onCheckedChange={on => setFavoritesOnly(on === true)} />{t("filters.favoritesOnly")}</LabelRow>
        <LabelRow style={styles.row5} textStyle={styles.small}><Checkbox checked={repertoireOnly} onCheckedChange={on => setRepertoireOnly(on === true)} />{t("repertoire.title")}</LabelRow>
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
        item={editing} />

      {helpItem && (<ItemHelpSheet
          open={helpItem !== null}
          onOpenChange={(o) => !o && setHelpItem(null)}
          itemId={helpItem.id}
          itemTitle={helpItem.title} />)}

      <ConfirmDialog open={deletingId !== null} onOpenChange={(o) => { if (!o) setDeletingId(null); }} title={t("dialog.deleteItem")} description={t("dialog.deleteItemDesc")} onConfirm={confirmDelete} />

    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingVertical: 16 },
  paddedWide: { paddingVertical: 20 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 20, lineHeight: 25 },
  spaced: { marginLeft: 8 },
  rowWrap: { marginTop: 4, flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 12, rowGap: 2 },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, fontStyle: "italic", flexShrink: 1 },
  numericXsMuted2: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
  row: { alignItems: "center", flexDirection: "row", gap: 4 },
  first: { marginRight: "auto" },
  muted: { color: colors.mutedForeground },
  row2: { height: 44, width: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.full, flexDirection: "row" },
  floatingRow: { position: "absolute", zIndex: 1, right: 4, top: 4, height: 14, minWidth: 14, alignItems: "center", justifyContent: "center", borderRadius: radius.full, paddingHorizontal: 4, flexDirection: "row", flexShrink: 1 },
  panel: { backgroundColor: colors.primary },
  panel2: { backgroundColor: colors.muted },
  numericXs: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], fontSize: 12, lineHeight: 12, flexShrink: 1 },
  primaryForeground: { color: colors.primaryForeground },
  row3: { height: 44, width: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.full, flexDirection: "row" },
  destructive: { color: colors.destructive },
  stack: { gap: 32 },
  row4: { alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs, borderTopWidth: 1, borderColor: colors.border, paddingVertical: 16 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  padded2: { paddingBottom: 96 },
  box: { marginBottom: 20 },
  stackPhone: { gap: 8 },
  borderedRowBetweenWide: { flexWrap: "wrap", alignItems: "flex-end", justifyContent: "space-between", borderBottomWidth: 1, borderColor: colors.border, flexDirection: "row", columnGap: 24, rowGap: 8 },
  flush: { marginBottom: 0 },
  flushWide: { marginBottom: -1, borderBottomWidth: 0 },
  padded3: { paddingBottom: 12 },
  borderedPhone: { marginTop: 12, borderBottomWidth: 1, borderColor: colors.border },
  rowWrapWide: { paddingBottom: 4 },
  stack2: { minHeight: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.md, paddingHorizontal: 4, paddingVertical: 8, gap: 4 },
  rowWide: { paddingHorizontal: 12, flexDirection: "row", gap: 6 },
  xsMediumMuted: { textAlign: "center", fontWeight: "500", color: colors.mutedForeground, fontSize: 12, lineHeight: 15 },
  smallWide: { fontSize: 13, lineHeight: 16.25 },
  row5: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8 },
  small: { ...sizes.sm },
});
