import { CircleDashed, CircleDotDashed, CircleSlash, History } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { skipLevel, type SkipAlert, type SkipLevels, type SkipRun } from "@/domain/logic/skipAlert";

const TONE = ["", "text-info", "text-warning", "text-destructive"];
const kindOf = (run: SkipRun) => run.partial === 0 ? "Full" : run.partial === run.count ? "Partial" : "Mixed";

/**
 * Margin note on today's card: earlier occurrences went unexecuted (whole, or only some subtasks).
 * A run right before today gets the loud badge (icon = kind, pips = severity); otherwise skips within the look-back window
 * get a quiet grey italic line, so a past slip never reads like a current one.
 */
export function SkipBadge({ alert, levels }: { alert: SkipAlert; levels?: SkipLevels }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  if (level) {
    const kind = kindOf(alert);
    const Icon = kind === "Full" ? CircleSlash : kind === "Partial" ? CircleDashed : CircleDotDashed;
    return (
      <span data-skip-level={level} className={cn("inline-flex w-fit items-center gap-1.5 py-0.5 text-xs font-medium tabular-nums", TONE[level])}>
        <Icon className="h-3.5 w-3.5 shrink-0" aria-hidden />
        <span aria-hidden className="inline-flex gap-0.5">
          {[1, 2, 3].map((n) => <i key={n} className={cn("h-1.5 w-1.5 rounded-full bg-current", n > level && "opacity-25")} />)}
        </span>
        {t(`diary.skip${kind}`, { count: alert.count, partial: alert.partial })}
      </span>
    );
  }
  const { recent } = alert;
  if (!recent) return null;
  return (
    <span data-skip-recent title={t("diary.skipRecentHint", { count: recent.count, days: alert.days })} className="inline-flex w-fit items-center gap-1 text-xs italic text-muted-foreground">
      <History className="h-3 w-3 shrink-0" aria-hidden />
      {t(`diary.skipRecent${kindOf(recent)}`, { count: recent.count, partial: recent.partial })}
    </span>
  );
}
