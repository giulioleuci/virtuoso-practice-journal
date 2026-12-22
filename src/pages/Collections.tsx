import { matchesSearch } from "@/lib/domain/listFilters";
import { color as themeColor } from "@/ui/theme";
import { useMemo, useState, useEffect } from "react";
import { useCollectionLinks, useCollections } from "@/presentation/hooks/useEntities";
import { Link, useSearchParams } from "@/ui/router";
import type { Collection } from "@/domain/entities/collection";
import type { CollectionKind } from "@/domain/entities/common";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger, underlineTab, underlineTabList } from "@/components/ui/tabs";
import { Plus, Pencil, Trash2, ChevronLeft, FolderOpen, BookMarked } from "@/ui/icons";
import { collectionsService } from "@/lib/services";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { NewCollectionSheet } from "@/components/collections/NewCollectionSheet";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { Pager } from "@/components/shared/Pager";
import { usePagination } from "@/hooks/usePagination";
import { Div, Ul, Li, Span } from "@/ui/html";

export default function Collections() {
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
    <Div className="pb-24">
      <Link to="/library" className="mb-4 inline-flex min-h-11 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
        <ChevronLeft className="h-4 w-4" /> {t("nav.library")}
      </Link>
      <PageHeader
        title={t("collections.title")}
        actions={<Button onClick={openCreate}><Plus /> {t(`collections.newByKind.${active}`)}</Button>}
      />

      <Tabs value={active} onValueChange={value => { setActive(value as CollectionKind); setComposer("all"); pager.reset(); }}>
      <TabsList aria-label={t("collections.title")} className={underlineTabList}>
        {(["manual", "collection"] as const).map(key => (
          <TabsTrigger
            key={key}
            value={key}
            className={underlineTab}
          >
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
        <Div className="space-y-2"><Div className="paper-skeleton h-20" /><Div className="paper-skeleton h-20" /></Div>
      ) : !sorted.length && collections.length > 0 ? (
        <EmptyState title={t("common.noResults")} />
      ) : !sorted.length ? (
        <EmptyState
          icon={FolderOpen}
          hint={t(`collections.emptyByKind.${active}`)}
          cta={{ label: t(`collections.newByKind.${active}`), onClick: openCreate }}
        />
      ) : (
        <Ul className="divide-y divide-border border-t border-border">
          {pager.pageItems.map((c) => (
            <Li key={c.id} className="flex flex-wrap items-center gap-x-3 gap-y-2 py-4">
              <Span
                className="h-3 w-3 shrink-0 rounded-full"
                style={{ backgroundColor: themeColor(c.color ? `key-${c.color}` : "muted") }}
                aria-hidden
              />
              <Div className="min-w-[90%] flex-1 min-[700px]:min-w-0">
                <Link to={`/library/collections/${c.id}`} className="block wrap-break-word font-serif text-xl font-semibold leading-tight hover:underline underline-offset-4">{c.name}</Link>
                <Div className="mt-0.5 flex flex-wrap items-center gap-x-3 text-xs tabular-nums text-muted-foreground wrap-anywhere">
                  {(c.composer || c.catalog) && <Span className="italic">{[c.composer, c.catalog, c.edition].filter(Boolean).join(" · ")}</Span>}
                  <Span className="inline-flex items-center gap-1"><BookMarked className="h-3 w-3" /> {t("collections.materialCount", { count: countFor(c.id) })}</Span>
                </Div>
              </Div>
              <Button asChild size="sm" variant="outline" className="min-h-11"><Link to={`/library/collections/${c.id}`}><FolderOpen />{t("collection.manage")}</Link></Button>
              <Button size="icon" variant="ghost" className="h-11 w-11" onClick={() => openEdit(c)} aria-label={`${t("common.edit")} ${c.name}`}><Pencil /></Button>
              <Button size="icon" variant="ghost" className="h-11 w-11 hover:text-destructive" onClick={() => deleteCollection(c)} aria-label={`${t("common.delete")} ${c.name}`}><Trash2 /></Button>
            </Li>
          ))}
        </Ul>
      )}

      <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      </TabsContent>
      </Tabs>

      <NewCollectionSheet
        open={editorOpen}
        onOpenChange={(o) => { setEditorOpen(o); if (!o) setEditing(null); }}
        collection={editing}
        kind={active}
      />
    </Div>
  );
}
