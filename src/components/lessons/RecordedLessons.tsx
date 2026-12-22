import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { useMemo } from "react";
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
import { iconBtn } from "./iconBtn";
import { Div, Ul, Li, H3, P, Button, H4, Span } from "@/ui/html";

const PAGE_SIZE = 5;
const label = "text-xs font-medium uppercase tracking-wider text-muted-foreground";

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

  if (lessons === undefined || assignments === undefined || tasks === undefined || subjects === undefined || recurrences === undefined) return <Div className="paper-skeleton h-40 w-full" />;
  if (!lessons.length) return <EmptyState title={t("lessons.noLessonsLogged")} />;

  return (
    <>
      <Ul className="divide-y divide-border border-y border-border">
        {pager.pageItems.map((l) => {
          const subject = subjectMap.get(l.subjectId);
          const teacher = l.snapshot?.teacher ?? teacherOf.get(l.recurrenceId);
          const notes = lessonNotes(l);
          const homework = assignments.filter((a) => a.lessonId === l.id);
          const when = formatDate(l.date, lang);
          return (
            <Li key={l.id} className="py-5">
              <Div className="flex items-start gap-2">
                <Div className="min-w-0 flex-1 wrap-anywhere">
                  <H3 className="font-serif text-2xl font-semibold leading-tight tabular-nums">{when}</H3>
                  <P className="mt-0.5 flex items-center gap-2 text-sm text-muted-foreground"><SubjectDot subject={subject} />{[teacher, subject?.name ?? l.snapshot?.subjectName].filter(Boolean).join(" · ") || "—"}</P>
                </Div>
                <Button onClick={() => navigate(liveLessonPath({ lessonId: l.id }))} className={iconBtn} aria-label={`${t("common.edit")} ${when}`}><Pencil className="h-4 w-4" /></Button>
                <Button onClick={() => l.id && requestRemoval(l.id)} className={`${iconBtn} hover:text-destructive`} aria-label={`${t("common.delete")} ${when}`}><Trash2 className="h-4 w-4" /></Button>
              </Div>

              {notes.length > 0 && (
                <Div className="mt-3">
                  <H4 className={label}>{t("lessonLive.notes")}</H4>
                  <Ul className="mt-1 list-disc space-y-0.5 pl-5 text-sm marker:text-muted-foreground">
                    {notes.map((n) => <Li key={n.id} className="whitespace-pre-wrap wrap-anywhere">{n.text}</Li>)}
                  </Ul>
                </Div>
              )}

              {homework.length > 0 && (
                <Div className="mt-3">
                  <H4 className={label}>{t("homework.addShort")}</H4>
                  <Ul className="mt-1">
                    {homework.map((a) => {
                      const linked = a.taskIds.flatMap((id) => tasks.find((tk) => tk.id === id) ?? []);
                      return (
                        <Li key={a.id} className="flex items-center gap-2 text-sm">
                          {linked.length ? <CheckCircle2 className="h-4 w-4 shrink-0 text-primary" /> : <ClipboardList className="h-4 w-4 shrink-0 text-muted-foreground" />}
                          <Span className="min-w-0 flex-1 py-2 wrap-anywhere">{a.text}</Span>
                          {linked.length ? (
                            <Span className="max-w-[40%] truncate text-xs text-primary">→ {linked.length === 1 ? linked[0].title : t("homework.tasksLinked", { count: linked.length })}</Span>
                          ) : a.ignored ? (
                            <Button onClick={() => act(() => lessonsService.restoreAssignment(a.id), t("toast.restored"))} className="min-h-11 text-xs italic text-muted-foreground hover:text-primary">{t("lessons.ignoredRestore")}</Button>
                          ) : (
                            <>
                              <Button onClick={() => navigate("/tasks/new", { state: { date: today(), prefill: { subjectId: l.subjectId, title: a.text, assignmentId: a.id } } })} className="min-h-11 text-xs font-medium text-primary hover:underline underline-offset-4">{t("lessons.makeTask")}</Button>
                              <Button onClick={() => act(() => lessonsService.ignoreAssignment(a.id), t("toast.ignored"))} className="inline-flex h-11 w-11 items-center justify-center text-muted-foreground hover:text-destructive" aria-label={t("common.ignore")}><X className="h-3.5 w-3.5" /></Button>
                            </>
                          )}
                        </Li>
                      );
                    })}
                  </Ul>
                </Div>
              )}
            </Li>
          );
        })}
      </Ul>
      <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      {confirmation}
    </>
  );
}
