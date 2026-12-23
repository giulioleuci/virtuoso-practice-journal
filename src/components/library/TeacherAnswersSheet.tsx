import { useLock } from "@/hooks/useLock";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useQuestionSections } from "@/presentation/hooks/useEntities";
import { Sheet, SheetContent, SheetHeader, SheetTitle, SheetDescription, SheetBody } from "@/components/ui/sheet";
import { MessageSquareQuote, BookMarked } from "@/ui/icons";
import { EmptyState } from "@/components/shared/EmptyState";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { helpRequestsService } from "@/lib/services";
import { toast } from "@/ui/toast";
import { Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes, shared } from "@/ui/theme";

interface Props {
  open: boolean;
  onOpenChange: (o: boolean) => void;
  itemId: number;
  itemTitle?: string;
}

/**
 * Quick reference and editing of the teacher's recorded answers
 * for a library item. Designed for one-handed mobile use during practice.
 */
export function TeacherAnswersSheet({ open, onOpenChange, itemId, itemTitle }: Props) {
  const { t, lang } = useI18n();
  const [editing, setEditing] = useState<{ id: number; answer: string } | null>(null);
  const [saving, setSaving] = useLock();
  const save = async () => {
    if (!editing?.answer.trim() || saving) return;
    if (!setSaving(true)) return;
    try {
      await helpRequestsService.answer(editing.id, editing.answer.trim());
      setEditing(null);
      toast.success(t("toast.answerSaved"));
    } catch {
      toast.error(t("rate.failed"));
    } finally {
      setSaving(false);
    }
  };
  const item = usePresentationRead("library.item", [itemId]);
  const label = itemTitle ?? item?.title ?? "";
  const answered = usePresentationRead("helpRequests.answeredItem", [itemId])
    ?.toSorted((a, b) => (b.answeredAt ?? 0) - (a.answeredAt ?? 0));
  const sectionOf = useQuestionSections(answered);

  return (
    <Sheet open={open} onOpenChange={(value) => { if (!value) setEditing(null); onOpenChange(value); }}>
      <SheetContent height={0.85} scroll={false}>
        <SheetHeader style={styles.padded}>
          <View style={styles.row}>
            <BookMarked size={14} color={colors.mutedForeground} />
            <Text style={styles.xsMuted}>{label}</Text>
          </View>
          <SheetTitle style={styles.serifDisplay}>{t("teacherAnswers.title")}</SheetTitle>
          <SheetDescription style={styles.small}>
            {t("teacherAnswers.subtitle")}
          </SheetDescription>
        </SheetHeader>

        <SheetBody last style={styles.stack}>
          {answered === undefined ? (<>
              <View style={styles.panel2} />
              <View style={styles.panel2} />
            </>) : answered.length === 0 ? (<EmptyState title={t("teacherAnswers.empty")} />) : (answered.map((r) => (
              <View
                key={r.id}
                style={styles.card}>
                <View style={styles.stack2}>
                  <Text style={styles.xsMutedCaps}>
                    {t("teacherAnswers.question")}
                  </Text>
                  {r.segmentId !== undefined && sectionOf.has(r.segmentId) && <Text style={styles.xsMediumMuted}>{sectionOf.get(r.segmentId)}</Text>}
                  <Text style={styles.small2}>
                    {r.question}
                  </Text>
                </View>
                <View style={styles.panelStack}>
                  <View style={styles.row}>
                    <MessageSquareQuote size={14} color={colors.mutedForeground} />
                    <Text style={styles.xsMutedCaps2}>{t("teacherAnswers.answer")}</Text>
                  </View>
                  {editing?.id === r.id ? (<View style={styles.stack3}>
                      <Textarea autoFocus aria-label={t("recap.editAnswer")} value={editing.answer} onChangeText={(value) => setEditing({ ...editing, answer: value })} style={styles.answer} />
                      <View style={styles.row2}>
                        <Button variant="outline" disabled={saving} onPress={() => setEditing(null)}>{t("common.cancel")}</Button>
                        <Button disabled={saving || !editing.answer.trim()} onPress={save}>{t("recap.saveAnswer")}</Button>
                      </View>
                    </View>) : <>
                  <Text style={styles.small3}>
                    {r.answer}
                  </Text>
                  <Button style={shared.start} variant="outline" size="sm" onPress={() => r.id !== undefined && setEditing({ id: r.id, answer: r.answer ?? "" })}>{t("recap.editAnswer")}</Button>
                  </>}
                  {r.answeredAt && (<Text style={styles.numericXsMuted}>
                      {formatDate(new Date(r.answeredAt), lang, "medium")}
                    </Text>)}
                </View>
              </View>
            )))}
        </SheetBody>
      </SheetContent>
    </Sheet>
  );
}

const styles = StyleSheet.create({
  padded: { paddingHorizontal: 16, paddingTop: 24 },
  text: { textAlign: "left" },
  row: { alignItems: "center", flexDirection: "row", gap: 6, alignSelf: "flex-start" },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl2 },
  small: { fontSize: 13, lineHeight: 19.5 },
  stack: { paddingHorizontal: 16, paddingTop: 16, gap: 10 },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 96 },
  card: { backgroundColor: colors.card, borderRadius: radius.md, overflow: "hidden" },
  stack2: { paddingHorizontal: 16, paddingVertical: 12, gap: 4 },
  xsMutedCaps: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6 },
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs },
  small2: { fontSize: 14, lineHeight: 19.25 },
  panelStack: { paddingHorizontal: 16, paddingVertical: 12, backgroundColor: alpha(colors.accent, 0.3), gap: 6 },
  xsMutedCaps2: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, flexShrink: 1 },
  answer: { minHeight: 96 },
  stack3: { gap: 8 },
  row2: { flexDirection: "row", gap: 8 },
  small3: { fontSize: 14, lineHeight: 22.75 },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, paddingTop: 2 },
});
