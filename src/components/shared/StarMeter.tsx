import { Star } from "lucide-react";

/** Five stars filled in proportion to `value` (0-5), fractions included. */
export function StarMeter({ value, label }: { value: number; label: string }) {
  const row = (cls: string) => [0, 1, 2, 3, 4].map((i) => <Star key={i} className={`h-3.5 w-3.5 shrink-0 ${cls}`} />);
  return (
    <span role="img" aria-label={label} title={label} className="relative inline-flex shrink-0">
      <span className="inline-flex text-border">{row("fill-current")}</span>
      <span className="absolute inset-y-0 left-0 inline-flex overflow-hidden text-primary" style={{ width: `${Math.min(5, Math.max(0, value)) * 20}%` }}>{row("fill-current")}</span>
    </span>
  );
}
