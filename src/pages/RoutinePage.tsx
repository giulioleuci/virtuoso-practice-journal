import { StyleSheet, View } from "react-native";
import { useNavigate, useParams } from "@/ui/router";
import { useStudyRoutine } from "@/presentation/hooks/useEntities";
import { useI18n } from "@/lib/i18n";
import { EmptyState } from "@/components/shared/EmptyState";
import { PageHeader } from "@/components/shared/PageHeader";
import { RoutineBuilder } from "@/components/diary/RoutineBuilder";
import { alpha, colors, radius } from "@/ui/theme";

/** Create (`/tasks/routines/new`) or edit (`/tasks/routines/edit/:id`) a study routine. */
export default function RoutinePage() {
  const { t } = useI18n();
  const navigate = useNavigate();
  const { id } = useParams();
  const routineId = id === undefined ? undefined : Number(id);
  const routine = useStudyRoutine(routineId !== undefined && Number.isFinite(routineId) ? routineId : undefined);
  const toRoutines = () => navigate("/tasks?tab=routines");

  return (
    <View style={styles.padded}>
      <PageHeader
        title={t(id ? "routine.editTitle" : "routine.newTitle")} />
      {id === undefined ? (<RoutineBuilder onDone={toRoutines} onCancel={toRoutines} />) : routine === undefined ? (<View style={styles.panel} />) : routine === null ? (<EmptyState title={t("tasks.noTasks")} />) : (<RoutineBuilder key={routine.id} initial={routine} onDone={toRoutines} onCancel={toRoutines} />)}
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
});
