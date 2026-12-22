import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Check, ChevronLeft, ChevronRight, Plus } from "@/ui/icons";
import { Link, useNavigate } from "@/ui/router";
import { subjectColorCss } from "@/lib/subjectColors";
import type { Subject } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import { formatDate, monthGrid, monthStart, parseDayKey, shiftDay, today as todayKey } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { useTasksInRange } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { Grid, Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes, useWide } from "@/ui/theme";

interface Props {
  subjects: Subject[];
}

/** Month grid with the selected day's tasks listed underneath. */
export function TaskCalendarView({ subjects }: Props) {
  const wide = useWide();
  const { t, lang } = useI18n();
  const navigate = useNavigate();

  const today = todayKey();
  const [selectedDate, setSelectedDate] = useState(today);

  const [month, setMonth] = useState(monthStart(today));
  const tasks = useTasksInRange(month, shiftDay(monthStart(month, 1), -1));

  const tasksByDate = useMemo(() => {
    const map = new Map<string, Task[]>();
    for (const task of tasks ?? []) {
      const arr = map.get(task.date) ?? [];
      arr.push(task);
      map.set(task.date, arr);
    }
    return map;
  }, [tasks]);

  const gridCells = useMemo(() => monthGrid(month), [month]);
  const monthLabel = parseDayKey(month).toLocaleString(lang, { month: "long", year: "numeric" });

  // Monday-first day headers in the language's own short form (cutting "Dienstag" to "Die" is wrong); 2024-01-07 is a Sunday.
  const dayHeaders = [1, 2, 3, 4, 5, 6, 0].map((d) => new Date(Date.UTC(2024, 0, 7 + d)).toLocaleDateString(lang, { weekday: "short", timeZone: "UTC" }));

  const step = (n: number) => { setMonth(monthStart(month, n)); setSelectedDate(monthStart(month, n)); };
  const goToday = () => { setMonth(monthStart(today)); setSelectedDate(today); };

  const selectedTasks = tasksByDate.get(selectedDate) ?? [];
  const subjectOf = (task: Task) => subjects.find((s) => s.id === task.subjectId);

  return (
    <View>
      <View style={styles.rowBetween}>
        <Text style={styles.serifDisplaySemibold} role="heading" aria-level={2}>{monthLabel}</Text>
        <View style={styles.row}>
          <Button size="icon" variant="outline" onPress={() => step(-1)} aria-label={t("calendar.prevMonth")}>
            <ChevronLeft />
          </Button>
          <Button size="sm" variant="outline" onPress={goToday}>{t("common.today")}</Button>
          <Button size="icon" variant="outline" onPress={() => step(1)} aria-label={t("calendar.nextMonth")}>
            <ChevronRight />
          </Button>
        </View>
      </View>

      <Grid style={styles.bordered} columns={7}>
        {dayHeaders.map((d, i) => (
          <Text key={i} style={styles.xsMediumMuted}>{d}</Text>
        ))}
        {gridCells.map((dateStr, idx) => {
          if (!dateStr) return <View key={idx} style={[styles.bordered2, wide && styles.sizedWide]} />;
          const list = tasksByDate.get(dateStr) ?? [];
          const isSelected = dateStr === selectedDate;
          const allDone = list.length > 0 && list.every(task => task.done);
          return (
            <Press
              key={dateStr}
              onPress={() => setSelectedDate(dateStr)}
              aria-pressed={isSelected}
              aria-label={`${formatDate(dateStr, lang, "long")}: ${t("calendar.tasksOnDay", { count: list.length })}${allDone ? ", " + t("common.done") : ""}`}
              style={[styles.borderedStack, wide && styles.sizedWide, isSelected && styles.panel]} textStyle={styles.text}>
              <Text style={[styles.numericSmallMedium, dateStr === today && styles.primary]}>{parseInt(dateStr.slice(-2))}</Text>
              {wide && <View style={styles.stack}>
                {list.slice(0, 2).map((task) => (
                  <View key={task.id} style={styles.row2}>
                    <View style={[styles.box, { backgroundColor: subjectColorCss(subjectOf(task)?.color, subjectOf(task)?.type, subjectOf(task)?.customColor) }]} />
                    <Text style={[styles.tiny, task.done ? styles.muted : styles.foreground]} numberOfLines={1}>{task.title}</Text>
                  </View>
                ))}
                {list.length > 2 && <Text style={styles.tinyMuted}>{t("calendar.moreN", { count: list.length - 2 })}</Text>}
              </View>}
              {list.length > 0 && (!wide ? <View aria-hidden style={[styles.stack2, !wide && styles.rowPhone]}>
                {allDone && <Check size={12} color={colors.success} />}<Text style={styles.numericXsMuted}>{list.length}</Text>
              </View> : null)}
            </Press>
          );
        })}
      </Grid>

      <View style={styles.spaced}>
        <View style={styles.rowBetween2}>
          <Text style={styles.serifDisplaySemibold2} role="heading" aria-level={3}>{formatDate(selectedDate, lang, "long")}</Text>
          <Button size="sm" onPress={() => navigate("/tasks/new", { state: { date: selectedDate } })}>
            <Plus />{t("calendar.addTask")}
          </Button>
        </View>
        {selectedTasks.length === 0 ? (<Text style={styles.smallMuted}>{t("tasks.noTasksOnDay")}</Text>) : (<Rows style={styles.ruled} role="list">
            {selectedTasks.map((task) => (
              <View key={task.id} style={styles.row3} role="listitem">
                <View style={[styles.box2, { backgroundColor: subjectColorCss(subjectOf(task)?.color, subjectOf(task)?.type, subjectOf(task)?.customColor) }]} role="img" aria-label={subjectOf(task)?.name} />
                <Link to={`/tasks/edit/${task.id}`} style={styles.grow} textStyle={[styles.smallMedium, task.done && styles.muted]}>
                  {task.title}
                </Link>
              </View>
            ))}
          </Rows>)}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  rowBetween: { marginBottom: 12, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", textTransform: "capitalize", fontSize: 28, lineHeight: 35, flexShrink: 1 },
  row: { alignItems: "center", flexDirection: "row", gap: 4, flexShrink: 1 },
  bordered: { borderLeftWidth: 1, borderTopWidth: 1, borderColor: colors.border },
  xsMediumMuted: { ...sizes.xs, fontWeight: "500", textTransform: "capitalize", color: colors.mutedForeground, borderBottomWidth: 1, borderRightWidth: 1, borderColor: colors.border, backgroundColor: colors.card, paddingHorizontal: 8, paddingVertical: 6 },
  bordered2: { minHeight: 52, borderBottomWidth: 1, borderRightWidth: 1, borderColor: colors.border },
  sizedWide: { minHeight: 96 },
  borderedStack: { minHeight: 52, alignItems: "stretch", borderBottomWidth: 1, borderRightWidth: 1, borderColor: colors.border, padding: 6, gap: 2 },
  panel: { backgroundColor: alpha(colors.primary, 0.1) },
  text: { textAlign: "left" },
  numericSmallMedium: { fontFamily: fonts.numeric, fontWeight: "500", ...sizes.sm },
  primary: { color: colors.primary },
  stack: { gap: 2 },
  row2: { alignItems: "center", paddingHorizontal: 4, flexDirection: "row", gap: 4 },
  box: { height: 6, width: 6, borderRadius: radius.full },
  tiny: { fontSize: 11, lineHeight: 20, flexShrink: 1 },
  muted: { color: colors.mutedForeground, textDecorationLine: "line-through" },
  foreground: { color: colors.foreground },
  tinyMuted: { color: colors.mutedForeground, fontSize: 11, lineHeight: 16.5, paddingHorizontal: 4 },
  stack2: { marginTop: "auto", gap: 4 },
  rowPhone: { alignItems: "center", flexDirection: "row" },
  numericXsMuted: { fontFamily: fonts.numeric, color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  spaced: { marginTop: 24 },
  rowBetween2: { marginBottom: 4, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  serifDisplaySemibold2: { fontFamily: fonts.serif, fontWeight: "600", textTransform: "capitalize", ...sizes.xl, flexShrink: 1 },
  smallMuted: { textAlign: "center", fontStyle: "italic", color: colors.mutedForeground, ...sizes.sm, borderTopWidth: 1, borderColor: colors.border, paddingVertical: 24 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  row3: { alignItems: "center", paddingVertical: 12, flexDirection: "row", gap: 12 },
  box2: { height: 10, width: 10, borderRadius: radius.full },
  grow: { flex: 1 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
});
