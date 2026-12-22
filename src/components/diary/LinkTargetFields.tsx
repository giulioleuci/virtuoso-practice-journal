/** Shared "Link to" picker used by the new and edit task pages.
 *  Enforces mutual exclusivity: free | item (+optional segments) | collection.
 */
import { filterLibrary, matchesSearch, sortLibrary } from "@/lib/domain/listFilters";
import { useMemo } from "react";
import { useCollectionLinks, useLibrary } from "@/presentation/hooks/useEntities";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import type { LibraryKind } from "@/domain/entities/common";
import type { Collection, CollectionItem } from "@/domain/entities/collection";
import type { LibraryItem } from "@/domain/entities/library";
import type { TaskLinkType } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { Label } from "@/components/ui/label";
import {
  Select, SelectContent, SelectItem, SelectTrigger, SelectValue,
} from "@/components/ui/select";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { cn } from "@/lib/utils";

interface Props {
  subjectId: number | undefined;
  linkType: TaskLinkType;
  setLinkType: (t: TaskLinkType) => void;
  itemId: number | undefined;
  setItemId: (id: number | undefined) => void;
  segmentIds: number[];
  setSegmentIds: (ids: number[]) => void;
  collectionId: number | undefined;
  setCollectionId: (id: number | undefined) => void;
}

const KIND_VALS: (LibraryKind | "all" | "repertoire")[] = ["all", "repertoire", "piece", "study", "technique", "exercise", "theory"];
const LINK_TYPE_VALS: TaskLinkType[] = ["free", "item", "collection"];

