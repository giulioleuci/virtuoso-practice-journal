import { getDefaultWeekStartsOn } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { weekdayName } from "./weekday";
import { Div, Button } from "@/ui/html";

/** Seven toggles, week start by language (0 = Sunday). Shared by the repeat sheet and the routine's "when" sheet. */
export function WeekdayPicker({ days, onToggle, label }: {
  days: readonly number[];
  onToggle: (day: number, on: boolean) => void;
  label: string;
}) {
  const { lang } = useI18n();
  const order = getDefaultWeekStartsOn(lang) === 1 ? [1, 2, 3, 4, 5, 6, 0] : [0, 1, 2, 3, 4, 5, 6];
  return (
    <Div role="group" aria-label={label} className="grid grid-cols-7 gap-1">
      {order.map((day) => {
        const on = days.includes(day);
        return (
          <Button key={day} type="button" aria-pressed={on} aria-label={weekdayName(day, lang, "long")} onClick={() => onToggle(day, !on)}
            className={cn("min-h-12 min-w-0 rounded-md border px-0.5 text-xs font-medium transition-colors focus-visible:outline-none focus-visible:ring-[3px] focus-visible:ring-ring",
              on ? "border-primary bg-primary text-primary-foreground" : "border-input bg-background text-muted-foreground hover:bg-secondary/40")}>
            {weekdayName(day, lang)}
          </Button>
        );
      })}
    </Div>
  );
}
