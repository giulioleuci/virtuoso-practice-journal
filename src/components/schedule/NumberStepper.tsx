import { Minus, Plus } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Span, Output } from "@/ui/html";

/** Minus, value, plus. The value is an `<output>` so assistive technology reads the count the buttons change. */
export function NumberStepper({ value, min = 0, max, onChange, label, lessLabel, moreLabel }: {
  value: number;
  min?: number;
  max: number;
  onChange: (value: number) => void;
  label: string;
  lessLabel: string;
  moreLabel: string;
}) {
  return (
    <Span className="inline-flex items-center gap-1">
      <Button type="button" size="icon" variant="outline" className="h-11 w-11" disabled={value <= min} aria-label={lessLabel} onClick={() => onChange(value - 1)}><Minus /></Button>
      <Output className="min-w-9 text-center font-numeric text-sm tabular-nums" aria-label={label}>{value}</Output>
      <Button type="button" size="icon" variant="outline" className="h-11 w-11" disabled={value >= max} aria-label={moreLabel} onClick={() => onChange(value + 1)}><Plus /></Button>
    </Span>
  );
}
