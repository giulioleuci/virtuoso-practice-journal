import { useEffect, useId, useState } from "react";
import type { NoteVal, TempoStep } from "@/domain/entities/common";
import { TEMPO_INCREASE_BASES, type TempoIncreaseBase, type TempoProgressionRule } from "@/domain/entities/tempoProgression";
import { NOTE_VALUES } from "@/domain/constants/noteValues";
import { tempoRuleSchema } from "@/lib/schemas";
import { useI18n } from "@/lib/i18n";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { nativeSelect } from "./WhenFields";
import { Label, Span, Div, Fieldset, P, H3 } from "@/ui/html";
import { NativeSelect, Option } from "@/components/ui/select";

type Draft = { successes: string; window: string; confidence: string; relaxation: string; increaseKind: "fixed" | "percent"; increaseValue: string; increaseBase: TempoIncreaseBase; increaseNote: NoteVal; decrease: boolean; failures: string; decreaseKind: "fixed" | "percent"; decreaseValue: string; decreaseNote: NoteVal; releaseClick: boolean };
export function TempoProgressionFields({ value, onChange, onValidityChange, disabled }: { value?: TempoProgressionRule; onChange: (value: TempoProgressionRule | undefined) => void; onValidityChange: (valid: boolean) => void; disabled?: boolean }) {
  const { t } = useI18n(), id = useId();
  const [enabled,setEnabled] = useState(value?.enabled ?? false);
  const [draft,setDraft] = useState<Draft>({ successes: String(value?.successes ?? 3), window: value?.window === undefined ? "" : String(value.window), confidence: String(value?.minConfidence ?? 4), relaxation: value?.minRelaxation === undefined ? "" : String(value.minRelaxation), increaseKind: value?.increase.kind ?? "fixed", increaseValue: String(value?.increase.value ?? 2), increaseBase: value?.increase.base ?? "gap", increaseNote: value?.increase.kind === "fixed" ? value.increase.noteVal : "quarter", decrease: !!value?.decrease, failures: String(value?.decrease?.failures ?? 2), decreaseKind: value?.decrease?.step.kind ?? "percent", decreaseValue: String(value?.decrease?.step.value ?? 5), decreaseNote: value?.decrease?.step.kind === "fixed" ? value.decrease.step.noteVal : "quarter", releaseClick: !!value?.releaseClick });
  const parse = (d: Draft) => {
    const step = (kind: "fixed" | "percent", amount: string, noteVal: NoteVal): TempoStep => kind === "fixed" ? { kind,value: Number(amount),noteVal } : { kind,value: Number(amount) };
    return tempoRuleSchema.safeParse({ enabled: true, releaseClick: d.releaseClick || undefined, successes: Number(d.successes), window: d.window === "" ? undefined : Number(d.window), minConfidence: Number(d.confidence), minRelaxation: d.relaxation === "" ? undefined : Number(d.relaxation), increase: { ...step(d.increaseKind,d.increaseValue,d.increaseNote), base: d.increaseKind === "percent" ? d.increaseBase : undefined }, decrease: d.decrease ? { failures: Number(d.failures), step: step(d.decreaseKind,d.decreaseValue,d.decreaseNote) } : undefined });
  };
  const valid = !enabled || parse(draft).success;
  useEffect(() => { onValidityChange(valid); return () => onValidityChange(true); }, [valid,onValidityChange]);
  const change = (patch: Partial<Draft>) => { const next = { ...draft,...patch }; setDraft(next); const parsed = parse(next); if (parsed.success) onChange({ ...parsed.data,enabled } as TempoProgressionRule); };
  const number = (key: "successes" | "window" | "confidence" | "relaxation" | "failures" | "increaseValue" | "decreaseValue", label: string, min: number, max?: number, step = "1", suffix?: string) => <Label className="grid min-w-0 gap-1.5 text-sm">{t(`tempo.${label}`)}<Span className="flex items-center gap-2"><Input className="min-w-0" type="number" inputMode={step === "any" ? "decimal" : "numeric"} min={min} max={max} step={step} value={draft[key]} onChange={e => change({ [key]: e.target.value })} />{suffix && <Span>{suffix}</Span>}</Span></Label>;
  const stepFields = (prefix: "increase" | "decrease") => {
    const kind = prefix === "increase" ? draft.increaseKind : draft.decreaseKind;
    return <Div className="grid gap-3 sm:grid-cols-2">
      <Label className="grid gap-1.5 text-sm">{t(`tempo.${prefix}Kind`)}<NativeSelect className={nativeSelect} value={kind} onChange={e => change({ [`${prefix}Kind`]: e.target.value })}><Option value="fixed">{t("tempo.fixed")}</Option><Option value="percent">{t("tempo.percent")}</Option></NativeSelect></Label>
      {number(`${prefix}Value`,`${prefix}Value`,0, prefix === "decrease" && kind === "percent" ? 99.999 : undefined,kind === "percent" ? "any" : "1", kind === "percent" ? "%" : undefined)}
      {prefix === "increase" && kind === "percent" && <Label className="grid gap-1.5 text-sm">{t("tempo.increaseBase")}<NativeSelect className={nativeSelect} value={draft.increaseBase} onChange={e => change({ increaseBase: e.target.value as TempoIncreaseBase })}>{TEMPO_INCREASE_BASES.map(base => <Option key={base} value={base}>{t(`tempo.base.${base}`)}</Option>)}</NativeSelect></Label>}
      {kind === "fixed" && <Label className="grid gap-1.5 text-sm">{t(`tempo.${prefix}Note`)}<NativeSelect className={nativeSelect} value={draft[`${prefix}Note`]} onChange={e => change({ [`${prefix}Note`]: e.target.value })}>{NOTE_VALUES.map(note => <Option key={note} value={note}>{t(`note.${note}`)}</Option>)}</NativeSelect></Label>}
    </Div>;
  };
  return <Fieldset disabled={disabled} className="min-w-0 space-y-4 border-t border-border py-5 wrap-anywhere">
    <Div className="flex min-h-11 items-center justify-between gap-4"><Label htmlFor={`${id}-enabled`} className="min-w-0 flex-1 font-serif text-xl font-semibold">{t("tempo.title")}</Label><Switch id={`${id}-enabled`} checked={enabled} onCheckedChange={on => { setEnabled(on); if (!on) onChange(value ? { ...value,enabled: false } : undefined); else { const result=parse(draft); if(result.success) onChange(result.data as TempoProgressionRule); } }} /></Div>
    {enabled && <>
      <Div className="grid gap-3 sm:grid-cols-2">{number("successes","successes",1)}{number("window","window",1)}{number("confidence","confidence",1,5)}{number("relaxation","relaxation",1,5)}</Div>
      <P className="text-sm text-muted-foreground">{t("tempo.relaxationHint")}</P>
      {draft.window === "" && <P className="text-sm text-muted-foreground">{t("tempo.consecutive")}</P>}
      <H3 className="font-medium">{t("tempo.increase")}</H3>{stepFields("increase")}
      <Div className="flex min-h-11 items-center justify-between gap-4"><Label htmlFor={`${id}-decrease`} className="min-w-0 flex-1">{t("tempo.decrease")}</Label><Switch id={`${id}-decrease`} checked={draft.decrease} onCheckedChange={decrease => change({ decrease })} /></Div>
      {draft.decrease && <>{number("failures","failures",1)}{stepFields("decrease")}</>}
      <Div className="flex min-h-11 items-center justify-between gap-4"><Label htmlFor={`${id}-release`} className="min-w-0 flex-1">{t("tempo.releaseClick")}<Span className="block text-xs text-muted-foreground">{t("tempo.releaseClickHint")}</Span></Label><Switch id={`${id}-release`} checked={draft.releaseClick} onCheckedChange={releaseClick => change({ releaseClick })} /></Div>
      {!valid && <P role="alert" className="text-sm text-destructive">{t("tempo.invalidRule")}</P>}
    </>}
  </Fieldset>;
}
