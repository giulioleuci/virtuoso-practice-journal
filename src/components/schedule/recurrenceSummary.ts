import type { Task } from "@/domain/entities/task";
import type { Lang } from "@/domain/entities/common";
import { formatDate } from "@/lib/date";

/** "every 2d · until 30 Jun" for a series; weekday series leave their days to the caller. */
export function summarizeRecurrence(
  rec: NonNullable<Task["recurrence"]>,
  t: (key: string, vars?: Record<string, string | number>) => string,
  lang: Lang,
): string {
  const parts: string[] = rec.kind === "weekdays" ? [] : [t("recurrence.summaryEvery", { count: rec.everyXDays ?? 1 })];
  if (rec.endDate) parts.push(t("recurrence.summaryUntil", { date: formatDate(rec.endDate, lang) }));
  else if (rec.occurrences) parts.push(t("recurrence.summaryOccurrences", { count: rec.occurrences }));
  return parts.join(" · ");
}
