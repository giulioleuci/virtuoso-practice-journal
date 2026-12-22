import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import { Div, Button, Span } from "@/ui/html";

export interface Choice<T extends string | number> {
  value: T;
  label: ReactNode;
  /** Accessible name when the visible label is a glyph. */
  name?: string;
  disabled?: boolean;
}

/** One-of-many choice shown as a row (or grid) of 44px buttons; the chosen one is filled. A radio group for assistive technology. */
export function ChoiceGroup<T extends string | number>({ label, value, options, onChange, columns, disabled }: {
  label: string;
  value: T;
  options: readonly Choice<T>[];
  onChange: (value: T) => void;
  columns: number;
  disabled?: boolean;
}) {
  return (
    <Div role="radiogroup" aria-label={label} className="flex flex-row flex-wrap gap-1.5">
      {Array.from({ length: Math.ceil(options.length / columns) }, (_, row) => (
        <Div key={row} className="flex w-full flex-row gap-1.5">
          {Array.from({ length: columns }, (_, column) => {
            const option = options[row * columns + column];
            if (!option) return <Div key={column} className="flex-1" />;
            const checked = option.value === value;
            return (
              <Button key={option.value} type="button" role="radio" aria-checked={checked} aria-label={option.name} disabled={disabled || option.disabled} onClick={() => onChange(option.value)}
                className={cn("min-h-11 min-w-0 flex-1 rounded-md border px-1.5 py-1 text-sm font-medium leading-tight tabular-nums disabled:opacity-40",
                  checked ? "border-primary bg-primary text-primary-foreground" : "border-input bg-background")}>
                <Span className="block wrap-anywhere">{option.label}</Span>
              </Button>
            );
          })}
        </Div>
      ))}
    </Div>
  );
}
