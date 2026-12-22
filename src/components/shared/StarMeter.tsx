import { Heart, Star, type LucideIcon } from "@/ui/icons";
import { Span } from "@/ui/html";

/** Five symbols filled in proportion to `value` (0-5), fractions included: stars for confidence, hearts for relaxation. */
export function StarMeter({ value, label, icon: Icon = Star, tone = "text-primary" }: { value: number; label: string; icon?: LucideIcon; tone?: string }) {
  const row = (cls: string) => [0, 1, 2, 3, 4].map((i) => <Icon key={i} className={`h-3 w-3 shrink-0 ${cls}`} />);
  return (
    <Span role="img" aria-label={label} title={label} className="relative inline-flex shrink-0">
      <Span className="inline-flex text-border">{row("fill-current")}</Span>
      <Span className={`absolute inset-y-0 left-0 inline-flex overflow-hidden ${tone}`} style={{ width: `${Math.min(5, Math.max(0, value)) * 20}%` }}>{row("fill-current")}</Span>
    </Span>
  );
}

/** Relaxation of a task, as hearts. */
export const HeartMeter = ({ value, label }: { value: number; label: string }) => <StarMeter value={value} label={label} icon={Heart} tone="text-key-sage" />;
