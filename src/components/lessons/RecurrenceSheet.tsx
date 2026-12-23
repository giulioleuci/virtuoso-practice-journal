import { useLock } from "@/hooks/useLock";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { alpha, colors, keyColors, radius, sizes } from "@/ui/theme";
import { useSubjects } from "@/presentation/hooks/useEntities";
import type { ColorKey } from "@/domain/entities/common";
import type { LessonRecurrence, LessonScheduleSlot, LessonFrequency } from "@/domain/entities/lesson";
import { lessonRuleErrors } from "@/lib/domain/formErrors";
import { lessonsService } from "@/lib/services";
import { today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { Button } from "@/components/ui/button";
import { DateField, Input, TimeField } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { toast } from "@/ui/toast";
import { Plus, Trash2 } from "@/ui/icons";
import { useOnChange } from "@/hooks/useOnChange";
import { Grid, Press, Text } from "@/ui/elements";

interface Props {
  open: boolean;
  onOpenChange: (o: boolean) => void;
  recurrence?: LessonRecurrence | null;
}

const COLORS: ColorKey[] = ["terracotta", "sage", "gold", "blue", "plum"];

const defaultSlot = (): LessonScheduleSlot => ({
  dayOfWeek: 1,
  startTime: "17:00",
  endTime: "18:00",
  frequency: "weekly",
});

export function RecurrenceSheet({ open, onOpenChange, recurrence }: Props) {
  const { t } = useI18n();
  const DAYS = [0,1,2,3,4,5,6].map((i) => t(`weekday.${i}`));
  const subjects = useSubjects();
  const isEdit = !!recurrence?.id;

  const [subjectId, setSubjectId] = useState<number | undefined>();
  const [teacher, setTeacher] = useState("");
  const [schedules, setSchedules] = useState<LessonScheduleSlot[]>([defaultSlot()]);
  const [startDate, setStartDate] = useState(() => today());
  const [color, setColor] = useState<ColorKey>("terracotta");
  const [saving, setSaving] = useLock();
  const [saveError, setSaveError] = useState<string>();

  // Hydrate once per opening, preserving edits through unrelated live refreshes.
  useOnChange([open, recurrence?.id], () => {
    if (!open) return;
    setSaveError(undefined);
    if (recurrence) {
      setSubjectId(recurrence.subjectId);
      setTeacher(recurrence.teacher);
      setSchedules(recurrence.schedules?.length ? recurrence.schedules.map((s) => ({ ...s })) : [defaultSlot()]);
      setStartDate(recurrence.startDate);
      setColor(recurrence.color);
    } else {
      setSubjectId(undefined);
      setTeacher("");
      setSchedules([defaultSlot()]);
      setStartDate(today());
      setColor("terracotta");
    }
  });

  const updateSlot = (idx: number, patch: Partial<LessonScheduleSlot>) => {
    setSchedules((arr) => arr.map((s, i) => (i === idx ? { ...s, ...patch } : s)));
  };
  const addSlot = () => setSchedules((arr) => [...arr, defaultSlot()]);
  const removeSlot = (idx: number) =>
    setSchedules((arr) => (arr.length <= 1 ? arr : arr.filter((_, i) => i !== idx)));

  const errors = useMemo(() => lessonRuleErrors({ subjectId, teacher, schedules, startDate }, t), [subjectId, teacher, schedules, startDate, t]);

  const save = async () => {
    if (errors.length || subjectId === undefined || saving) return;
    if (!setSaving(true)) return;
    setSaveError(undefined);
    const base: Omit<LessonRecurrence, "id"> = {
      subjectId,
      teacher: teacher.trim(),
      schedules,
      startDate,
      color,
      createdAt: recurrence?.createdAt ?? Date.now(),
    };
    try {
      await lessonsService.upsertRecurrence(base, isEdit ? recurrence?.id : undefined);
      toast.success(isEdit ? t("toast.updated") : t("toast.added"));
      onOpenChange(false);
    } catch { setSaveError(t("errors.couldNotSave")); }
    finally { setSaving(false); }
  };

  return (
    <ResponsiveSheet open={open} onOpenChange={value => { if (!saving) onOpenChange(value); }}
      title={isEdit ? t("teacher.edit") : t("teacher.new")}
      footer={<View style={styles.row}>
        <Button variant="outline" disabled={saving} onPress={() => onOpenChange(false)} style={styles.grow}>{t("common.cancel")}</Button>
        <Button disabled={errors.length > 0 || saving} onPress={save} style={styles.grow}>{isEdit ? t("common.save") : t("common.add")}</Button>
      </View>}>
        <View style={styles.stack} role="group" pointerEvents={saving ? "none" : "auto"}>
          <View style={styles.stack2}>
            <Label textStyle={styles.xsMediumForeground}>{t("common.subject")}</Label>
            <SubjectSelect subjects={subjects} value={subjectId} onChange={setSubjectId} placeholder={t("tasks.pickSubject")} aria-label={t("common.subject")} />
          </View>

          <View style={styles.stack2}>
            <Label textStyle={styles.xsMediumForeground}>{t("teacher.teacherName")}</Label>
            <Input aria-label={t("teacher.teacherName")} value={teacher} placeholder={t("common.name")} onChangeText={setTeacher} />
          </View>

          <View style={styles.stack3}>
            <View style={styles.rowBetween}>
              <Label textStyle={styles.xsMediumForeground}>{t("teacher.schedules")}</Label>
              <Button size="sm" variant="ghost" onPress={addSlot} style={styles.spaced}>
                <Plus /> {t("teacher.addSchedule")}
              </Button>
            </View>

            <View style={styles.stack3} role="list">
              {schedules.map((slot, i) => (
                <View key={i} style={styles.panelStack} role="listitem">
                  <View style={styles.rowBetween}>
                    <Text style={styles.xsMutedCaps}>
                      {t("teacher.scheduleN", { n: i + 1 })}
                    </Text>
                    {schedules.length > 1 && (<Press
                        onPress={() => removeSlot(i)}
                        aria-label={t("common.delete")}
                        style={styles.row2} textStyle={styles.muted}>
                        <Trash2 />
                      </Press>)}
                  </View>
                  <Grid columns={2} gap={12}>
                    <View style={styles.stack4}>
                      <Label textStyle={styles.xsMediumForeground}>{t("teacher.day")}</Label>
                      <Select value={slot.dayOfWeek.toString()} onValueChange={(v) => updateSlot(i, { dayOfWeek: Number(v) })}>
                        <SelectTrigger aria-label={t("teacher.day")}><SelectValue /></SelectTrigger>
                        <SelectContent>
                          {DAYS.map((d, k) => <SelectItem key={k} value={k.toString()}>{d}</SelectItem>)}
                        </SelectContent>
                      </Select>
                    </View>
                    <View style={styles.stack4}>
                      <Label textStyle={styles.xsMediumForeground}>{t("teacher.frequency")}</Label>
                      <Select value={slot.frequency} onValueChange={(v) => updateSlot(i, { frequency: v as LessonFrequency })}>
                        <SelectTrigger aria-label={t("teacher.frequency")}><SelectValue /></SelectTrigger>
                        <SelectContent>
                          <SelectItem value="weekly">{t("teacher.freq.weekly")}</SelectItem>
                          <SelectItem value="biweekly">{t("teacher.freq.biweekly")}</SelectItem>
                          <SelectItem value="monthly">{t("teacher.freq.monthly")}</SelectItem>
                        </SelectContent>
                      </Select>
                    </View>
                  </Grid>
                  <Grid columns={2} gap={12}>
                    <View style={styles.stack4}>
                      <Label textStyle={styles.xsMediumForeground}>{t("teacher.start")}</Label>
                      <TimeField aria-label={t("teacher.start")} value={slot.startTime} onChange={(value) => updateSlot(i, { startTime: value })} />
                    </View>
                    <View style={styles.stack4}>
                      <Label textStyle={styles.xsMediumForeground}>{t("teacher.end")}</Label>
                      <TimeField aria-label={t("teacher.end")} value={slot.endTime} onChange={(value) => updateSlot(i, { endTime: value })} />
                    </View>
                  </Grid>
                </View>
              ))}
            </View>
          </View>

          <View style={styles.stack2}>
            <Label textStyle={styles.xsMediumForeground}>{t("teacher.startDate")}</Label>
            <DateField aria-label={t("teacher.startDate")} value={startDate} onChange={setStartDate} />
          </View>

          <View style={styles.stack2}>
            <Label textStyle={styles.xsMediumForeground}>{t("teacher.color")}</Label>
            <View style={styles.rowWrap}>
              {COLORS.map((c) => (
                <Press
                  key={c}
                  onPress={() => setColor(c)}
                  style={[styles.bordered, color === c ? styles.box : styles.box2, { backgroundColor: keyColors[c] }]}
                  aria-label={t(`subjects.color.${c}`)}
                  aria-pressed={color === c}></Press>
              ))}
            </View>
          </View>

          {saveError && <Text role="alert" style={styles.smallDestructive}>{saveError}</Text>}
          {errors.length > 0 && (<View style={styles.stack5} role="list">
              {errors.map((e) => <Text key={e} style={styles.xsDestructive} role="listitem">• {e}</Text>)}
            </View>)}
        </View>
    </ResponsiveSheet>
  );
}

const styles = StyleSheet.create({
  row: { width: "100%", flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  stack: { gap: 20 },
  stack2: { gap: 8 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  stack3: { gap: 12 },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row" },
  spaced: { marginRight: -8 },
  panelStack: { borderRadius: radius.lg, borderWidth: 1, borderColor: alpha(colors.border, 0.6), backgroundColor: alpha(colors.card, 0.4), padding: 12, gap: 12 },
  xsMutedCaps: { textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, flexShrink: 1 },
  row2: { height: 44, width: 44, alignItems: "center", justifyContent: "center", marginRight: -4, flexDirection: "row" },
  muted: { color: colors.mutedForeground },
  stack4: { gap: 6 },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 8 },
  bordered: { height: 44, width: 44, borderRadius: radius.full, borderWidth: 2, borderColor: colors.border, alignItems: "center", justifyContent: "center" },
  box: { borderColor: colors.foreground },
  box2: { borderColor: colors.transparent },
  smallDestructive: { color: colors.destructive, ...sizes.sm },
  stack5: { gap: 2 },
  xsDestructive: { color: colors.destructive, ...sizes.xs },
});
