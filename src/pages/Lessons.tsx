import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link, Route, Routes } from "@/ui/router";
import { ChevronRight, MessageCircleQuestion, Plus, ClipboardList } from "@/ui/icons";
import { useAssignedTasks, useAssignments, useOpenHelpRequestCount } from "@/presentation/hooks/useEntities";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import { assignmentsToPlan } from "@/presentation/utils/assignments";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { TeacherRecapSheet } from "@/components/lessons/TeacherRecapSheet";
import { PageHeader } from "@/components/shared/PageHeader";
import { SectionTabs } from "@/components/shared/ProgressTabs";
import { RecurrenceSheet } from "@/components/lessons/RecurrenceSheet";
import { UpcomingLessons } from "@/components/lessons/UpcomingLessons";
import { RecordedLessons } from "@/components/lessons/RecordedLessons";
import { TeachersList } from "@/components/lessons/TeachersList";
import { Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

/** Lessons area: upcoming, recorded and teachers are subpages under one header. */
export default function Lessons() {
  const { t } = useI18n();
  const pending = assignmentsToPlan(useAssignments(), useAssignedTasks()).length;
  const openHelpCount = useOpenHelpRequestCount();

  const [recOpen, setRecOpen] = useState(false);
  const [editingRec, setEditingRec] = useState<LessonRecurrence | null>(null);
  const [recapOpen, setRecapOpen] = useState(false);
  const [recapSubjectId, setRecapSubjectId] = useState<number | undefined>();

  const openRec = (r: LessonRecurrence | null = null) => { setEditingRec(r); setRecOpen(true); };
  const openRecap = (subjectId?: number) => { setRecapSubjectId(subjectId); setRecapOpen(true); };

  return (
    <View style={styles.padded}>
      <PageHeader
        title={t("nav.lessons")}
        actions={<>
          <Button variant="outline" onPress={() => openRecap()}>
            <MessageCircleQuestion /> {t("lessons.recap")}
            {openHelpCount ? <Text style={styles.numericXsPrimaryForeground}>{openHelpCount}</Text> : null}
          </Button>
          <Button variant="outline" onPress={() => openRec()}><Plus /> {t("lessons.addRecurrence")}</Button>
        </>} />

      {pending > 0 && (<Link to="/lessons/assignments" style={styles.ruledRow} textStyle={styles.smallMediumPrimary}>
          <ClipboardList />
          <Text style={styles.grow}>{t("lessons.assignments", { count: pending })}</Text>
          <ChevronRight />
        </Link>)}

      <SectionTabs label={t("lessons.tabs")} tabs={[["/lessons", t("lessons.upcoming")], ["/lessons/recorded", t("lessons.recent")], ["/lessons/teachers", t("lessons.teachers")]]} />

      <Routes>
        <Route index element={<UpcomingLessons onAddTeacher={() => openRec()} onQuestions={openRecap} />} />
        <Route path="recorded" element={<RecordedLessons />} />
        <Route path="teachers" element={<TeachersList onAdd={() => openRec()} onEdit={openRec} />} />
      </Routes>

      <RecurrenceSheet open={recOpen} onOpenChange={(o) => { setRecOpen(o); if (!o) setEditingRec(null); }} recurrence={editingRec} />

      {recapOpen && <TeacherRecapSheet open onOpenChange={setRecapOpen} subjectId={recapSubjectId} />}
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingBottom: 96 },
  numericXsPrimaryForeground: { fontFamily: fonts.numeric, color: colors.primaryForeground, ...sizes.xs, borderRadius: radius.full, backgroundColor: colors.primary, paddingHorizontal: 6, paddingVertical: 2, flexShrink: 1 },
  ruledRow: { marginBottom: 20, alignItems: "center", borderTopWidth: 1, borderBottomWidth: 1, borderColor: alpha(colors.primary, 0.3), paddingVertical: 12, flexDirection: "row", gap: 12 },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, ...sizes.sm },
  grow: { flex: 1 },
});
