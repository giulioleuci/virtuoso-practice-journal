import { Check, ChevronDown, CheckSquare, Link2, Unlink } from "lucide-react";
import type { LibraryItem } from "@/domain/entities/library";
import type { StudyPoolEntry } from "@/domain/entities/studyRoutine";
import { LIBRARY_KINDS } from "@/lib/constants";
import { poolEntryKey } from "@/lib/domain/studyRoutineGenerator";
import { members } from "@/domain/logic/plan";
import { cn } from "@/lib/utils";
import { usePagination } from "@/hooks/usePagination";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Tabs, TabsContent, TabsList, TabsTrigger, underlineTab, underlineTabList } from "@/components/ui/tabs";
import { ChoiceGroup } from "@/components/shared/ChoiceGroup";
import { EmptyState } from "@/components/shared/EmptyState";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { Pager } from "@/components/shared/Pager";
import { MethodsPicker } from "../MethodsField";
import { RepetitionsEditor } from "../RepetitionsEditor";
import { SubtaskMoveButtons, SubtaskOrderSelect } from "../SubtaskOrderFields";
import type { RoutineDraft } from "./useRoutineDraft";

const POOL_PAGE = 12;
type Row = { key: string; title: string; composer?: string; entry: StudyPoolEntry; itemId?: number; kindLabel: string };

