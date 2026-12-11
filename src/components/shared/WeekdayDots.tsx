import { cn } from "@/lib/utils";

const WEEK = [1, 2, 3, 4, 5, 6, 0];
const dayName = (d: number, lang: string, weekday: "narrow" | "long") =>
  new Date(Date.UTC(2024, 0, 7 + d)).toLocaleDateString(lang, { weekday, timeZone: "UTC" });

/** Seven weekday initials, Monday first: the chosen days are inked, the rest faint. Replaces a comma list of day names. */
export function WeekdayDots({ days, lang }: { days: number[]; lang: string }) {
  const on = new Set(days);
  return (
    <span role="img" aria-label={WEEK.filter(d => on.has(d)).map(d => dayName(d, lang, "long")).join(", ")} className="inline-grid grid-cols-7 gap-0.5 align-middle">
      {WEEK.map(d => (
        <span key={d} aria-hidden className={cn("grid h-4 w-4 place-items-center rounded-full text-[0.625rem] font-semibold uppercase leading-none", on.has(d) ? "bg-primary/15 text-primary" : "text-muted-foreground/50")}>
          {dayName(d, lang, "narrow")}
        </span>
      ))}
    </span>
  );
}
