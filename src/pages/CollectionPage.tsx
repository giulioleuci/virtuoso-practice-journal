import { useLock } from "@/hooks/useLock";
import { matchesSearch } from "@/lib/domain/listFilters";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link, TextLink, useNavigate, useParams } from "@/ui/router";
import { ArrowDown, ArrowUp, ChevronLeft, Pencil, ListPlus, Plus, X } from "@/ui/icons";
import { toast } from "@/ui/toast";
import type { CollectionItem } from "@/domain/entities/collection";
import { collectionLinkInputSchema } from "@/lib/schemas";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import type { LibraryItem } from "@/domain/entities/library";
import { collectionsService } from "@/lib/services";
import { today } from "@/lib/date";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { useI18n } from "@/lib/i18n";
import { useCollection, useCollectionItems, useLibrary, useSubjects } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { FilterPanel } from "@/components/shared/FilterPanel";
import { Pager } from "@/components/shared/Pager";
import { usePagination } from "@/hooks/usePagination";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { NewCollectionSheet } from "@/components/collections/NewCollectionSheet";
import { FullRow, Grid, Rows, Text } from "@/ui/elements";
import { alpha, colors, radius, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** One collection: its materials, and the rest of the library to add from. */
export default function CollectionPage() {
  const wide = useWide();
  const { t } = useI18n();
  const deleteWithUndo = useDeleteWithUndo();
  const navigate = useNavigate();
  const { id } = useParams();
  const collectionId = Number(id);
  const collection = useCollection(collectionId);
  const links = useCollectionItems(collectionId);
  const kind = collection?.kind ?? "collection";
  const library = useLibrary();
  const subjects = useSubjects();

  const [busy, setBusy] = useLock();
  const [error, setError] = useState<string>();
  const [linkDraft, setLinkDraft] = useState<{ itemId: number; reference: string; pageStart: string; pageEnd: string }>();
  const linkInput = linkDraft && { reference: linkDraft.reference.trim() || undefined, pageStart: linkDraft.pageStart === "" ? undefined : Number(linkDraft.pageStart), pageEnd: linkDraft.pageEnd === "" ? undefined : Number(linkDraft.pageEnd) };
  const validLink = collectionLinkInputSchema.safeParse(linkInput).success;
  const [search, setSearch] = useState("");
  const [composer, setComposer] = useState("");
  const [editOpen, setEditOpen] = useState(false);

  const includedIds = useMemo(() => new Set((links ?? []).map((l) => l.itemId)), [links]);
  const included = useMemo(() => {
    const byId = new Map((library ?? []).map(item => [item.id, item]));
    return (links ?? []).toSorted((a, b) => a.position - b.position).flatMap(link => byId.get(link.itemId) ?? []);
  }, [library, links]);
  const candidates = useMemo(() => (library ?? []).filter((i) => !includedIds.has(i.id!)), [library, includedIds]);
  const composers = useMemo(() => [...new Set(candidates.map((c) => c.composer).filter(Boolean) as string[])].sort((a, b) => a.localeCompare(b)), [candidates]);
  const filtered = useMemo(() => candidates
    .filter((i) => (!composer || i.composer === composer) && matchesSearch(search, i.title, i.composer))
    .sort((a, b) => a.title.localeCompare(b.title)), [candidates, search, composer]);

  const pager = usePagination(filtered, 5);

  if (collection === undefined || library === undefined || links === undefined) return <View style={styles.panel} />;
  if (!collection || collection.deletedAt) return <EmptyState title={t("collection.notFound")} cta={{ label: t("collection.all"), icon: ChevronLeft, onPress: () => navigate("/library/collections") }} />;

  const subjectOf = (subjectId: number) => subjects?.find((s) => s.id === subjectId);
  const reportError = (e: unknown) => setError(e instanceof Error && /^(collection|library)\.error\./.test(e.message) ? t(e.message) : t("errors.couldNotSave"));
  const add = async (item: LibraryItem) => {
    if (!setBusy(true)) return;
    setError(undefined);
    try { await collectionsService.addItems(collectionId, [item.id!]); toast.success(t("toast.pieceAdded")); }
    catch (e) { reportError(e); } finally { setBusy(false); }
  };
  const remove = async (item: LibraryItem) => {
    const link = links.find(l => l.itemId === item.id)!;
    const order = links.map(l => l.itemId);
    if (!setBusy(true)) return;
    setError(undefined);
    try {
      await deleteWithUndo({ onError: reportError, remove: () => collectionsService.removeItems(collectionId, [item.id!]), restore: async () => {
        try {
          await collectionsService.addItems(collectionId, [item.id!]);
          await collectionsService.updateItemLink(collectionId, item.id!, link);
          const current = await collectionsService.items(collectionId);
          const present = new Set(current.map(l => l.itemId));
          await collectionsService.reorderItems(collectionId, [...order.filter(id => present.has(id)), ...current.filter(l => !order.includes(l.itemId)).map(l => l.itemId)]);
        } catch (e) { reportError(e); }
      }, message: t("toast.pieceRemoved") });
    } catch (e) { reportError(e); } finally { setBusy(false); }
  };
  const move = async (itemId: number, direction: -1 | 1) => {
    const ids = links.map(link => link.itemId);
    const i = ids.indexOf(itemId), j = i + direction;
    if (j < 0 || j >= ids.length) return;
    [ids[i], ids[j]] = [ids[j], ids[i]];
    if (!setBusy(true)) return;
    setError(undefined);
    try { await collectionsService.reorderItems(collectionId, ids); }
    catch (e) { reportError(e); } finally { setBusy(false); }
  };
  const editLink = (link: CollectionItem) => setLinkDraft({ itemId: link.itemId, reference: link.reference ?? "", pageStart: link.pageStart?.toString() ?? "", pageEnd: link.pageEnd?.toString() ?? "" });
  const saveLink = async () => {
    if (!linkDraft || !linkInput || !validLink || busy) return;
    if (!setBusy(true)) return;
    setError(undefined);
    try { await collectionsService.updateItemLink(collectionId, linkDraft.itemId, linkInput); setLinkDraft(undefined); }
    catch (e) { reportError(e); } finally { setBusy(false); }
  };
  const study = () =>
    navigate("/tasks/new", { state: { date: today(), prefill: { collectionId, subjectId: collection.defaultSubjectId ?? included[0]?.subjectId } } });

  return (
    <View style={styles.padded}>
      <Link to={`/library/collections?kind=${kind}`} style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft />{t("collection.all")}
      </Link>
      <PageHeader
        title={collection.name}

        actions={<Button variant="outline" onPress={() => setEditOpen(true)}><Pencil />{t("collections.editCollection")}</Button>} />

      {error && <Text role="alert" style={styles.smallDestructive}>{error}</Text>}
      <View style={styles.spaced}>
        <SectionHeader title={t("collection.items")} action={included.length > 0 && <Button onPress={study}><ListPlus />{t("collection.study")}</Button>} style={styles.stack} />
        {included.length === 0 ? (<Text style={styles.smallMuted}>{t("collection.emptyItems")}</Text>) : (<Rows style={styles.ruled} role="list">
            {included.map((item, index) => {
              const link = links.find(l => l.itemId === item.id)!;
              return (
              <View key={item.id} style={styles.stack2} role="listitem">
                <View style={styles.row2}>
                  <View style={styles.box}><SubjectDot subject={subjectOf(item.subjectId)} /></View>
                  <View style={styles.grow}>
                    <TextLink to={`/library/item/${item.id}`} style={styles.baseMedium}>{item.title}</TextLink>
                    {item.composer && <Text style={styles.xsMuted}>{item.composer}</Text>}
                    <Text style={styles.xsMuted2}>{t(`library.kind.${item.kind}`)}{link.reference ? ` · ${link.reference}` : ""}{link.pageStart ? ` · ${t("collection.pageStart")}: ${link.pageStart}${link.pageEnd ? `–${link.pageEnd}` : ""}` : ""}</Text>
                  </View>
                </View>
                <View style={styles.rowWrap}>
                  <View style={styles.row3}>
                    <Button size="icon" variant="ghost" disabled={busy || index === 0} aria-label={t("segments.moveUp")} onPress={() => move(item.id!, -1)}><ArrowUp /></Button>
                    <Button size="icon" variant="ghost" disabled={busy || index === included.length - 1} aria-label={t("segments.moveDown")} onPress={() => move(item.id!, 1)}><ArrowDown /></Button>
                  </View>
                  <Button size="icon" variant="ghost" aria-label={t("collection.editLink")} onPress={() => editLink(link)}><Pencil /></Button>
                  <Button size="icon" variant="ghost" disabled={busy} aria-label={t("collection.removeNamed", { title: item.title })} onPress={() => remove(item)} style={styles.spaced2}><X /></Button>
                </View>
                {linkDraft?.itemId === item.id && <Grid style={styles.ruled2} columns={wide ? 2 : 1} gap={12}>
                  <FullRow><LabelRow style={styles.stack3} textStyle={styles.xsMedium}>{t("collection.reference")}<Input autoFocus maxLength={120} value={linkDraft.reference} onChangeText={(value) => setLinkDraft({ ...linkDraft, reference: value })} onSubmit={() => void saveLink()} /></LabelRow></FullRow>
                  {(["pageStart", "pageEnd"] as const).map(field => <LabelRow key={field} style={styles.stack3} textStyle={styles.xsMedium}>{t(`collection.${field}`)}<Input aria-invalid={!validLink} value={linkDraft[field]} number onChangeText={(value) => setLinkDraft({ ...linkDraft, [field]: value })} onSubmit={() => void saveLink()} /></LabelRow>)}
                  {!validLink && <FullRow><Text role="alert" style={styles.xsDestructive}>{t("collection.error.pages")}</Text></FullRow>}
                  <Button variant="ghost" onPress={() => setLinkDraft(undefined)}>{t("common.cancel")}</Button><Button disabled={busy || !validLink} onPress={() => void saveLink()}>{t("common.save")}</Button>
                </Grid>}
              </View>
            ); })}
          </Rows>)}
      </View>

      <View>
        <SectionHeader title={t("collection.addFromLibrary")} />
        <FilterPanel search={{ value: search, onChange: value => { setSearch(value); pager.reset(); }, placeholder: t("collection.search") }}
          filters={composer ? [{ key: "composer", label: `${t("collection.author")}: ${composer}`, onRemove: () => { setComposer(""); pager.reset(); } }] : []}
          onReset={() => { setSearch(""); setComposer(""); pager.reset(); }} resultCount={filtered.length}>
          <LabelRow style={styles.stack3} textStyle={styles.xsMedium}>{t("collection.author")}
            <Select value={String(composer) || "__none"} onValueChange={(value) => { setComposer((value === "__none" ? "" : value)); pager.reset(); }}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent>
              <SelectItem value="__none">{t("collection.allAuthors")}</SelectItem>
              {composers.map(c => <SelectItem key={c} value={String(c)}>{c}</SelectItem>)}
            </SelectContent></Select>
          </LabelRow>
        </FilterPanel>
        {filtered.length === 0 ? (<EmptyState title={t("collection.noCandidates")} hint={t("collection.noCandidatesHint")} />) : (<Rows style={styles.ruled} role="list">
            {pager.pageItems.map((item) => (
              <View key={item.id} style={styles.row4} role="listitem">
                <SubjectDot subject={subjectOf(item.subjectId)} />
                <View style={styles.grow}>
                  <Text style={styles.smallMedium}>{item.title}</Text>
                  {item.composer && <Text style={styles.xsMuted}>{item.composer}</Text>}
                  <Text style={styles.xsMuted2}>{t(`library.kind.${item.kind}`)}</Text>
                </View>
                <Button size="icon" variant="outline" disabled={busy} aria-label={t("collection.addNamed", { title: item.title })} onPress={() => add(item)}><Plus /></Button>
              </View>
            ))}
          </Rows>)}
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      </View>

      <NewCollectionSheet open={editOpen} onOpenChange={setEditOpen} collection={collection} kind={kind} />
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  smallDestructive: { color: colors.destructive, ...sizes.sm, marginBottom: 16 },
  spaced: { marginBottom: 40 },
  stack: { flexWrap: "wrap", gap: 12 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, borderTopWidth: 1, borderColor: colors.border, paddingVertical: 24 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  stack2: { paddingVertical: 16, gap: 12 },
  row2: { alignItems: "flex-start", flexDirection: "row", gap: 12 },
  box: { paddingTop: 6, flexShrink: 1 },
  grow: { flex: 1 },
  baseMedium: { fontWeight: "500", ...sizes.base },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs },
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 8 },
  row3: { flexDirection: "row", gap: 4, flexShrink: 1 },
  spaced2: { marginLeft: "auto" },
  ruled2: { width: "100%", borderTopWidth: 1, borderColor: colors.border, paddingTop: 12 },
  stack3: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  xsDestructive: { color: colors.destructive, ...sizes.xs },
  row4: { alignItems: "center", paddingVertical: 12, flexDirection: "row", gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
});
