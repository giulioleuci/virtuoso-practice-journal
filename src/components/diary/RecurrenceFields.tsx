/** Repeat row of NewTaskPage: a summary that opens the sheet with presets, weekdays, end and a month preview. */
import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { DateField } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { ChoiceGroup } from "@/components/shared/ChoiceGroup";
import { EditSection } from "@/components/schedule/EditSection";
import { MonthPreview } from "@/components/schedule/MonthPreview";
import { NumberStepper } from "@/components/schedule/NumberStepper";
import { summarizeRecurrence } from "@/components/schedule/recurrenceSummary";
import { WeekdayPicker } from "@/components/schedule/WeekdayPicker";
import { weekdayName } from "@/components/schedule/weekday";
import { expandTaskRecurrence } from "@/lib/recurrence";
import { useI18n } from "@/lib/i18n";
import { buildRecurrence, type RecurrenceState, type EndMode } from "@/lib/domain/taskForm";
import { Text } from "@/ui/elements";
import { colors, sizes } from "@/ui/theme";

interface Props {
  state: RecurrenceState;
  setState: (patch: Partial<RecurrenceState>) => void;
  nextLessonDate?: string;
}

const WORKDAYS = [1, 2, 3, 4, 5];
type Preset = "none" | "daily" | "weekdays" | "days" | "interval";

const presetOf = (s: RecurrenceState): Preset =>
  !s.enabled ? "none" : s.kind === "interval" ? (s.everyX === 1 ? "daily" : "interval")
    : s.days.length === WORKDAYS.length && WORKDAYS.every((d) => s.days.includes(d)) ? "weekdays" : "days";

export function RecurrenceFields({ state, setState, nextLessonDate }: Props) {
  const { t, lang } = useI18n();
  const recurrence = useMemo(() => buildRecurrence(state, nextLessonDate), [state, nextLessonDate]);
  const dates = useMemo(() => new Set(recurrence ? expandTaskRecurrence(recurrence) : []), [recurrence]);
  const preset = presetOf(state);

  const choose = (next: Preset) => setState(
    next === "none" ? { enabled: false }
      : next === "daily" ? { enabled: true, kind: "interval", everyX: 1 }
        : next === "interval" ? { enabled: true, kind: "interval", everyX: state.everyX > 1 ? state.everyX : 2 }
          : next === "weekdays" ? { enabled: true, kind: "weekdays", days: WORKDAYS }
            : { enabled: true, kind: "weekdays", days: state.kind === "weekdays" && state.days.length ? state.days : [new Date(state.startDate).getDay()] });

  const days = [...state.days].toSorted((a, b) => ((a + 6) % 7) - ((b + 6) % 7));
  const summary = !recurrence ? t("recurrence.none") : [
    recurrence.kind === "weekdays" ? days.map((d) => weekdayName(d, lang)).join(", ") : undefined,
    summarizeRecurrence(recurrence, t, lang) || undefined,
  ].filter(Boolean).join(" · ");
  const hint = state.enabled && state.kind === "weekdays" && !state.days.length ? t("errors.pickOneDay")
    : state.enabled && state.endMode === "date" && !state.endDate ? t("errors.setEndDate")
      : state.enabled && state.endMode === "nextLesson" && !nextLessonDate ? t("errors.noUpcomingLesson") : undefined;

  return (
    <EditSection id="task-repeat" label={t("recurrence.repeat")} summary={summary} hint={hint} description={t("recurrence.scheduleDesc")}>
      <Text style={styles.xsMediumMuted}>{t("recurrence.pattern")}</Text>
      <ChoiceGroup label={t("recurrence.pattern")} columns={2} value={preset} onChange={choose} options={[
        { value: "none", label: t("recurrence.none") },
        { value: "daily", label: t("quick.repeat.daily") },
        { value: "weekdays", label: t("quick.repeat.weekdays") },
        { value: "days", label: t("recurrence.specificDays") },
        { value: "interval", label: t("recurrence.interval") },
      ]} />

      {state.enabled && (
        <>
          {state.kind === "weekdays" ? (
            <WeekdayPicker label={t("routine.studyDays")} days={state.days} onToggle={(d, on) => setState({ days: on ? [...state.days, d] : state.days.filter((x) => x !== d) })} />
          ) : (
            <View style={styles.rowWrap}>
              <Text style={styles.smallMedium}>{t("recurrence.every")}</Text>
              <NumberStepper value={state.everyX} min={1} max={60} label={t("recurrence.every")} lessLabel={t("schedule.less")} moreLabel={t("schedule.more")} onChange={(everyX) => setState({ everyX })} />
              <Text style={styles.smallMuted}>{t("recurrence.daysWord")}</Text>
            </View>
          )}

          <Text style={styles.xsMediumMuted}>{t("recurrence.ends")}</Text>
          <ChoiceGroup label={t("recurrence.ends")} columns={2} value={state.endMode} onChange={(endMode: EndMode) => setState({ endMode })} options={[
            { value: "never", label: t("recurrence.endSchoolYear") },
            { value: "nextLesson", label: `${t("recurrence.untilNextLesson")}${nextLessonDate ? ` (${nextLessonDate})` : ` ${t("recurrence.untilNextLessonNone")}`}`, disabled: !nextLessonDate },
            { value: "date", label: t("recurrence.onADate") },
            { value: "count", label: t("recurrence.afterNOccurrences") },
          ]} />
          {state.endMode === "date" && (
            <View style={styles.stack}>
              <Label htmlFor="rec-end" textStyle={styles.xsMediumForeground}>{t("recurrence.onADate")}</Label>
              <DateField id="rec-end" value={state.endDate} onChange={(value) => setState({ endDate: value })} />
            </View>
          )}
          {state.endMode === "count" && (
            <View style={styles.rowWrap}>
              <Text style={styles.smallMedium}>{t("recurrence.afterNOccurrences")}</Text>
              <NumberStepper value={state.occurrences} min={1} max={200} label={t("recurrence.afterNOccurrences")} lessLabel={t("schedule.less")} moreLabel={t("schedule.more")} onChange={(occurrences) => setState({ occurrences })} />
            </View>
          )}

          <MonthPreview dates={dates} anchor={state.startDate} />
        </>
      )}
    </EditSection>
  );
}

const styles = StyleSheet.create({
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs },
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, flexShrink: 1 },
  stack: { gap: 6 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
});
