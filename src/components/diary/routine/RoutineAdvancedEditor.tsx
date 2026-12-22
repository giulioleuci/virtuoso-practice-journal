import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { cn } from "@/lib/utils";
import type { StudyAdaptivity } from "@/domain/entities/studyRoutine";
import { TempoProgressionFields } from "../TempoProgressionFields";
import { SkipLevelsFields } from "../SkipLevelsFields";
import { nativeSelect } from "../WhenFields";
import type { RoutineDraft } from "./useRoutineDraft";
import { Div, Label, Span } from "@/ui/html";

// Settings list: label on the left, control on the right, hairlines between rows.
const row = "flex min-h-15 items-center justify-between gap-3 py-2 text-sm font-medium";
const control = "w-40 shrink-0";
const name = (l: string) => `${l[0].toUpperCase()}${l.slice(1)}`;

/** Sheet content: when and how long the routine generates, how it picks, the tempo rule and the skip alert. */
export function RoutineAdvancedEditor({ d }: { d: RoutineDraft }) {
  const { t } = d;
  return (
    <>
      <Div className="divide-y divide-border border-y border-border">
        <Label className={row}>{t("studyRoutine.startDate")}<Input type="date" required className={control} value={d.startDate} onChange={(e) => d.setStartDate(e.target.value)} /></Label>
        <Label className={row}>{t("routine.weeks")}<Input type="number" inputMode="numeric" min={1} max={48} required className={cn(control, "text-right tabular-nums")} value={d.weeks} onChange={(e) => d.setWeeks(Math.min(48, Math.max(1, Number(e.target.value) || 1)))} /></Label>
        <Label className={row}>{t("studyRoutine.repetitionCap")}<Input type="number" inputMode="numeric" min={1} max={20} required className={cn(control, "text-right tabular-nums")} value={d.cap} onChange={(e) => d.setCap(Math.min(20, Math.max(1, Number(e.target.value) || 1)))} /></Label>
        <Label className={row}>
          {t("studyRoutine.adaptivity")}
          <Select value={d.adaptivity} onValueChange={(value) => d.setAdaptivity(value as StudyAdaptivity)}><SelectTrigger className={cn(nativeSelect, control)}><SelectValue>{t(`studyRoutine.adaptivity${name(d.adaptivity)}`)}</SelectValue></SelectTrigger><SelectContent>
            {(["uniform", "balanced", "aggressive", "obsessive"] as const).map((l) => (
              <SelectItem key={l} value={l} className="py-2">
                <Span className="grid gap-0.5"><Span className="font-medium">{t(`studyRoutine.adaptivity${name(l)}`)}</Span><Span className="text-xs text-muted-foreground">{t(`studyRoutine.adaptivity${name(l)}Desc`)}</Span></Span>
              </SelectItem>
            ))}
          </SelectContent></Select>
        </Label>
        <Div className={cn(row, "font-normal")}>
          <Div className="min-w-0">
            <Div className="text-sm font-medium">{t("studyRoutine.avoidBackToBack")}</Div>
            <Div className="text-xs text-muted-foreground">{t("studyRoutine.avoidBackToBackDesc")}</Div>
          </Div>
          <Switch checked={d.avoidBackToBack} onCheckedChange={d.setAvoidBackToBack} aria-label={t("studyRoutine.avoidBackToBack")} />
        </Div>
      </Div>
      <TempoProgressionFields value={d.tempoRule} onChange={d.setTempoRule} onValidityChange={d.setTempoValid} disabled={d.submitting} />
      <SkipLevelsFields inherit value={d.skip} onChange={d.setSkip} fallback={d.skipFallback} />
    </>
  );
}
