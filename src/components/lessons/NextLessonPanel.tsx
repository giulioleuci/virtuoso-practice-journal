import { useMemo, useState } from "react";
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
import { Section, Div, H2, Span, P, Details, Summary, H3, Ul, Li, Button as HtmlButton, Label } from "@/ui/html";

export function NextLessonPanel({ recurrence, date, subject, onLog, onQuestions }: {
  recurrence: LessonRecurrence; date: string; subject?: Subject; onLog: () => void; onQuestions: () => void;
}) {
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
    <Section className="rounded-lg bg-card p-4 shadow-soft sm:p-6" aria-label={`${t("lessons.nextLesson")}: ${recurrence.teacher}`}>
      <Div className="flex items-start gap-3">
        <Div className="min-w-0 flex-1">
          <Div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <H2 className="sr-only">{t("lessons.nextLesson")}</H2>
            <Span className="text-xs text-muted-foreground">{countdown}</Span>
          </Div>
          <P className="mt-1 wrap-break-word font-serif text-[1.75rem] font-semibold leading-tight">{recurrence.teacher}</P>
        </Div>
        <Button onClick={onLog}><NotebookPen />{t("lessons.log")}</Button>
      </Div>
      <P className="mt-1 flex items-start gap-1.5 text-sm text-muted-foreground">
        <CalendarClock className="mt-0.5 h-4 w-4 shrink-0" />
        {subject?.name ?? t("diary.otherSubject")} · {formatDate(date, lang, "weekdayShort")}{slot ? ` · ${slot.startTime}–${slot.endTime}` : ""}
      </P>
      <HomeworkInput recurrence={recurrence} date={date} className="mt-4 flex gap-2 border-t border-border pt-4" />
      <Details className="group mt-4 border-t border-border pt-3" open={open + questions.length > 0 && open + questions.length <= 6}>
        <Summary className="min-h-11 cursor-pointer py-3 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
          {t("lessons.preparationCount", { homework: open, questions: questions.length })}
        </Summary>
        <Div className="mt-3 space-y-5">
          <Div className="space-y-2">
            <H3 className="text-xs font-semibold">{t("homework.addShort")}</H3>
            {open === 0 ? <P className="text-xs text-muted-foreground">{t("lessons.noOpenHomework")}</P> : <Ul className="space-y-1">
              {homework.map(assignment => <Li key={assignment.id} className="flex items-start gap-2 text-sm">
                <Span aria-hidden="true" className="mt-2 h-3 w-3 shrink-0 rounded-sm border border-border" />
                <Span className="min-w-0 flex-1 py-1 wrap-anywhere">{assignment.text}</Span>
                {assignment.taskIds.some(id => tasks?.some(task => task.id === id))
                  ? <Span className="py-1 text-xs text-primary">{t("homework.tasksLinked", { count: assignment.taskIds.filter(id => tasks?.some(task => task.id === id)).length })}</Span>
                  : <Link className="inline-flex min-h-11 items-center text-xs font-medium text-primary hover:underline underline-offset-4" to="/tasks/new" state={{ date: today(), prefill: { subjectId: recurrence.subjectId, title: assignment.text, assignmentId: assignment.id } }}>{t("lessons.makeTask")}</Link>}
                <HtmlButton type="button" className="inline-flex h-11 w-11 shrink-0 items-center justify-center text-muted-foreground hover:text-destructive" aria-label={`${t("common.ignore")}: ${assignment.text}`} onClick={() => void deleteWithUndo({ remove: () => lessonsService.ignoreAssignment(assignment.id), restore: () => lessonsService.restoreAssignment(assignment.id), message: t("toast.ignored") })}><X className="h-3.5 w-3.5" /></HtmlButton>
              </Li>)}
            </Ul>}
          </Div>
          <Div className="space-y-2">
            <H3 className="text-xs font-semibold">{t("lessons.questionsShort")}</H3>
            {!questions.length ? <P className="text-xs text-muted-foreground">{t("recap.noOpenQuestions")}</P> : <Ul className="space-y-1">{questions.map(question => <Li key={question.id}><Label className="flex min-h-11 items-start gap-3 py-2 text-sm"><Checkbox className="mt-0.5" checked={false} disabled={resolvingIds.includes(question.id)} onCheckedChange={() => resolve(question.id)} aria-label={t("lessons.resolveQuestion", { question: question.question })} /><Span className="wrap-break-word">{question.question}</Span></Label></Li>)}</Ul>}
            <Button variant="ghost" size="sm" className="min-h-11" onClick={onQuestions}><MessageCircleQuestion />{t("lessons.questionsShort")}</Button>
          </Div>
        </Div>
      </Details>
    </Section>
  );
}
