import { Star, X, type LucideIcon } from "@/ui/icons";
import { cn } from "@/lib/utils";
import { Button, Div, P, Fieldset, Legend } from "@/ui/html";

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
  const invalid = required && showError && value === undefined;
  const buttons = labels.map((text, i) => {
    const n = i + 1;
    const filled = value !== undefined && n <= value;
    return (
      <Button key={n} type="button" aria-pressed={value === n} aria-label={`${n} — ${text}`} onClick={() => onChange(n)}
        className={cn("grid place-items-center rounded-md transition-colors hover:bg-secondary/40",
          compact ? "h-11 w-8" : "h-12 w-12 max-[699px]:h-[48px] max-[699px]:w-[48px]", filled ? tone : "text-muted-foreground")}>
        <Icon className={cn(compact ? "h-5 w-5" : "h-6 w-6", filled && "fill-current")} aria-hidden />
      </Button>
    );
  });
  if (compact) return (
    <Div id={invalid ? "invalid-rating" : undefined} role="group" aria-label={name} aria-invalid={invalid || undefined} className="flex min-w-0 flex-wrap items-center justify-between gap-x-1">
      <P className="min-w-0 text-sm font-medium">{label}</P>
      <Div className="flex shrink-0 items-center">
        {buttons}
        <Button type="button" aria-label={`${clearLabel}: ${name}`} disabled={value === undefined} onClick={() => onChange(undefined)}
          className={cn("grid h-11 w-7 place-items-center rounded-md text-muted-foreground hover:bg-secondary/40 hover:text-foreground", value === undefined && "invisible")}>
          <X className="h-4 w-4" aria-hidden />
        </Button>
      </Div>
      {invalid && <P className="w-full text-xs font-medium text-destructive">{unanswered}</P>}
    </Div>
  );
  return (
    <Fieldset className="min-w-0 space-y-1.5">
      <Legend className="text-xs font-medium text-foreground">{label}</Legend>
      <Div role="group" aria-label={label} className="flex gap-1" aria-invalid={invalid || undefined}>
        {buttons}
      </Div>
      <Div className="flex min-h-12 items-center justify-between gap-2">
        <P aria-live="polite" className={cn("text-xs", invalid ? "font-medium text-destructive" : "text-muted-foreground")}>
          {value === undefined ? `${required ? `${unanswered} · ` : ""}${scaleHint}` : labels[value - 1]}
        </P>
        {value !== undefined && (
          <Button type="button" aria-label={`${clearLabel}: ${label}`} onClick={() => onChange(undefined)}
            className="inline-flex min-h-12 shrink-0 items-center gap-1 rounded-md px-2 text-xs font-medium text-muted-foreground hover:bg-secondary/40 hover:text-foreground">
            <X className="h-3.5 w-3.5" aria-hidden />{clearLabel}
          </Button>
        )}
      </Div>
    </Fieldset>
  );
}
