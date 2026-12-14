import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

export interface Choice<T extends string | number> {
  value: T;
  label: ReactNode;
  /** Accessible name when the visible label is a glyph. */
  name?: string;
  disabled?: boolean;
}

/** One-of-many choice shown as a row (or grid) of 44px buttons; the chosen one is filled. A radio group for assistive technology. */
export function ChoiceGroup<T extends string | number>({ label, value, options, onChange, columns, disabled, className }: {
  label: string;
  value: T;
  options: readonly Choice<T>[];
  onChange: (value: T) => void;
  columns: number;
  disabled?: boolean;
  className?: string;
}) {
  return (
    <div role="radiogroup" aria-label={label} className={cn("grid gap-1.5", className)} style={{ gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))` }}>
      {options.map((option) => {
        const checked = option.value === value;
        return (
          <button key={option.value} type="button" role="radio" aria-checked={checked} aria-label={option.name} disabled={disabled || option.disabled} onClick={() => onChange(option.value)}
            className={cn("min-h-11 min-w-0 rounded-md border px-1.5 py-1 text-sm font-medium leading-tight tabular-nums transition-colors disabled:opacity-40",
              checked ? "border-primary bg-primary text-primary-foreground" : "border-input bg-background hover:bg-secondary/40")}>
            <span className="block [overflow-wrap:anywhere]">{option.label}</span>
          </button>
        );
      })}
    </div>
  );
}
