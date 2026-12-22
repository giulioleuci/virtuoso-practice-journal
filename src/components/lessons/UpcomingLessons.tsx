import { useTeacherSchedule } from "./useTeacherSchedule";
import { useMemo } from "react";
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
import { Div, Section, Ul, Li } from "@/ui/html";

const PAGE_SIZE = 5;

/** What is coming: the next lesson of each teacher with its preparation, then the dates after those. */
export function UpcomingLessons({ onAddTeacher, onQuestions }: { onAddTeacher: () => void; onQuestions: (subjectId: number) => void }) {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const { recurrences, subjectMap, empty } = useTeacherSchedule(onAddTeacher);

  const { next, later } = useMemo(() => lessonAgenda(recurrences ?? []), [recurrences]);
  const pager = usePagination(later, PAGE_SIZE);

  if (empty) return empty;
  if (!next.length) return <EmptyState hint={t("lessons.empty")} />;

  const log = (rec: LessonRecurrence, date: string) => navigate(liveLessonPath({ recurrenceId: rec.id, date }));

  return (
    <Div className="space-y-8">
      {next.map(({ rec, date }) => (
        <NextLessonPanel key={`${rec.id}-${date}`} recurrence={rec} date={date} subject={subjectMap.get(rec.subjectId)}
          onLog={() => log(rec, date)} onQuestions={() => onQuestions(rec.subjectId)} />
      ))}

      {later.length > 0 && (
        <Section>
          <SectionHeader title={t("lessons.later")} />
          <Ul className="divide-y divide-border border-t border-border">
            {pager.pageItems.map(({ rec, date }) => {
              const slot = slotForDate(rec, date);
              return (
                <Li key={`${rec.id}-${date}`} className="flex items-center gap-3 py-3 min-[700px]:py-3.5">
                  <SubjectDot subject={subjectMap.get(rec.subjectId)} />
                  <Div className="min-w-0 flex-1 wrap-anywhere">
                    <Div className="wrap-break-word text-sm font-medium">{rec.teacher} · {subjectMap.get(rec.subjectId)?.name ?? "—"}</Div>
                    <Div className="text-xs text-muted-foreground tabular-nums">{date === today() ? t("common.today") : formatDate(date, lang)}{slot ? ` · ${slot.startTime}–${slot.endTime}` : ""}</Div>
                  </Div>
                  <Button size="sm" className="min-h-11" variant={date === today() ? "default" : "outline"} onClick={() => log(rec, date)}><NotebookPen />{t("lessons.log")}</Button>
                </Li>
              );
            })}
          </Ul>
          <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
        </Section>
      )}
    </Div>
  );
}
