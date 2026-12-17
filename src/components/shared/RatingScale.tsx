import { Star, X, type LucideIcon } from "lucide-react";
import { cn } from "@/lib/utils";

/**
 * Five symbols (stars, or hearts for relaxation) for one 1-5 rating. The meaning of the chosen star (or the scale, before any choice) is spelled out,
 * so state never relies on colour. A visible button clears the choice, for a slip of the finger or a change of mind.
 */
export function RatingScale({ label, name = label, labels, value, onChange, unanswered, scaleHint, clearLabel, required = false, showError = false, compact = false, icon: Icon = Star, tone = "text-key-gold" }: {
  label: string;
  /** Accessible name of the scale when the visible question is worded differently. */
  name?: string;
  /** Five labels; index 0 is value 1. */
  labels: string[];
  value: number | undefined;
  onChange: (value: number | undefined) => void;
  unanswered: string;
  /** Spells out both ends of the scale, e.g. "1 = Very low · 5 = Very high". */
  scaleHint: string;
  /** Accessible start of the button that clears the choice; the scale's label is appended. */
  clearLabel: string;
  required?: boolean;
  showError?: boolean;
  /** One row: the question, the symbols and a clear button, no scale text. */
  compact?: boolean;
  icon?: LucideIcon;
  /** Text colour of the filled symbols. */
  tone?: string;
}) {
  if (compact) return (
    <div role="group" aria-label={name} aria-invalid={required && showError && value === undefined || undefined} className="flex min-w-0 flex-wrap items-center justify-between gap-x-1">
      <p className="min-w-0 text-sm font-medium">{label}</p>
      <div className="flex shrink-0 items-center">
        {labels.map((text, i) => {
          const n = i + 1;
          return (
            <button key={n} type="button" aria-pressed={value === n} aria-label={`${n} — ${text}`} onClick={() => onChange(n)}
              className={cn("grid h-9 w-8 place-items-center rounded-md transition-colors hover:bg-secondary/40", value !== undefined && n <= value ? tone : "text-muted-foreground")}>
              <Icon className={cn("h-5 w-5", value !== undefined && n <= value && "fill-current")} aria-hidden />
            </button>
          );
        })}
        <button type="button" aria-label={`${clearLabel}: ${name}`} disabled={value === undefined} onClick={() => onChange(undefined)}
          className={cn("grid h-9 w-7 place-items-center rounded-md text-muted-foreground hover:bg-secondary/40 hover:text-foreground", value === undefined && "invisible")}>
          <X className="h-4 w-4" aria-hidden />
        </button>
      </div>
      {required && showError && value === undefined && <p className="w-full text-xs font-medium text-destructive">{unanswered}</p>}
    </div>
  );
  return (
    <fieldset className="min-w-0 space-y-1.5">
      <legend className="text-xs font-medium text-foreground">{label}</legend>
      <div role="group" aria-label={label} className="flex gap-1" aria-invalid={required && showError && value === undefined || undefined}>
        {labels.map((text, i) => {
          const n = i + 1;
          return (
            <button key={n} type="button" aria-pressed={value === n} aria-label={`${n} — ${text}`} onClick={() => onChange(n)}
              className={cn("grid h-12 w-12 max-[699px]:h-[48px] max-[699px]:w-[48px] place-items-center rounded-md transition-colors hover:bg-secondary/40", value !== undefined && n <= value ? tone : "text-muted-foreground")}>
              <Icon className={cn("h-6 w-6", value !== undefined && n <= value && "fill-current")} aria-hidden />
            </button>
          );
        })}
      </div>
      <div className="flex min-h-12 items-center justify-between gap-2">
        <p aria-live="polite" className={cn("text-xs", value === undefined && required && showError ? "font-medium text-destructive" : "text-muted-foreground")}>
          {value === undefined ? `${required ? `${unanswered} · ` : ""}${scaleHint}` : labels[value - 1]}
        </p>
        {value !== undefined && (
          <button type="button" aria-label={`${clearLabel}: ${label}`} onClick={() => onChange(undefined)}
            className="inline-flex min-h-12 shrink-0 items-center gap-1 rounded-md px-2 text-xs font-medium text-muted-foreground hover:bg-secondary/40 hover:text-foreground">
            <X className="h-3.5 w-3.5" aria-hidden />{clearLabel}
          </button>
        )}
      </div>
    </fieldset>
  );
}
