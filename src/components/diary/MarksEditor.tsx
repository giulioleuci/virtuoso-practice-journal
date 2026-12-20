import { ApplyRatings } from "@/components/diary/ApplyRatings";
import { markRows, type MarkEditorProps } from "@/components/diary/markRows";
import { withRepetitionMethods } from "@/domain/logic/plan";
import { missingRatings } from "@/domain/logic/sessionMetrics";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { useI18n } from "@/lib/i18n";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { RatingFields } from "@/components/shared/RatingFields";
import { AssistedChoice, MethodChips } from "./MethodsField";
import { RepetitionsEditor } from "./RepetitionsEditor";
import { Switch } from "@/components/ui/switch";

/** One row per section: tempo and confidence first, optional context and skills on demand. */
export function MarksEditor(props: MarkEditorProps & { requireRatings?: boolean }) {
  const { marks, onChange, layerOptions, techniqueOptions, modifiers, isTheory, showTempo = !isTheory, requireRatings = true, showErrors = false } = props;
  const { t } = useI18n();
  const { rows, patch, setStudied } = markRows(props);

  return (
    <div className="divide-y divide-border">
      {rows.map(({ id, label }) => {
        const m = marks.find((x) => x.segmentId === id);
        const missing = m && requireRatings ? missingRatings(m) : [];
        return (
          <section key={id ?? "whole"} aria-label={label || undefined} className="grid gap-5 py-5 first:pt-0 last:pb-0">
            {id !== undefined && (
              <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h2 className="font-serif text-lg font-semibold leading-tight">{label}</h2>
                <label className="inline-flex min-h-11 items-center gap-2 text-sm">
                  <Switch checked={!!m} onCheckedChange={(on) => setStudied(id, on)} aria-label={`${label}: ${t("rating.studied")}`} />
                  {m ? t("rating.studied") : t("rating.notStudied")}
                </label>
              </div>
            )}
            {m && (
              <>
                {showErrors && missing.length > 0 && <p className="text-xs font-medium text-destructive">{t("rating.missing", { fields: missing.map((key) => (key === "confidence" ? t("session.confidenceLabel") : t(`rating.${key}`))).join(", ") })}</p>}
                <RatingFields mark={m} onChange={(p) => patch(id, p)} requireRatings={requireRatings} showErrors={showErrors}>
                  {showTempo && (
                    <details open={m.bpm !== undefined || m.targetBpm !== undefined} className="border-t border-border">
                      <summary className="min-h-12 cursor-pointer py-3 text-sm font-medium">{t(m.bpm === undefined && m.targetBpm === undefined ? "session.addTempo" : "session.bpmReached")}</summary>
                      {m.targetBpm !== undefined && <p className="mb-2 text-xs tabular-nums text-muted-foreground">{t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</p>}
                      <BpmCoupler bpm={m.bpm} noteVal={m.noteVal} onChange={({ bpm, noteVal }) => patch(id, { bpm, noteVal })} label={t("session.bpmReached")} />
                    </details>
                  )}
                </RatingFields>
                <ApplyRatings mark={m} marks={marks} onChange={onChange} />
                <RepetitionsEditor mode="log" rows={m.repetitions} modifiers={modifiers} noteVal={m.noteVal ?? m.targetNoteVal} onChange={repetitions => patch(id, { repetitions, methods: withRepetitionMethods(m.methods, repetitions, modifiers) })} />
                <MethodChips options={modifiers} methods={m.methods} assisted={m.assisted} onChange={(p) => patch(id, p)} />
                <AssistedChoice methods={m.methods} assisted={m.assisted} showError={showErrors} onChange={(p) => patch(id, p)} />
                <details open={isTheory} className="border-t border-border pt-3">
                  <summary className="min-h-11 cursor-pointer py-3 text-sm font-medium text-muted-foreground hover:text-foreground">
                    {t("session.editWorkedOn", { layers: m.layers.length, techniques: m.techniques.length })}
                  </summary>
                  <div className="mt-3 space-y-4">
                    <MultiChipPicker label={t("session.layers")} options={layerOptions} value={m.layers} onChange={(layers) => patch(id, { layers })} />
                    <MultiChipPicker label={t("session.techniquesPracticed")} options={techniqueOptions} value={m.techniques} onChange={(techniques) => patch(id, { techniques })} />
                  </div>
                </details>
              </>
            )}
          </section>
        );
      })}
    </div>
  );
}
