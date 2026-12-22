import { useState } from "react";
import { ChevronLeft, ChevronRight } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { addDays, dayKey, getDefaultWeekStartsOn, parseDayKey, startOfWeek, today as todayKey } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { weekdayName } from "./weekday";
import { Div, P, Span } from "@/ui/html";

/** One month with the days that get an activity marked; previous and next month are plain buttons. */
export function MonthPreview({ dates, anchor }: { dates: ReadonlySet<string>; anchor: string }) {
  const { t, lang } = useI18n();
  const [offset, setOffset] = useState(0);
  const base = parseDayKey(anchor);
  const first = new Date(base.getFullYear(), base.getMonth() + offset, 1);
  const weekStart = getDefaultWeekStartsOn(lang);
  const cells: Date[] = [];
  for (let day = startOfWeek(first, weekStart); cells.length < 42; day = addDays(day, 1)) {
    if (cells.length % 7 === 0 && day.getMonth() !== first.getMonth() && day > first) break;
    cells.push(day);
  }
  const today = todayKey();
  const heads = cells.slice(0, 7);
  return (
    <Div role="group" aria-label={t("schedule.monthPreview")}>
      <Div className="flex items-center justify-between gap-2">
        <Button type="button" size="icon" variant="ghost" className="h-11 w-11" aria-label={t("schedule.prevMonth")} onClick={() => setOffset(offset - 1)}><ChevronLeft /></Button>
        <P className="text-sm font-medium capitalize" aria-live="polite">{first.toLocaleDateString(lang, { month: "long", year: "numeric" })}</P>
        <Button type="button" size="icon" variant="ghost" className="h-11 w-11" aria-label={t("schedule.nextMonth")} onClick={() => setOffset(offset + 1)}><ChevronRight /></Button>
      </Div>
      <Div className="grid grid-cols-7 gap-y-1 text-center text-xs">
        {heads.map((d) => <Span key={d.getDay()} aria-hidden="true" className="pb-1 text-muted-foreground">{weekdayName(d.getDay(), lang).slice(0, 2)}</Span>)}
        {cells.map((d) => {
          const key = dayKey(d), marked = dates.has(key), inMonth = d.getMonth() === first.getMonth();
          return (
            <Span key={key} aria-label={marked ? d.toLocaleDateString(lang, { weekday: "long", day: "numeric", month: "long" }) : undefined}
              className={cn("mx-auto grid h-9 w-9 place-items-center rounded-full font-numeric tabular-nums", !inMonth && "opacity-30",
                marked ? "bg-primary text-primary-foreground" : "text-foreground", key === today && !marked && "ring-1 ring-primary")}>
              {d.getDate()}
            </Span>
          );
        })}
      </Div>
    </Div>
  );
}
