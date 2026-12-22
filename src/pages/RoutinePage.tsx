import { useNavigate, useParams } from "@/ui/router";
import { useStudyRoutine } from "@/presentation/hooks/useEntities";
import { useI18n } from "@/lib/i18n";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { RoutineBuilder } from "@/components/diary/RoutineBuilder";
import { Div } from "@/ui/html";

/** Create (`/tasks/routines/new`) or edit (`/tasks/routines/edit/:id`) a study routine. */
export default function RoutinePage() {
  const { t } = useI18n();
  const navigate = useNavigate();
  const { id } = useParams();
  const routineId = id === undefined ? undefined : Number(id);
  const routine = useStudyRoutine(routineId !== undefined && Number.isFinite(routineId) ? routineId : undefined);
  const toRoutines = () => navigate("/tasks?tab=routines");

  return (
    <Div className="pb-24">
      <PageHeader
        title={t(id ? "routine.editTitle" : "routine.newTitle")}
      />
      {id === undefined ? (
        <RoutineBuilder onDone={toRoutines} onCancel={toRoutines} />
      ) : routine === undefined ? (
        <Div className="paper-skeleton h-40 w-full" />
      ) : routine === null ? (
        <EmptyState title={t("tasks.noTasks")} />
      ) : (
        <RoutineBuilder key={routine.id} initial={routine} onDone={toRoutines} onCancel={toRoutines} />
      )}
    </Div>
  );
}
