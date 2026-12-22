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
import { Div } from "@/ui/html";

const field = "mt-6 grid gap-1.5 border-t border-border pt-6";

/** Importance and execution notes, shared by the new and edit task forms. */
export function TaskDetailsFields({ importance, onImportance, notes, onNotes }: {
  importance: TaskImportance; onImportance: (value: TaskImportance) => void; notes: string; onNotes: (value: string) => void;
}) {
  const { t } = useI18n();
  return (
    <>
      <Div className={field}>
        <Label htmlFor="task-importance" className="text-xs font-medium">{t("importance.label")}</Label>
        <ImportanceSelect id="task-importance" value={importance} onChange={onImportance} />
      </Div>
      <Div className={field}>
        <Label htmlFor="task-notes" className="text-xs font-medium">{t("tasks.executionNotes")}</Label>
        <Textarea id="task-notes" value={notes} onChange={(e) => onNotes(e.target.value)} placeholder={t("tasks.executionNotesPlaceholder")} rows={3} />
      </Div>
    </>
  );
}

export function TaskSubjectField({ subjects, value, onChange, attempted }: {
  subjects?: Subject[]; value?: number; onChange: (id: number) => void; attempted: boolean;
}) {
  const { t } = useI18n();
  const invalid = attempted && !value;
  return (
    <Div className="grid min-w-0 gap-1.5">
      <Label htmlFor="task-subject" className="text-xs font-medium">{t("common.subject")}</Label>
      <SubjectSelect subjects={subjects} value={value} placeholder={t("tasks.pickSubject")} onChange={onChange}
        id="task-subject" aria-invalid={invalid || undefined} aria-describedby={invalid ? "task-errors" : undefined} />
    </Div>
  );
}

export function TaskFormActions({ errors, onCancel, disabled, submitLabel }: {
  errors: string[]; onCancel: () => void; disabled: boolean; submitLabel: string;
}) {
  const { t } = useI18n();
  return (
    <>
      <FormErrors id="task-errors" errors={errors} className="mt-6" />
      <FloatingActions className="flex-wrap min-[700px]:max-w-[920px] [&>button]:h-auto [&>button]:min-h-11 [&>button]:min-w-0 [&>button]:whitespace-normal">
        <Button type="button" variant="ghost" onClick={onCancel}>{t("common.cancel")}</Button>
        <Button type="submit" disabled={disabled}>{submitLabel}</Button>
      </FloatingActions>
    </>
  );
}
