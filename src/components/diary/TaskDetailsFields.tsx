import type { TaskImportance } from "@/domain/entities/task";
import { useI18n } from "@/lib/i18n";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { ImportanceSelect } from "./ImportanceSelect";

const field = "mt-6 grid gap-1.5 border-t border-border pt-6";

/** Importance and execution notes, shared by the new and edit task forms. */
export function TaskDetailsFields({ importance, onImportance, notes, onNotes }: {
  importance: TaskImportance; onImportance: (value: TaskImportance) => void; notes: string; onNotes: (value: string) => void;
}) {
  const { t } = useI18n();
  return (
    <>
      <div className={field}>
        <Label htmlFor="task-importance" className="text-xs font-medium">{t("importance.label")}</Label>
        <ImportanceSelect id="task-importance" value={importance} onChange={onImportance} />
      </div>
      <div className={field}>
        <Label htmlFor="task-notes" className="text-xs font-medium">{t("tasks.executionNotes")}</Label>
        <Textarea id="task-notes" value={notes} onChange={(e) => onNotes(e.target.value)} placeholder={t("tasks.executionNotesPlaceholder")} rows={3} />
      </div>
    </>
  );
}
