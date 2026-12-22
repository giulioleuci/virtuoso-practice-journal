import { isMinorSpec, keyInfo, TECHNIQUE_FAMILIES, TECHNIQUE_TYPES, type TechniqueSpec } from "@/domain/constants/keys";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Switch } from "@/components/ui/switch";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { CircleOfFifths } from "./CircleOfFifths";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { nativeSelect } from "@/components/diary/WhenFields";
import { cn } from "@/lib/utils";
import { Div, Label as HtmlLabel, P } from "@/ui/html";

/** Scale, arpeggio or cadence in a key. A chosen family always carries a complete spec, so what is shown is what is saved. */
export function TechniqueSpecFields({ value, onChange, modifierOptions }: { value?: TechniqueSpec; onChange: (next: TechniqueSpec | undefined) => void; modifierOptions: string[] }) {
  const { t } = useI18n();
  const info = value && keyInfo(value.tonic, isMinorSpec(value));
  const patch = (change: Partial<TechniqueSpec>) => value && onChange({ ...value, ...change });
  return (
    <Div className="space-y-3 border-t border-border pt-4">
      <Div className="flex gap-2" role="group">
        {TECHNIQUE_FAMILIES.map((family) => (
          <Button key={family} type="button" variant="outline" aria-pressed={value?.family === family}
            className={cn("min-h-11 flex-1", value?.family === family && "bg-primary text-primary-foreground hover:bg-primary hover:text-primary-foreground")}
            onClick={() => value?.family !== family && onChange({ family, tonic: value?.tonic ?? "C", type: TECHNIQUE_TYPES[family][0], modifiers: value?.modifiers })}>
            {t(`technique.family.${family}`)}
          </Button>
        ))}
      </Div>
      {value && <>
        <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("technique.type")}
            <Select value={value.type} onValueChange={(type) => patch({ type })}><SelectTrigger aria-label={t("technique.type")} className={nativeSelect}><SelectValue /></SelectTrigger>
              <SelectContent>{TECHNIQUE_TYPES[value.family].map((type) => <SelectItem key={type} value={type}>{t(`technique.${value.family}.${type}`)}</SelectItem>)}</SelectContent></Select>
        </HtmlLabel>
        <P className="text-xs font-medium">{t("technique.tonic")}</P>
        <CircleOfFifths value={value.tonic} minor={isMinorSpec(value)} onChange={(tonic) => patch({ tonic })} />
        {value.family === "cadence" && (
          <Div className="flex min-h-11 items-center justify-between gap-3">
            <Label htmlFor="technique-minor" className="text-sm">{t("technique.minor")}</Label>
            <Switch id="technique-minor" checked={value.minor === true} onCheckedChange={(minor) => patch({ minor })} />
          </Div>
        )}
        {info && <P className="font-numeric text-xs tabular-nums text-muted-foreground">{t("technique.keyInfo", {
          signature: info.signature === 0 ? "0" : t(info.signature > 0 ? "technique.sharps" : "technique.flats", { count: Math.abs(info.signature) }),
          relative: `${t(`pitch.${info.relative}`)}${isMinorSpec(value) ? "" : "m"}`,
          one: t(`pitch.${info.chords.one}`), four: t(`pitch.${info.chords.four}`), five: t(`pitch.${info.chords.five}`),
        })}</P>}
        {modifierOptions.length > 0 && <MultiChipPicker label={t("technique.modifiers")} options={modifierOptions.map((m) => ({ value: m, label: m }))} value={value.modifiers ?? []} onChange={(modifiers) => patch({ modifiers: modifiers.length ? modifiers : undefined })} />}
        <Button type="button" variant="ghost" className="min-h-11" onClick={() => onChange(undefined)}>{t("technique.clear")}</Button>
      </>}
    </Div>
  );
}
