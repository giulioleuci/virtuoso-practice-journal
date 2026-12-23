import { StyleSheet, View } from "react-native";
import { matchesSearch } from "@/lib/domain/listFilters";
import { Check, ChevronDown, CheckSquare, Link2, Unlink } from "@/ui/icons";
import type { LibraryItem } from "@/domain/entities/library";
import type { StudyPoolEntry } from "@/domain/entities/studyRoutine";
import { LIBRARY_KINDS } from "@/lib/constants";
import { poolEntryKey } from "@/lib/domain/studyRoutineGenerator";
import { members } from "@/domain/logic/plan";
import { usePagination } from "@/hooks/usePagination";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { ChoiceGroup } from "@/components/shared/ChoiceGroup";
import { EmptyState } from "@/components/shared/EmptyState";
import { FilterPanel, FilterSelect } from "@/components/shared/FilterPanel";
import { Pager } from "@/components/shared/Pager";
import { MethodsPicker } from "../MethodsField";
import { RepetitionsEditor } from "../RepetitionsEditor";
import { SubtaskMoveButtons, SubtaskOrderSelect } from "../SubtaskOrderFields";
import type { RoutineDraft } from "./useRoutineDraft";
import { Details, Grid, Rows, Summary, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes, shared } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

const POOL_PAGE = 12;
type Row = { key: string; title: string; composer?: string; entry: StudyPoolEntry; itemId?: number; kindLabel: string };

