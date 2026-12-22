import { weekdayName } from "@/components/schedule/weekday";
import { cn } from "@/lib/utils";
import { Span } from "@/ui/html";

const WEEK = [1, 2, 3, 4, 5, 6, 0];

/** Seven weekday initials, Monday first: the chosen days are inked, the rest faint. Replaces a comma list of day names. */
export function WeekdayDots({ days, lang }: { days: number[]; lang: string }) {
  const on = new Set(days);
  return (
    <Span role="img" aria-label={WEEK.filter(d => on.has(d)).map(d => weekdayName(d, lang, "long")).join(", ")} className="inline-grid grid-cols-7 gap-0.5 align-middle">
      {WEEK.map(d => (
        <Span key={d} aria-hidden className={cn("grid h-4 w-4 place-items-center rounded-full text-[0.625rem] font-semibold uppercase leading-none", on.has(d) ? "bg-primary/15 text-primary" : "text-muted-foreground/50")}>
          {weekdayName(d, lang, "narrow")}
        </Span>
      ))}
    </Span>
  );
}
