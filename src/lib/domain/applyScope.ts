import { addDays, dayKey, parseDayKey } from "@/lib/date";

/** From when an edit to a routine or a recurring series applies. */
export const APPLY_MODES = ["next", "current", "only", "custom"] as const;
export type ApplyMode = (typeof APPLY_MODES)[number];
export interface ApplyScope { mode: ApplyMode; from?: string; to?: string }
/** Inclusive; an open `to` runs to the end of what is scheduled. */
export interface DateRange { from: string; to?: string }

export const DEFAULT_SCOPE: ApplyScope = { mode: "next" };

/** Days an edit made on `day` reaches: the days after it (default), it and the days after, it alone, or a chosen range. */
export function scopeRange(scope: ApplyScope, day: string): DateRange {
  switch (scope.mode) {
    case "next": return { from: dayKey(addDays(parseDayKey(day), 1)) };
    case "current": return { from: day };
    case "only": return { from: day, to: day };
    case "custom": return { from: scope.from || day, to: scope.to || undefined };
  }
}

export const inRange = (date: string, range: DateRange) => date >= range.from && (!range.to || date <= range.to);

/** What is wrong with a custom range, if anything. */
export function scopeProblem(scope: ApplyScope): "missing" | "inverted" | undefined {
  if (scope.mode !== "custom") return undefined;
  if (!scope.from) return "missing";
  return scope.to && scope.to < scope.from ? "inverted" : undefined;
}
