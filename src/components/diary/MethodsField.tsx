import { useMemo } from "react";
import { Check } from "lucide-react";
import type { SegmentMark } from "@/domain/entities/common";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";

type Patch = Pick<SegmentMark, "methods" | "assisted">;
interface Props { options?: string[]; methods?: string[]; assisted?: boolean; showError?: boolean; onChange: (patch: Patch) => void }

/** The subject's methods, then any selected name since removed from its list, which stays visible while selected. */
const useAllMethods = (options: string[], methods: string[]) =>
  useMemo(() => [...options, ...methods.filter((m) => !options.some((o) => o.toLowerCase() === m.toLowerCase()))], [options, methods]);
const patchFor = (next: string[], assisted?: boolean): Patch => ({ methods: next.length ? next : undefined, assisted: next.length ? assisted : undefined });

/** Every method as a toggle chip, in plain view: tap one when you start using it, tap again to drop it. Several can be on at once.
 *  `compact` (practice mode, where height is scarce): small chips on one row that scrolls sideways. */
export function MethodChips({ options = [], methods = [], assisted, compact = false, onChange }: Props & { compact?: boolean }) {
  const { t } = useI18n();
  const all = useAllMethods(options, methods);
  if (!all.length) return null;
  const toggle = (name: string) => onChange(patchFor(methods.includes(name) ? methods.filter((x) => x !== name) : [...methods, name], assisted));
  return (
    <div role="group" aria-label={t("methods.title")} className={compact ? "flex items-center gap-1.5 overflow-x-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden" : "space-y-1.5 pt-2"}>
      <p className={cn("text-xs font-medium", compact && "shrink-0")}>{t("methods.title")}</p>
      <div className={compact ? "contents" : "flex flex-wrap gap-2"}>
        {all.map((name) => {
          const on = methods.includes(name);
          return (
            <button key={name} type="button" aria-pressed={on} onClick={() => toggle(name)}
              className={cn("inline-flex items-center gap-1 rounded-full border font-medium transition-colors",
                compact ? "h-8 shrink-0 whitespace-nowrap px-3 text-xs" : "min-h-11 max-w-full gap-1.5 px-3.5 text-left text-sm max-[699px]:min-h-12",
                on ? "border-primary bg-primary/10 text-foreground" : "border-border bg-card text-muted-foreground hover:bg-secondary/40")}>
              {on && <Check className={cn("shrink-0", compact ? "h-3.5 w-3.5" : "h-4 w-4")} aria-hidden />}<span className={cn(!compact && "min-w-0 break-words")}>{name}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
}

/** Dropdown picker for planning, where the list can be long and nothing is toggled mid-play. */
export function MethodsPicker({ options = [], methods = [], assisted, onChange }: Props) {
  const { t } = useI18n();
  const all = useAllMethods(options, methods).map((value) => ({ value, label: value }));
  return <MultiChipPicker label={t("methods.title")} options={all} value={methods} emptyHint={t("methods.noneDefined")}
    onChange={(next) => onChange(patchFor(next, assisted))} />;
}

/** Whether the logged tempo and confidence were reached with or without the methods: no default, so readiness never grows by distraction. */
export function AssistedChoice({ methods = [], assisted, showError = false, compact = false, onChange }: Props & { compact?: boolean }) {
  const { t } = useI18n();
  if (!methods.length) return null;
  const invalid = showError && assisted === undefined;
  return (
    <div role="group" aria-label={t("methods.playedAs")} aria-invalid={invalid || undefined} className={cn(compact ? "space-y-1" : "space-y-1.5 pt-2")}>
      <div className={cn(compact ? "flex items-center gap-2" : "space-y-1.5")}>
        <p className={cn("text-xs font-medium", compact && "shrink-0")}>{t(compact ? "methods.playedShort" : "methods.playedAs")}</p>
        <div className="flex min-w-0 flex-1 gap-2">
          {([[false, "methods.without"], [true, "methods.with"]] as const).map(([value, label]) => (
            <button key={label} type="button" aria-pressed={assisted === value} onClick={() => onChange({ methods, assisted: value })}
              className={cn("inline-flex min-w-0 flex-1 items-center justify-center gap-1 rounded-full border px-2 font-medium transition-colors", compact ? "h-8 text-xs" : "min-h-12 gap-1.5 px-3 text-sm min-[700px]:min-h-11",
                assisted === value ? "border-primary bg-primary/10 text-foreground" : "border-border bg-card text-muted-foreground hover:bg-secondary/40")}>
              {assisted === value && <Check className="h-3.5 w-3.5 shrink-0" aria-hidden />}<span className="min-w-0 truncate">{t(label)}</span>
            </button>
          ))}
        </div>
      </div>
      {invalid && <p className="text-xs font-medium text-destructive">{t("methods.unanswered")}</p>}
    </div>
  );
}
