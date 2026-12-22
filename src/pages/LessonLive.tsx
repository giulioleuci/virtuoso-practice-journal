import { useEffect, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useLocation, useNavigate, useSearchParams } from "@/ui/router";
import { CalendarDays, Trash2 } from "@/ui/icons";
import { useAssignmentsForLesson, useLessons, useRecurrences, useSubjects } from "@/presentation/hooks/useEntities";
import { lessonsService } from "@/lib/services";
import { toast } from "@/ui/toast";
import { lessonNotes } from "@/domain/entities/lesson";
import { clearLiveLesson, readLessonDraft, setLiveLesson, writeLessonDraft } from "@/lib/liveLesson";
import { today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { DateField } from "@/components/ui/input";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { PageHeader } from "@/components/shared/PageHeader";
import { PageSkeleton } from "@/components/shared/Loading";
import { LessonEntryField, LessonEntryList } from "@/components/lessons/LessonEntryList";
import { LessonExtraActions } from "@/components/lessons/LessonExtraActions";
import { Text } from "@/ui/elements";
import { colors, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** A lesson kept open from start to end: homework and notes are saved as they are typed. */
export default function LessonLive() {
  const { t } = useI18n();
  const location = useLocation();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const lessons = useLessons();
  const recurrences = useRecurrences();
  const subjects = useSubjects();
  const [dateError, setDateError] = useState<string>();
  // Typed date, committed on blur or Enter: desktop pickers fire change for half-typed years (0002-, 0202-).
  const [typed, setTyped] = useState<{ base: string; value: string }>();
  const [confirmDiscard, setConfirmDiscard] = useState(false);
  // Writes that resolve after the page is left must not touch the address or the pointer again.
  const alive = useRef(false);
  useEffect(() => { alive.current = true; return () => { alive.current = false; }; }, []); // set here, not at init: StrictMode remounts

  // `?lesson=<id>` opens an existing lesson; `?recurrence=<id>|subject=<id>&date=` a slot whose row appears on the first write.
  const lessonParam = Number(params.get("lesson")) || undefined;
  const given = lessonParam ? lessons?.find((l) => l.id === lessonParam) : undefined;
  const recurrenceId = lessonParam ? given?.recurrenceId : Number(params.get("recurrence")) || undefined;
  const recurrence = recurrences?.find((r) => r.id === recurrenceId);
  const subjectId = given?.subjectId ?? recurrence?.subjectId ?? (Number(params.get("subject")) || undefined);
  const subject = subjects?.find((s) => s.id === subjectId);
  const date = given?.date ?? params.get("date") ?? today();
  const lesson = given ?? lessons?.find((l) => l.subjectId === subjectId && l.recurrenceId === recurrenceId && l.date === date);
  const assignments = useAssignmentsForLesson(lesson?.id);
  const loaded = lessons !== undefined && recurrences !== undefined && subjects !== undefined;
  const missing = loaded && (lessonParam ? !given : recurrenceId ? !recurrence : !subject);

  useEffect(() => { setLiveLesson(location.pathname + location.search); }, [location.pathname, location.search]);
  // A lesson or teacher deleted elsewhere: nothing left to resume.
  useEffect(() => { if (missing) { clearLiveLesson(); navigate("/lessons", { replace: true }); } }, [missing, navigate]);

  if (!loaded || missing || subjectId === undefined) return <PageSkeleton />;

  // Writes go to the row on screen; with none yet, ensureFor is atomic, so fast adds from both lists share one lesson.
  const lessonId = async () => lesson?.id ?? lessonsService.ensureFor(subjectId, recurrence, date);
  // No date in the scope: one live lesson at a time, and a date change must not hide the text being typed.
  const scope = lessonParam ? `lesson-${lessonParam}` : recurrenceId ? `recurrence-${recurrenceId}` : `subject-${subjectId}`;

  const homework = assignments ?? [];
  const notes = lesson ? lessonNotes(lesson) : [];
  const dateValue = typed?.base === date ? typed.value : date;
  const changeDate = async (next: string) => {
    setDateError(undefined);
    const moveUrl = () => { if (!alive.current || lessonParam) return; const p = new URLSearchParams(params); p.set("date", next); setParams(p, { replace: true }); };
    if (!lesson?.id) return moveUrl();
    try { await lessonsService.setDate(lesson.id, next); moveUrl(); }
    catch (error) { setTyped(undefined); setDateError(error instanceof Error && error.message === "lesson-exists" ? t("lessonLive.dateTaken") : t("errors.couldNotSave")); }
  };
  // ponytail: years 1000-2999 only, enough to reject half-typed values.
  const commitDate = () => { if (/^[12]\d{3}-\d{2}-\d{2}$/.test(dateValue) && dateValue !== date) void changeDate(dateValue); else setTyped(undefined); };
  // Closes the live page and drops the lesson row (with its homework) if one was written.
  const discard = async () => {
    if (lesson?.id) await lessonsService.deleteLesson(lesson.id);
    clearLiveLesson();
    toast.success(t("toast.lessonDeleted"));
    if (alive.current) navigate("/lessons", { replace: true });
  };
  // Text typed but not sent is saved first; each stored draft goes as its line lands, so a retry adds nothing twice.
  const finish = async () => {
    try {
      for (const [list, save] of [["homework", lessonsService.addAssignment], ["notes", lessonsService.addNote]] as const) {
        const text = readLessonDraft(`${scope}-${list}`);
        if (text.trim()) { await save(await lessonId(), text); writeLessonDraft(`${scope}-${list}`, ""); }
      }
    } catch { toast.error(t("lessonLive.notSaved")); return; }
    clearLiveLesson();
    if (alive.current) navigate("/lessons");
  };

  return (
    <View style={styles.column}>
      <PageHeader title={t("lessonLive.title")} actions={<Button onPress={() => void finish()}>{t("lessonLive.finish")}</Button>} />
      <View style={styles.stack}>
        <Text style={styles.smallMedium}>{[recurrence?.teacher ?? lesson?.snapshot?.teacher, subject?.name ?? lesson?.snapshot?.subjectName].filter(Boolean).join(" · ")}</Text>
        <View style={styles.rowWrap}>
          <LabelRow style={styles.row} textStyle={styles.smallMuted}>
            {t("common.date")}
            <DateField aria-invalid={!!dateError} aria-describedby={dateError ? "lesson-live-date-error" : undefined} value={dateValue} onBlur={commitDate} onChange={(next) => setTyped({ base: date, value: next })} textStyle={styles.foreground} />
          </LabelRow>
          <LessonExtraActions subjectId={subjectId} />
          <Button variant="ghost" to="/" style={styles.padded}><CalendarDays /> {t("lessonLive.toDiary")}</Button>
          <Button variant="ghost" onPress={() => setConfirmDiscard(true)} style={styles.padded} textStyle={styles.destructive}><Trash2 /> {t("lessonLive.discard")}</Button>
          <ConfirmDialog open={confirmDiscard} onOpenChange={setConfirmDiscard} title={t("dialog.deleteLesson")} description={t("dialog.deleteLessonDesc")} onConfirm={discard} />
        </View>
        {dateError && <Text id="lesson-live-date-error" role="alert" style={styles.smallDestructive}>{dateError}</Text>}
      </View>
      {/* Capture first: both fields under the header, the entries below the rule. */}
      <View style={styles.stack2}>
        <LessonEntryField key={`${scope}-homework`} id="lesson-live-homework" draftScope={`${scope}-homework`} label={t("lessonLive.homework")} placeholder={t("homework.textPlaceholder")} addLabel={t("homework.add")}
          onAdd={async (text) => lessonsService.addAssignment(await lessonId(), text)} />
        <LessonEntryField multiline key={`${scope}-notes`} id="lesson-live-notes" draftScope={`${scope}-notes`} label={t("lessonLive.notes")} placeholder={t("lessonLive.notePlaceholder")} addLabel={t("lessonLive.addNote")}
          onAdd={async (text) => lessonsService.addNote(await lessonId(), text)} />
      </View>
      {(homework.length > 0 || notes.length > 0) && (<View key={scope} style={styles.ruledStack}>
          <LessonEntryList title={t("lessonLive.homework")} entries={homework} addFieldId="lesson-live-homework"
            onEdit={(id, text) => lessonsService.updateAssignment(Number(id), text)}
            onRemove={(id) => lessonsService.removeAssignment(Number(id))}
            onRestore={(assignment) => lessonsService.reinsertAssignment(assignment)} />
          <LessonEntryList multiline title={t("lessonLive.notes")} entries={notes} addFieldId="lesson-live-notes"
            onEdit={async (id, text) => lessonsService.updateNote(await lessonId(), String(id), text)}
            onRemove={async (id) => lessonsService.removeNote(await lessonId(), String(id))}
            onRestore={async (note, index) => lessonsService.reinsertNote(await lessonId(), note, index)} />
        </View>)}
    </View>
  );
}

const styles = StyleSheet.create({
  column: { maxWidth: 672 },
  stack: { marginBottom: 20, gap: 4 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 20 },
  row: { alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  foreground: { color: colors.foreground },
  padded: { paddingHorizontal: 8 },
  destructive: { color: colors.destructive },
  smallDestructive: { color: colors.destructive, ...sizes.sm },
  stack2: { gap: 14 },
  ruledStack: { marginTop: 32, borderTopWidth: 1, borderColor: colors.border, paddingTop: 32, gap: 28 },
});
