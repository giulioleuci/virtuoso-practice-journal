import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { REPEAT_PRESETS, type RepeatPreset, type When } from "@/lib/domain/taskPresets";
import { useI18n } from "@/lib/i18n";
import { Input } from "@/components/ui/input";
import { Fieldset, Legend, Label } from "@/ui/html";
import { Input as HtmlInput } from "@/ui/input";

export const nativeSelect =
  "h-11 min-w-0 max-w-full rounded-t-[8px] rounded-b-none border-0 border-b-2 border-input bg-muted px-3 text-[0.8125rem] focus-visible:outline-none focus-visible:border-primary focus-visible:bg-muted/80";

/** "When" and "Repeat" controls shared by quick add and bulk add. */
export function WhenFields({ when, custom, repeat, onWhen, onCustom, onRepeat }: {
  when: When;
  custom: string;
  repeat: RepeatPreset;
  onWhen: (when: When) => void;
  onCustom: (date: string) => void;
  onRepeat: (preset: RepeatPreset) => void;
}) {
  const { t } = useI18n();
  return (
    <>
      <Fieldset className="flex flex-wrap items-center gap-x-4 gap-y-2">
        <Legend className="sr-only">{t("quick.when")}</Legend>
        {(["today", "tomorrow", "custom"] as const).map((w) => (
          <Label key={w} className="inline-flex min-h-11 items-center gap-2 text-[0.8125rem]">
            <HtmlInput type="radio" name="when" checked={when === w} onChange={() => onWhen(w)} />
            {t(w === "today" ? "common.today" : w === "tomorrow" ? "quick.tomorrow" : "quick.pickDate")}
          </Label>
        ))}
        {when === "custom" && (
          <Input type="date" value={custom} onChange={(e) => onCustom(e.target.value)} aria-label={t("quick.dateLabel")} className="w-auto" />
        )}
      </Fieldset>
      <Label className="grid gap-1.5 text-xs font-medium">
        {t("quick.repeat")}
        <Select value={repeat} onValueChange={(value) => onRepeat(value as RepeatPreset)} ><SelectTrigger className={nativeSelect}><SelectValue /></SelectTrigger><SelectContent>
          {REPEAT_PRESETS.map((p) => <SelectItem key={p} value={String(p)}>{t(`quick.repeat.${p}`)}</SelectItem>)}
        </SelectContent></Select>
      </Label>
    </>
  );
}
