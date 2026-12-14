import { useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { addDays, dayKey, getDefaultWeekStartsOn, parseDayKey, startOfWeek, today as todayKey } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { weekdayName } from "./weekday";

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
    <div role="group" aria-label={t("schedule.monthPreview")}>
      <div className="flex items-center justify-between gap-2">
        <Button type="button" size="icon" variant="ghost" className="h-11 w-11" aria-label={t("schedule.prevMonth")} onClick={() => setOffset(offset - 1)}><ChevronLeft /></Button>
        <p className="text-sm font-medium capitalize" aria-live="polite">{first.toLocaleDateString(lang, { month: "long", year: "numeric" })}</p>
        <Button type="button" size="icon" variant="ghost" className="h-11 w-11" aria-label={t("schedule.nextMonth")} onClick={() => setOffset(offset + 1)}><ChevronRight /></Button>
      </div>
      <div className="grid grid-cols-7 gap-y-1 text-center text-xs">
        {heads.map((d) => <span key={d.getDay()} aria-hidden="true" className="pb-1 text-muted-foreground">{weekdayName(d.getDay(), lang).slice(0, 2)}</span>)}
        {cells.map((d) => {
          const key = dayKey(d), marked = dates.has(key), inMonth = d.getMonth() === first.getMonth();
          return (
            <span key={key} aria-label={marked ? d.toLocaleDateString(lang, { weekday: "long", day: "numeric", month: "long" }) : undefined}
              className={cn("mx-auto grid h-9 w-9 place-items-center rounded-full font-numeric tabular-nums", !inMonth && "opacity-30",
                marked ? "bg-primary text-primary-foreground" : "text-foreground", key === today && !marked && "ring-1 ring-primary")}>
              {d.getDate()}
            </span>
          );
        })}
      </div>
    </div>
  );
}
