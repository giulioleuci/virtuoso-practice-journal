import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import type { Subject } from "@/domain/entities/common";
import { useAssignedTasks, useLibrary, useAssignments, useHelpRequests, useLessons } from "@/presentation/hooks/useEntities";
import { openHomework, questionsOn } from "@/domain/logic/assignments";
import { useI18n } from "@/lib/i18n";
import { formatDate, LANG_LOCALE, parseDayKey, today } from "@/lib/date";
import { slotForDate } from "@/lib/recurrence";
import { helpRequestsService, lessonsService } from "@/lib/services";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { HomeworkInput } from "@/components/lessons/HomeworkInput";
import { CalendarClock, NotebookPen, MessageCircleQuestion, X } from "@/ui/icons";
import { Link } from "@/ui/router";
import { toast } from "@/ui/toast";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { Details, Press, Summary, Text } from "@/ui/elements";
import { colors, fonts, radius, shadows, shared, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

export function NextLessonPanel({ recurrence, date, subject, onLog, onQuestions }: {
  recurrence: LessonRecurrence; date: string; subject?: Subject; onLog: () => void; onQuestions: () => void;
}) {
  const wide = useWide();
  const { t, lang } = useI18n();
  const deleteWithUndo = useDeleteWithUndo();
  const tasks = useAssignedTasks();
  const lessons = useLessons();
  const assignments = useAssignments();
  const requests = useHelpRequests();
  const items = useLibrary();
  const [resolvingIds, setResolvingIds] = useState<number[]>([]);
  const slot = slotForDate(recurrence, date);
  const days = Math.round((parseDayKey(date).getTime() - parseDayKey(today()).getTime()) / 86400000);
  const countdown = new Intl.RelativeTimeFormat(LANG_LOCALE[lang], { numeric: "auto" }).format(days, "day");
  const homework = useMemo(() => openHomework(recurrence, assignments ?? [], lessons ?? [], tasks ?? []), [assignments, lessons, tasks, recurrence]);
  const questions = useMemo(() => questionsOn(recurrence.subjectId, requests ?? [], items ?? []).filter((q) => !q.resolved), [requests, items, recurrence.subjectId]);
  const resolve = async (id: number) => {
    if (resolvingIds.includes(id)) return;
    setResolvingIds(previous => [...previous, id]);
    try { await helpRequestsService.resolve(id); toast.success(t("toast.markedResolved")); }
    catch { toast.error(t("lessons.preparationError")); }
    finally { setResolvingIds(previous => previous.filter(value => value !== id)); }
  };
  const open = homework.length;
  return (
    <View style={[styles.card, wide && styles.paddedWide]} aria-label={`${t("lessons.nextLesson")}: ${recurrence.teacher}`} role="region">
      <View style={styles.row}>
        <View style={styles.grow}>
          <View style={styles.rowWrap}>
            <Text style={shared.srOnly} role="heading" aria-level={2}>{t("lessons.nextLesson")}</Text>
            <Text style={styles.xsMuted}>{countdown}</Text>
          </View>
          <Text style={styles.serifDisplaySemibold}>{recurrence.teacher}</Text>
        </View>
        <Button onPress={onLog}><NotebookPen />{t("lessons.log")}</Button>
      </View>
      <View style={styles.row2}>
        <CalendarClock style={styles.spaced} size={16} color={colors.mutedForeground} />
        <Text style={styles.smallMuted}>{subject?.name ?? t("diary.otherSubject")} · {formatDate(date, lang, "weekdayShort")}{slot ? ` · ${slot.startTime}–${slot.endTime}` : ""}</Text>
      </View>
      <HomeworkInput recurrence={recurrence} date={date} style={styles.ruledRow} />
      <Details style={styles.ruled} open={open + questions.length > 0 && open + questions.length <= 6}>
        <Summary style={styles.box} textStyle={styles.smallMediumPrimary}>
          {t("lessons.preparationCount", { homework: open, questions: questions.length })}
        </Summary>
        <View style={styles.stack}>
          <View style={styles.stack2}>
            <Text style={styles.serifXsSemibold} role="heading" aria-level={3}>{t("homework.addShort")}</Text>
            {open === 0 ? <Text style={styles.xsMuted2}>{t("lessons.noOpenHomework")}</Text> : <View style={styles.stack3} role="list">
              {homework.map(assignment => <View key={assignment.id} style={styles.row3} role="listitem">
                <View aria-hidden style={styles.bordered} />
                <Text style={styles.small}>{assignment.text}</Text>
                {assignment.taskIds.some(id => tasks?.some(task => task.id === id))
                  ? <Text style={styles.xsPrimary}>{t("homework.tasksLinked", { count: assignment.taskIds.filter(id => tasks?.some(task => task.id === id)).length })}</Text>
                  : <Link style={styles.row4} to="/tasks/new" state={{ date: today(), prefill: { subjectId: recurrence.subjectId, title: assignment.text, assignmentId: assignment.id } }} textStyle={styles.xsMediumPrimary}>{t("lessons.makeTask")}</Link>}
                <Press style={styles.row5} aria-label={`${t("common.ignore")}: ${assignment.text}`} onPress={() => void deleteWithUndo({ remove: () => lessonsService.ignoreAssignment(assignment.id), restore: () => lessonsService.restoreAssignment(assignment.id), message: t("toast.ignored") })} textStyle={styles.muted}><X size={14} /></Press>
              </View>)}
            </View>}
          </View>
          <View style={styles.stack2}>
            <Text style={styles.serifXsSemibold} role="heading" aria-level={3}>{t("lessons.questionsShort")}</Text>
            {!questions.length ? <Text style={styles.xsMuted2}>{t("recap.noOpenQuestions")}</Text> : <View style={styles.stack3} role="list">{questions.map(question => <View key={question.id} role="listitem"><LabelRow style={styles.row6} textStyle={styles.small2}><Checkbox checked={false} disabled={resolvingIds.includes(question.id)} onCheckedChange={() => resolve(question.id)} aria-label={t("lessons.resolveQuestion", { question: question.question })} style={styles.spaced} /><Text style={styles.box2}>{question.question}</Text></LabelRow></View>)}</View>}
            <Button style={shared.start} variant="ghost" size="sm" onPress={onQuestions}><MessageCircleQuestion />{t("lessons.questionsShort")}</Button>
          </View>
        </View>
      </Details>
    </View>
  );
}

const styles = StyleSheet.create({
  card: { borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft },
  paddedWide: { padding: 24 },
  row: { alignItems: "flex-start", flexDirection: "row", gap: 12 },
  grow: { flex: 1 },
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 12, rowGap: 4 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 28, lineHeight: 35, marginTop: 4 },
  row2: { marginTop: 4, alignItems: "flex-start", flexDirection: "row", gap: 6 },
  spaced: { marginTop: 2 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, flexShrink: 1 },
  ruledRow: { marginTop: 16, borderTopWidth: 1, borderColor: colors.border, paddingTop: 16, flexDirection: "row", gap: 8 },
  ruled: { marginTop: 16, borderTopWidth: 1, borderColor: colors.border, paddingTop: 12 },
  box: { minHeight: 44, paddingVertical: 12 },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  stack: { marginTop: 12, gap: 20 },
  stack2: { gap: 8 },
  serifXsSemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xs },
  xsMuted2: { color: colors.mutedForeground, ...sizes.xs },
  stack3: { gap: 4 },
  row3: { alignItems: "flex-start", flexDirection: "row", gap: 8 },
  bordered: { marginTop: 8, height: 12, width: 12, borderRadius: radius.sm, borderWidth: 1, borderColor: colors.border },
  small: { ...sizes.sm, flex: 1, paddingVertical: 4 },
  xsPrimary: { ...sizes.xs, color: colors.primary, paddingVertical: 4, flexShrink: 1 },
  row4: { minHeight: 44, alignItems: "center", flexDirection: "row", flexShrink: 1 },
  xsMediumPrimary: { fontWeight: "500", color: colors.primary, ...sizes.xs },
  row5: { height: 44, width: 44, alignItems: "center", justifyContent: "center", flexDirection: "row" },
  muted: { color: colors.mutedForeground },
  row6: { minHeight: 44, alignItems: "flex-start", paddingVertical: 8, flexDirection: "row", gap: 12 },
  small2: { ...sizes.sm },
  box2: { flexShrink: 1 },
});
