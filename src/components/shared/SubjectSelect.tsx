import type { ComponentProps } from "react";
import type { Subject } from "@/domain/entities/common";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";

const NONE = "none";

type Choice =
  | { noneLabel?: undefined; onChange: (id: number) => void }
  | { noneLabel: string; onChange: (id: number | undefined) => void };

/** Picks one of the musician's subjects; with `noneLabel` the pick can be cleared. Other props go to the trigger. */
export function SubjectSelect({ subjects, value, onChange, noneLabel, placeholder, ...trigger }: {
  subjects?: Subject[]; value?: number; placeholder?: string;
} & Choice & Omit<ComponentProps<typeof SelectTrigger>, "onChange">) {
  return (
    <Select
      value={value === undefined ? (noneLabel ? NONE : "") : String(value)}
      onValueChange={(v) => (onChange as (id?: number) => void)(v === NONE ? undefined : Number(v))}
    >
      <SelectTrigger {...trigger}><SelectValue placeholder={placeholder} /></SelectTrigger>
      <SelectContent>
        {noneLabel && <SelectItem value={NONE}>{noneLabel}</SelectItem>}
        {subjects?.map((s) => <SelectItem key={s.id} value={String(s.id)}>{s.name}</SelectItem>)}
      </SelectContent>
    </Select>
  );
}
