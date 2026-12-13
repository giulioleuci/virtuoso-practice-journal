import { CircleDashed, CircleDotDashed, CircleSlash } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { skipLevel, type SkipAlert, type SkipLevels } from "@/domain/logic/skipAlert";

const TONE = ["", "text-info", "text-warning", "text-destructive"];

/** Margin note on today's card: earlier occurrences went unexecuted (whole, or only some subtasks). Icon = kind, pips = severity. */
export function SkipBadge({ alert, levels }: { alert: SkipAlert; levels?: SkipLevels }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  if (!level) return null;
  const kind = alert.partial === 0 ? "diary.skipFull" : alert.partial === alert.count ? "diary.skipPartial" : "diary.skipMixed";
  const Icon = kind === "diary.skipFull" ? CircleSlash : kind === "diary.skipPartial" ? CircleDashed : CircleDotDashed;
  return (
    <span data-skip-level={level} className={cn("inline-flex w-fit items-center gap-1.5 py-0.5 text-xs font-medium tabular-nums", TONE[level])}>
      <Icon className="h-3.5 w-3.5 shrink-0" aria-hidden />
      <span aria-hidden className="inline-flex gap-0.5">
        {[1, 2, 3].map((n) => <i key={n} className={cn("h-1.5 w-1.5 rounded-full bg-current", n > level && "opacity-25")} />)}
      </span>
      {t(kind, { count: alert.count, partial: alert.partial })}
    </span>
  );
}
