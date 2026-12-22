import { useMemo } from "react";
import { Check, ChevronRight, Plus } from "@/ui/icons";
import type { SegmentMark } from "@/domain/entities/common";
import { usePagination } from "@/hooks/usePagination";
import { Pager } from "@/components/shared/Pager";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { ScrollList } from "@/components/shared/ScrollList";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { Details, Summary, Span, Fieldset, Legend, Label, Div, P, Button } from "@/ui/html";
import { Input } from "@/ui/input";

type Patch = Pick<SegmentMark, "methods" | "assisted">;
interface Props { options?: string[]; methods?: string[]; assisted?: boolean; showError?: boolean; onChange: (patch: Patch) => void }

/** The subject's methods, then any selected name since removed from its list, which stays visible while selected. */
const useAllMethods = (options: string[], methods: string[]) =>
  useMemo(() => [...options, ...methods.filter((m) => !options.some((o) => o.toLowerCase() === m.toLowerCase()))], [options, methods]);
const patchFor = (next: string[], assisted?: boolean): Patch => ({ methods: next.length ? next : undefined, assisted: next.length ? assisted : undefined });

/** Every method as a toggle: tap one when you start using it, tap again to drop it. Several can be on at once.
 *  `compact` (practice mode, where height is scarce): one row that scrolls sideways with only the `planned` methods and those picked, ending in a button that picks more from `options`.
 *  Otherwise (session log): a collapsed accordion headed by the count in use, with checkboxes five to a page. */
export function MethodChips({ options = [], methods = [], assisted, compact = false, planned = [], onChange }: Props & { compact?: boolean; planned?: string[] }) {
  const { t } = useI18n();
  const all = useAllMethods(options, methods);
  const pager = usePagination(all, 5);
  const more = options.filter((name) => !planned.includes(name));
  const shown = compact ? [...planned, ...methods.filter((name) => !planned.includes(name))] : all;
  if (compact ? !shown.length && !more.length : !all.length) return null;
  const toggle = (name: string) => onChange(patchFor(methods.includes(name) ? methods.filter((x) => x !== name) : [...methods, name], assisted));
  if (!compact) return (
    <Details className="group/methods min-w-0 border-t border-border">
      <Summary className="flex min-h-12 cursor-pointer list-none items-center justify-between gap-2 text-sm font-medium [&::-webkit-details-marker]:hidden">
        <Span>{t("methods.title")}{methods.length > 0 && <Span className="ml-2 font-numeric text-muted-foreground">{methods.length}</Span>}</Span>
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground group-open/methods:rotate-90" aria-hidden />
      </Summary>
      <Fieldset className="min-w-0">
        <Legend className="sr-only">{t("methods.title")}</Legend>
        {pager.pageItems.map((name) => (
          <Label key={name} className="flex min-h-12 cursor-pointer items-center gap-3 border-b border-border py-2 text-sm wrap-anywhere">
            <Input type="checkbox" className="h-5 w-5 shrink-0 accent-primary" checked={methods.includes(name)} onChange={() => toggle(name)} />
            {name}
          </Label>
        ))}
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} className="pt-1" />
      </Fieldset>
    </Details>
  );
  return (
    <Div role="group" aria-label={t("methods.title")} className="-my-1.5 flex items-center gap-1.5 overflow-x-auto py-1.5 scrollbar-none [&::-webkit-scrollbar]:hidden">
      <P className="shrink-0 text-xs font-medium">{t("methods.title")}</P>
      {shown.map((name) => {
        const on = methods.includes(name);
        return (
          <Button key={name} type="button" aria-pressed={on} onClick={() => toggle(name)}
            className={cn("tap-44 inline-flex h-8 shrink-0 items-center gap-1 whitespace-nowrap rounded-full border px-3 text-xs font-medium transition-colors",
              on ? "border-primary bg-primary/10 text-foreground" : "border-border bg-card text-muted-foreground hover:bg-secondary/40")}>
            {on && <Check className="h-3.5 w-3.5 shrink-0" aria-hidden />}<Span>{name}</Span>
          </Button>
        );
      })}
      {!!more.length && (
        <Popover modal>
          <PopoverTrigger asChild>
            <Button type="button" className="tap-44 inline-flex h-8 shrink-0 items-center gap-1 whitespace-nowrap rounded-full border border-dashed border-border px-3 text-xs font-medium text-muted-foreground hover:bg-secondary/40">
              <Plus className="h-3.5 w-3.5" aria-hidden />{t("methods.add")}
            </Button>
          </PopoverTrigger>
          <PopoverContent align="end" aria-label={t("methods.title")} className="w-[min(24rem,calc(100vw-2rem))] p-1">
            <ScrollList>
              {more.map((name) => (
                <Label key={name} className="flex min-h-12 cursor-pointer items-center gap-3 px-2 py-2 text-sm wrap-anywhere">
                  <Input type="checkbox" className="h-5 w-5 shrink-0 accent-primary" checked={methods.includes(name)} onChange={() => toggle(name)} />
                  {name}
                </Label>
              ))}
            </ScrollList>
          </PopoverContent>
        </Popover>
      )}
    </Div>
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
    <Div role="group" aria-label={t("methods.playedAs")} aria-invalid={invalid || undefined} className={cn(compact ? "space-y-1" : "space-y-1.5 pt-2")}>
      <Div className={cn(compact ? "flex items-center gap-2" : "space-y-1.5")}>
        <P className={cn("text-xs font-medium", compact && "shrink-0")}>{t(compact ? "methods.playedShort" : "methods.playedAs")}</P>
        <Div className="flex min-w-0 flex-1 gap-2">
          {([[false, "methods.without"], [true, "methods.with"]] as const).map(([value, label]) => (
            <Button key={label} type="button" aria-pressed={assisted === value} onClick={() => onChange({ methods, assisted: value })}
              className={cn("tap-44 inline-flex min-w-0 flex-1 items-center justify-center gap-1 rounded-full border px-2 font-medium transition-colors", compact ? "h-8 text-xs" : "min-h-12 gap-1.5 px-3 text-sm min-[700px]:min-h-11",
                assisted === value ? "border-primary bg-primary/10 text-foreground" : "border-border bg-card text-muted-foreground hover:bg-secondary/40")}>
              {assisted === value && <Check className="h-3.5 w-3.5 shrink-0" aria-hidden />}<Span className="min-w-0 truncate">{t(label)}</Span>
            </Button>
          ))}
        </Div>
      </Div>
      {invalid && <P className="text-xs font-medium text-destructive">{t("methods.unanswered")}</P>}
    </Div>
  );
}
