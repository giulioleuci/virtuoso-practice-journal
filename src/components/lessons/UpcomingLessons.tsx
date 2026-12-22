import { useTeacherSchedule } from "./useTeacherSchedule";
import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { useNavigate } from "@/ui/router";
import { NotebookPen } from "@/ui/icons";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import { lessonAgenda } from "@/lib/domain/lessonSchedule";
import { slotForDate } from "@/lib/recurrence";
import { formatDate, today } from "@/lib/date";
import { liveLessonPath } from "@/lib/liveLesson";
import { useI18n } from "@/lib/i18n";
import { usePagination } from "@/hooks/usePagination";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/EmptyState";
import { Pager } from "@/components/shared/Pager";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { NextLessonPanel } from "./NextLessonPanel";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { Rows, Text } from "@/ui/elements";
import { colors, fonts, sizes, useWide } from "@/ui/theme";

const PAGE_SIZE = 5;

/** What is coming: the next lesson of each teacher with its preparation, then the dates after those. */
export function UpcomingLessons({ onAddTeacher, onQuestions }: { onAddTeacher: () => void; onQuestions: (subjectId: number) => void }) {
  const wide = useWide();
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const { recurrences, subjectMap, empty } = useTeacherSchedule(onAddTeacher);

  const { next, later } = useMemo(() => lessonAgenda(recurrences ?? []), [recurrences]);
  const pager = usePagination(later, PAGE_SIZE);

  if (empty) return empty;
  if (!next.length) return <EmptyState hint={t("lessons.empty")} />;

  const log = (rec: LessonRecurrence, date: string) => navigate(liveLessonPath({ recurrenceId: rec.id, date }));

  return (
    <View style={styles.stack}>
      {next.map(({ rec, date }) => (
        <NextLessonPanel key={`${rec.id}-${date}`} recurrence={rec} date={date} subject={subjectMap.get(rec.subjectId)}
          onLog={() => log(rec, date)} onQuestions={() => onQuestions(rec.subjectId)} />
      ))}

      {later.length > 0 && (<View>
          <SectionHeader title={t("lessons.later")} />
          <Rows style={styles.ruled} role="list">
            {pager.pageItems.map(({ rec, date }) => {
              const slot = slotForDate(rec, date);
              return (
                <View key={`${rec.id}-${date}`} style={[styles.row, wide && styles.paddedWide]} role="listitem">
                  <SubjectDot subject={subjectMap.get(rec.subjectId)} />
                  <View style={styles.grow}>
                    <Text style={styles.smallMedium}>{rec.teacher} · {subjectMap.get(rec.subjectId)?.name ?? "—"}</Text>
                    <Text style={styles.numericXsMuted}>{date === today() ? t("common.today") : formatDate(date, lang)}{slot ? ` · ${slot.startTime}–${slot.endTime}` : ""}</Text>
                  </View>
                  <Button size="sm" variant={date === today() ? "default" : "outline"} onPress={() => log(rec, date)}><NotebookPen />{t("lessons.log")}</Button>
                </View>
              );
            })}
          </Rows>
          <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
        </View>)}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 32 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  row: { alignItems: "center", paddingVertical: 12, flexDirection: "row", gap: 12 },
  paddedWide: { paddingVertical: 14 },
  grow: { flex: 1 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs },
});
