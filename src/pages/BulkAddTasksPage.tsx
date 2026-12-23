import { useLock } from "@/hooks/useLock";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { ChevronLeft, Check, FolderOpen, ListMusic } from "@/ui/icons";
import { useNavigate, useSearchParams } from "@/ui/router";
import { toast } from "@/ui/toast";
import { LIBRARY_KINDS } from "@/lib/constants";
import { filterLibrary, matchesSearch } from "@/lib/domain/listFilters";
import { bulkTasks, MAX_BULK_TASKS, presetDates, presetRecurrence, resolveWhen, type RepeatPreset, type When } from "@/lib/domain/taskPresets";
import { useI18n } from "@/lib/i18n";
import { tasksService } from "@/lib/services";
import { today } from "@/lib/date";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";

import { FilterPanel } from "@/components/shared/FilterPanel";
import { WhenFields } from "@/components/diary/WhenFields";
import { SubtaskOrderSelect } from "@/components/diary/SubtaskOrderFields";
import type { SubtaskOrder } from "@/domain/entities/task";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { useSegments, useCollectionLinks, useCollections, useLibrary, useSubjects } from "@/presentation/hooks/useEntities";
import { Details, Grid, Rows, Summary, Text } from "@/ui/elements";
import { colors, fonts, radius, shadows, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** Add many library items to the plan at once: whole kinds, whole collections or single sections. */
export default function BulkAddTasksPage() {
  const wide = useWide();
  const { t } = useI18n();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const subjects = useSubjects();
  const library = useLibrary();
  const allSegments = useSegments();
  const collections = useCollections();
  const links = useCollectionLinks();

  const [subjectId, setSubjectId] = useState<number | undefined>(Number(params.get("subject")) || undefined);
  const [repertoireOnly, setRepertoireOnly] = useState(false);
  const [query, setQuery] = useState("");
  const [itemIds, setItemIds] = useState<Set<number>>(new Set());
  const [sectionIds, setSectionIds] = useState<Set<number>>(new Set());
  const [when, setWhen] = useState<When>("today");
  const [custom, setCustom] = useState(today());
  const [repeat, setRepeat] = useState<RepeatPreset>("none");
  const [subtaskOrder, setSubtaskOrder] = useState<SubtaskOrder>("library");
  const [busy, setBusy] = useLock();

  const subject = subjectId ?? subjects?.[0]?.id;
  const items = useMemo(() => filterLibrary(library ?? [], { subjectId: subject, repertoireOnly }).filter((i) => i.subjectId === subject && matchesSearch(query, i.title, i.composer)), [library, subject, query, repertoireOnly]);
  const kinds = LIBRARY_KINDS.filter((k) => items.some((i) => i.kind === k.key));
  const collectionIdsByItem = useMemo(() => {
    const map = new Map<number, number[]>();
    for (const l of links ?? []) map.set(l.itemId, [...(map.get(l.itemId) ?? []), l.collectionId]);
    return map;
  }, [links]);
  const shownCollections = (collections ?? []).filter((c) => items.some((i) => collectionIdsByItem.get(i.id!)?.includes(c.id!)));
  const selected = items.filter((i) => itemIds.has(i.id!));

  const setMany = (ids: number[], on: boolean) =>
    setItemIds((prev) => {
      const next = new Set(prev);
      ids.forEach((id) => (on ? next.add(id) : next.delete(id)));
      return next;
    });
  const toggleSection = (id: number, on: boolean) =>
    setSectionIds((prev) => {
      const next = new Set(prev);
      if (on) next.add(id);
      else next.delete(id);
      return next;
    });

  const submit = async () => {
    if (busy) return;
    if (!selected.length) return void toast.error(t("bulk.none"));
    const date = resolveWhen(when, custom);
    const recurrence = presetRecurrence(repeat, date);
    const dates = presetDates(when, custom, repeat);
    if (!dates.length) return void toast.error(t("bulk.noDates"));
    if (dates.length * selected.length > MAX_BULK_TASKS) return void toast.error(t("bulk.tooMany"));
    if (!setBusy(true)) return;
    try {
      for (const input of bulkTasks(selected, allSegments ?? [], sectionIds, date, recurrence, subtaskOrder)) await tasksService.create(input);
      toast.success(t("bulk.done", { count: dates.length * selected.length }));
      navigate(`/?date=${dates[0]}`);
    } catch {
      toast.error(t("quick.failed"));
      setBusy(false);
    }
  };

  return (
    <View style={styles.padded}>
      <PageHeader
        title={t("bulk.title")}

        actions={<Button variant="outline" to="/tasks/new"><ChevronLeft />{t("bulk.back")}</Button>} />

      <View style={[styles.card, wide && styles.paddedWide]}>
        <Grid columns={wide ? 2 : 1} gap={16}>
          <LabelRow style={styles.stack} textStyle={styles.xsMedium}>
            {t("common.subject")}
            <SubjectSelect subjects={subjects} value={subject} onChange={(id) => { setSubjectId(id); setItemIds(new Set()); setSectionIds(new Set()); }} />
          </LabelRow>
          <View style={styles.search}><FilterPanel search={{ value: query, onChange: setQuery, placeholder: t("bulk.searchPlaceholder") }}
            filters={repertoireOnly ? [{ key: "repertoire", label: t("repertoire.title"), onRemove: () => setRepertoireOnly(false) }] : []}
            onReset={() => { setQuery(""); setRepertoireOnly(false); }} resultCount={library === undefined ? undefined : items.length}>
            <LabelRow style={styles.row} textStyle={styles.small}><Checkbox checked={repertoireOnly} onCheckedChange={on => setRepertoireOnly(on === true)} />{t("repertoire.title")}</LabelRow>
          </FilterPanel></View>
        </Grid>

        <View style={styles.rowWrap}>
          <Button size="sm" variant="outline" onPress={() => setMany(items.map((i) => i.id!), true)}><Check />{t("bulk.selectAll")}</Button>
          <Button size="sm" variant="ghost" onPress={() => setMany(items.map((i) => i.id!), false)}>{t("common.none")}</Button>
          {shownCollections.map((c) => (
            <Button
              key={c.id}
              size="sm"
              variant="outline"
              onPress={() => setMany(items.filter((i) => collectionIdsByItem.get(i.id!)?.includes(c.id!)).map((i) => i.id!), true)} textStyle={styles.text}>
              <FolderOpen />+ {c.name}
            </Button>
          ))}
        </View>

        {kinds.length === 0 ? (<View style={styles.spaced}>
            <EmptyState title={t("bulk.emptyTitle")} hint={t("bulk.emptyHint")} />
          </View>) : (kinds.map(({ key, tKey }) => {
            const ofKind = items.filter((i) => i.kind === key);
            return (
              <View key={key} style={styles.ruled}>
                <View style={styles.rowBetween}>
                  <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>{t(tKey)}</Text>
                  <View style={styles.row2}>
                    <Button size="sm" variant="ghost" onPress={() => setMany(ofKind.map((i) => i.id!), true)}>{t("common.all")}</Button>
                    <Button size="sm" variant="ghost" onPress={() => setMany(ofKind.map((i) => i.id!), false)}>{t("common.none")}</Button>
                  </View>
                </View>
                <Rows role="list">
                  {ofKind.map((item) => {
                    const segs = (allSegments ?? []).filter((s) => s.itemId === item.id);
                    return (
                      <View key={item.id} style={styles.padded2} role="listitem">
                        <LabelRow style={styles.row3}>
                          <Checkbox checked={itemIds.has(item.id!)} onCheckedChange={(on) => setMany([item.id!], on === true)} />
                          <Text style={styles.box}>
                            <Text style={styles.medium}>{item.title}</Text>{" "}
                            <Text style={styles.xsMuted}>{item.composer}</Text>
                          </Text>
                        </LabelRow>
                        {segs.length > 0 && (<Details style={styles.spaced2}>
                            <Summary style={styles.row4} marker={false} textStyle={styles.xsMuted}>
                              <ListMusic size={14} />{t("bulk.sections", { count: segs.length })}
                            </Summary>
                            <View role="group" aria-label={t("bulk.sectionsOf", { title: item.title })} style={styles.rowWrap2}>
                              {segs.map((s) => (
                                <LabelRow key={s.id} style={styles.row5} textStyle={styles.small2}>
                                  <Checkbox
                                    checked={sectionIds.has(s.id)}
                                    onCheckedChange={(on) => { toggleSection(s.id, on === true); if (on === true) setMany([item.id!], true); }} />
                                  {s.label}
                                </LabelRow>
                              ))}
                            </View>
                          </Details>)}
                      </View>
                    );
                  })}
                </Rows>
              </View>
            );
          }))}

        <View style={styles.ruledRowWrap}>
          <WhenFields when={when} custom={custom} repeat={repeat} onWhen={setWhen} onCustom={setCustom} onRepeat={setRepeat} />
          {repeat !== "none" && <>
            <SubtaskOrderSelect value={subtaskOrder} onChange={setSubtaskOrder} />
            <Text style={styles.xsMuted2}>{t("quick.repeatHelp")}{subtaskOrder === "custom" && ` ${t("bulk.customSubtaskOrderHint")}`}</Text>
          </>}
        </View>

        <View style={styles.ruledRow}>
          <Button variant="ghost" to="/">{t("common.cancel")}</Button>
          <Button disabled={busy || !selected.length} onPress={() => void submit()}>
            {/* The count is tasks, not materials: every material lands on every chosen day. */}
            <Check />{t("bulk.addN", { count: selected.length * presetDates(when, custom, repeat).length })}
          </Button>
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  card: { borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft },
  paddedWide: { padding: 24 },
  stack: { gap: 6 },
  search: { marginTop: 16 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8 },
  small: { ...sizes.sm },
  rowWrap: { marginTop: 16, flexWrap: "wrap", flexDirection: "row", gap: 8 },
  text: { textAlign: "left" },
  spaced: { marginTop: 24 },
  ruled: { marginTop: 28, borderTopWidth: 1, borderColor: colors.border, paddingTop: 24 },
  rowBetween: { marginBottom: 8, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl2, flexShrink: 1 },
  row2: { flexDirection: "row", gap: 4, flexShrink: 1 },
  padded2: { paddingVertical: 12 },
  row3: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 12 },
  box: { flexShrink: 1 },
  medium: { fontWeight: "500" },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  spaced2: { marginLeft: 32, marginTop: 4 },
  row4: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 6, alignSelf: "flex-start" },
  rowWrap2: { marginTop: 8, flexWrap: "wrap", flexDirection: "row", columnGap: 16, rowGap: 4 },
  row5: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
  small2: { fontSize: 13, lineHeight: 19.5 },
  ruledRowWrap: { marginTop: 28, flexWrap: "wrap", alignItems: "flex-end", borderTopWidth: 1, borderColor: colors.border, paddingTop: 24, flexDirection: "row", columnGap: 28, rowGap: 16 },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs, flexBasis: "100%", flexShrink: 1 },
  ruledRow: { marginTop: 32, justifyContent: "flex-end", borderTopWidth: 1, borderColor: colors.border, paddingTop: 20, flexDirection: "row", gap: 8 },
});
