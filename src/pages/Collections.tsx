import { matchesSearch } from "@/lib/domain/listFilters";
import { alpha, colors, fonts, keyColors, radius, sizes, useWide } from "@/ui/theme";
import { useMemo, useState, useEffect } from "react";
import { StyleSheet, View } from "react-native";
import { useCollectionLinks, useCollections } from "@/presentation/hooks/useEntities";
import { Link, useSearchParams } from "@/ui/router";
import type { Collection } from "@/domain/entities/collection";
import type { CollectionKind } from "@/domain/entities/common";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Plus, Pencil, Trash2, ChevronLeft, FolderOpen, BookMarked } from "@/ui/icons";
import { collectionsService } from "@/lib/services";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { NewCollectionSheet } from "@/components/collections/NewCollectionSheet";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { Pager } from "@/components/shared/Pager";
import { usePagination } from "@/hooks/usePagination";
import { Rows, Text } from "@/ui/elements";

export default function Collections() {
  const wide = useWide();
  const { t } = useI18n();
  const deleteWithUndo = useDeleteWithUndo();
  const [searchParams, setSearchParams] = useSearchParams();
  const initialKind = searchParams.get("kind");
  const [active, setActive] = useState<CollectionKind>(
    initialKind === "manual" ? "manual" : "collection"
  );

  useEffect(() => {
    if (searchParams.get("kind") !== active) {
      setSearchParams({ kind: active }, { replace: true });
    }
  }, [active]); // eslint-disable-line react-hooks/exhaustive-deps

  const allCollections = useCollections();
  const links = useCollectionLinks();

  const collections = useMemo(
    () => (allCollections ?? []).filter((c) => c.kind === active),
    [allCollections, active]
  );

  const [search, setSearch] = useState("");
  const [composer, setComposer] = useState("all");
  const [editorOpen, setEditorOpen] = useState(false);
  const [editing, setEditing] = useState<Collection | null>(null);

  const countFor = (id?: number) =>
    id ? (links ?? []).filter((l) => l.collectionId === id).length : 0;

  const openCreate = () => { setEditing(null); setEditorOpen(true); };
  const openEdit = (c: Collection) => { setEditing(c); setEditorOpen(true); };

  const deleteCollection = async (c: Collection) => {
    if (!c.id) return;
    const savedLinks = (links ?? [])
      .filter((l) => l.collectionId === c.id)
      .map(({ id: _id, ...link }) => ({ ...link }));
    await deleteWithUndo({
      remove: () => collectionsService.remove(c.id),
      restore: () => collectionsService.restore(c, savedLinks),
      message: t("toast.collectionRemoved"),
    });
  };

  const sorted = collections.filter(c => (composer === "all" || c.composer === composer) &&
    matchesSearch(search, c.name, c.composer, c.catalog, c.edition))
    .sort((a, b) => a.name.localeCompare(b.name));

  const pager = usePagination(sorted, 5);

  return (
    <View style={styles.padded}>
      <Link to="/library" style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft /> {t("nav.library")}
      </Link>
      <PageHeader
        title={t("collections.title")}
        actions={<Button onPress={openCreate}><Plus /> {t(`collections.newByKind.${active}`)}</Button>} />

      <Tabs value={active} onValueChange={value => { setActive(value as CollectionKind); setComposer("all"); pager.reset(); }}>
      <TabsList aria-label={t("collections.title")}>
        {(["manual", "collection"] as const).map(key => (
          <TabsTrigger
            key={key}
            value={key}>
            {t(`collections.kind.${key}`)}
          </TabsTrigger>
        ))}
      </TabsList>
      <TabsContent value={active}>

      <FilterPanel search={{ value: search, onChange: value => { setSearch(value); pager.reset(); }, placeholder: t("library.searchTitleComposer") }}
        filters={composer === "all" ? [] : [{ key: "composer", label: `${t("collection.author")}: ${composer}`, onRemove: () => { setComposer("all"); pager.reset(); } }]}
        onReset={() => { setSearch(""); setComposer("all"); pager.reset(); }} resultCount={allCollections === undefined ? undefined : sorted.length}>
        <FilterSelect label={t("collection.author")} value={composer} onChange={value => { setComposer(value); pager.reset(); }} options={[{ value: "all", label: t("collection.allAuthors") }, ...Array.from(new Set(collections.map(c => c.composer).filter((v): v is string => !!v))).sort((a, b) => a.localeCompare(b)).map(value => ({ value, label: value }))]} />
      </FilterPanel>

      {allCollections === undefined ? (
        <View style={styles.stack}><View style={styles.panel} /><View style={styles.panel} /></View>
      ) : !sorted.length && collections.length > 0 ? (
        <EmptyState title={t("common.noResults")} />
      ) : !sorted.length ? (
        <EmptyState
          icon={FolderOpen}
          hint={t(`collections.emptyByKind.${active}`)}
          cta={{ label: t(`collections.newByKind.${active}`), onPress: openCreate }} />
      ) : (
        <Rows style={styles.ruled} role="list">
          {pager.pageItems.map((c) => (
            <View key={c.id} style={styles.rowWrap} role="listitem">
              <View
                style={[styles.box, { backgroundColor: c.color ? keyColors[c.color] : colors.muted }]}
                aria-hidden />
              <View style={[styles.grow, !wide && styles.sizedPhone]}>
                <Link to={`/library/collections/${c.id}`} textStyle={styles.serifDisplaySemibold}>{c.name}</Link>
                <View style={styles.rowWrap2}>
                  {(c.composer || c.catalog) && <Text style={styles.numericXsMuted}>{[c.composer, c.catalog, c.edition].filter(Boolean).join(" · ")}</Text>}
                  <View style={styles.row2}><BookMarked size={12} color={colors.mutedForeground} /><Text style={styles.numericXsMuted2}>{t("collections.materialCount", { count: countFor(c.id) })}</Text></View>
                </View>
              </View>
              <Button size="sm" variant="outline" to={`/library/collections/${c.id}`}><FolderOpen />{t("collection.manage")}</Button>
              <Button size="icon" variant="ghost" onPress={() => openEdit(c)} aria-label={`${t("common.edit")} ${c.name}`}><Pencil /></Button>
              <Button size="icon" variant="ghost" onPress={() => deleteCollection(c)} aria-label={`${t("common.delete")} ${c.name}`}><Trash2 /></Button>
            </View>
          ))}
        </Rows>
      )}

      <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      </TabsContent>
      </Tabs>

      <NewCollectionSheet
        open={editorOpen}
        onOpenChange={(o) => { setEditorOpen(o); if (!o) setEditing(null); }}
        collection={editing}
        kind={active} />
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  stack: { gap: 8 },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 80 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  rowWrap: { flexWrap: "wrap", alignItems: "center", paddingVertical: 16, flexDirection: "row", columnGap: 12, rowGap: 8 },
  box: { height: 12, width: 12, borderRadius: radius.full },
  grow: { flex: 1 },
  sizedPhone: { minWidth: "90%" },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 20, lineHeight: 25 },
  rowWrap2: { marginTop: 2, flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 12 },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, fontStyle: "italic", flexShrink: 1 },
  row2: { alignItems: "center", flexDirection: "row", gap: 4, flexShrink: 1 },
  numericXsMuted2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
});
