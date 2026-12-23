import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useLibrary, useHelpRequests, useQuestionSections, useSubjects } from "@/presentation/hooks/useEntities";
import type { ColorKey, SubjectType } from "@/domain/entities/common";
import type { HelpRequest } from "@/domain/entities/helpRequest";
import { questionsOn } from "@/domain/logic/assignments";
import { helpRequestsService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetDescription } from "@/components/ui/sheet";
import { Button } from "@/components/ui/button";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Textarea } from "@/components/ui/textarea";
import { CheckCircle2, MessageCircleQuestion, MessageSquareQuote, ChevronRight } from "@/ui/icons";
import { Accordion, AccordionItem, AccordionTrigger, AccordionContent, Preview } from "@/components/ui/accordion";
import { Link } from "@/ui/router";
import { toast } from "@/ui/toast";
import { useKeyboardInset } from "@/hooks/useKeyboardInset";
import { EmptyState } from "@/components/shared/EmptyState";
import { subjectColorCss } from "@/lib/subjectColors";
import { useOnChange } from "@/hooks/useOnChange";
import { Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

interface Props {
  open: boolean;
  onOpenChange: (o: boolean) => void;
  /** Optional filter: only show requests for library items of this subject. */
  subjectId?: number;
}

type Tab = "open" | "answered";

export function TeacherRecapSheet({ open, onOpenChange, subjectId }: Props) {
  const { t, lang } = useI18n();
  const helpRequests = useHelpRequests();
  const sectionOf = useQuestionSections(helpRequests);
  const items = useLibrary();
  const subjects = useSubjects();

  const [tab, setTab] = useState<Tab>("open");
  const [answeringId, setAnsweringId] = useState<number | null>(null);
  const [answerDraft, setAnswerDraft] = useState("");
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string>();
  const keyboardInset = useKeyboardInset();

  useOnChange([open], () => { if (!open) { setAnsweringId(null); setAnswerDraft(""); } });

  const list = useMemo(() => {
    const scoped = subjectId === undefined ? helpRequests ?? [] : questionsOn(subjectId, helpRequests ?? [], items ?? []);
    return scoped.filter((h) => h.resolved === (tab === "answered")).sort((a, b) => b.createdAt - a.createdAt);
  }, [helpRequests, tab, items, subjectId]);

  const grouped = useMemo(() => {
    const itemsMap = new Map((items ?? []).map((i) => [i.id, i]));
    const subjectsMap = new Map((subjects ?? []).map((s) => [s.id, s]));

    const map = new Map<string, { subjectName: string; subjectColor?: ColorKey; subjectType?: SubjectType; subjectCustomColor?: string; items: Map<number | "none", { itemId?: number; itemTitle: string; reqs: HelpRequest[] }> }>();
    for (const h of list) {
      const item = h.itemId !== undefined ? itemsMap.get(h.itemId) : undefined;
      const subject = item?.subjectId !== undefined ? subjectsMap.get(item.subjectId) : undefined;
      const subjectKey = subject?.name ?? t("diary.otherSubject");
      let bucket = map.get(subjectKey);
      if (!bucket) {
        bucket = { subjectName: subjectKey, subjectColor: subject?.color, subjectType: subject?.type, subjectCustomColor: subject?.customColor, items: new Map() };
        map.set(subjectKey, bucket);
      }
      const itemKey = h.itemId ?? "none";
      let entry = bucket.items.get(itemKey);
      if (!entry) {
        entry = { itemId: h.itemId, itemTitle: item?.title ?? t("recap.generalQuestions"), reqs: [] };
        bucket.items.set(itemKey, entry);
      }
      entry.reqs.push(h);
    }
    return Array.from(map.values());
  }, [list, items, subjects, t]);

  const startAnswer = (h: HelpRequest) => {
    setAnsweringId(h.id ?? null);
    setAnswerDraft(h.answer ?? "");
  };

  const saveAnswer = async (id: number) => {
    if (saving) return;
    setSaving(true); setSaveError(undefined);
    try {
      await helpRequestsService.saveAnswer(id, answerDraft);
      setAnsweringId(null); setAnswerDraft("");
      toast.success(t("toast.answerSaved"));
    } catch { setSaveError(t("errors.couldNotSave")); }
    finally { setSaving(false); }
  };

  const resolve = async (id: number) => {
    if (saving) return;
    setSaving(true); setSaveError(undefined);
    try { await helpRequestsService.resolve(id); toast.success(t("toast.markedResolved")); }
    catch { setSaveError(t("errors.couldNotSave")); }
    finally { setSaving(false); }
  };

  const resolveAll = async () => {
    const ids = list.map((h) => h.id).filter((id): id is number => id !== undefined);
    if (saving || !ids.length) return;
    setSaving(true); setSaveError(undefined);
    try { await helpRequestsService.resolveAll(ids); toast.success(t("toast.allMarkedResolved")); }
    catch { setSaveError(t("errors.couldNotSave")); }
    finally { setSaving(false); }
  };

  return (
    <Sheet open={open} onOpenChange={value => { if (!saving) onOpenChange(value); }}>
      <SheetContent height={0.92} style={[styles.box, !!keyboardInset && { paddingBottom: keyboardInset + 24 }]}>
        <SheetHeader style={styles.padded}>
          <SheetTitle style={styles.serifDisplay}>{t("recap.title")}</SheetTitle>
          <SheetDescription style={styles.xs}>{t("recap.subtitle")}</SheetDescription>
        </SheetHeader>

        {/* Full-width segmented tabs */}
        {saveError && <Text role="alert" style={styles.smallDestructive}>{saveError}</Text>}
        <Tabs value={tab} onValueChange={value => setTab(value as Tab)}>
        <TabsList aria-label={t("recap.title")} style={styles.panelStack}>
          {(["open", "answered"] as Tab[]).map((tk) => (
            <TabsTrigger
              key={tk}
              value={tk}
              disabled={saving} style={styles.box2} textStyle={styles.xsMedium}>
              {tk === "open" ? t("recap.openTab") : t("recap.answeredTab")}
            </TabsTrigger>
          ))}
        </TabsList>
        <TabsContent value={tab}>

        <View style={styles.stack}>
          {helpRequests === undefined || items === undefined || subjects === undefined ? <View style={styles.panel} /> : list.length === 0 ? (<EmptyState title={tab === "open" ? t("recap.noOpenQuestions") : t("recap.noAnswers")} />) : (<>
              {tab === "open" && (<Button variant="outline" size="sm" disabled={saving} onPress={resolveAll} style={styles.sized}>
                  <CheckCircle2 /> {t("recap.resolveAll")}
                </Button>)}
              {grouped.map((g) => (
                <View key={g.subjectName} style={styles.stack2}>
                  <Text style={styles.serifXsMutedCaps} role="heading" aria-level={3}>{g.subjectName}</Text>
                  <Accordion style={styles.stack2}>
                    {Array.from(g.items.entries()).map(([itemKey, b]) => (
                      <AccordionItem
                        key={itemKey}
                        value={String(itemKey)} style={styles.card}>
                        <AccordionTrigger style={styles.stack3}>
                          <View style={styles.row}>
                            <View
                              aria-hidden
                              style={[styles.box3, { backgroundColor: subjectColorCss(g.subjectColor, g.subjectType, g.subjectCustomColor) }]} />
                            <Preview lines={1} style={styles.serifBase}>{b.itemTitle}</Preview>
                            <Text style={styles.numericXsMuted}>
                              {b.reqs.length}
                            </Text>
                          </View>
                        </AccordionTrigger>
                        <AccordionContent style={styles.padded2}>
                          {b.itemId && items?.some(item => item.id === b.itemId) && (
                            <Link
                              to={`/library/item/${b.itemId}?tab=questions`}
                              onPress={() => onOpenChange(false)}
                              style={styles.row2} textStyle={styles.xsPrimary}>
                              {t("recap.openInLibrary")} <ChevronRight size={12} />
                            </Link>
                          )}
                          <View style={styles.stack4} role="list">
                            {b.reqs.map((r) => {
                              const isAnswering = answeringId === r.id;
                              return (
                                <View key={r.id} style={styles.panel2} role="listitem">
                                  {/* Question */}
                                  <View style={styles.row3}>
                                    {r.resolved ? (<CheckCircle2 style={styles.spaced} size={16} color={colors.mutedForeground} />) : (<MessageCircleQuestion style={styles.spaced} size={16} color={colors.primary} />)}
                                    <View style={styles.grow}>
                                      {r.segmentId !== undefined && sectionOf.has(r.segmentId) && <Text style={styles.xsMediumMuted}>{sectionOf.get(r.segmentId)}</Text>}
                                      <Text style={styles.small}>
                                        {r.question}
                                      </Text>
                                    </View>
                                  </View>

                                  {/* Answer */}
                                  {r.answer && !isAnswering && (<View style={styles.panelRow}>
                                      <MessageSquareQuote style={styles.spaced2} size={16} color={colors.mutedForeground} />
                                      <View style={styles.grow2}>
                                        <Text style={styles.small}>
                                          {r.answer}
                                        </Text>
                                        {r.answeredAt && (<Text style={styles.numericXsMutedCaps}>
                                            {formatDate(new Date(r.answeredAt), lang, "medium")}
                                          </Text>)}
                                      </View>
                                    </View>)}

                                  {/* Inline answer editor */}
                                  {isAnswering && (<View style={styles.stack5}>
                                      <Textarea
                                        aria-label={t("recap.editAnswer")}
                                        disabled={saving}
                                        autoFocus
                                        value={answerDraft}
                                        placeholder={t("recap.answerPlaceholder")} onChangeText={setAnswerDraft} style={styles.answer} />
                                      <View style={styles.row4}>
                                        <Button variant="outline" disabled={saving} onPress={() => setAnsweringId(null)} style={styles.grow}>
                                          {t("common.cancel")}
                                        </Button>
                                        <Button disabled={saving} onPress={() => r.id && saveAnswer(r.id)} style={styles.wide}>
                                          {t("recap.saveAnswer")}
                                        </Button>
                                      </View>
                                    </View>)}

                                  {/* Action row */}
                                  {!isAnswering && (<Rows style={styles.ruledRow} horizontal line={alpha(colors.border, 0.5)}>
                                      <Press
                                        disabled={saving}
                                        onPress={() => startAnswer(r)}
                                        style={styles.row5} textStyle={styles.xsPrimary}>
                                        <MessageSquareQuote size={14} />
                                        {r.answer ? t("recap.editAnswer") : t("recap.recordAnswer")}
                                      </Press>
                                      {!r.resolved && (<Press
                                          disabled={saving}
                                          onPress={() => r.id && resolve(r.id)}
                                          style={styles.row5} textStyle={styles.xsMuted}>
                                          <CheckCircle2 size={14} />
                                          {t("recap.resolve")}
                                        </Press>)}
                                    </Rows>)}
                                </View>
                              );
                            })}
                          </View>
                        </AccordionContent>
                      </AccordionItem>
                    ))}
                  </Accordion>
                </View>
              ))}
            </>)}
        </View>
        </TabsContent>
        </Tabs>
      </SheetContent>
    </Sheet>
  );
}

const styles = StyleSheet.create({
  box: { paddingHorizontal: 16, gap: 0 },
  padded: { paddingHorizontal: 0 },
  text: { textAlign: "left" },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl2 },
  xs: { ...sizes.xs },
  smallDestructive: { color: colors.destructive, ...sizes.sm, marginTop: 16 },
  panelStack: { marginTop: 16, padding: 4, backgroundColor: alpha(colors.muted, 0.6), gap: 4 },
  box2: { minHeight: 44, borderRadius: radius.lg },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  stack: { marginTop: 16, gap: 16 },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 96 },
  sized: { width: "100%" },
  stack2: { gap: 8 },
  serifXsMutedCaps: { fontFamily: fonts.serif, textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 1.2, paddingHorizontal: 4 },
  card: { backgroundColor: colors.card, borderRadius: radius.md, overflow: "hidden" },
  stack3: { paddingHorizontal: 14, paddingVertical: 12, width: "100%", gap: 8 },
  row: { alignItems: "center", flex: 1, flexDirection: "row", gap: 8 },
  box3: { height: 10, width: 10, borderRadius: radius.full },
  serifBase: { textAlign: "left", fontFamily: fonts.serif, fontSize: 16, lineHeight: 22, flex: 1 },
  numericXsMuted: { textAlign: "left", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, borderRadius: radius.full, backgroundColor: alpha(colors.accent, 0.6), paddingHorizontal: 8, paddingVertical: 2 },
  padded2: { paddingHorizontal: 14, paddingBottom: 14 },
  row2: { minHeight: 44, alignItems: "center", marginBottom: 12, flexDirection: "row", gap: 2, alignSelf: "flex-start" },
  xsPrimary: { color: colors.primary, ...sizes.xs },
  stack4: { gap: 12 },
  panel2: { borderRadius: radius.lg, borderWidth: 1, borderColor: alpha(colors.border, 0.5), backgroundColor: alpha(colors.background, 0.4), overflow: "hidden" },
  row3: { alignItems: "flex-start", paddingTop: 12, paddingHorizontal: 12, paddingBottom: 8, flexDirection: "row", gap: 8 },
  spaced: { marginTop: 2 },
  wide: { flex: 2 },
  answer: { minHeight: 96 },
  grow: { flex: 1 },
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs },
  small: { fontSize: 14, lineHeight: 19.25 },
  panelRow: { paddingHorizontal: 12, paddingBottom: 8, alignItems: "flex-start", backgroundColor: alpha(colors.accent, 0.3), flexDirection: "row", gap: 8 },
  spaced2: { marginTop: 12 },
  grow2: { flex: 1, paddingVertical: 8 },
  numericXsMutedCaps: { textTransform: "uppercase", color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, letterSpacing: 0.6, marginTop: 4 },
  stack5: { paddingHorizontal: 12, paddingBottom: 12, gap: 8 },
  row4: { flexDirection: "row", gap: 8 },
  ruledRow: { alignItems: "stretch", borderTopWidth: 1, borderColor: alpha(colors.border, 0.5), flexDirection: "row" },
  row5: { flex: 1, minHeight: 44, alignItems: "center", justifyContent: "center", flexDirection: "row", gap: 6 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
});
