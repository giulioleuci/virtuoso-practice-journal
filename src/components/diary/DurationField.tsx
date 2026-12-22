import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useI18n } from "@/lib/i18n";
import { Div, P } from "@/ui/html";

/** Practice time in minutes. Empty means "not timed" (missing is not zero); an untouched value keeps its exact ms. */
export function DurationField({ value, onChange }: { value?: number; onChange: (ms?: number) => void }) {
  const { t } = useI18n();
  return (
    <Div className="space-y-1.5">
      <Label htmlFor="session-duration" className="text-xs font-medium text-foreground">{t("session.duration")}</Label>
      <Input id="session-duration" type="number" inputMode="numeric" min={0} max={600} className="w-28 font-numeric tabular-nums" value={value === undefined ? "" : Math.round(value / 60000)}
        onChange={(e) => onChange(e.target.value === "" ? undefined : Math.min(600, Math.max(0, Math.round(Number(e.target.value)))) * 60000)} />
      <P className="text-xs text-muted-foreground">{t("session.durationHint")}</P>
    </Div>
  );
}
