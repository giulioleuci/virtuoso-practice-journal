import { Minus, Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

/** Minus, value, plus. The value is an `<output>` so assistive technology reads the count the buttons change. */
export function NumberStepper({ value, min = 0, max, onChange, label, lessLabel, moreLabel, className }: {
  value: number;
  min?: number;
  max: number;
  onChange: (value: number) => void;
  label: string;
  lessLabel: string;
  moreLabel: string;
  className?: string;
}) {
  return (
    <span className={cn("inline-flex items-center gap-1", className)}>
      <Button type="button" size="icon" variant="outline" className="h-11 w-11" disabled={value <= min} aria-label={lessLabel} onClick={() => onChange(value - 1)}><Minus /></Button>
      <output className="min-w-9 text-center font-numeric text-sm tabular-nums" aria-label={label}>{value}</output>
      <Button type="button" size="icon" variant="outline" className="h-11 w-11" disabled={value >= max} aria-label={moreLabel} onClick={() => onChange(value + 1)}><Plus /></Button>
    </span>
  );
}