/** Sheet content: which materials feed each group, in what order, and how often each is repeated. */
export function RoutineMaterialsEditor({ d }: { d: RoutineDraft }) {
  const { t, groups, activeGroup: active, library, allSegments, collections, collectionLinks, segmentsByItem, subtaskOrder, subjects, subject } = d;
  const selectedCollection = collections?.find((c) => c.id === d.collectionId);
  const collectionItems = (() => {
    const byId = new Map((library ?? []).map((item) => [item.id, item]));
    return (collectionLinks ?? []).filter((link) => link.collectionId === d.collectionId)
      .sort((a, b) => a.position - b.position).flatMap((link) => byId.get(link.itemId) ?? []);
  })();
  const sourceItems = d.collectionId === undefined ? library ?? [] : collectionItems;
  const matchesItem = (i: LibraryItem) => matchesSearch(d.search, i.title, i.composer, i.catalog, ...(segmentsByItem.get(i.id!) ?? []).map((s) => s.label));
  const items = sourceItems.filter(matchesItem);
  const kinds = LIBRARY_KINDS.filter((k) => sourceItems.some((i) => i.kind === k.key));
  const visibleCollections = (collections ?? []).filter((c) =>
    matchesSearch(d.search, c.name, c.composer) ||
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

  if (!active) return <Text style={styles.xsMuted}>{t("routine.groupsHint")}</Text>;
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
  const split = (g: StudyPoolEntry) => editPool((pool) => pool.flatMap<StudyPoolEntry>((e) => same(g)(e) ? sectionsOf(g).map((id) => ({ type: "segment" as const, id })) : [e]));
  const itemOf = (entry: StudyPoolEntry) => library?.find((i) => i.id === (head(entry)?.itemId ?? (entry.type === "item" ? entry.id : undefined)));
  const sectionLabel = (entry: StudyPoolEntry) => sectionsOf(entry).map((id) => allSegments?.find((s) => s.id === id)?.label ?? "—").join(" + ");
  const labelOf = (entry: StudyPoolEntry) =>
    (entry.type === "collection" ? collections?.find((c) => c.id === entry.id)?.name : [itemOf(entry)?.title, entry.type === "segment" ? sectionLabel(entry) : undefined].filter(Boolean).join(" — ")) || "—";
  const pages = Math.ceil(shown.length / POOL_PAGE), page = Math.max(0, Math.min(d.poolPage, pages - 1)), from = page * POOL_PAGE;
  // Icon controls keep one line per section: the link joins a section with the one before it (also across a page break).
  const link = (index: number) => {
    const entry = shown[index], previous = shown[index - 1];
    return joinable(previous, entry) && (
      <Button size="icon" variant="ghost" aria-label={t("tasks.joinNextLabel", { a: labelOf(previous!), b: labelOf(entry) })} onPress={() => join(previous!, entry)} textStyle={styles.muted}>
        <Link2 />
      </Button>
    );
  };
  const unlink = (entry: StudyPoolEntry) => sectionsOf(entry).length > 1 && (
    <Button size="icon" variant="ghost" aria-label={t("tasks.splitGroupLabel", { label: labelOf(entry) })} onPress={() => split(entry)} textStyle={styles.muted}>
      <Unlink />
    </Button>
  );
  const piece = (index: number) => {
    const entry = shown[index], previous = shown[index - 1];
    return entry.type === "segment" && (index === from || !previous || head(previous)?.itemId !== head(entry)?.itemId) ? itemOf(entry)?.title : undefined;
  };
  const orderPager = <Pager page={page} totalPages={pages} onChange={d.setPoolPage} style={styles.padded} />;
  const canArrange = (custom && active.pool.length > 1) || shown.some((e, i) => joinable(shown[i - 1], e) || sectionsOf(e).length > 1);

  return (
    <>
      {groups.length > 1 && <ChoiceGroup label={t("routine.assignTo")} columns={Math.min(groups.length, 2)} value={active.id}
        onChange={(id) => { d.setActiveGroupId(id); d.setOnlySelected(false); d.setPoolPage(0); }}
        options={groups.map((g) => ({ value: g.id, label: <><Text>{g.name || t("routine.groupFallback")} <Text style={styles.numeric}>{g.pool.length}</Text></Text></> }))} />}

      <Tabs defaultValue="pick">
        <TabsList>
          <TabsTrigger value="pick">{t("routine.tabPick")}</TabsTrigger>
          <TabsTrigger value="order">{t("routine.tabOrder")}</TabsTrigger>
          <TabsTrigger value="reps">{t("reps.routine")}</TabsTrigger>
        </TabsList>

        <TabsContent value="pick" style={styles.stack}>
          {selectedCollection && <View style={styles.borderedStack}>
            <Button style={shared.start} variant="ghost" onPress={() => { d.setCollectionId(undefined); d.setKindFilter("collection"); d.setOpenSections(null); pager.reset(); }}>{t("filters.backToCollections")}</Button>
            <LabelRow style={styles.row} textStyle={styles.smallMedium}>
              <Checkbox checked={has(active, { type: "collection", id: selectedCollection.id! })} onCheckedChange={(on) => setEntries(active.id, [{ type: "collection", id: selectedCollection.id! }], on === true)} />
              {selectedCollection.name}
            </LabelRow>
            <Text style={styles.xsMuted}>{t("filters.collectionSelectionHint")}</Text>
          </View>}
          <FilterPanel
            search={{ value: d.search, onChange: (value) => { d.setSearch(value); pager.reset(); }, placeholder: t("bulk.searchPlaceholder") }}
            filters={d.kindFilter === "all" ? [] : [{ key: "kind", label: d.kindFilter === "collection" ? t("studyRoutine.collections") : d.kindFilter === "repertoire" ? t("repertoire.title") : t(`library.kind.${d.kindFilter}`), onRemove: () => { d.setKindFilter("all"); pager.reset(); } }]}
            onReset={() => { d.setSearch(""); d.setKindFilter("all"); pager.reset(); }} resultCount={rows.length}>
            <FilterSelect label={t("routine.kindFilter")} value={d.kindFilter} onChange={(value) => { d.setKindFilter(value); pager.reset(); }} options={[
              { value: "all", label: t("routine.kindAll") }, { value: "repertoire", label: t("repertoire.title") },
              ...kinds.map((k) => ({ value: k.key, label: t(k.tKey) })),
              ...(d.collectionId === undefined && collections?.length ? [{ value: "collection", label: t("studyRoutine.collections") }] : []),
            ]} />
          </FilterPanel>
          <View style={styles.rowWrap}>
            <Button variant={d.onlySelected ? "secondary" : "outline"} aria-pressed={d.onlySelected} onPress={() => { if (!d.onlySelected) pin(); d.setOnlySelected(!d.onlySelected); pager.reset(); }}><Check />{t("routine.onlySelected")}</Button>
            <Button variant="outline" disabled={!rows.length} onPress={() => setEntries(active.id, rows.map((r) => r.entry), true)}><CheckSquare />{t("routine.selectVisible", { n: rows.length })}</Button>
            <Button variant="outline" disabled={!rows.length} onPress={() => setEntries(active.id, rows.map((r) => r.entry), false)}>{t("routine.clearVisible")}</Button>
          </View>
          {rows.length === 0 ? (
            kinds.length === 0 && !collections?.length ? <EmptyState title={t("routine.noMaterials")} hint={t("routine.noMaterialsHint")} /> : <Text style={styles.smallMuted}>{d.onlySelected ? t("routine.noneSelected", { group: active.name }) : t("common.noResults")}</Text>
          ) : (
            <>
              <Rows style={styles.ruled} role="list">
                {pager.pageItems.map((r) => {
                  const segs = r.itemId === undefined ? [] : segmentsByItem.get(r.itemId) ?? [];
                  const segOn = segs.filter((sg) => has(active, { type: "segment", id: sg.id! })).length;
                  const shownSegs = d.onlySelectedSegs ? segs.filter((sg) => has(active, { type: "segment", id: sg.id! })) : segs;
                  const others = groups.filter((g) => g.id !== active.id && has(g, r.entry)).map((g) => g.name || t("routine.groupFallback"));
                  const expanded = d.openSections === r.itemId && r.itemId !== undefined;
                  return (
                    <View key={r.key} style={styles.padded2} role="listitem">
                      <View style={styles.row2}>
                        <Checkbox id={`pool-${r.key}`} checked={has(active, r.entry)} onCheckedChange={(on) => setEntries(active.id, [r.entry], on === true)} style={styles.sized} />
                        <LabelRow htmlFor={`pool-${r.key}`} style={styles.grow}>
                          <Text style={styles.smallMedium}>{r.title}</Text>
                          <Text style={styles.xsMuted}>
                            {[r.composer, d.kindFilter === "all" ? r.kindLabel : undefined, others.length ? t("routine.alsoIn", { groups: others.join(", ") }) : undefined].filter(Boolean).join(" · ")}
                          </Text>
                        </LabelRow>
                        {r.entry.type === "collection" && <Button size="sm" variant="outline" aria-label={t("filters.collectionContents", { name: r.title })} onPress={() => { d.setCollectionId(r.entry.id); d.setKindFilter("all"); d.setSearch(""); d.setOpenSections(null); pager.reset(); }}><ChevronDown />{t("collection.items")}</Button>}
                        {segs.length > 0 && (<Button size="sm" variant="outline" aria-expanded={expanded}
                            aria-label={`${r.title}: ${t("routine.sectionsCount", { on: segOn, n: segs.length })}`}
                            onPress={() => { d.setOpenSections(expanded ? null : r.itemId!); d.setSegmentPage(0); }} textStyle={styles.numeric2}>
                            {t("routine.sectionsCount", { on: segOn, n: segs.length })}<ChevronDown style={expanded && styles.box} />
                          </Button>)}
                      </View>
                      {expanded && (<View style={styles.panel}>
                          <Grid style={styles.spaced} columns={2} gap={8}>
                            <Button size="sm" variant="ghost" onPress={() => setEntries(active.id, segs.map((sg) => ({ type: "segment", id: sg.id! })), true)}>{t("common.selectAll")}</Button>
                            <Button size="sm" variant="ghost" onPress={() => setEntries(active.id, segs.map((sg) => ({ type: "segment", id: sg.id! })), false)}>{t("common.removeAll")}</Button>
                            <Button size="sm" variant={d.onlySelectedSegs ? "secondary" : "ghost"} aria-pressed={d.onlySelectedSegs} onPress={() => { d.setOnlySelectedSegs(!d.onlySelectedSegs); d.setSegmentPage(0); }}><Check />{t("routine.onlySelected")}</Button>
                          </Grid>
                          <Rows style={styles.ruled} role="list">
                            {shownSegs.slice(d.segmentPage * 5, d.segmentPage * 5 + 5).map((sg) => {
                              const entry: StudyPoolEntry = { type: "segment", id: sg.id! };
                              return <View key={sg.id} role="listitem"><LabelRow style={styles.row3} textStyle={styles.small}>
                                <Checkbox checked={has(active, entry)} onCheckedChange={(on) => setEntries(active.id, [entry], on === true)} />{sg.label}
                              </LabelRow></View>;
                            })}
                          </Rows>
                          <Pager page={d.segmentPage} totalPages={Math.ceil(shownSegs.length / 5)} onChange={d.setSegmentPage} />
                        </View>)}
                    </View>
                  );
                })}
              </Rows>
              <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
            </>
          )}
        </TabsContent>

        <TabsContent value="order" style={styles.stack}>
          <SubtaskOrderSelect value={subtaskOrder} onChange={d.setSubtaskOrder} />
          {!canArrange ? <Text style={styles.xsMuted}>{t("routine.orderEmpty")}</Text> : custom ? (
            <>
              <Rows aria-label={t("tasks.subtaskOrder")} style={styles.bordered} role="list">
                {shown.slice(from, from + POOL_PAGE).map((entry, offset) => {
                  const index = from + offset, label = labelOf(entry);
                  const title = piece(index);
                  return <View key={poolEntryKey(entry)} style={styles.rowWrap2} role="listitem">
                    {title && <Text style={styles.xsMediumMuted}>{title}</Text>}
                    <Text style={styles.small2}>{entry.type === "segment" ? sectionLabel(entry) : label}</Text>
                    {/* The link keeps its column, so a row without one leaves the slot empty. */}
                    {unlink(entry)}{link(index) || <View aria-hidden style={styles.sized2} />}
                    {active.pool.length > 1 && <SubtaskMoveButtons label={label} index={index} count={active.pool.length} onMove={(to) => editPool((pool) => {
                      const next = [...pool];
                      [next[index], next[to]] = [next[to], next[index]];
                      return next;
                    })} />}
                  </View>;
                })}
              </Rows>
              {orderPager}
            </>
          ) : (
            <>
              <Text style={styles.xsMuted}>{t("tasks.joinHint")}</Text>
              <View aria-label={t("practice.segmentsLabel")} style={styles.rowWrap3} role="list">
                {shown.slice(from, from + POOL_PAGE).map((entry, offset) => {
                  const index = from + offset, title = piece(index);
                  return <View key={poolEntryKey(entry)} style={[styles.row4, title && styles.box2]} role="listitem">
                    {title && <Text style={styles.xsMediumMuted2}>{title}</Text>}
                    {link(index)}
                    <View style={[styles.cardRow, sectionsOf(entry).length < 2 && styles.even]}>
                      {entry.type === "segment" ? <Text style={styles.smallMedium2}>{sectionLabel(entry)}</Text> : <Text style={styles.smallMedium2}>{labelOf(entry)}</Text>}{unlink(entry)}
                    </View>
                  </View>;
                })}
              </View>
              {orderPager}
            </>
          )}
        </TabsContent>

        <TabsContent value="reps" style={styles.spaced2}>
          {active.pool.length === 0 ? <Text style={styles.xsMuted}>{t("routine.noneSelected", { group: active.name })}</Text> : (
            <Rows style={styles.ruled}>
              {active.pool.map((entry) => {
                const section = entry.type === "segment" ? allSegments?.find((s) => s.id === entry.id) : undefined;
                const item = library?.find((i) => i.id === (section?.itemId ?? (entry.type === "item" ? entry.id : undefined)));
                const label = labelOf(entry);
                if (!label || label === "—") return null;
                const sections = entry.type === "item" ? segmentsByItem.get(entry.id) : section ? [section] : undefined;
                return <Details key={poolEntryKey(entry)}>
                  <Summary style={styles.box3} textStyle={styles.small}>{label}{!!entry.methods?.length && <Text style={styles.xsMuted}>{entry.methods.join(", ")}</Text>}</Summary>
                  <View style={styles.spaced}><MethodsPicker options={subjects?.find((s) => s.id === subject)?.practiceModifiers} methods={entry.methods}
                    onChange={({ methods }) => d.setGroups((current) => current.map((group) => group.id !== active.id ? group : {
                      ...group, pool: group.pool.map((currentEntry) => poolEntryKey(currentEntry) !== poolEntryKey(entry) ? currentEntry : { ...currentEntry, methods }),
                    }))} /></View>
                  {(sections?.length ? sections : [undefined]).map((segment) => (
                    <View key={segment?.id ?? "whole"} style={styles.spaced}>
                      {entry.type === "item" && segment && <Text style={styles.smallMedium3}>{segment.label}</Text>}
                      <RepetitionsEditor rows={entry.repetitions?.find((row) => row.segmentId === segment?.id)?.repetitions}
                        modifiers={subjects?.find((s) => s.id === subject)?.practiceModifiers} noteVal={segment?.noteVal ?? item?.noteVal}
                        onChange={(repetitions) => d.setGroups((current) => current.map((group) => group.id !== active.id ? group : {
                          ...group, pool: group.pool.map((currentEntry) => poolEntryKey(currentEntry) !== poolEntryKey(entry) ? currentEntry : {
                            ...currentEntry,
                            repetitions: [...(currentEntry.repetitions ?? []).filter((row) => row.segmentId !== segment?.id),
                              ...(repetitions.length ? [{ segmentId: segment?.id, repetitions }] : [])],
                          }),
                        }))} />
                    </View>
                  ))}
                </Details>;
              })}
            </Rows>
          )}
        </TabsContent>
      </Tabs>
    </>
  );
}

const styles = StyleSheet.create({
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  muted: { color: colors.mutedForeground },
  padded: { paddingTop: 0 },
  numeric: { fontFamily: fonts.numeric, opacity: 0.7 },
  stack: { marginTop: 0, gap: 12 },
  borderedStack: { borderBottomWidth: 1, borderColor: colors.border, paddingBottom: 12, gap: 8 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  smallMuted: { textAlign: "center", color: colors.mutedForeground, ...sizes.sm, paddingVertical: 24 },
  ruled: { borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border },
  padded2: { paddingVertical: 10 },
  row2: { alignItems: "center", flexDirection: "row", gap: 12 },
  sized: { height: 20, width: 20 },
  grow: { flex: 1 },
  numeric2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  box: { transform: [{ rotate: "180deg" }] },
  panel: { marginTop: 8, borderRadius: radius.md, backgroundColor: alpha(colors.secondary, 0.3), padding: 12 },
  spaced: { marginBottom: 12 },
  row3: { minHeight: 44, alignItems: "center", paddingVertical: 8, flexDirection: "row", gap: 12 },
  small: { ...sizes.sm },
  bordered: { borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, paddingHorizontal: 12 },
  rowWrap2: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 4 },
  xsMediumMuted: { ...sizes.xs, fontWeight: "500", color: colors.mutedForeground, flexBasis: "100%", paddingTop: 8, flexShrink: 1 },
  small2: { ...sizes.sm, flex: 1, paddingVertical: 8 },
  sized2: { width: 44 },
  rowWrap3: { flexWrap: "wrap", alignItems: "center", flexDirection: "row" },
  row4: { alignItems: "center", flexDirection: "row", flexShrink: 1 },
  box2: { flexBasis: "100%", flexWrap: "wrap" },
  xsMediumMuted2: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs, flexBasis: "100%", paddingBottom: 4, paddingTop: 8, flexShrink: 1 },
  even: { paddingRight: 12 },
  cardRow: { minHeight: 44, alignItems: "center", borderRadius: radius.full, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.card, paddingLeft: 12, flexDirection: "row", flexShrink: 1 },
  smallMedium2: { fontWeight: "500", fontSize: 13, lineHeight: 19.5, flexShrink: 1 },
  spaced2: { marginTop: 0 },
  box3: { minHeight: 48, paddingVertical: 12 },
  smallMedium3: { fontWeight: "500", ...sizes.sm, paddingVertical: 8 },
});
