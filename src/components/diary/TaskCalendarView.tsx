import { useMemo, useState } from "react";
import { Check, ChevronLeft, ChevronRight, Plus } from "@/ui/icons";
import { Link, useNavigate } from "@/ui/router";
import { cn } from "@/lib/utils";
import { subjectColorCss } from "@/lib/subjectColors";
import type { Subject } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import { formatDate, monthGrid, monthStart, parseDayKey, shiftDay, today as todayKey } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { useTasksInRange } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { Div, H2, Span, Button as HtmlButton, Strong, Section, H3, P, Ul, Li } from "@/ui/html";

interface Props {
  subjects: Subject[];
}

/** Month grid with the selected day's tasks listed underneath. */
export function TaskCalendarView({ subjects }: Props) {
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
    <Div>
      <Div className="mb-3 flex items-center justify-between gap-3">
        <H2 className="font-serif text-[1.75rem] font-semibold capitalize leading-tight">{monthLabel}</H2>
        <Div className="flex items-center gap-1">
          <Button size="icon" variant="outline" className="h-11 w-11" onClick={() => step(-1)} aria-label={t("calendar.prevMonth")}>
            <ChevronLeft />
          </Button>
          <Button size="sm" variant="outline" onClick={goToday}>{t("common.today")}</Button>
          <Button size="icon" variant="outline" className="h-11 w-11" onClick={() => step(1)} aria-label={t("calendar.nextMonth")}>
            <ChevronRight />
          </Button>
        </Div>
      </Div>

      <Div className="grid grid-cols-7 border-l border-t border-border text-xs">
        {dayHeaders.map((d, i) => (
          <Span key={i} className="border-b border-r border-border bg-card px-2 py-1.5 font-medium capitalize text-muted-foreground">{d}</Span>
        ))}
        {gridCells.map((dateStr, idx) => {
          if (!dateStr) return <Div key={idx} className="min-h-[52px] border-b border-r border-border min-[700px]:min-h-[96px]" />;
          const list = tasksByDate.get(dateStr) ?? [];
          const isSelected = dateStr === selectedDate;
          const allDone = list.length > 0 && list.every(task => task.done);
          return (
            <HtmlButton
              key={dateStr}
              type="button"
              onClick={() => setSelectedDate(dateStr)}
              aria-pressed={isSelected}
              aria-label={`${formatDate(dateStr, lang, "long")}: ${t("calendar.tasksOnDay", { count: list.length })}${allDone ? ", " + t("common.done") : ""}`}
              className={cn(
                "flex min-h-[52px] flex-col items-stretch gap-0.5 border-b border-r border-border p-1.5 text-left transition-colors min-[700px]:min-h-[96px]",
                isSelected ? "bg-primary/10" : "hover:bg-secondary/40",
              )}
            >
              <Strong className={cn("font-numeric text-sm font-medium", dateStr === today && "text-primary")}>{parseInt(dateStr.slice(-2))}</Strong>
              <Span className="hidden min-w-0 flex-col gap-0.5 min-[700px]:flex">
                {list.slice(0, 2).map((task) => (
                  <Span key={task.id} className={cn("flex items-center gap-1 truncate px-1 text-[0.6875rem] leading-5", task.done ? "text-muted-foreground line-through" : "text-foreground")}>
                    <Span className="h-1.5 w-1.5 shrink-0 rounded-full" style={{ backgroundColor: subjectColorCss(subjectOf(task)?.color, subjectOf(task)?.type, subjectOf(task)?.customColor) }} />
                    <Span className="truncate">{task.title}</Span>
                  </Span>
                ))}
                {list.length > 2 && <Span className="px-1 text-[0.6875rem] text-muted-foreground">{t("calendar.moreN", { count: list.length - 2 })}</Span>}
              </Span>
              {list.length > 0 && <Span aria-hidden className="mt-auto flex items-center gap-1 font-numeric text-xs text-muted-foreground min-[700px]:hidden">
                {allDone && <Check className="size-3 text-success" />}{list.length}
              </Span>}
            </HtmlButton>
          );
        })}
      </Div>

      <Section className="mt-6">
        <Div className="mb-1 flex items-center justify-between gap-3">
          <H3 className="font-serif text-xl font-semibold capitalize">{formatDate(selectedDate, lang, "long")}</H3>
          <Button size="sm" onClick={() => navigate("/tasks/new", { state: { date: selectedDate } })}>
            <Plus />{t("calendar.addTask")}
          </Button>
        </Div>
        {selectedTasks.length === 0 ? (
          <P className="border-t border-border py-6 text-center text-sm italic text-muted-foreground">{t("tasks.noTasksOnDay")}</P>
        ) : (
          <Ul className="divide-y divide-border border-t border-border">
            {selectedTasks.map((task) => (
              <Li key={task.id} className="flex items-center gap-3 py-3">
                <Span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ backgroundColor: subjectColorCss(subjectOf(task)?.color, subjectOf(task)?.type, subjectOf(task)?.customColor) }} title={subjectOf(task)?.name} role="img" aria-label={subjectOf(task)?.name} />
                <Link to={`/tasks/edit/${task.id}`} className={cn("min-w-0 flex-1 line-clamp-2 wrap-break-word text-sm font-medium hover:underline underline-offset-4", task.done && "text-muted-foreground line-through")}>
                  {task.title}
                </Link>
              </Li>
            ))}
          </Ul>
        )}
      </Section>
    </Div>
  );
}
