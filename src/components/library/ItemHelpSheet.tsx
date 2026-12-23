import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useQuestionSections, useSegmentsByItem } from "@/presentation/hooks/useEntities";
import { helpRequestsService } from "@/lib/services";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetDescription, SheetBody } from "@/components/ui/sheet";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { Accordion, AccordionItem, AccordionTrigger, AccordionContent, Preview } from "@/components/ui/accordion";
import { MessageCircleQuestion, MessageSquareQuote, Plus, X, CheckCircle2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { EmptyState } from "@/components/shared/EmptyState";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { useBusyAction } from "@/hooks/useBusyAction";
import { NativeSelect, Option } from "@/components/ui/select";
import { Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

interface Props {
  open: boolean;
  onOpenChange: (o: boolean) => void;
  itemId: number;
  itemTitle: string;
  /** Section preselected for a new question, e.g. the one being practiced. */
  segmentId?: number;
}

/** Optional section a question is about; renders nothing for an item without sections. */
export function QuestionSectionSelect({ itemId, value, onChange }: { itemId?: number; value?: number; onChange: (segmentId: number | undefined) => void }) {
  const { t } = useI18n();
  const segments = useSegmentsByItem(itemId);
  if (!segments?.length) return null;
  return (
    <LabelRow style={styles.stack} textStyle={styles.small}>
      {t("help.section")}
      <NativeSelect value={value ?? ""} onValueChange={(value) => onChange(value ? Number(value) : undefined)}>
        <Option value="">{t("progress.allSegments")}</Option>
        {segments.map((segment) => <Option key={segment.id} value={segment.id}>{segment.label}</Option>)}
      </NativeSelect>
    </LabelRow>
  );
}

/** Question list and composer for one library item (used in the item page and in the sheet). */
export function ItemQuestions({ itemId, segmentId: initialSegment }: { itemId: number; segmentId?: number }) {
  const { t, lang } = useI18n();
  const reqs = usePresentationRead("helpRequests.item", [itemId]);
  const sectionOf = useQuestionSections(reqs);

  const [draft, setDraft] = useState("");
  const [segmentId, setSegmentId] = useState(initialSegment);
  const [answers, setAnswers] = useState<Record<number, string>>({});
  const [deleteId, setDeleteId] = useState<number | null>(null);
  const [pending, run] = useBusyAction();

  const addQuestion = () => {
    if (!draft.trim()) return;
    void run(async () => {
      await helpRequestsService.add(itemId, draft.trim(), segmentId);
      setDraft("");
      toast.success(t("help.questionSaved"));
    });
  };

  const saveAnswer = (id: number) => {
    const text = (answers[id] ?? "").trim();
    if (!text) return;
    void run(async () => {
      await helpRequestsService.answer(id, text);
      setAnswers((a) => { const c = { ...a }; delete c[id]; return c; });
      toast.success(t("toast.answerSaved"));
    });
  };

  const sorted = (reqs ?? []).toSorted((a, b) => Number(a.resolved) - Number(b.resolved) || b.createdAt - a.createdAt);

  return (
    <View style={styles.stack2}>
          {/* New question composer */}
          <View style={styles.cardStack}>
            <Text style={styles.xsMutedCaps}>
              {t("help.newQuestion")}
            </Text>
            <Textarea
              aria-label={t("help.newQuestion")}
              value={draft}
              placeholder={t("help.questionPlaceholder")} onChangeText={setDraft} style={styles.small} />
            <QuestionSectionSelect itemId={itemId} value={segmentId} onChange={setSegmentId} />
            <Button
              onPress={addQuestion}
              disabled={pending || !draft.trim()} style={styles.sized}>
              <Plus />
              {t("help.newQuestion")}
            </Button>
          </View>

          {reqs === undefined ? <View style={styles.panel} /> : sorted.length === 0 ? (<EmptyState title={t("help.noQuestions")} />) : (<Accordion single style={styles.ruled}>
              {sorted.map((r) => {
                const isAnswering = answers[r.id!] !== undefined;
                return (
                  <AccordionItem
                    key={r.id}
                    value={String(r.id)} style={styles.bordered}>
                    <AccordionTrigger style={styles.stack3}>
                      <View style={styles.row}>
                        {r.resolved ? (<CheckCircle2 style={styles.spaced} size={16} color={colors.mutedForeground} />) : (<MessageCircleQuestion style={styles.spaced} size={16} color={colors.primary} />)}
                        <View style={styles.grow}>
                          {r.segmentId !== undefined && sectionOf.has(r.segmentId) && <Text style={styles.xsMediumMuted}>{sectionOf.get(r.segmentId)}</Text>}
                          <Preview lines={2} style={styles.small2}>{r.question}</Preview>
                        </View>
                      </View>
                    </AccordionTrigger>
                    <AccordionContent style={styles.padded}>
                      {r.answer && !isAnswering ? (
                        <View style={styles.panelStack}>
                          <View style={styles.row2}>
                            <MessageSquareQuote size={14} color={colors.mutedForeground} />
                            <Text style={styles.xsMutedCaps2}>{t("recap.saveAnswer")}</Text>
                          </View>
                          <Text style={styles.small3}>
                            {r.answer}
                          </Text>
                          {r.answeredAt && (<Text style={styles.numericXsMuted}>
                              {formatDate(new Date(r.answeredAt), lang, "medium")}
                            </Text>)}
                        </View>
                      ) : isAnswering ? (
                        <View style={styles.panelStack2}>
                          <Textarea
                            aria-label={t("recap.editAnswer")}
                            value={answers[r.id!] ?? ""}
                            placeholder={t("help.answerPlaceholder")}
                            autoFocus onChangeText={(value) => setAnswers((a) => ({ ...a, [r.id!]: value }))} style={styles.small4} />
                          <View style={styles.row3}>
                            <Button
                              variant="outline"
                              onPress={() => setAnswers((a) => { const c = { ...a }; delete c[r.id!]; return c; })} style={styles.grow}>
                              {t("common.cancel")}
                            </Button>
                            <Button
                              onPress={() => r.id && saveAnswer(r.id)}
                              disabled={pending || !(answers[r.id!] ?? "").trim()} style={styles.wide}>
                              {t("recap.saveAnswer")}
                            </Button>
                          </View>
                        </View>
                      ) : null}

                      {/* Action bar */}
                      <Rows style={styles.ruledRow} horizontal line={alpha(colors.border, 0.5)}>
                        {!isAnswering && (<Press
                            disabled={pending}
                            onPress={() => setAnswers((a) => ({ ...a, [r.id!]: r.answer ?? "" }))}
                            style={styles.row4} textStyle={styles.xsPrimary}>
                            <MessageSquareQuote size={14} />
                            {r.answer ? t("recap.editAnswer") : t("recap.recordAnswer")}
                          </Press>)}
                        <Press
                          disabled={pending}
                          onPress={() => r.id !== undefined && setDeleteId(r.id)}
                          style={styles.row4} textStyle={styles.xsMuted}>
                          <X size={14} />
                          {t("common.delete")}
                        </Press>
                      </Rows>
                    </AccordionContent>
                  </AccordionItem>
                );
              })}
            </Accordion>)}
      <ConfirmDialog open={deleteId !== null} onOpenChange={(open) => { if (!open) setDeleteId(null); }} title={t("help.deleteQuestion")} description={t("help.deleteQuestionDesc")} onConfirm={() => helpRequestsService.remove(deleteId!)} />
    </View>
  );
}

export function ItemHelpSheet({ open, onOpenChange, itemId, itemTitle, segmentId }: Props) {
  const { t } = useI18n();
  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent height={0.85} scroll={false}>
        <SheetHeader style={styles.padded2}>
          <SheetTitle style={styles.serifDisplay}>{t("recap.title")}</SheetTitle>
          <SheetDescription>{itemTitle}</SheetDescription>
        </SheetHeader>

        <SheetBody last style={styles.grow2}>
          {open && <ItemQuestions itemId={itemId} segmentId={segmentId} />}
        </SheetBody>
      </SheetContent>
    </Sheet>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 4 },
  small: { ...sizes.sm },
  stack2: { gap: 16 },
  cardStack: { backgroundColor: colors.card, borderRadius: radius.md, padding: 16, gap: 12 },
  xsMutedCaps: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6 },
  sized: { width: "100%" },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 96 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  bordered: { overflow: "hidden", borderBottomWidth: 1, borderColor: colors.border },
  stack3: { padding: 12, gap: 8 },
  row: { alignItems: "flex-start", flex: 1, flexDirection: "row", gap: 8 },
  spaced: { marginTop: 2 },
  grow: { flex: 1 },
  wide: { flex: 2 },
  xsMediumMuted: { textAlign: "left", fontFamily: fonts.serif, fontWeight: "500", color: colors.mutedForeground, ...sizes.xs },
  small2: { textAlign: "left", fontFamily: fonts.serif, fontSize: 14, lineHeight: 19.25 },
  padded: { paddingBottom: 0 },
  panelStack: { paddingHorizontal: 16, paddingVertical: 12, backgroundColor: alpha(colors.accent, 0.3), gap: 6 },
  row2: { alignItems: "center", flexDirection: "row", gap: 6, alignSelf: "flex-start" },
  xsMutedCaps2: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, flexShrink: 1 },
  small3: { fontSize: 14, lineHeight: 22.75 },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, paddingTop: 2 },
  panelStack2: { paddingHorizontal: 16, paddingVertical: 12, backgroundColor: alpha(colors.accent, 0.3), gap: 8 },
  small4: { ...sizes.sm, minHeight: 96, backgroundColor: colors.background },
  row3: { flexDirection: "row", gap: 8 },
  ruledRow: { alignItems: "stretch", borderTopWidth: 1, borderColor: alpha(colors.border, 0.5), flexDirection: "row" },
  row4: { flex: 1, minHeight: 44, alignItems: "center", justifyContent: "center", flexDirection: "row", gap: 6 },
  xsPrimary: { color: colors.primary, ...sizes.xs },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  padded2: { paddingHorizontal: 24, paddingTop: 24 },
  text: { textAlign: "left" },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl2 },
  grow2: { paddingHorizontal: 16, paddingTop: 16 },
});
