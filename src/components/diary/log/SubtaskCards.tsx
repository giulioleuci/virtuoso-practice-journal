import { ApplyRatings } from "@/components/diary/ApplyRatings";
import { markRows, type MarkEditorProps } from "@/components/diary/markRows";
import { withRepetitionMethods } from "@/domain/logic/plan";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { useI18n } from "@/lib/i18n";
import { tempoLabel } from "@/lib/format";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { RatingFields } from "@/components/shared/RatingFields";
import { Switch } from "@/components/ui/switch";
import { EditSection } from "@/components/schedule/EditSection";
import { RepetitionsEditor } from "@/components/diary/RepetitionsEditor";
import { AssistedChoice, MethodChips } from "@/components/diary/MethodsField";
import { Div, P, Section, H2, Label, Span } from "@/ui/html";

/** One compact card per subtask (or one whole-scope card): studied switch, the confidence stars on one row, a tempo row and a "More" row for everything optional. */
export function SubtaskCards(props: MarkEditorProps) {
  const { marks, onChange, layerOptions, techniqueOptions, modifiers, isTheory, showTempo = !isTheory, showErrors = false } = props;
  const { t } = useI18n();
  const { rows, patch, setStudied } = markRows(props);
  const studied = rows.filter(({ id }) => marks.some((m) => m.segmentId === id)).length;

  return (
    <Div>
      {rows.length > 1 && <P className="mb-2 text-xs font-medium text-muted-foreground" aria-live="polite">{t("log.partsStudied", { done: studied, total: rows.length })}</P>}
      <Div className="divide-y divide-border">
        {rows.map(({ id, label }) => {
          const m = marks.find((x) => x.segmentId === id);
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
            <Section key={id ?? "whole"} aria-label={label || undefined} className="grid gap-1 py-4 first:pt-0 last:pb-0">
              {id !== undefined && (
                <Div className="flex items-center justify-between gap-3">
                  <H2 className="min-w-0 wrap-break-word font-serif text-lg font-semibold leading-tight">{label}</H2>
                  <Label className="inline-flex min-h-11 shrink-0 items-center gap-2 text-sm">
                    <Switch checked={!!m} onCheckedChange={(on) => setStudied(id, on)} aria-label={`${label}: ${t("rating.studied")}`} />
                    {m ? t("rating.studied") : t("rating.notStudied")}
                  </Label>
                </Div>
              )}
              {m && (
                <>
                  <RatingFields mark={m} onChange={(p) => patch(id, p)} compact part="confidence" showErrors={showErrors} />
                  {showTempo && (
                    <EditSection label={t("session.bpmReached")} title={`${label ? `${label} · ` : ""}${t("session.bpmReached")}`}
                      summary={m.bpm !== undefined ? <Span className="font-numeric tabular-nums">{tempoLabel(m.noteVal, m.bpm)}{m.targetBpm !== undefined && <Span className="font-normal text-muted-foreground"> · {t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</Span>}</Span> : t("session.addTempo")}>
                      {m.targetBpm !== undefined && <P className="text-xs tabular-nums text-muted-foreground">{t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</P>}
                      <BpmCoupler bpm={m.bpm} noteVal={m.noteVal} onChange={({ bpm, noteVal }) => patch(id, { bpm, noteVal })} label={t("session.bpmReached")} />
                    </EditSection>
                  )}
                  <MethodChips options={modifiers} methods={m.methods} assisted={m.assisted} onChange={(p) => patch(id, p)} />
                  <AssistedChoice methods={m.methods} assisted={m.assisted} showError={showErrors} onChange={(p) => patch(id, p)} />
                  <EditSection label={t("log.other")} title={`${label ? `${label} · ` : ""}${t("log.other")}`} summary={more ? <Span className="line-clamp-2 font-normal">{more}</Span> : "—"}>
                    <RatingFields mark={m} onChange={(p) => patch(id, p)} compact part="extras" />
                    <RepetitionsEditor mode="log" rows={m.repetitions} modifiers={modifiers} noteVal={m.noteVal ?? m.targetNoteVal} onChange={(repetitions) => patch(id, { repetitions, methods: withRepetitionMethods(m.methods, repetitions, modifiers) })} />
                    <MultiChipPicker label={t("session.layers")} options={layerOptions} value={m.layers} onChange={(layers) => patch(id, { layers })} />
                    <MultiChipPicker label={t("session.techniquesPracticed")} options={techniqueOptions} value={m.techniques} onChange={(techniques) => patch(id, { techniques })} />
                    <ApplyRatings mark={m} marks={marks} onChange={onChange} />
                  </EditSection>
                </>
              )}
            </Section>
          );
        })}
      </Div>
    </Div>
  );
}
