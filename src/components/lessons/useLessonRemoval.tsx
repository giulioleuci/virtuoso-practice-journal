import { useState } from "react";
import { toast } from "@/ui/toast";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { useI18n } from "@/lib/i18n";
import { lessonsService } from "@/lib/services";

export function useLessonRemoval(kind: "teacher" | "lesson") {
  const { t } = useI18n();
  const [id, requestRemoval] = useState<number | null>(null);
  const teacher = kind === "teacher";
  const remove = async () => {
    if (id === null) return;
    if (teacher) await lessonsService.deleteRecurrence(id);
    else await lessonsService.deleteLesson(id);
    toast.success(t(teacher ? "toast.removed" : "toast.lessonDeleted"));
  };
  const confirmation = (
    <ConfirmDialog open={id !== null} onOpenChange={open => { if (!open) requestRemoval(null); }}
      title={t(teacher ? "dialog.removeTeacher" : "dialog.deleteLesson")}
      description={t(teacher ? "dialog.removeTeacherDesc" : "dialog.deleteLessonDesc")}
      confirmLabel={teacher ? t("common.remove") : undefined} onConfirm={remove} />
  );
  return { requestRemoval, confirmation };
}
