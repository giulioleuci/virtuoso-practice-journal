import { StyleSheet, View } from "react-native";
import type { Subject } from "@/domain/entities/common";
import { FormErrors } from "@/components/shared/StateNotice";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { Button } from "@/components/ui/button";
import type { TaskImportance } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { ImportanceSelect } from "./ImportanceSelect";
import { colors, sizes, useWide } from "@/ui/theme";


/** Importance and execution notes, shared by the new and edit task forms. */
export function TaskDetailsFields({ importance, onImportance, notes, onNotes, flush }: {
  importance: TaskImportance; onImportance: (value: TaskImportance) => void; notes: string; onNotes: (value: string) => void; /** First in its panel: no rule above. */ flush?: boolean;
}) {
  const { t } = useI18n();
  return (
    <>
      <View style={[styles.ruledStack, flush && styles.flush]}>
        <Label htmlFor="task-importance" textStyle={styles.xsMedium}>{t("importance.label")}</Label>
        <ImportanceSelect id="task-importance" value={importance} onChange={onImportance} />
      </View>
      <View style={styles.ruledStack}>
        <Label htmlFor="task-notes" textStyle={styles.xsMedium}>{t("tasks.executionNotes")}</Label>
        <Textarea id="task-notes" value={notes} placeholder={t("tasks.executionNotesPlaceholder")} onChangeText={onNotes} />
      </View>
    </>
  );
}

export function TaskSubjectField({ subjects, value, onChange, attempted }: {
  subjects?: Subject[]; value?: number; onChange: (id: number) => void; attempted: boolean;
}) {
  const { t } = useI18n();
  const invalid = attempted && !value;
  return (
    <View style={styles.stack}>
      <Label htmlFor="task-subject" textStyle={styles.xsMedium}>{t("common.subject")}</Label>
      <SubjectSelect subjects={subjects} value={value} placeholder={t("tasks.pickSubject")} onChange={onChange}
        id="task-subject" aria-invalid={invalid || undefined} aria-describedby={invalid ? "task-errors" : undefined} />
    </View>
  );
}

export function TaskFormActions({ errors, onCancel, onSubmit, disabled, submitLabel }: {
  errors: string[]; onCancel: () => void; onSubmit: () => void; disabled: boolean; submitLabel: string;
}) {
  const wide = useWide();
  const { t } = useI18n();
  return (
    <>
      <FormErrors id="task-errors" errors={errors} style={styles.spaced} />
      <FloatingActions style={[styles.box, wide && styles.columnWide]}>
        <Button variant="ghost" onPress={onCancel}>{t("common.cancel")}</Button>
        <Button disabled={disabled} onPress={onSubmit}>{submitLabel}</Button>
      </FloatingActions>
    </>
  );
}

const styles = StyleSheet.create({
  ruledStack: { marginTop: 24, borderTopWidth: 1, borderColor: colors.border, paddingTop: 24, gap: 6 },
  flush: { marginTop: 0, borderTopWidth: 0, paddingTop: 0 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  stack: { gap: 6 },
  spaced: { marginTop: 24 },
  box: { flexWrap: "wrap" },
  columnWide: { maxWidth: 920 },
});