/** Sheet content: which materials feed each group, in what order, and how often each is repeated. */
export function RoutineMaterialsEditor({ d }: { d: RoutineDraft }) {
  const { t, groups, activeGroup: active, library, allSegments, collections, collectionLinks, segmentsByItem, subtaskOrder, subjects, subject } = d;
  const q = d.search.trim().toLowerCase();
  const selectedCollection = collections?.find((c) => c.id === d.collectionId);
  const collectionItems = (() => {
    const byId = new Map((library ?? []).map((item) => [item.id, item]));
    return (collectionLinks ?? []).filter((link) => link.collectionId === d.collectionId)
      .sort((a, b) => a.position - b.position).flatMap((link) => byId.get(link.itemId) ?? []);
  })();
  const sourceItems = d.collectionId === undefined ? library ?? [] : collectionItems;
  const matchesItem = (i: LibraryItem) => !q || `${i.title} ${i.composer ?? ""} ${i.catalog ?? ""} ${(segmentsByItem.get(i.id!) ?? []).map((s) => s.label).join(" ")}`.toLowerCase().includes(q);
  const items = sourceItems.filter(matchesItem);
  const kinds = LIBRARY_KINDS.filter((k) => sourceItems.some((i) => i.kind === k.key));
  const visibleCollections = (collections ?? []).filter((c) =>
    !q || `${c.name} ${c.composer ?? ""}`.toLowerCase().includes(q) ||
    (collectionLinks ?? []).some((link) => link.collectionId === c.id && (library ?? []).some((i) => i.id === link.itemId && matchesItem(i))),
  );
  const isPicked = (e: StudyPoolEntry, itemId?: number) => !!active && (
    active.pool.some((x) => poolEntryKey(x) === poolEntryKey(e)) ||
    (segmentsByItem.get(itemId ?? -1) ?? []).some((sg) => active.pool.some((x) => x.type === "segment" && x.id === sg.id)));
  const allRows: Row[] = [
    ...items.filter((i) => d.kindFilter === "repertoire" ? i.inRepertoire : d.kindFilter === "all" || i.kind === d.kindFilter).map((i) => ({
      key: `i${i.id}`, title: i.title, composer: i.composer, entry: { type: "item" as const, id: i.id! }, itemId: i.id,
      kindLabel: t(LIBRARY_KINDS.find((k) => k.key === i.kind)?.tKey ?? ""),
    })),
    ...(d.collectionId === undefined && (d.kindFilter === "all" || d.kindFilter === "collection") ? visibleCollections : []).map((c) => ({
      key: `c${c.id}`, title: c.name, composer: c.composer, entry: { type: "collection" as const, id: c.id! }, kindLabel: t("studyRoutine.collections"),
    })),
  ];
  const rows = d.onlySelected ? allRows.filter((r) => d.pinned.has(r.key)) : allRows;
  const pager = usePagination(rows, 8);
  const pin = () => d.setPinned(new Set(allRows.filter((r) => isPicked(r.entry, r.itemId)).map((r) => r.key)));

  if (!active) return <p className="text-xs text-muted-foreground">{t("routine.groupsHint")}</p>;
  const has = d.has, setEntries = d.setEntries;

  // ── order tab ───────────────────────────────────────────────────
  // Outside a custom order the list follows the score, so neighbours here are neighbours in the piece.
  const custom = subtaskOrder === "custom";
  const sectionsOf = (e: StudyPoolEntry) => e.type === "segment" ? members({ segmentId: e.id, with: e.with }) : [];
  const head = (e: StudyPoolEntry) => allSegments?.find((s) => s.id === sectionsOf(e)[0]);
  const shown = custom ? active.pool : active.pool.toSorted((a, b) =>
    (head(a)?.itemId ?? 0) - (head(b)?.itemId ?? 0) || (head(a)?.position ?? 0) - (head(b)?.position ?? 0));
  const joinable = (a: StudyPoolEntry | undefined, b: StudyPoolEntry) => !!a && !!head(a) && head(a)?.itemId === head(b)?.itemId;
  const editPool = (edit: (pool: StudyPoolEntry[]) => StudyPoolEntry[]) => d.setGroups((current) => current.map((group) => group.id !== active.id ? group : { ...group, pool: edit(group.pool) }));
  const same = (x: StudyPoolEntry) => (e: StudyPoolEntry) => poolEntryKey(e) === poolEntryKey(x);
  const join = (a: StudyPoolEntry, b: StudyPoolEntry) => editPool((pool) => pool.flatMap((e) =>
    same(a)(e) ? [{ type: "segment" as const, id: sectionsOf(a)[0], with: [...sectionsOf(a), ...sectionsOf(b)].slice(1) }] : same(b)(e) ? [] : [e]));
  const split = (g: StudyPoolEntry) => editPool((pool) => pool.flatMap((e) => same(g)(e) ? sectionsOf(g).map((id) => ({ type: "segment" as const, id })) : [e]));
  const itemOf = (entry: StudyPoolEntry) => library?.find((i) => i.id === (head(entry)?.itemId ?? (entry.type === "item" ? entry.id : undefined)));
  const sectionLabel = (entry: StudyPoolEntry) => sectionsOf(entry).map((id) => allSegments?.find((s) => s.id === id)?.label ?? "—").join(" + ");
  const labelOf = (entry: StudyPoolEntry) =>
    (entry.type === "collection" ? collections?.find((c) => c.id === entry.id)?.name : [itemOf(entry)?.title, entry.type === "segment" ? sectionLabel(entry) : undefined].filter(Boolean).join(" — ")) || "—";
  const pages = Math.ceil(shown.length / POOL_PAGE), page = Math.max(0, Math.min(d.poolPage, pages - 1)), from = page * POOL_PAGE;
  // Icon controls keep one line per section: the link joins a section with the one before it (also across a page break).
  const link = (index: number) => {
    const entry = shown[index], previous = shown[index - 1];
    return joinable(previous, entry) && (
      <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0 text-muted-foreground" title={t("tasks.joinNext")} aria-label={t("tasks.joinNextLabel", { a: labelOf(previous!), b: labelOf(entry) })} onClick={() => join(previous!, entry)}>
        <Link2 />
      </Button>
    );
  };
  const unlink = (entry: StudyPoolEntry) => sectionsOf(entry).length > 1 && (
    <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0 text-muted-foreground" title={t("tasks.splitGroup")} aria-label={t("tasks.splitGroupLabel", { label: labelOf(entry) })} onClick={() => split(entry)}>
      <Unlink />
    </Button>
  );
  const piece = (index: number) => {
    const entry = shown[index], previous = shown[index - 1];
    return entry.type === "segment" && (index === from || !previous || head(previous)?.itemId !== head(entry)?.itemId) ? itemOf(entry)?.title : undefined;
  };
  const orderPager = <Pager page={page} totalPages={pages} onChange={d.setPoolPage} className="pt-0" />;
  const canArrange = (custom && active.pool.length > 1) || shown.some((e, i) => joinable(shown[i - 1], e) || sectionsOf(e).length > 1);

  return (
    <>
      {groups.length > 1 && <ChoiceGroup label={t("routine.assignTo")} columns={Math.min(groups.length, 2)} value={active.id}
        onChange={(id) => { d.setActiveGroupId(id); d.setOnlySelected(false); d.setPoolPage(0); }}
        options={groups.map((g) => ({ value: g.id, label: <>{g.name || t("routine.groupFallback")} <span className="font-numeric opacity-70">{g.pool.length}</span></> }))} />}

      <Tabs defaultValue="pick">
        <TabsList className={underlineTabList}>
          <TabsTrigger value="pick" className={underlineTab}>{t("routine.tabPick")}</TabsTrigger>
          <TabsTrigger value="order" className={underlineTab}>{t("routine.tabOrder")}</TabsTrigger>
          <TabsTrigger value="reps" className={underlineTab}>{t("reps.routine")}</TabsTrigger>
        </TabsList>

        <TabsContent value="pick" className="mt-0 space-y-3">
          {selectedCollection && <div className="space-y-2 border-b border-border pb-3">
            <Button type="button" variant="ghost" className="h-11" onClick={() => { d.setCollectionId(undefined); d.setKindFilter("collection"); d.setOpenSections(null); pager.reset(); }}>{t("filters.backToCollections")}</Button>
            <label className="flex min-h-11 items-center gap-3 text-sm font-medium">
              <Checkbox checked={has(active, { type: "collection", id: selectedCollection.id! })} onCheckedChange={(on) => setEntries(active.id, [{ type: "collection", id: selectedCollection.id! }], on === true)} />
              {selectedCollection.name}
            </label>
            <p className="text-xs text-muted-foreground">{t("filters.collectionSelectionHint")}</p>
          </div>}
          <FilterPanel
            search={{ value: d.search, onChange: (value) => { d.setSearch(value); pager.reset(); }, placeholder: t("bulk.searchPlaceholder") }}
            filters={d.kindFilter === "all" ? [] : [{ key: "kind", label: d.kindFilter === "collection" ? t("studyRoutine.collections") : d.kindFilter === "repertoire" ? t("repertoire.title") : t(`library.kind.${d.kindFilter}`), onRemove: () => { d.setKindFilter("all"); pager.reset(); } }]}
            onReset={() => { d.setSearch(""); d.setKindFilter("all"); pager.reset(); }} resultCount={rows.length}
          >
            <FilterSelect label={t("routine.kindFilter")} value={d.kindFilter} onChange={(value) => { d.setKindFilter(value); pager.reset(); }} options={[
              { value: "all", label: t("routine.kindAll") }, { value: "repertoire", label: t("repertoire.title") },
              ...kinds.map((k) => ({ value: k.key, label: t(k.tKey) })),
              ...(d.collectionId === undefined && collections?.length ? [{ value: "collection", label: t("studyRoutine.collections") }] : []),
            ]} />
          </FilterPanel>
          <div className="flex flex-wrap gap-2">
            <Button type="button" variant={d.onlySelected ? "secondary" : "outline"} className="min-h-11" aria-pressed={d.onlySelected} onClick={() => { if (!d.onlySelected) pin(); d.setOnlySelected(!d.onlySelected); pager.reset(); }}><Check />{t("routine.onlySelected")}</Button>
            <Button type="button" variant="outline" className="min-h-11" disabled={!rows.length} onClick={() => setEntries(active.id, rows.map((r) => r.entry), true)}><CheckSquare />{t("routine.selectVisible", { n: rows.length })}</Button>
            <Button type="button" variant="outline" className="min-h-11" disabled={!rows.length} onClick={() => setEntries(active.id, rows.map((r) => r.entry), false)}>{t("routine.clearVisible")}</Button>
          </div>
          {rows.length === 0 ? (
            kinds.length === 0 && !collections?.length ? <EmptyState title={t("routine.noMaterials")} hint={t("routine.noMaterialsHint")} /> : <p className="py-6 text-center text-sm text-muted-foreground">{d.onlySelected ? t("routine.noneSelected", { group: active.name }) : t("common.noResults")}</p>
          ) : (
            <>
              <ul className="divide-y divide-border border-y border-border">
                {pager.pageItems.map((r) => {
                  const segs = r.itemId === undefined ? [] : segmentsByItem.get(r.itemId) ?? [];
                  const segOn = segs.filter((sg) => has(active, { type: "segment", id: sg.id! })).length;
                  const shownSegs = d.onlySelectedSegs ? segs.filter((sg) => has(active, { type: "segment", id: sg.id! })) : segs;
                  const others = groups.filter((g) => g.id !== active.id && has(g, r.entry)).map((g) => g.name || t("routine.groupFallback"));
                  const expanded = d.openSections === r.itemId && r.itemId !== undefined;
                  return (
                    <li key={r.key} className="py-2.5">
                      <div className="flex items-center gap-3">
                        <Checkbox id={`pool-${r.key}`} className="h-5 w-5" checked={has(active, r.entry)} onCheckedChange={(on) => setEntries(active.id, [r.entry], on === true)} />
                        <label htmlFor={`pool-${r.key}`} className="min-w-0 flex-1 cursor-pointer">
                          <span className="block text-sm font-medium [overflow-wrap:anywhere]">{r.title}</span>
                          <span className="block text-xs text-muted-foreground [overflow-wrap:anywhere]">
                            {[r.composer, d.kindFilter === "all" ? r.kindLabel : undefined, others.length ? t("routine.alsoIn", { groups: others.join(", ") }) : undefined].filter(Boolean).join(" · ")}
                          </span>
                        </label>
                        {r.entry.type === "collection" && <Button type="button" size="sm" variant="outline" className="min-h-11 shrink-0" aria-label={t("filters.collectionContents", { name: r.title })} onClick={() => { d.setCollectionId(r.entry.id); d.setKindFilter("all"); d.setSearch(""); d.setOpenSections(null); pager.reset(); }}><ChevronDown aria-hidden="true" />{t("collection.items")}</Button>}
                        {segs.length > 0 && (
                          <Button type="button" size="sm" variant="outline" className="min-h-11 shrink-0 tabular-nums" aria-expanded={expanded}
                            aria-label={`${r.title}: ${t("routine.sectionsCount", { on: segOn, n: segs.length })}`}
                            onClick={() => { d.setOpenSections(expanded ? null : r.itemId!); d.setSegmentPage(0); }}>
                            {t("routine.sectionsCount", { on: segOn, n: segs.length })}<ChevronDown className={cn("transition-transform", expanded && "rotate-180")} />
                          </Button>
                        )}
                      </div>
                      {expanded && (
                        <div className="mt-2 rounded-md bg-secondary/30 p-3">
                          <div className="mb-3 grid grid-cols-2 gap-2">
                            <Button type="button" size="sm" variant="ghost" className="h-auto min-h-11 whitespace-normal" onClick={() => setEntries(active.id, segs.map((sg) => ({ type: "segment", id: sg.id! })), true)}>{t("common.selectAll")}</Button>
                            <Button type="button" size="sm" variant="ghost" className="h-auto min-h-11 whitespace-normal" onClick={() => setEntries(active.id, segs.map((sg) => ({ type: "segment", id: sg.id! })), false)}>{t("common.removeAll")}</Button>
                            <Button type="button" size="sm" variant={d.onlySelectedSegs ? "secondary" : "ghost"} aria-pressed={d.onlySelectedSegs} className="col-span-2 h-auto min-h-11 whitespace-normal" onClick={() => { d.setOnlySelectedSegs(!d.onlySelectedSegs); d.setSegmentPage(0); }}><Check />{t("routine.onlySelected")}</Button>
                          </div>
                          <ul className="divide-y divide-border border-y border-border">
                            {shownSegs.slice(d.segmentPage * 5, d.segmentPage * 5 + 5).map((sg) => {
                              const entry: StudyPoolEntry = { type: "segment", id: sg.id! };
                              return <li key={sg.id}><label className="flex min-h-11 cursor-pointer items-center gap-3 py-2 text-sm">
                                <Checkbox checked={has(active, entry)} onCheckedChange={(on) => setEntries(active.id, [entry], on === true)} />{sg.label}
                              </label></li>;
                            })}
                          </ul>
                          <Pager page={d.segmentPage} totalPages={Math.ceil(shownSegs.length / 5)} onChange={d.setSegmentPage} />
                        </div>
                      )}
                    </li>
                  );
                })}
              </ul>
              <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
            </>
          )}
        </TabsContent>

        <TabsContent value="order" className="mt-0 space-y-3">
          <SubtaskOrderSelect value={subtaskOrder} onChange={d.setSubtaskOrder} />
          {!canArrange ? <p className="text-xs text-muted-foreground">{t("routine.orderEmpty")}</p> : custom ? (
            <>
              <ol aria-label={t("tasks.subtaskOrder")} className="divide-y divide-border rounded-md border border-border px-3">
                {shown.slice(from, from + POOL_PAGE).map((entry, offset) => {
                  const index = from + offset, label = labelOf(entry);
                  const title = piece(index);
                  return <li key={poolEntryKey(entry)} className="flex flex-wrap items-center gap-x-1 text-sm">
                    {title && <p className="basis-full pt-2 text-xs font-medium text-muted-foreground [overflow-wrap:anywhere]">{title}</p>}
                    <span className="min-w-0 flex-1 break-words py-2">{entry.type === "segment" ? sectionLabel(entry) : label}</span>
                    {/* The link keeps its column, so a row without one leaves the slot empty. */}
                    {unlink(entry)}{link(index) || <span aria-hidden="true" className="w-11 shrink-0" />}
                    {active.pool.length > 1 && <SubtaskMoveButtons label={label} index={index} count={active.pool.length} onMove={(to) => editPool((pool) => {
                      const next = [...pool];
                      [next[index], next[to]] = [next[to], next[index]];
                      return next;
                    })} />}
                  </li>;
                })}
              </ol>
              {orderPager}
            </>
          ) : (
            <>
              <p className="text-xs text-muted-foreground">{t("tasks.joinHint")}</p>
              <ol aria-label={t("practice.segmentsLabel")} className="flex flex-wrap items-center">
                {shown.slice(from, from + POOL_PAGE).map((entry, offset) => {
                  const index = from + offset, title = piece(index);
                  return <li key={poolEntryKey(entry)} className={cn("flex items-center", title && "basis-full flex-wrap")}>
                    {title && <p className="basis-full pb-1 pt-2 text-xs font-medium text-muted-foreground [overflow-wrap:anywhere]">{title}</p>}
                    {link(index)}
                    <span className="inline-flex min-h-11 items-center rounded-full border border-border bg-card pl-3 text-[0.8125rem] font-medium [overflow-wrap:anywhere] [&:not(:has(button))]:pr-3">
                      {entry.type === "segment" ? sectionLabel(entry) : labelOf(entry)}{unlink(entry)}
                    </span>
                  </li>;
                })}
              </ol>
              {orderPager}
            </>
          )}
        </TabsContent>

        <TabsContent value="reps" className="mt-0">
          {active.pool.length === 0 ? <p className="text-xs text-muted-foreground">{t("routine.noneSelected", { group: active.name })}</p> : (
            <div className="divide-y divide-border border-y border-border">
              {active.pool.map((entry) => {
                const section = entry.type === "segment" ? allSegments?.find((s) => s.id === entry.id) : undefined;
                const item = library?.find((i) => i.id === (section?.itemId ?? (entry.type === "item" ? entry.id : undefined)));
                const label = labelOf(entry);
                if (!label || label === "—") return null;
                const sections = entry.type === "item" ? segmentsByItem.get(entry.id) : section ? [section] : undefined;
                return <details key={poolEntryKey(entry)}>
                  <summary className="min-h-12 cursor-pointer py-3 text-sm [overflow-wrap:anywhere]">{label}{!!entry.methods?.length && <span className="block text-xs text-muted-foreground">{entry.methods.join(", ")}</span>}</summary>
                  <div className="mb-3"><MethodsPicker options={subjects?.find((s) => s.id === subject)?.practiceModifiers} methods={entry.methods}
                    onChange={({ methods }) => d.setGroups((current) => current.map((group) => group.id !== active.id ? group : {
                      ...group, pool: group.pool.map((currentEntry) => poolEntryKey(currentEntry) !== poolEntryKey(entry) ? currentEntry : { ...currentEntry, methods }),
                    }))} /></div>
                  {(sections?.length ? sections : [undefined]).map((segment) => (
                    <div key={segment?.id ?? "whole"} className="mb-3">
                      {entry.type === "item" && segment && <p className="py-2 text-sm font-medium [overflow-wrap:anywhere]">{segment.label}</p>}
                      <RepetitionsEditor rows={entry.repetitions?.find((row) => row.segmentId === segment?.id)?.repetitions}
                        modifiers={subjects?.find((s) => s.id === subject)?.practiceModifiers} noteVal={segment?.noteVal ?? item?.noteVal}
                        onChange={(repetitions) => d.setGroups((current) => current.map((group) => group.id !== active.id ? group : {
                          ...group, pool: group.pool.map((currentEntry) => poolEntryKey(currentEntry) !== poolEntryKey(entry) ? currentEntry : {
                            ...currentEntry,
                            repetitions: [...(currentEntry.repetitions ?? []).filter((row) => row.segmentId !== segment?.id),
                              ...(repetitions.length ? [{ segmentId: segment?.id, repetitions }] : [])],
                          }),
                        }))} />
                    </div>
                  ))}
                </details>;
              })}
            </div>
          )}
        </TabsContent>
      </Tabs>
    </>
  );
}
