import { CalendarOff, CircleDashed, CircleDotDashed, CircleSlash, History } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { skipLevel, type SkipAlert, type SkipLevels, type SkipRun } from "@/domain/logic/skipAlert";
import { Span, Em } from "@/ui/html";

const TONE = ["", "text-info", "text-warning", "text-destructive"];
const PIP = ["", "bg-info", "bg-warning", "bg-destructive"];
const kindOf = (run: SkipRun) => run.partial === 0 ? "Full" : run.partial === run.count ? "Partial" : "Mixed";

/**
 * Margin note on today's card: earlier occurrences went unexecuted (whole, or only some subtasks).
 * A run right before today gets the loud badge (icon = kind, pips = severity); otherwise skips within the look-back window
 * get a quiet grey italic line, so a past slip never reads like a current one.
 */
export function SkipBadge({ alert, levels, section, label }: { alert: SkipAlert; levels?: SkipLevels; section?: boolean; label?: string }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  const name = label ?? t("diary.skipSectionFallback");
  if (alert.unplanned) {
    // Only subtasks today's task no longer plans were left out: say so, in the quiet style, never as a current slip.
    const run = alert.count > 0, count = run ? alert.count : alert.recent?.count;
    if (!count) return null;
    return (
      <Span data-skip-unplanned className="inline-flex w-fit items-center gap-1 text-xs italic text-muted-foreground">
        <CalendarOff className="h-3 w-3 shrink-0" aria-hidden />
        {t(run ? "diary.skipOff" : "diary.skipOffRecent", { count })}
      </Span>
    );
  }
  if (level) {
    const kind = section ? "Full" : kindOf(alert);
    const Icon = kind === "Full" ? CircleSlash : kind === "Partial" ? CircleDashed : CircleDotDashed;
    return (
      <Span data-skip-level={level} className={cn("inline-flex w-fit items-center gap-1.5 py-0.5 text-xs font-medium tabular-nums", TONE[level])}>
        <Icon className="h-3.5 w-3.5 shrink-0" aria-hidden />
        <Span aria-hidden className="inline-flex gap-0.5">
          {[1, 2, 3].map((n) => <Em key={n} className={cn("h-1.5 w-1.5 rounded-full", PIP[level], n > level && "opacity-25")} />)}
        </Span>
        {section ? t("diary.skipSection", { count: alert.count, label: name }) : t(`diary.skip${kind}`, { count: alert.count, partial: alert.partial })}
      </Span>
    );
  }
  const { recent } = alert;
  if (!recent) return null;
  return (
    <Span data-skip-recent title={t("diary.skipRecentHint", { count: recent.count, days: alert.days })} className="inline-flex w-fit items-center gap-1 text-xs italic text-muted-foreground">
      <History className="h-3 w-3 shrink-0" aria-hidden />
      {section ? t("diary.skipSectionRecent", { count: recent.count, label: name }) : t(`diary.skipRecent${kindOf(recent)}`, { count: recent.count, partial: recent.partial })}
    </Span>
  );
}

/** Icon-only cue for a subtask chip: loud and level-coloured for a run, quiet grey for skips further back. */
export function SkipMark({ alert, levels, label }: { alert: SkipAlert; levels?: SkipLevels; label?: string }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  const name = label ?? t("diary.skipSectionFallback");
  if (level) return <CircleSlash data-skip-level={level} className={cn("h-3 w-3 shrink-0", TONE[level])} aria-label={t("diary.skipSection", { count: alert.count, label: name })} role="img" />;
  if (!alert.recent) return null;
  return <History data-skip-recent className="h-3 w-3 shrink-0 text-muted-foreground" aria-label={t("diary.skipSectionRecent", { count: alert.recent.count, label: name })} role="img" />;
}
