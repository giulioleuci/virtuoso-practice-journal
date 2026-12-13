import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { useI18n } from "@/lib/i18n";
import type { SkipLevels } from "@/domain/logic/skipAlert";

/** Three thresholds (skipped occurrences in a row) for the notice's severity levels. `inherit`: undefined means "use the Settings values". */
export function SkipLevelsFields({ value, onChange, fallback, inherit = false }: {
  value?: SkipLevels; onChange: (value?: SkipLevels) => void; fallback: SkipLevels; inherit?: boolean;
}) {
  const { t } = useI18n();
  const custom = !inherit || value !== undefined;
  const shown = value ?? fallback;
  return (
    <div className="mt-6 space-y-3">
      <div className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <div className="text-sm font-medium">{t("skip.title")}</div>
          <div className="text-xs text-muted-foreground">{t(inherit ? "skip.hintSeries" : "skip.hint")}</div>
        </div>
        {inherit && <Switch aria-label={t("skip.custom")} checked={custom} onCheckedChange={(on) => onChange(on ? fallback : undefined)} />}
      </div>
      {custom && (
        <div className="grid grid-cols-3 gap-3">
          {shown.map((n, i) => (
            <label key={i} className="grid min-w-0 gap-1.5 text-sm">{t("skip.level", { n: i + 1 })}
              <Input type="number" inputMode="numeric" min={1} max={99} className="tabular-nums" value={n}
                onChange={(e) => { const v = e.target.valueAsNumber; if (Number.isInteger(v) && v >= 1) onChange(shown.map((x, j) => (j === i ? v : x)) as SkipLevels); }} />
            </label>
          ))}
        </div>
      )}
    </div>
  );
}
