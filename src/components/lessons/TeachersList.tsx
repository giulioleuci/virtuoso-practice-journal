import { StyleSheet, View } from "react-native";
import { useTeacherSchedule } from "./useTeacherSchedule";
import { useNavigate } from "@/ui/router";
import { CalendarClock, NotebookPen, Pencil, Trash2 } from "@/ui/icons";
import type { LessonRecurrence } from "@/domain/entities/lesson";
import { liveLessonPath } from "@/lib/liveLesson";
import { today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePagination } from "@/hooks/usePagination";
import { useLessonRemoval } from "./useLessonRemoval";
import { Pager } from "@/components/shared/Pager";
import { LessonExtraActions } from "./LessonExtraActions";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { Press, Rows, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

const PAGE_SIZE = 5;

/** Who teaches what, and when. */
export function TeachersList({ onAdd, onEdit }: { onAdd: () => void; onEdit: (r: LessonRecurrence) => void }) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const { recurrences, subjectMap, empty } = useTeacherSchedule(onAdd);
  const pager = usePagination(recurrences ?? [], PAGE_SIZE);
  const { requestRemoval, confirmation } = useLessonRemoval("teacher");

  if (empty) return empty;

  return (
    <>
      <Rows style={styles.ruled} role="list">
        {pager.pageItems.map((r) => {
          const subject = subjectMap.get(r.subjectId);
          return (
            <View key={r.id} style={styles.padded} role="listitem">
              <View style={styles.row}>
                <View style={styles.grow}>
                  <Text style={styles.serifDisplaySemibold}>{r.teacher}</Text>
                  <View style={styles.row2}><SubjectDot subject={subject} /><Text style={styles.smallMuted}>{subject?.name ?? "—"}</Text></View>
                </View>
                <Press onPress={() => onEdit(r)} aria-label={`${t("common.edit")} ${r.teacher}`} style={styles.row3} textStyle={styles.muted}><Pencil size={18} /></Press>
                <Press onPress={() => r.id && requestRemoval(r.id)} aria-label={`${t("common.delete")} ${r.teacher}`} style={styles.row3} textStyle={styles.muted}><Trash2 size={18} /></Press>
              </View>
              <View style={styles.stack} role="list">
                {(r.schedules ?? []).map((slot, i) => (
                  <View key={i} style={styles.row4} role="listitem">
                    <CalendarClock size={14} color={colors.mutedForeground} />
                    <Text style={styles.numericXsMuted}>{t(`weekday.${slot.dayOfWeek}`)} · {slot.startTime}–{slot.endTime} · {t(`teacher.freq.${slot.frequency}`)}</Text>
                  </View>
                ))}
              </View>
              <View style={styles.spaced}>
                <Press onPress={() => navigate(liveLessonPath({ recurrenceId: r.id, date: today() }))} style={styles.row5} textStyle={styles.smallMediumPrimary}><NotebookPen />{t("lessons.log")}</Press>
              </View>
              <LessonExtraActions subjectId={r.subjectId} />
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
  ruled: { borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border },
  padded: { paddingVertical: 16 },
  row: { alignItems: "flex-start", flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 24, lineHeight: 30 },
  row2: { marginTop: 2, alignItems: "center", flexDirection: "row", gap: 8 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, flexShrink: 1 },
  row3: { height: 44, width: 44, alignItems: "center", justifyContent: "center", borderRadius: radius.md, flexDirection: "row" },
  muted: { color: colors.mutedForeground },
  stack: { marginTop: 6, gap: 2 },
  row4: { alignItems: "center", flexDirection: "row", gap: 6 },
  numericXsMuted: { color: colors.mutedForeground, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
  spaced: { marginTop: 8 },
  row5: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 6, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
});