export function LinkTargetFields({
  subjectId, linkType, setLinkType,
  itemId, setItemId, segmentIds, setSegmentIds,
  collectionId, setCollectionId,
}: Props) {
  const { t } = useI18n();
  const library = useLibrary();
  const allCollections = usePresentationRead("collections.active");
  const allCollectionItems = useCollectionLinks();
  const segments = usePresentationRead("library.segments", [itemId]);


  return (
    <Div className="space-y-4">
      <Div className="space-y-2">
        <Label className="text-xs font-medium text-foreground">{t("link.linkTo")}</Label>
        <Div className="flex flex-wrap gap-1.5">
          {LINK_TYPE_VALS.map((val) => (
            <Button
              key={val}
              type="button"
              aria-pressed={linkType === val}
              onClick={() => {
                setLinkType(val);
                if (val !== "item") { setItemId(undefined); setSegmentIds([]); }
                if (val !== "collection") setCollectionId(undefined);
              }}
              className={cn(
                "min-h-11 text-xs px-3 py-1.5 rounded-paper border transition-colors",
                linkType === val
                  ? "bg-primary text-primary-foreground border-primary"
                  : "border-border text-muted-foreground hover:text-foreground"
              )}
            >{val === "free" ? t("link.freeTask") : val === "item" ? t("link.item") : t("link.collection")}</Button>
          ))}
        </Div>
      </Div>

      {linkType === "item" && (
        <ItemPicker key={subjectId}
          subjectId={subjectId}
          library={library ?? []}
          allCollections={allCollections ?? []}
          allCollectionItems={allCollectionItems ?? []}
          itemId={itemId}
          setItemId={(id) => { setItemId(id); setSegmentIds([]); }}
        />
      )}

      {linkType === "item" && itemId && !!segments?.length && (
        <MultiChipPicker
          label={t("link.segmentsOptional")}
          options={segments.map((s) => ({ value: s.id, label: s.label }))}
          value={segmentIds}
          onChange={setSegmentIds}
          placeholder={t("link.wholeItem")}
        />
      )}

      {linkType === "collection" && (
        <Div className="space-y-2">
          <Label className="text-xs font-medium text-foreground">{t("link.collection")}</Label>
          <Select
            value={collectionId?.toString() ?? ""}
            onValueChange={(v) => setCollectionId(Number(v))}
          >
            <SelectTrigger aria-label={t("link.collection")}><SelectValue placeholder={t("link.pickCollection")} /></SelectTrigger>
            <SelectContent>
              {(allCollections ?? []).length === 0 && (
                <Div className="px-3 py-2 text-sm text-muted-foreground">{t("link.noCollections")}</Div>
              )}
              {(allCollections ?? []).map((c) => (
                <SelectItem key={c.id} value={c.id.toString()}>
                  {c.name}{c.composer ? ` — ${c.composer}` : ""}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </Div>
      )}
    </Div>
  );
}

import { useState } from "react";
import { Div, Button } from "@/ui/html";

function ItemPicker({
  subjectId, library, allCollections, allCollectionItems, itemId, setItemId,
}: {
  subjectId: number | undefined;
  library: LibraryItem[];
  allCollections: Collection[];
  allCollectionItems: CollectionItem[];
  itemId: number | undefined;
  setItemId: (id: number | undefined) => void;
}) {
  const { t, lang } = useI18n();
  const [kindFilter, setKindFilter] = useState<LibraryKind | "all" | "repertoire">("all");
  const [collectionFilter, setCollectionFilter] = useState<number | "all">("all");
  const [search, setSearch] = useState("");
  const [sortBy, setSortBy] = useState<"title" | "composer">("title");

  const items = useMemo(() => {
    const found = filterLibrary(library, {
      subjectId, collectionId: collectionFilter === "all" ? undefined : collectionFilter, repertoireOnly: kindFilter === "repertoire",
      kind: kindFilter === "all" || kindFilter === "repertoire" ? undefined : kindFilter,
    }, allCollectionItems).filter((i) => matchesSearch(search, i.title, i.composer, i.catalog));
    return sortLibrary(found, sortBy, lang);
  }, [library, subjectId, kindFilter, collectionFilter, sortBy, allCollectionItems, search, lang]);

  return (
    <Div className="space-y-3">
      <FilterPanel search={{ value: search, onChange: setSearch, placeholder: t("library.searchTitleComposer") }}
        filters={[
          ...(kindFilter !== "all" ? [{ key: "kind", label: kindFilter === "repertoire" ? t("repertoire.title") : t(`library.kind.${kindFilter}`), onRemove: () => setKindFilter("all") }] : []),
          ...(collectionFilter !== "all" ? [{ key: "collection", label: allCollections.find(c => c.id === collectionFilter)?.name ?? String(collectionFilter), onRemove: () => setCollectionFilter("all") }] : []),
        ]} onReset={() => { setSearch(""); setKindFilter("all"); setCollectionFilter("all"); }} resultCount={items.length}
        sorting={<FilterSelect label={t("link.sortBy")} value={sortBy} onChange={setSortBy} options={[{ value: "title", label: t("common.title") }, { value: "composer", label: t("link.sortByComposerAuthor") }]} />}>
        <FilterSelect label={t("link.filterByKind")} value={kindFilter} onChange={setKindFilter} options={KIND_VALS.map(value => ({ value, label: value === "all" ? t("common.all") : value === "repertoire" ? t("repertoire.title") : t(`library.kind.${value}`) }))} />
        {allCollections.length > 0 && <FilterSelect label={t("link.filterByCollection")} value={String(collectionFilter)} onChange={value => setCollectionFilter(value === "all" ? "all" : Number(value))} options={[{ value: "all", label: t("link.allCollections") }, ...allCollections.map(c => ({ value: String(c.id), label: c.name }))]} />}
      </FilterPanel>
      <Div className="space-y-2">
        <Label className="text-xs font-medium text-foreground">{t("link.item")}</Label>
        <Select
          value={itemId?.toString() ?? ""}
          onValueChange={(v) => setItemId(Number(v))}
          disabled={!subjectId}
        >
          <SelectTrigger aria-label={t("link.item")}>
            <SelectValue placeholder={subjectId ? t("link.pickItem") : t("link.pickSubjectFirst")} />
          </SelectTrigger>
          <SelectContent>
            {items.length === 0 && (
              <Div className="px-3 py-2 text-sm text-muted-foreground">{t("link.noItems")}</Div>
            )}
            {items.map((i) => (
              <SelectItem key={i.id} value={i.id.toString()}>
                {i.title}{i.composer ? ` — ${i.composer}` : ""}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </Div>
    </Div>
  );
}
