import { toast } from "sonner";
import { RATING_KEYS, type SegmentMark } from "@/domain/entities/common";
import { emptyEntry, withRepetitionMethods } from "@/domain/logic/plan";
import { missingRatings } from "@/domain/logic/sessionMetrics";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { useI18n } from "@/lib/i18n";
import { tempoLabel } from "@/lib/format";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { RatingFields } from "@/components/shared/RatingFields";
import { Button } from "@/components/ui/button";
import { Switch } from "@/components/ui/switch";
import { EditSection } from "@/components/schedule/EditSection";
import { RepetitionsEditor } from "@/components/diary/RepetitionsEditor";
import { AssistedChoice, MethodChips } from "@/components/diary/MethodsField";

interface Option<T extends string | number> { value: T; label: string }

/** One compact card per subtask (or one whole-scope card): studied switch, the confidence stars on one row, a tempo row and a "More" row for everything optional. */
export function SubtaskCards({ marks, onChange, sections, seed = emptyEntry, layerOptions, techniqueOptions, modifiers, isTheory, showTempo = !isTheory, showErrors = false }: {
  marks: SegmentMark[];
  onChange: (marks: SegmentMark[]) => void;
  /** Subtasks on offer, in order; empty or missing means one whole-scope entry. */
  sections?: { id: number; label: string }[];
  /** Entry added when a subtask is switched to studied (plan targets, never ratings). */
  seed?: (segmentId: number) => SegmentMark;
  layerOptions: Option<string>[];
  techniqueOptions: Option<number>[];
  modifiers?: string[];
  isTheory: boolean;
  showTempo?: boolean;
  showErrors?: boolean;
}) {
  const { t } = useI18n();
  const rows: { id?: number; label: string }[] = sections?.length ? sections : [{ label: "" }];
  const patch = (segmentId: number | undefined, p: Partial<SegmentMark>) => onChange(marks.map((m) => (m.segmentId === segmentId ? { ...m, ...p } : m)));
  const setStudied = (segmentId: number, on: boolean) => onChange(on ? [...marks, seed(segmentId)] : marks.filter((m) => m.segmentId !== segmentId));
  const applyToOthers = (from: SegmentMark) => {
    const before = marks;
    onChange(marks.map((m) => (m === from ? m : { ...m, mood: from.mood, focus: from.focus, relaxation: from.relaxation, confidence: from.confidence })));
    toast(t("rating.applied"), { action: { label: t("common.undo"), onClick: () => onChange(before) } });
  };
  const studied = rows.filter(({ id }) => marks.some((m) => m.segmentId === id)).length;

  return (
    <div>
      {rows.length > 1 && <p className="mb-2 text-xs font-medium text-muted-foreground" aria-live="polite">{t("log.partsStudied", { done: studied, total: rows.length })}</p>}
      <div className="divide-y divide-border">
        {rows.map(({ id, label }) => {
          const m = marks.find((x) => x.segmentId === id);
          const others = m ? marks.filter((x) => x !== m) : [];
          const replaces = m ? others.filter((x) => RATING_KEYS.some((k) => x[k] !== undefined && x[k] !== m[k])).length : 0;
          const more = m ? [
            m.mood !== undefined && `${t("rating.mood")} ${m.mood}`,
            m.focus !== undefined && `${t("rating.focus")} ${m.focus}`,
            m.relaxation !== undefined && `${t("rating.relaxation")} ${m.relaxation}`,
            m.layers.length > 0 && m.layers.map((l) => layerOptions.find((o) => o.value === l)?.label ?? l).join(", "),
            m.techniques.length > 0 && m.techniques.map((x) => techniqueOptions.find((o) => o.value === x)?.label).filter(Boolean).join(", "),
            (m.repetitions?.length ?? 0) > 0 && `${t("reps.title")} ${m.repetitions!.length}`,
            !!m.notes && t("log.noteShort"),
          ].filter(Boolean).join(" · ") : "";
          return (
            <section key={id ?? "whole"} aria-label={label || undefined} className="grid gap-1 py-4 first:pt-0 last:pb-0">
              {id !== undefined && (
                <div className="flex items-center justify-between gap-3">
                  <h2 className="min-w-0 break-words font-serif text-lg font-semibold leading-tight">{label}</h2>
                  <label className="inline-flex min-h-11 shrink-0 items-center gap-2 text-sm">
                    <Switch checked={!!m} onCheckedChange={(on) => setStudied(id, on)} aria-label={`${label}: ${t("rating.studied")}`} />
                    {m ? t("rating.studied") : t("rating.notStudied")}
                  </label>
                </div>
              )}
              {m && (
                <>
                  <RatingFields mark={m} onChange={(p) => patch(id, p)} compact part="confidence" showErrors={showErrors} />
                  {showTempo && (
                    <EditSection label={t("session.bpmReached")} title={`${label ? `${label} · ` : ""}${t("session.bpmReached")}`}
                      summary={m.bpm !== undefined ? <span className="font-numeric tabular-nums">{tempoLabel(m.noteVal, m.bpm)}{m.targetBpm !== undefined && <span className="font-normal text-muted-foreground"> · {t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</span>}</span> : t("session.addTempo")}>
                      {m.targetBpm !== undefined && <p className="text-xs tabular-nums text-muted-foreground">{t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</p>}
                      <BpmCoupler bpm={m.bpm} noteVal={m.noteVal} onChange={({ bpm, noteVal }) => patch(id, { bpm, noteVal })} label={t("session.bpmReached")} />
                    </EditSection>
                  )}
                  <MethodChips options={modifiers} methods={m.methods} assisted={m.assisted} onChange={(p) => patch(id, p)} />
                  <AssistedChoice methods={m.methods} assisted={m.assisted} showError={showErrors} onChange={(p) => patch(id, p)} />
                  <EditSection label={t("log.other")} title={`${label ? `${label} · ` : ""}${t("log.other")}`} summary={more ? <span className="line-clamp-2 font-normal">{more}</span> : "—"}>
                    <RatingFields mark={m} onChange={(p) => patch(id, p)} compact part="extras" />
                    <RepetitionsEditor mode="log" rows={m.repetitions} modifiers={modifiers} noteVal={m.noteVal ?? m.targetNoteVal} onChange={(repetitions) => patch(id, { repetitions, methods: withRepetitionMethods(m.methods, repetitions, modifiers) })} />
                    <MultiChipPicker label={t("session.layers")} options={layerOptions} value={m.layers} onChange={(layers) => patch(id, { layers })} />
                    <MultiChipPicker label={t("session.techniquesPracticed")} options={techniqueOptions} value={m.techniques} onChange={(techniques) => patch(id, { techniques })} />
                    {others.length > 0 && missingRatings(m).length === 0 && (
                      <div className="space-y-1">
                        <Button type="button" size="sm" variant="outline" onClick={() => applyToOthers(m)}>{t("rating.applyToOthers")}</Button>
                        {replaces > 0 && <p className="text-xs text-muted-foreground">{t("rating.applyReplaces", { count: replaces })}</p>}
                      </div>
                    )}
                  </EditSection>
                </>
              )}
            </section>
          );
        })}
      </div>
    </div>
  );
}
