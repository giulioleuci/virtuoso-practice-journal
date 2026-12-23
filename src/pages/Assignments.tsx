import { useLock } from "@/hooks/useLock";
import { usePagination } from "@/hooks/usePagination";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useMemo, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useAssignedTasks, useAssignments, useTasksInRange, useLessons, useSubjects } from "@/presentation/hooks/useEntities";
import { Link, useNavigate } from "@/ui/router";
import { assignmentsToPlan } from "@/presentation/utils/assignments";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import type { Assignment } from "@/domain/entities/lesson";
import { lessonsService, tasksService } from "@/lib/services";
import { formatDate, shiftDay, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Plus, X, ChevronLeft, Link2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { SubjectDot } from "@/components/shared/SubjectDot";
import { EmptyState } from "@/components/shared/EmptyState";
import { Pager } from "@/components/shared/Pager";
import { PageHeader } from "@/components/shared/PageHeader";
import { Press, Rows, Text } from "@/ui/elements";
import { alpha, colors, radius, sizes, useWide } from "@/ui/theme";

const PAGE_SIZE = 8;
const DAYS_AHEAD = 7;

/** Inline planner for one homework: tick days to create a task each, or link an existing task. */
function PlanHomework({ assignment, subjectId, onComplete, onBusy }: { assignment: Assignment; subjectId?: number; onComplete: () => void; onBusy: (busy: boolean) => void }) {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const tasks = useTasksInRange(today(), "9999-12-31");
  const [days, setDays] = useState<string[]>([]);
  const [busy, setBusy] = useLock();
  const [error, setError] = useState<string>();
  const [completed, setCompleted] = useState<string[]>([]);
  // shortcut: retry checkpoints last only in this planner; use atomic create/link for recovery after leaving.
  const created = useRef(new Map<string, number>());
  const options = Array.from({ length: DAYS_AHEAD }, (_, i) => shiftDay(today(), i));
  const openTasks = useMemo(
    () => (tasks ?? []).filter((task) => task.subjectId === subjectId && !task.done && !task.skipped).sort((a, b) => a.date.localeCompare(b.date)),
    [tasks, subjectId],
  );

  const create = async () => {
    if (!days.length || busy || subjectId === undefined) return;
    if (!setBusy(true)) return;
    onBusy(true); setError(undefined);
    try {
      for (const date of days) {
        let id = created.current.get(date);
        if (id === undefined) {
          id = await tasksService.create({ date, subjectId, linkType: "free", title: assignment.text, plan: [] });
          created.current.set(date, id);
        }
        await lessonsService.linkTask(assignment.id, id);
        setCompleted(previous => [...previous, date]);
        setDays(previous => previous.filter(value => value !== date));
      }
      toast.success(t("assignments.created", { count: created.current.size }));
      onComplete();
    } catch {
      setError(t("assignments.planFailed"));
    } finally { setBusy(false); onBusy(false); }
  };

  const link = async (value: string) => {
    if (value === "__none" || busy) return;
    if (!setBusy(true)) return;
    onBusy(true); setError(undefined);
    try { await lessonsService.linkTask(assignment.id, Number(value)); onComplete(); }
    catch { setError(t("errors.couldNotSave")); }
    finally { setBusy(false); onBusy(false); }
  };

  return (
    <View style={styles.ruledStack}>
      {error && <Text role="alert" style={styles.smallDestructive}>{error}</Text>}
      <View style={styles.rowWrap} role="group" aria-label={t("assignments.pickDays")}>
        {options.map((date) => (
          <Press
            key={date}
            aria-pressed={days.includes(date) || completed.includes(date)}
            disabled={busy || completed.includes(date)}
            onPress={() => setDays((cur) => (cur.includes(date) ? cur.filter((d) => d !== date) : [...cur, date]))}
            style={[styles.bordered, days.includes(date) || completed.includes(date) ? styles.panel : styles.box]} textStyle={[styles.xsMedium, days.includes(date) || completed.includes(date) ? styles.primaryForeground : styles.muted]}>
            {date === today() ? t("common.today") : formatDate(date, lang, "weekdayShort")}
          </Press>
        ))}
      </View>
      <View style={styles.rowWrap2}>
        <Button size="sm" disabled={!days.length || busy || subjectId === undefined} onPress={create}><Plus />{t("assignments.create", { count: Math.max(1, days.length) })}</Button>
        <Button size="sm" variant="ghost" disabled={busy} onPress={() => navigate("/tasks/new", { state: { date: today(), prefill: { subjectId, title: assignment.text, assignmentId: assignment.id } } })}>{t("assignments.moreOptions")}</Button>
        {!!openTasks.length && (<Select value="__none" disabled={busy} onValueChange={value => void link(value)}><SelectTrigger aria-label={t("assignments.linkExisting")} style={styles.column}><SelectValue /></SelectTrigger><SelectContent>
            <SelectItem value="__none">{t("assignments.linkExisting")}</SelectItem>
            {openTasks.map((task) => <SelectItem key={task.id} value={String(task.id)}>{formatDate(task.date, lang)} · {task.title}</SelectItem>)}
          </SelectContent></Select>)}
      </View>
    </View>
  );
}

export default function Assignments() {
  const wide = useWide();
  const { t, lang } = useI18n();
  const deleteWithUndo = useDeleteWithUndo();
  const assignments = useAssignments();
  const lessons = useLessons();
  const subjects = useSubjects();
  const tasks = useAssignedTasks();

  const [planning, setPlanning] = useState<number | null>(null);
  const [planningBusy, setPlanningBusy] = useState(false);

  const pendingIds = new Set(assignmentsToPlan(assignments, tasks).map(assignment => assignment.id));
  const pending = (assignments ?? []).filter(assignment => pendingIds.has(assignment.id) || assignment.id === planning);
  const { page, setPage, totalPages, pageItems } = usePagination(pending, PAGE_SIZE);

  return (
    <View style={styles.padded}>
      <Link to="/lessons" style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft /> {t("common.back")}
      </Link>
      <PageHeader title={t("assignments.title")} />

      {assignments === undefined || lessons === undefined || subjects === undefined || tasks === undefined ? <View style={styles.panel2} /> : pending.length === 0 ? (<EmptyState title={t("assignments.allCaughtUp")} hint={t("assignments.noneWaiting")} />) : (<View>
          <Rows style={styles.ruled} role="list">
            {pageItems.map((a) => {
              const lesson = lessons?.find((l) => l.id === a.lessonId);
              const subject = subjects?.find((s) => s.id === lesson?.subjectId);
              return (
                <View key={a.id} style={styles.rowWrap3} role="listitem">
                  <SubjectDot subject={subject} style={styles.spaced} />
                  <View style={[styles.grow, !wide && styles.sizedPhone]}>
                    <Text style={styles.small}>{a.text}</Text>
                    {lesson && <Text style={styles.xsMuted}>{formatDate(lesson.date, lang)}</Text>}
                  </View>
                  <Button size="sm" disabled={planningBusy} variant={planning === a.id ? "secondary" : "outline"} aria-expanded={planning === a.id} onPress={() => setPlanning(planning === a.id ? null : a.id)}>
                    <Link2 /> {t("assignments.makeTask")}
                  </Button>
                  <Button
                    size="icon"
                    variant="ghost"
                    aria-label={`${t("common.ignore")}: ${a.text}`}
                    disabled={planningBusy}
                    onPress={() => void deleteWithUndo({ remove: async () => { await lessonsService.ignoreAssignment(a.id); if (planning === a.id) setPlanning(null); }, restore: () => lessonsService.restoreAssignment(a.id), message: t("toast.ignored") })}>
                    <X />
                  </Button>
                  {planning === a.id && <PlanHomework assignment={a} subjectId={lesson?.subjectId} onComplete={() => setPlanning(null)} onBusy={setPlanningBusy} />}
                </View>
              );
            })}
          </Rows>
          <View role="group" pointerEvents={planningBusy ? "none" : "auto"}><Pager page={page} totalPages={totalPages} onChange={value => { setPage(value); setPlanning(null); }} /></View>
        </View>)}
    </View>
  );
}

const styles = StyleSheet.create({
  ruledStack: { marginTop: 12, width: "100%", borderTopWidth: 1, borderColor: colors.border, paddingTop: 12, gap: 12 },
  smallDestructive: { color: colors.destructive, ...sizes.sm },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", gap: 6 },
  bordered: { minHeight: 44, minWidth: 56, borderRadius: radius.md, borderWidth: 1, paddingHorizontal: 12, borderColor: colors.border, alignItems: "center", justifyContent: "center", flexShrink: 1 },
  panel: { borderColor: colors.primary, backgroundColor: colors.primary },
  box: { borderColor: colors.border },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  primaryForeground: { color: colors.primaryForeground },
  muted: { color: colors.mutedForeground },
  rowWrap2: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", gap: 8 },
  column: { maxWidth: 256 },
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  panel2: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  rowWrap3: { flexWrap: "wrap", alignItems: "flex-start", paddingVertical: 16, flexDirection: "row", columnGap: 12, rowGap: 8 },
  // `top`, not a margin: Yoga drops it on a wrapping row.
  spaced: { top: 6 },
  grow: { flex: 1 },
  sizedPhone: { minWidth: "65%" },
  small: { fontSize: 14, lineHeight: 19.25 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, marginTop: 4 },
});
