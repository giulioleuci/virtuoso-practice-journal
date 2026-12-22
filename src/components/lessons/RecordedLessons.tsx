import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { useNavigate } from "@/ui/router";
import { toast } from "@/ui/toast";
import { CheckCircle2, Pencil, Trash2, ClipboardList, X } from "@/ui/icons";
import { useAssignedTasks, useAssignments, useLessons, useRecurrences } from "@/presentation/hooks/useEntities";
import { lessonNotes } from "@/domain/entities/lesson";
import { lessonsService } from "@/lib/services";
import { liveLessonPath } from "@/lib/liveLesson";
import { formatDate, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePagination } from "@/hooks/usePagination";
import { useLessonRemoval } from "./useLessonRemoval";
import { EmptyState } from "@/components/shared/EmptyState";
import { Pager } from "@/components/shared/Pager";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

const PAGE_SIZE = 5;

/** Lessons already held: what was said and what was assigned. */
export function RecordedLessons() {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const lessons = useLessons();
  const assignments = useAssignments();
  const tasks = useAssignedTasks();
  const recurrences = useRecurrences();
  const { subjects, subjectMap } = useSubjectIndex();
  const teacherOf = useMemo(() => new Map((recurrences ?? []).map((r) => [r.id, r.teacher])), [recurrences]);
  const pager = usePagination(lessons ?? [], PAGE_SIZE);
  const { requestRemoval, confirmation } = useLessonRemoval("lesson");
  const act = async (run: () => Promise<unknown>, message: string) => {
    try { await run(); toast(message); } catch { toast.error(t("errors.couldNotSave")); }
  };

  if (lessons === undefined || assignments === undefined || tasks === undefined || subjects === undefined || recurrences === undefined) return <View style={styles.panel} />;
  if (!lessons.length) return <EmptyState title={t("lessons.noLessonsLogged")} />;

  return (
    <>
      <Rows style={styles.ruled} role="list">
        {pager.pageItems.map((l) => {
          const subject = subjectMap.get(l.subjectId);
          const teacher = l.snapshot?.teacher ?? teacherOf.get(l.recurrenceId);
          const notes = lessonNotes(l);
          const homework = assignments.filter((a) => a.lessonId === l.id);
          const when = formatDate(l.date, lang);
          return (
            <View key={l.id} style={styles.padded} role="listitem">
              <View style={styles.row}>
                <View style={styles.grow}>
                  <Text style={styles.serifDisplaySemibold} role="heading" aria-level={3}>{when}</Text>
                  <View style={styles.row2}><SubjectDot subject={subject} /><Text style={styles.smallMuted}>{[teacher, subject?.name ?? l.snapshot?.subjectName].filter(Boolean).join(" · ") || "—"}</Text></View>
                </View>
                <Press onPress={() => navigate(liveLessonPath({ lessonId: l.id }))} style={styles.row3} aria-label={`${t("common.edit")} ${when}`} textStyle={styles.muted}><Pencil /></Press>
                <Press onPress={() => l.id && requestRemoval(l.id)} style={styles.row3} aria-label={`${t("common.delete")} ${when}`} textStyle={styles.muted}><Trash2 /></Press>
              </View>

              {notes.length > 0 && (<View style={styles.spaced}>
                  <Text style={styles.serifXsMediumMutedCaps} role="heading" aria-level={4}>{t("lessonLive.notes")}</Text>
                  <View style={styles.stack} role="list">
                    {notes.map((n) => <Text key={n.id} style={styles.small} role="listitem">{n.text}</Text>)}
                  </View>
                </View>)}

              {homework.length > 0 && (<View style={styles.spaced}>
                  <Text style={styles.serifXsMediumMutedCaps} role="heading" aria-level={4}>{t("homework.addShort")}</Text>
                  <View style={styles.spaced2} role="list">
                    {homework.map((a) => {
                      const linked = a.taskIds.flatMap((id) => tasks.find((tk) => tk.id === id) ?? []);
                      return (
                        <View key={a.id} style={styles.row4} role="listitem">
                          {linked.length ? <CheckCircle2 size={16} color={colors.primary} /> : <ClipboardList size={16} color={colors.mutedForeground} />}
                          <Text style={styles.small2}>{a.text}</Text>
                          {linked.length ? (<Text style={styles.xsPrimary} numberOfLines={1}>→ {linked.length === 1 ? linked[0].title : t("homework.tasksLinked", { count: linked.length })}</Text>) : a.ignored ? (<Press onPress={() => act(() => lessonsService.restoreAssignment(a.id), t("toast.restored"))} style={styles.centered} textStyle={styles.xsMuted}>{t("lessons.ignoredRestore")}</Press>) : (<>
                              <Press onPress={() => navigate("/tasks/new", { state: { date: today(), prefill: { subjectId: l.subjectId, title: a.text, assignmentId: a.id } } })} style={styles.centered} textStyle={styles.xsMediumPrimary}>{t("lessons.makeTask")}</Press>
                              <Press onPress={() => act(() => lessonsService.ignoreAssignment(a.id), t("toast.ignored"))} style={styles.row5} aria-label={t("common.ignore")} textStyle={styles.muted}><X size={14} /></Press>
                            </>)}
                        </View>
                      );
                    })}
                  </View>
                </View>)}
            </View>
          );
        })}
      </Rows>
      <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      {confirmation}
    </>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  ruled: { borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border },
  padded: { paddingVertical: 20 },
  row: { alignItems: "flex-start", flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontVariant: ["tabular-nums"], fontSize: 24, lineHeight: 30 },
  row2: { marginTop: 2, alignItems: "center", flexDirection: "row", gap: 8 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, flexShrink: 1 },
  row3: { height: 44, width: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.md, flexDirection: "row" },
  muted: { color: colors.mutedForeground },
  spaced: { marginTop: 12 },
  serifXsMediumMutedCaps: { fontFamily: fonts.serif, fontWeight: "500", textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6 },
  stack: { marginTop: 4, paddingLeft: 20, gap: 2 },
  small: { ...sizes.sm },
  spaced2: { marginTop: 4 },
  row4: { alignItems: "center", flexDirection: "row", gap: 8 },
  small2: { ...sizes.sm, flex: 1, paddingVertical: 8 },
  xsPrimary: { ...sizes.xs, color: colors.primary, maxWidth: "40%", flexShrink: 1 },
  centered: { minHeight: 44, alignItems: "center", justifyContent: "center", flexShrink: 1 },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs },
  xsMediumPrimary: { fontWeight: "500", color: colors.primary, ...sizes.xs },
  row5: { height: 44, width: 44, alignItems: "center", justifyContent: "center", flexDirection: "row" },
});
