import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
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
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { ItemAnalysis } from "@/components/library/ItemAnalysis";
import { ItemQuestions } from "@/components/library/ItemHelpSheet";
import { NewLibraryItemSheet } from "@/components/library/NewLibraryItemSheet";
import { BpmTimelineChart } from "@/components/library/BpmTimelineChart";
import { Grid, Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes, useWide } from "@/ui/theme";

const TABS = ["overview", "segments", "sessions", "analysis", "questions"] as const;
type Tab = (typeof TABS)[number];

/** One library item: overview, sections, sessions, analysis and teacher questions on a single page. */
export default function ItemPage() {
  const wide = useWide();
  const huge = useWide(1151);
  const big = useWide(900);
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

  if (item === undefined || sessions === undefined) return <View style={styles.panel} />;
  if (!item || item.deletedAt) return <EmptyState title={t("item.notFound")} cta={{ label: t("item.back"), icon: ChevronLeft, onPress: () => navigate("/library") }} />;

  const openQuestions = (help ?? []).filter((h) => !h.resolved).length;
  const itemCollections = (links ?? []).map((l) => collections?.find((c) => c.id === l.collectionId)).filter((c) => !!c);
  const techNames = (item.techniqueIds ?? []).map((tid) => techniques?.find((x) => x.id === tid)?.name).filter(Boolean) as string[];
  const study = (segmentIds?: number[]) =>
    navigate("/tasks/new", { state: { date: today(), prefill: { itemId: item.id, itemTitle: item.title, itemSubjectId: item.subjectId, segmentIds } } });
  const setTab = (next: Tab) => setParams(next === "overview" ? {} : { tab: next }, { replace: true });
  const isTheory = item.kind === "theory";

  const sessionRows = (list: Session[]) => (
    <Rows style={styles.ruled} role="list">
      {list.map((s) => (
        <View key={s.id} role="listitem">
          <Link to={`/sessions/${s.id}`} style={styles.row} textStyle={styles.text}>
            <Text style={styles.serifDisplay}>{meanConfidence(s.marks)?.toFixed(1).replace(/\.0$/, "") ?? "—"}</Text>
            <View style={styles.grow}>
              <View style={styles.rowBetween}>
                <Text style={styles.smallMedium}>{formatDate(s.date, lang, "weekdayShort")}</Text>
                <View style={styles.row2}>
                  <Text style={styles.numericXsMuted}>{sessionLabel(s.marks)}</Text>
                </View>
              </View>
              {s.notes && <Text style={styles.xsMuted} numberOfLines={2}>{s.notes}</Text>}
            </View>
          </Link>
        </View>
      ))}
    </Rows>
  );

  const studyBtn = <Button onPress={() => study()}><ListPlus />{t("library.practiceThis")}</Button>;

  return (
    <View style={styles.padded}>
      <View>
        <View style={styles.borderedRowBetween}>
          <Link to={`/library`} style={styles.row3} textStyle={styles.smallMediumPrimary}>
            <ChevronLeft />{t("item.back")}
          </Link>
          <Button variant="outline" onPress={() => setEditOpen(true)}><Pencil />{t("common.edit")}</Button>
        </View>
        <PageHeader title={item.title} narrow />
      </View>

      <Tabs value={tab} onValueChange={value => setTab(value as Tab)}>
      <TabsList aria-label={item.title}>
        {TABS.map((id2) => {
          const count = id2 === "segments" ? segments.length : id2 === "sessions" ? sorted.length : id2 === "questions" ? openQuestions : 0;
          return (
            <TabsTrigger key={id2} value={id2}>
              {t(`item.tab.${id2}`)}{count > 0 && <Text style={styles.numericXs}>{count}</Text>}
            </TabsTrigger>
          );
        })}
      </TabsList>
      <TabsContent value={tab}>

      {tab === "overview" && (
        <Grid style={big && styles.stack} columns={big ? [{ fr: 1 }, huge ? 340 : 260] : 1} gap={huge ? 32 : 24}>
          <View style={styles.stack2}>
            <View>
              <SectionHeader title={t("item.studyTitle")} action={studyBtn} />
              <Grid style={wide && styles.rowWrapWide} columns={2} gap={wide ? 40 : 12}>
                <View><Text style={styles.xsMuted}>{t("item.sessionsStat")}</Text><Text style={styles.numericDisplay}>{sorted.length}</Text></View>
                {!isTheory && <View><Text style={styles.xsMuted}>{t("item.lastTempo")}</Text><Text style={styles.numericDisplay}>{lastTempo ? sessionLabel(lastTempo.map(mark => ({ ...mark, confidence: undefined }))) : "—"}</Text></View>}
                {!isTheory && !!item.targetBpm && <View><Text style={styles.xsMuted}>{t("library.targetTempo")}</Text><Text style={styles.numericDisplay}>{tempoLabel(item.noteVal, item.targetBpm)}</Text></View>}
                <View><Text style={styles.xsMuted}>{t("item.lastSession")}</Text><Text style={styles.numericDisplay}>{last ? formatDate(last.date, lang, "dayMonth") : "—"}</Text></View>
              </Grid>
            </View>

            {!isTheory && sorted.some((s) => topBpm(s.marks)) && (<View>
                <SectionHeader title={t("item.tempoTrend")} action={<Press onPress={() => setTab("analysis")} style={styles.centered} textStyle={styles.smallMediumPrimary}>{t("item.fullAnalysis")}</Press>} />
                <BpmTimelineChart sessions={sorted} targetBpm={item.targetBpm} targetNoteVal={item.noteVal} />
              </View>)}

            <View>
              <SectionHeader title={t("item.recentSessions")} action={<Press onPress={() => setTab("sessions")} style={styles.centered} textStyle={styles.smallMediumPrimary}>{t("item.allSessions")}</Press>} />
              {sorted.length ? sessionRows(sorted.slice(0, 3)) : <EmptyState title={t("item.noSessions")} hint={t("item.noSessionsHint")} />}
            </View>
          </View>

          <View style={styles.stack}>
            <View>
              <Text style={styles.serifSmallSemibold} role="heading" aria-level={3}>{t("item.context")}</Text>
              <Text style={styles.xsMuted}>{t("item.collections")}</Text>
              <View style={styles.spaced}>
                {itemCollections.length ? itemCollections.map((c) => <Link key={c!.id} to={`/library/collections/${c!.id}`} style={styles.box} textStyle={styles.mediumPrimary}>{c!.name}</Link>) : <Text style={styles.small}>{t("item.noCollection")}</Text>}
              </View>
              <Text style={styles.xsMuted}>{t("item.techniques")}</Text>
              <Text style={styles.small2}>{techNames.length ? techNames.join(", ") : t("item.noTechniques")}</Text>
              {item.notes && <><Text style={styles.xsMuted}>{t("library.stableNotes")}</Text><Text style={styles.small}>{item.notes}</Text></>}

            </View>
          </View>
        </Grid>
      )}

      {tab === "segments" && (
        <View>
          <SectionHeader title={t("item.segmentsTitle")} action={<Button variant="outline" onPress={() => setEditOpen(true)}><Pencil />{t("item.manageSegments")}</Button>} />
          {segments.length === 0 ? (<EmptyState title={t("item.noSegments")} hint={t("item.noSegmentsHint")} cta={{ label: t("item.manageSegments"), icon: Pencil, onPress: () => setEditOpen(true) }} />) : (<Rows style={styles.ruled} role="list">
              {segments.map((s) => (
                <View key={s.id} style={styles.row4} role="listitem">
                  <View style={styles.grow2}>
                    <Text style={styles.serifBaseMedium} role="heading" aria-level={3}>{s.label}</Text>
                    {s.barStart !== undefined && <Text style={styles.xsMuted}>{t("segments.bars", { start: s.barStart, end: s.barEnd! })}</Text>}
                    <View style={styles.rowWrap}>
                      {(s.targetBpm ?? item.targetBpm) && <Text style={styles.numericXsMuted2}>{tempoLabel(s.targetBpm !== undefined ? s.noteVal : item.noteVal, (s.targetBpm ?? item.targetBpm)!)} · {t(s.targetBpm !== undefined ? "segments.specific" : "segments.inherited")}</Text>}
                      {s.notes && <Text style={styles.numericXsMuted2}>{s.notes}</Text>}
                      {s.layers.map((l) => <Text key={l} style={styles.numericXsMuted2}>{l}</Text>)}
                      {(s.techniqueIds ?? []).map((tid) => <Text key={tid} style={styles.numericXsMuted2}>{techniques?.find((x) => x.id === tid)?.name}</Text>)}
                    </View>
                  </View>
                  <Button size="icon" variant="ghost" to={`/library/item/${itemId}/segment/${s.id}`} aria-label={`${t("item.segmentHistory")}: ${s.label}`}><History /></Button>
                  <Button size="icon" variant="outline" onPress={() => study([s.id])} aria-label={`${t("library.practiceThis")}: ${s.label}`}><ListPlus /></Button>
                </View>
              ))}
            </Rows>)}
        </View>
      )}

      {tab === "sessions" && (
        <View>
          <SectionHeader title={t("item.pathTitle")} action={studyBtn} />
          {sorted.length ? sessionRows(sorted) : <EmptyState title={t("item.noSessions")} hint={t("item.noSessionsHint")} cta={{ label: t("library.practiceThis"), icon: ListPlus, onPress: () => study() }} />}
        </View>
      )}

      {tab === "analysis" && <ItemAnalysis itemId={itemId} />}
      {tab === "questions" && <ItemQuestions itemId={itemId} />}
      </TabsContent>
      </Tabs>

      <NewLibraryItemSheet open={editOpen} onOpenChange={setEditOpen} kind={item.kind} item={item} />
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  row: { width: "100%", alignItems: "flex-start", paddingVertical: 12, flexDirection: "row", gap: 12 },
  text: { textAlign: "left" },
  serifDisplay: { textAlign: "center", fontFamily: fonts.serif, fontVariant: ["tabular-nums"], fontSize: 20, lineHeight: 20, width: 40 },
  grow: { flex: 1 },
  rowBetween: { flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", flexDirection: "row", columnGap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  row2: { flexDirection: "row", gap: 12, flexShrink: 1 },
  numericXsMuted: { fontWeight: "400", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  padded: { paddingBottom: 96 },
  borderedRowBetween: { marginBottom: 20, flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", borderBottomWidth: 1, borderColor: colors.border, paddingBottom: 16, flexDirection: "row", gap: 12 },
  row3: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, flexShrink: 1 },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  numericXs: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
  stack: { gap: 24 },
  stack2: { gap: 32 },
  rowWrapWide: { flexWrap: "wrap", flexDirection: "row" },
  numericDisplay: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xl },
  centered: { minHeight: 44, alignItems: "center", justifyContent: "center" },
  serifSmallSemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.sm, marginBottom: 8 },
  spaced: { marginBottom: 12 },
  box: { marginRight: 12, alignSelf: "flex-start" },
  mediumPrimary: { fontWeight: "500", color: colors.primary },
  small: { ...sizes.sm },
  small2: { ...sizes.sm, marginBottom: 12 },
  row4: { alignItems: "center", paddingVertical: 16, flexDirection: "row", gap: 4 },
  grow2: { marginRight: 8, flex: 1 },
  serifBaseMedium: { fontFamily: fonts.serif, fontWeight: "500", ...sizes.base },
  rowWrap: { marginTop: 4, flexWrap: "wrap", flexDirection: "row", columnGap: 12 },
  numericXsMuted2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
});
