import { useId, useRef, useState, type ReactNode } from "react";
import type { TextInput } from "react-native";
import type { ComponentRef } from "react";
import { ArrowUpDown, RotateCcw, Search, SlidersHorizontal, X } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { useI18n } from "@/lib/i18n";
import { Div, Span, P, Label } from "@/ui/html";

export interface ActiveFilter {
  key: string;
  label: string;
  onRemove: () => void;
}

interface SearchProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
}

/** A controlled toolbar: pages own their criteria and filtering logic. */
export function FilterPanel({ children, sorting, lead, search, filters = [], onReset, resultCount }: {
  children?: ReactNode;
  lead?: ReactNode;
  sorting?: ReactNode;
  search?: SearchProps;
  filters?: ActiveFilter[];
  onReset?: () => void;
  resultCount?: number;
}) {
  const { t } = useI18n();
  const [open, setOpen] = useState<"filters" | "sort" | null>(null);
  const hasCriteria = filters.length > 0 || !!search?.value;
  return (
    <Div className={`min-w-0 space-y-2 ${lead ? "mb-2" : search ? "my-4" : "my-2"}`}>
      <Div className={`flex items-center gap-1.5 ${search || lead ? "" : "justify-end"}`}>
        {search && <SearchField {...search} />}
        {lead && <Div className="flex min-w-0 flex-1 flex-wrap items-center gap-x-3 text-[0.8125rem] text-muted-foreground">{lead}</Div>}
        {[
          { key: "filters" as const, label: t("common.filters"), content: children, Icon: SlidersHorizontal },
          { key: "sort" as const, label: t("link.sortBy"), content: sorting, Icon: ArrowUpDown },
        ].map(({ key, label, content, Icon }) => content && <Popover key={key} open={open === key} onOpenChange={value => setOpen(value ? key : null)}>
          <PopoverTrigger asChild>
            <Button type="button" size="icon" variant={open === key ? "secondary" : "ghost"} className="relative h-11 w-11 shrink-0" title={label} aria-label={key === "filters" && filters.length ? `${label} (${filters.length})` : label}>
              <Icon aria-hidden="true" />
              {key === "filters" && filters.length > 0 && <Span aria-hidden="true" className="absolute right-0 top-0 flex min-h-4 min-w-4 items-center justify-center rounded-full bg-primary px-1 text-[0.625rem] leading-4 text-primary-foreground tabular-nums">{filters.length}</Span>}
            </Button>
          </PopoverTrigger>
          <PopoverContent align="end" aria-label={label} className={`${key === "filters" ? "w-[min(36rem,calc(100vw-2rem))]" : "w-[min(24rem,calc(100vw-2rem))]"} max-h-[70vh] overflow-y-auto`}>
            <P className="mb-3 text-sm font-medium">{label}</P>
            <Div className={`grid min-w-0 grid-cols-1 items-end gap-3 ${key === "filters" ? "sm:grid-cols-2" : ""}`}>{content}</Div>
          </PopoverContent>
        </Popover>)}
      </Div>
      {(filters.length > 0 || (hasCriteria && (resultCount !== undefined || onReset))) && <Div className="flex flex-wrap items-center gap-x-2 gap-y-1">
        {filters.length > 0 && <Div role="group" className="flex min-w-0 basis-full flex-wrap gap-1.5" aria-label={t("common.filtersActive")}>
          {filters.map(filter => <Button key={filter.key} type="button" variant="secondary" size="sm" className="h-auto min-h-11 max-w-full whitespace-normal px-2 py-1.5 text-left" aria-label={t("common.removeItem", { label: filter.label })} onClick={() => { filter.onRemove(); }}>
            <Span className="min-w-0 wrap-break-word">{filter.label}</Span><X aria-hidden="true" />
          </Button>)}
        </Div>}
        {hasCriteria && resultCount !== undefined && <P role="status" className="text-xs tabular-nums text-muted-foreground">{t("filters.results", { count: resultCount })}</P>}
        {hasCriteria && onReset && <Button type="button" size="icon" variant="ghost" className="ml-auto h-11 w-11 shrink-0" title={t("states.clearFilters")} aria-label={t("states.clearFilters")} onClick={() => { onReset(); }}><RotateCcw aria-hidden="true" /></Button>}
      </Div>}
    </Div>
  );
}

function SearchField({ value, onChange, placeholder }: SearchProps) {
  const { t } = useI18n();
  const ref = useRef<ComponentRef<typeof TextInput>>(null);
  const clear = () => { onChange(""); ref.current?.focus(); };
  return <Div className="relative min-w-0 flex-1">
    <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
    <Input ref={ref} type="search" value={value} onChange={e => onChange(e.target.value)} placeholder={placeholder ?? t("common.search")} aria-label={placeholder ?? t("common.search")} className={`h-11 pl-10 ${value ? "pr-12" : "pr-3"}`} />
    {value && <Button type="button" variant="ghost" size="icon" className="absolute right-0 top-0 h-11 w-11" aria-label={t("filters.clearSearch")} onClick={clear}><X aria-hidden="true" /></Button>}
  </Div>;
}

/** Labelled filter with page-specific options; values remain owned by its caller. */
export function FilterSelect<T extends string>({ label, value, onChange, options }: {
  label: string;
  value: T;
  onChange: (value: NoInfer<T>) => void;
  options: { value: NoInfer<T>; label: string }[];
}) {
  const id = useId();
  return <Div className="grid min-w-0 gap-1.5">
    <Label htmlFor={id} className="text-xs font-medium">{label}</Label>
    <Select value={value} onValueChange={v => onChange(v as T)}>
      <SelectTrigger id={id} aria-label={label} className="h-11 min-w-0 [&>span]:truncate"><SelectValue /></SelectTrigger>
      <SelectContent>{options.map(option => <SelectItem key={option.value} value={option.value}>{option.label}</SelectItem>)}</SelectContent>
    </Select>
  </Div>;
}

export function FilterDateRange({ from, to, onFromChange, onToChange }: {
  from: string;
  to: string;
  onFromChange: (value: string) => void;
  onToChange: (value: string) => void;
}) {
  const { t } = useI18n();
  return <Div className="grid min-w-0 grid-cols-1 gap-3 min-[400px]:grid-cols-2 sm:col-span-2">
    <Label className="grid min-w-0 gap-1.5 text-xs font-medium">{t("common.from")}<Input type="date" value={from} max={to || undefined} onChange={e => onFromChange(e.target.value)} className="h-11 min-w-0" /></Label>
    <Label className="grid min-w-0 gap-1.5 text-xs font-medium">{t("common.to")}<Input type="date" value={to} min={from || undefined} onChange={e => onToChange(e.target.value)} className="h-11 min-w-0" /></Label>
  </Div>;
}
