import { useMemo } from "react";
import { ChevronLeft, ChevronRight } from "@/ui/icons";
import { LANG_LOCALE, addDays, dayKey, getDefaultWeekStartsOn, parseDayKey, startOfWeek } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { useTasksInRange } from "@/presentation/hooks/useEntities";
import { cn } from "@/lib/utils";
import { Div, Button, Span, Strong } from "@/ui/html";

/** The week of the selected date, full width; a dot marks days that already have tasks. */
export function WeekStrip({ date, onSelect }: {
  date: string;
  onSelect: (date: string) => void;
}) {
  const { t, lang } = useI18n();
  const days = useMemo(() => {
    const start = startOfWeek(parseDayKey(date), getDefaultWeekStartsOn(lang));
    const locale = LANG_LOCALE[lang];
    return Array.from({ length: 7 }, (_, i) => {
      const d = dayKey(addDays(start, i)), dt = parseDayKey(d);
      return { d, num: dt.getDate(), short: dt.toLocaleDateString(locale, { weekday: "short" }), long: dt.toLocaleDateString(locale, { weekday: "long", day: "numeric", month: "long" }) };
    });
  }, [date, lang]);
  const tasks = useTasksInRange(days[0].d, days[6].d);
  const withTasks = useMemo(() => new Set((tasks ?? []).map((task) => task.date)), [tasks]);
  const shift = (n: number) => onSelect(dayKey(addDays(parseDayKey(date), n)));

  return (
    <Div className="flex w-full items-center" role="group" aria-label={t("week.label")}>
      <Button type="button" onClick={() => shift(-7)} aria-label={t("week.prev")} className="relative grid h-12 w-8 shrink-0 place-items-center rounded-lg text-muted-foreground before:absolute before:-left-3 before:right-0 before:inset-y-0 before:content-[''] hover:bg-secondary/40">
        <ChevronLeft className="h-4 w-4" />
      </Button>
      <Div className="grid min-w-0 flex-1 grid-cols-7 gap-1">
        {days.map(({ d, num, short, long }) => {
          const active = d === date;
          return (
            <Button
              key={d}
              type="button"
              onClick={() => onSelect(d)}
              aria-current={active ? "date" : undefined}
              aria-label={`${long}${withTasks.has(d) ? `, ${t("week.hasTasks")}` : ""}`}
              className={cn(
                "min-h-12 min-w-0 rounded-lg py-1 text-center text-xs transition-colors",
                active ? "bg-primary text-primary-foreground" : "text-muted-foreground hover:bg-secondary/40",
              )}
            >
              <Span className="block capitalize">{short}</Span>
              <Strong className={cn("block font-numeric text-base font-medium leading-tight", !active && "text-foreground")}>{num}</Strong>
              <Span className={cn("mx-auto mt-0.5 block h-1 w-1 rounded-full", active ? "bg-primary-foreground" : "bg-primary", !withTasks.has(d) && "invisible")} />
            </Button>
          );
        })}
      </Div>
      <Button type="button" onClick={() => shift(7)} aria-label={t("week.next")} className="relative grid h-12 w-8 shrink-0 place-items-center rounded-lg text-muted-foreground before:absolute before:-right-3 before:left-0 before:inset-y-0 before:content-[''] hover:bg-secondary/40">
        <ChevronRight className="h-4 w-4" />
      </Button>
    </Div>
  );
}
