import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { focusNode } from "@/ui/focus";
import { Check, ChevronRight, MessageCircleQuestion, X } from "@/ui/icons";
import { toast } from "@/ui/toast";
import type { Task } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { helpRequestsService } from "@/lib/services";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { Press, Text } from "@/ui/elements";
import { colors, useWide } from "@/ui/theme";

const START_MS = 5000;
const BUMP_MS = 3000;
const TICK_MS = 100;

/** Shown after a one-tap completion. The task is only marked done: results are logged on the log page, never invented here. */
export function CompletionBar({ task, focusUndo = false, onClose, onUndo, onLog }: { task: Task; focusUndo?: boolean; onClose: () => void; onUndo: () => void; onLog: () => void }) {
  const wide = useWide();
  const { t } = useI18n();
  const [question, setQuestion] = useState("");
  const [asking, setAsking] = useState(false);
  const [left, setLeft] = useState(START_MS);
  const [peak, setPeak] = useState(START_MS);
  if (left > peak) setPeak(left);
  const paused = asking;

  useEffect(() => {
    if (paused) return;
    const id = setInterval(() => setLeft((l) => l - TICK_MS), TICK_MS);
    return () => clearInterval(id);
  }, [paused]);
  useEffect(() => {
    if (left <= 0) onClose();
  }, [left, onClose]);

  const ask = async () => {
    const text = question.trim();
    if (!text || task.itemId === undefined) return;
    await helpRequestsService.add(task.itemId, text);
    setQuestion("");
    setAsking(false);
    setLeft((l) => l + BUMP_MS);
    toast.success(t("rate.asked"));
  };

  return (
    // The countdown pauses while a question is being written.
    <FloatingActions role="region" aria-label={t("rate.region")} style={[styles.bar, wide && styles.columnWide]}>
      <View aria-hidden style={styles.floatingPanel}>
        <View style={[styles.panel, { width: `${(Math.max(0, left) / peak) * 100}%` }]} />
      </View>
      <View style={styles.row}>
        <Check size={16} color={colors.success} />
        <Text role="status" style={styles.smallSemiboldSuccess} numberOfLines={2}>{t("rate.completed", { title: task.title })}</Text>
        <Button size="sm" variant="outline" ref={focusUndo ? focusNode : undefined} onPress={onUndo} style={!wide && styles.sizedPhone}>{t("common.undo")}</Button>
        <Button size="icon" variant="ghost" aria-label={t("common.close")} onPress={onClose}><X /></Button>
      </View>
      <View style={styles.rowBetween}>
        <Press onPress={onLog} style={styles.row2} textStyle={styles.smallMediumPrimary}>
          <Text style={styles.box} numberOfLines={1}>{t("rate.logResults")}</Text> <ChevronRight />
        </Press>
        {task.itemId !== undefined && (<Button size="icon" variant="ghost" aria-label={t("rate.question")} aria-expanded={asking} onPress={() => setAsking((a) => !a)}><MessageCircleQuestion /></Button>)}
      </View>
      {asking && (
        <View style={styles.row3}>
          <Input autoFocus value={question} maxLength={1000} aria-label={t("rate.question")} placeholder={t("rate.question")} onChangeText={setQuestion} onSubmit={() => void ask()} style={styles.grow} />
          <Button size="sm" variant="outline" disabled={!question.trim()} onPress={() => void ask()}>{t("rate.ask")}</Button>
        </View>
      )}
    </FloatingActions>
  );
}

const styles = StyleSheet.create({
  bar: { justifyContent: "flex-start", flexDirection: "column",  overflow: "hidden", paddingTop: 14, paddingHorizontal: 12, paddingBottom: 12, gap: 4 },
  columnWide: { maxWidth: 560 },
  floatingPanel: { position: "absolute", zIndex: 1, left: 0, right: 0, top: 0, height: 2, backgroundColor: colors.secondary },
  panel: { height: "100%", backgroundColor: colors.success },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  smallSemiboldSuccess: { fontWeight: "600", color: colors.success, fontSize: 14, lineHeight: 19.25, flex: 1 },
  sizedPhone: { minHeight: 44 },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  row2: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, flexShrink: 1 },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  box: { flexShrink: 1 },
  row3: { flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
});
