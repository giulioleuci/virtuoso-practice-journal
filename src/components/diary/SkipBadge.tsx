import { CircleDashed, CircleDotDashed, CircleSlash, History } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { diarySections, skipLevel, type SectionSkip, type SkipAlert, type SkipLevels, type SkipRun } from "@/domain/logic/skipAlert";

const TONE = ["", "text-info", "text-warning", "text-destructive"];
const kindOf = (run: SkipRun) => run.partial === 0 ? "Full" : run.partial === run.count ? "Partial" : "Mixed";

/**
 * Margin note on today's card: earlier occurrences went unexecuted (whole, or only some subtasks).
 * A run right before today gets the loud badge (icon = kind, pips = severity); otherwise skips within the look-back window
 * get a quiet grey italic line, so a past slip never reads like a current one.
 */
export function SkipBadge({ alert, levels, section, label }: { alert: SkipAlert; levels?: SkipLevels; section?: boolean; label?: string }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  const name = label ?? (alert as SectionSkip).label ?? t("diary.skipSectionFallback");
  if (level) {
    const kind = section ? "Full" : kindOf(alert);
    const Icon = kind === "Full" ? CircleSlash : kind === "Partial" ? CircleDashed : CircleDotDashed;
    return (
      <span data-skip-level={level} className={cn("inline-flex w-fit items-center gap-1.5 py-0.5 text-xs font-medium tabular-nums", TONE[level])}>
        <Icon className="h-3.5 w-3.5 shrink-0" aria-hidden />
        <span aria-hidden className="inline-flex gap-0.5">
          {[1, 2, 3].map((n) => <i key={n} className={cn("h-1.5 w-1.5 rounded-full bg-current", n > level && "opacity-25")} />)}
        </span>
        {section ? t("diary.skipSection", { count: alert.count, label: name }) : t(`diary.skip${kind}`, { count: alert.count, partial: alert.partial })}
      </span>
    );
  }
  const { recent } = alert;
  if (!recent) return null;
  return (
    <span data-skip-recent title={t("diary.skipRecentHint", { count: recent.count, days: alert.days })} className="inline-flex w-fit items-center gap-1 text-xs italic text-muted-foreground">
      <History className="h-3 w-3 shrink-0" aria-hidden />
      {section ? t("diary.skipSectionRecent", { count: recent.count, label: name }) : t(`diary.skipRecent${kindOf(recent)}`, { count: recent.count, partial: recent.partial })}
    </span>
  );
}

/** Icon-only cue for a subtask chip: loud and level-coloured for a run, quiet grey for skips further back. */
export function SkipMark({ alert, levels, label }: { alert: SkipAlert; levels?: SkipLevels; label?: string }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  const name = label ?? (alert as SectionSkip).label ?? t("diary.skipSectionFallback");
  if (level) return <CircleSlash data-skip-level={level} className={cn("h-3 w-3 shrink-0", TONE[level])} aria-label={t("diary.skipSection", { count: alert.count, label: name })} role="img" />;
  if (!alert.recent) return null;
  return <History data-skip-recent className="h-3 w-3 shrink-0 text-muted-foreground" aria-label={t("diary.skipSectionRecent", { count: alert.recent.count, label: name })} role="img" />;
}

/** Quiet note on a section left out of earlier occurrences that today's task no longer plans: never coloured like a current slip. */
function SkipElsewhere({ alert }: { alert: SectionSkip }) {
  const { t } = useI18n();
  const label = alert.label ?? t("diary.skipSectionFallback");
  const run = alert.count > 0;
  return (
    <span data-skip-elsewhere className="inline-flex w-fit items-center gap-1 text-xs italic text-muted-foreground">
      <History className="h-3 w-3 shrink-0" aria-hidden />
      {run ? t("diary.skipOff", { count: alert.count, label }) : t("diary.skipOffRecent", { count: alert.recent?.count ?? 1, label })}
    </span>
  );
}

/**
 * Diary notes for a task: its own notice first (whole or partial skips of the task), then, apart, the worst section left out
 * that is still planned today (loud, levelled) and the worst one left out that is not planned today (quiet).
 */
export function SkipNotes({ alert, levels }: { alert: SkipAlert; levels?: SkipLevels }) {
  const { today, elsewhere } = diarySections(alert);
  return (
    <>
      <SkipBadge alert={alert} levels={levels} />
      {today && <SkipBadge alert={today} levels={levels} section />}
      {elsewhere && <SkipElsewhere alert={elsewhere} />}
    </>
  );
}
