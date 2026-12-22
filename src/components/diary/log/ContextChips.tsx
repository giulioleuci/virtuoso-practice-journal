import { useState } from "react";
import { StyleSheet, View } from "react-native";
import type { TempoProgressionRef, SegmentMark } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import type { TempoProgression } from "@/domain/entities/tempoProgression";
import { tempoOwner } from "@/domain/logic/tempoProgression";
import { topMark } from "@/domain/logic/sessionMetrics";
import { useI18n } from "@/lib/i18n";
import { today } from "@/lib/date";
import { daysAgoLabel, tempoLabel } from "@/lib/format";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { Button } from "@/components/ui/button";
import { BpmSuggestion } from "@/components/diary/BpmSuggestion";
import { LastSessionStrip } from "@/components/diary/LastSessionStrip";
import { Press, Text } from "@/ui/elements";
import { colors, radius, sizes } from "@/ui/theme";


/** What came before, kept out of the way: the last session and the tempo progression open as sheets from two chips. */
export function ContextChips({ task, onRestart, onInitialized, showTempo }: {
  task: Task;
  onRestart: (marks: SegmentMark[]) => void;
  onInitialized: (state: TempoProgression, reference: TempoProgressionRef) => void;
  showTempo: boolean;
}) {
  const { t } = useI18n();
  const [sheet, setSheet] = useState<"last" | "tempo">();
  const last = usePresentationRead("sessions.lastForTask", [task.id, task.itemId, today()]);
  const top = last ? topMark(last.marks) : undefined;
  const hasTempo = showTempo && !!tempoOwner(task);
  if (!last && !hasTempo) return null;
  return (
    <View style={styles.stack}>
    {last?.nextFocus && <Text style={styles.small}><Text style={styles.muted}>{t("reflection.lastNextFocus")}: </Text>{last.nextFocus}</Text>}
    <View style={styles.rowWrap}>
      {last && <Press style={styles.panelRow} onPress={() => setSheet("last")} textStyle={styles.smallMedium}>
        <Text style={styles.box} numberOfLines={1}>{t("session.lastSession")}{top?.bpm ? ` · ${tempoLabel(top.noteVal, top.bpm)}` : ""} · {daysAgoLabel(last.date, t)}</Text>
      </Press>}
      {hasTempo && <Press style={styles.panelRow} onPress={() => setSheet("tempo")} textStyle={styles.smallMedium}>{t("tempo.title")}</Press>}
      <ResponsiveSheet open={sheet === "last"} onOpenChange={(open) => !open && setSheet(undefined)} title={t("session.lastSession")}
        footer={<Button onPress={() => setSheet(undefined)} style={styles.sized}>{t("schedule.done")}</Button>}>
        <LastSessionStrip task={task} onRestart={(marks) => { onRestart(marks); setSheet(undefined); }} />
      </ResponsiveSheet>
      <ResponsiveSheet open={sheet === "tempo"} onOpenChange={(open) => !open && setSheet(undefined)} title={t("tempo.title")}
        footer={<Button onPress={() => setSheet(undefined)} style={styles.sized}>{t("schedule.done")}</Button>}>
        <BpmSuggestion task={task} bare onInitialized={onInitialized} />
      </ResponsiveSheet>
    </View>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { marginBottom: 20, gap: 8 },
  small: { ...sizes.sm },
  muted: { color: colors.mutedForeground },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  panelRow: { minHeight: 44, alignItems: "center", borderRadius: radius.full, borderWidth: 1, borderColor: colors.input, backgroundColor: colors.background, paddingHorizontal: 16, flexDirection: "row", flexShrink: 1 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  box: { flexShrink: 1 },
  sized: { width: "100%" },
});
