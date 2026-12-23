import { useLock } from "@/hooks/useLock";
import { useState } from "react";
import { type StyleProp, type ViewStyle, StyleSheet, View } from "react-native";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import { lessonsService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Plus } from "@/ui/icons";
import { toast } from "@/ui/toast";

/** One-line capture for homework given in a lesson: Enter adds it to that day's lesson, creating the lesson on first use. */
export function HomeworkInput({ recurrence, date, style }: { recurrence: LessonRecurrence; date: string; style?: StyleProp<ViewStyle> }) {
  const { t } = useI18n();
  const [draft, setDraft] = useState("");
  const [saving, setSaving] = useLock();
  const add = async () => {
    const text = draft.trim();
    if (!text || saving) return;
    if (!setSaving(true)) return;
    try {
      await lessonsService.addAssignment(await lessonsService.ensureFor(recurrence.subjectId, recurrence, date), text);
      setDraft(current => current.trim() === text ? "" : current);
    } catch { toast.error(t("errors.couldNotSave")); }
    finally { setSaving(false); }
  };
  return (
    <View style={[styles.row, style]}>
      <Input value={draft} placeholder={t("homework.textPlaceholder")} aria-label={t("homework.add")} onChangeText={setDraft} onSubmit={() => void add()} style={styles.grow} />
      <Button variant="outline" size="icon" aria-label={t("common.add")} disabled={saving || !draft.trim()} onPress={() => void add()}><Plus /></Button>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
});
