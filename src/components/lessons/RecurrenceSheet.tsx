import { useMemo, useState } from "react";
import { color as themeColor } from "@/ui/theme";
import { useSubjects } from "@/presentation/hooks/useEntities";
import type { ColorKey } from "@/domain/entities/common";
import type { LessonRecurrence, LessonScheduleSlot, LessonFrequency } from "@/domain/entities/lesson";
import { lessonRuleErrors } from "@/lib/domain/formErrors";
import { lessonsService } from "@/lib/services";
import { today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Select, SelectContent, SelectItem, SelectTrigger, SelectValue,
} from "@/components/ui/select";
import { SubjectSelect } from "@/components/shared/SubjectSelect";
import { cn } from "@/lib/utils";
import { toast } from "@/ui/toast";
import { Plus, Trash2 } from "@/ui/icons";
import { useOnChange } from "@/hooks/useOnChange";
import { Div, Fieldset, Ul, Li, Span, Button as HtmlButton, P } from "@/ui/html";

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
  const [saving, setSaving] = useState(false);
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
    setSaving(true);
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
      footer={<Div className="flex w-full gap-2">
        <Button variant="outline" className="flex-1" disabled={saving} onClick={() => onOpenChange(false)}>{t("common.cancel")}</Button>
        <Button className="flex-1" disabled={errors.length > 0 || saving} onClick={save}>{isEdit ? t("common.save") : t("common.add")}</Button>
      </Div>}>
        <Fieldset disabled={saving} className="min-w-0 space-y-5">
          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("common.subject")}</Label>
            <SubjectSelect subjects={subjects} value={subjectId} onChange={setSubjectId} placeholder={t("tasks.pickSubject")} aria-label={t("common.subject")} />
          </Div>

          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("teacher.teacherName")}</Label>
            <Input aria-label={t("teacher.teacherName")} value={teacher} onChange={(e) => setTeacher(e.target.value)} placeholder={t("common.name")} />
          </Div>

          <Div className="space-y-3">
            <Div className="flex items-center justify-between">
              <Label className="text-xs font-medium text-foreground">{t("teacher.schedules")}</Label>
              <Button type="button" size="sm" variant="ghost" onClick={addSlot} className="-mr-2 min-h-11">
                <Plus className="h-4 w-4 mr-1" /> {t("teacher.addSchedule")}
              </Button>
            </Div>

            <Ul className="space-y-3">
              {schedules.map((slot, i) => (
                <Li key={i} className="rounded-lg border border-border/60 bg-card/40 p-3 space-y-3">
                  <Div className="flex items-center justify-between">
                    <Span className="text-xs uppercase tracking-wider text-muted-foreground">
                      {t("teacher.scheduleN", { n: i + 1 })}
                    </Span>
                    {schedules.length > 1 && (
                      <HtmlButton
                        type="button"
                        onClick={() => removeSlot(i)}
                        aria-label={t("common.delete")}
                        className="inline-flex h-11 w-11 items-center justify-center text-muted-foreground hover:text-destructive -mr-1"
                      >
                        <Trash2 className="h-4 w-4" />
                      </HtmlButton>
                    )}
                  </Div>
                  <Div className="grid grid-cols-2 gap-3">
                    <Div className="space-y-1.5">
                      <Label className="text-xs font-medium text-foreground">{t("teacher.day")}</Label>
                      <Select value={slot.dayOfWeek.toString()} onValueChange={(v) => updateSlot(i, { dayOfWeek: Number(v) })}>
                        <SelectTrigger aria-label={t("teacher.day")}><SelectValue /></SelectTrigger>
                        <SelectContent>
                          {DAYS.map((d, k) => <SelectItem key={k} value={k.toString()}>{d}</SelectItem>)}
                        </SelectContent>
                      </Select>
                    </Div>
                    <Div className="space-y-1.5">
                      <Label className="text-xs font-medium text-foreground">{t("teacher.frequency")}</Label>
                      <Select value={slot.frequency} onValueChange={(v) => updateSlot(i, { frequency: v as LessonFrequency })}>
                        <SelectTrigger aria-label={t("teacher.frequency")}><SelectValue /></SelectTrigger>
                        <SelectContent>
                          <SelectItem value="weekly">{t("teacher.freq.weekly")}</SelectItem>
                          <SelectItem value="biweekly">{t("teacher.freq.biweekly")}</SelectItem>
                          <SelectItem value="monthly">{t("teacher.freq.monthly")}</SelectItem>
                        </SelectContent>
                      </Select>
                    </Div>
                  </Div>
                  <Div className="grid grid-cols-2 gap-3">
                    <Div className="space-y-1.5">
                      <Label className="text-xs font-medium text-foreground">{t("teacher.start")}</Label>
                      <Input aria-label={t("teacher.start")} type="time" value={slot.startTime} onChange={(e) => updateSlot(i, { startTime: e.target.value })} />
                    </Div>
                    <Div className="space-y-1.5">
                      <Label className="text-xs font-medium text-foreground">{t("teacher.end")}</Label>
                      <Input aria-label={t("teacher.end")} type="time" value={slot.endTime} onChange={(e) => updateSlot(i, { endTime: e.target.value })} />
                    </Div>
                  </Div>
                </Li>
              ))}
            </Ul>
          </Div>

          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("teacher.startDate")}</Label>
            <Input aria-label={t("teacher.startDate")} type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
          </Div>

          <Div className="space-y-2">
            <Label className="text-xs font-medium text-foreground">{t("teacher.color")}</Label>
            <Div className="flex flex-wrap gap-2">
              {COLORS.map((c) => (
                <HtmlButton
                  key={c}
                  type="button"
                  onClick={() => setColor(c)}
                  className={cn(
                    "h-11 w-11 rounded-full border-2 transition-colors",
                    color === c ? "border-foreground" : "border-transparent"
                  )}
                  style={{ backgroundColor: themeColor(`key-${c}`) }}
                  aria-label={t(`subjects.color.${c}`)}
                  aria-pressed={color === c}
                />
              ))}
            </Div>
          </Div>

          {saveError && <P role="alert" className="text-sm text-destructive">{saveError}</P>}
          {errors.length > 0 && (
            <Ul className="text-xs text-destructive space-y-0.5">
              {errors.map((e) => <Li key={e}>• {e}</Li>)}
            </Ul>
          )}
        </Fieldset>
    </ResponsiveSheet>
  );
}
