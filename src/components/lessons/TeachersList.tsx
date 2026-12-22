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
import { iconBtn } from "./iconBtn";
import { Ul, Li, Div, Button } from "@/ui/html";

const PAGE_SIZE = 5;
const linkBtn = "inline-flex min-h-11 items-center gap-1.5 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4";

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
      <Ul className="divide-y divide-border border-y border-border">
        {pager.pageItems.map((r) => {
          const subject = subjectMap.get(r.subjectId);
          return (
            <Li key={r.id} className="py-4">
              <Div className="flex items-start gap-2">
                <Div className="min-w-0 flex-1 wrap-anywhere">
                  <Div className="wrap-break-word font-serif text-2xl font-semibold leading-tight">{r.teacher}</Div>
                  <Div className="mt-0.5 flex items-center gap-2 text-sm text-muted-foreground"><SubjectDot subject={subject} />{subject?.name ?? "—"}</Div>
                </Div>
                <Button onClick={() => onEdit(r)} aria-label={`${t("common.edit")} ${r.teacher}`} className={iconBtn}><Pencil className="h-[18px] w-[18px]" /></Button>
                <Button onClick={() => r.id && requestRemoval(r.id)} aria-label={`${t("common.delete")} ${r.teacher}`} className={`${iconBtn} hover:text-destructive`}><Trash2 className="h-[18px] w-[18px]" /></Button>
              </Div>
              <Ul className="mt-1.5 space-y-0.5 text-xs text-muted-foreground">
                {(r.schedules ?? []).map((slot, i) => (
                  <Li key={i} className="flex items-center gap-1.5 tabular-nums">
                    <CalendarClock className="h-3.5 w-3.5" />
                    {t(`weekday.${slot.dayOfWeek}`)} · {slot.startTime}–{slot.endTime} · {t(`teacher.freq.${slot.frequency}`)}
                  </Li>
                ))}
              </Ul>
              <Div className="mt-2">
                <Button onClick={() => navigate(liveLessonPath({ recurrenceId: r.id, date: today() }))} className={linkBtn}><NotebookPen className="h-4 w-4" />{t("lessons.log")}</Button>
              </Div>
              <LessonExtraActions subjectId={r.subjectId} />
            </Li>
          );
        })}
      </Ul>
      <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      {confirmation}
    </>
  );
}
