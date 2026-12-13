import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { useI18n } from "@/lib/i18n";
import type { SkipLevels, SkipSettings } from "@/domain/logic/skipAlert";

/**
 * Settings of the skipped-task notice: three thresholds (skipped occurrences in a row) for the severity levels,
 * and the look-back days of the soft "sometimes skipped" notice. `inherit`: empty `value` means "use the Settings values".
 */
export function SkipLevelsFields({ value, onChange, fallback, inherit = false }: {
  value: SkipSettings; onChange: (value: SkipSettings) => void; fallback: Required<SkipSettings>; inherit?: boolean;
}) {
  const { t } = useI18n();
  const custom = !inherit || value.skipLevels !== undefined || value.skipWindow !== undefined || value.skipRunDays !== undefined;
  const levels = value.skipLevels ?? fallback.skipLevels;
  const days = value.skipWindow ?? fallback.skipWindow;
  const runDays = value.skipRunDays ?? fallback.skipRunDays;
  const shown: Required<SkipSettings> = { skipLevels: levels, skipWindow: days, skipRunDays: runDays };
  return (
    <div className="mt-6 space-y-3">
      <div className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <div className="text-sm font-medium">{t("skip.title")}</div>
          <div className="text-xs text-muted-foreground">{t(inherit ? "skip.hintSeries" : "skip.hint")}</div>
        </div>
        {inherit && <Switch aria-label={t("skip.custom")} checked={custom} onCheckedChange={(on) => onChange(on ? fallback : {})} />}
      </div>
      {custom && (
        <>
          <div className="grid grid-cols-3 gap-3">
            {levels.map((n, i) => (
              <label key={i} className="grid min-w-0 gap-1.5 text-sm">{t("skip.level", { n: i + 1 })}
                <Input type="number" inputMode="numeric" min={1} max={99} className="tabular-nums" value={n}
                  onChange={(e) => { const v = e.target.valueAsNumber; if (Number.isInteger(v) && v >= 1) onChange({ ...shown, skipLevels: levels.map((x, j) => (j === i ? v : x)) as SkipLevels }); }} />
              </label>
            ))}
          </div>
          <label className="grid gap-1.5 text-sm">{t("skip.runDays")}
            <Input type="number" inputMode="numeric" min={1} max={365} className="w-24 tabular-nums" value={runDays}
              onChange={(e) => { const v = e.target.valueAsNumber; if (Number.isInteger(v) && v >= 1) onChange({ ...shown, skipRunDays: v }); }} />
            <span className="text-xs text-muted-foreground">{t("skip.runDaysHint")}</span>
          </label>
          <label className="grid gap-1.5 text-sm">{t("skip.window")}
            <Input type="number" inputMode="numeric" min={0} max={99} className="w-24 tabular-nums" value={days}
              onChange={(e) => { const v = e.target.valueAsNumber; if (Number.isInteger(v) && v >= 0) onChange({ ...shown, skipWindow: v }); }} />
            <span className="text-xs text-muted-foreground">{t("skip.windowHint")}</span>
          </label>
        </>
      )}
    </div>
  );
}
