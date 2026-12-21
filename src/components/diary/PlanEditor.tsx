import { useMemo } from "react";
import { Copy, Link2, Unlink } from "lucide-react";
import type { Subject, SegmentEntry } from "@/domain/entities/common";
import type { Segment } from "@/domain/entities/library";
import { getSubjectLayers, getSubjectLayerLabel } from "@/lib/domain/subjectLayers";
import { Input } from "@/components/ui/input";
import { useI18n } from "@/lib/i18n";
import { useTechniques } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { entryKey, entryLabel, mergeEntries, orderSubtasks, splitEntry, withRepetitionMethods } from "@/domain/logic/plan";
import type { SubtaskOrder } from "@/domain/entities/task";
import { MethodsPicker } from "./MethodsField";
import { RepetitionsEditor } from "./RepetitionsEditor";
import { SubtaskMoveButtons, SubtaskOrderSelect } from "./SubtaskOrderFields";

/** Tempo, layers and techniques planned for each selected section of a task. */
export function PlanEditor({ plan, onChange, sections, subject, order, onOrderChange, onReorder = onChange }: {
  plan: SegmentEntry[]; onChange: (plan: SegmentEntry[]) => void; sections?: Segment[]; subject?: Subject;
  order?: SubtaskOrder; onOrderChange?: (order: SubtaskOrder) => void; onReorder?: (plan: SegmentEntry[]) => void;
}) {
  const { t, lang } = useI18n();
  const techniques = useTechniques();
  const layerOptions = useMemo(() => getSubjectLayers(subject).map((l) => ({ value: l, label: getSubjectLayerLabel(subject, l, t) })), [subject, t]);
  const techniqueOptions = useMemo(() => (techniques ?? []).filter((x) => x.subjectId === subject?.id).map((x) => ({ value: x.id, label: x.name })), [techniques, subject?.id]);
  const ordered = orderSubtasks(plan, order, sections, lang);
  const patch = (entry: SegmentEntry, p: Partial<SegmentEntry>) => onChange(plan.map(e => e === entry ? { ...e, ...p } : e));
  const join = (a: SegmentEntry, b: SegmentEntry) => onChange(plan.flatMap(e => e === a ? [mergeEntries(a, b)] : e === b ? [] : [e]));
  const split = (group: SegmentEntry) => onChange(plan.flatMap(e => e === group ? splitEntry(group) : [e]));
  const labelOf = (entry: SegmentEntry) => entryLabel(entry, sections) ?? "—";

  return (
    <div className="space-y-6">
      {order && onOrderChange && <SubtaskOrderSelect value={order} onChange={onOrderChange} />}
      {plan.length > 1 && (
        <Button type="button" size="sm" variant="outline" onClick={() => onChange(plan.map((e) => ({ ...ordered[0], segmentId: e.segmentId, with: e.with, repetitions: e.repetitions })))}>
          <Copy />{t("tasks.copyFirstToAll")}
        </Button>
      )}
      {ordered.filter(e => e.segmentId !== undefined).length > 1 && <p className="text-xs text-muted-foreground">{t("tasks.joinHint")}</p>}
      {ordered.map((entry, i) => {
        const label = labelOf(entry), previous = ordered[i - 1];
        return (
          <section key={entryKey(entry)} className="space-y-4 border-t border-border pt-4 first:border-t-0 first:pt-0">
            {entry.segmentId !== undefined && <div className="flex items-center justify-between gap-1">
              <h3 className="min-w-0 flex-1 wrap-break-word font-serif text-lg font-semibold">{label}</h3>
              {/* Icons keep the header on one line: unlink splits this group, link joins this subtask with the one above. */}
              {!!entry.with?.length && (
                <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0 text-muted-foreground" title={t("tasks.splitGroup")} aria-label={t("tasks.splitGroupLabel", { label })} onClick={() => split(entry)}>
                  <Unlink />
                </Button>
              )}
              {previous?.segmentId !== undefined && (
                <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0 text-muted-foreground" title={t("tasks.joinNext")} aria-label={t("tasks.joinNextLabel", { a: labelOf(previous), b: label })} onClick={() => join(previous, entry)}>
                  <Link2 />
                </Button>
              )}
              {order === "custom" && plan.length > 1 && onOrderChange && <SubtaskMoveButtons label={label} index={i} count={plan.length} onMove={to => {
                const next = [...plan];
                [next[i], next[to]] = [next[to], next[i]];
                onReorder(next);
              }} />}
            </div>}
            <label className="grid gap-1.5 text-xs font-medium">
              {t("tasks.blockMinutes")}
              <Input type="number" inputMode="numeric" min={1} max={180} className="w-28 font-numeric tabular-nums" value={entry.minutes ?? ""}
                onChange={(e) => patch(entry, { minutes: e.target.value === "" ? undefined : Math.min(180, Math.max(1, Math.round(Number(e.target.value)))) })} />
            </label>
            <BpmCoupler bpm={entry.bpm} noteVal={entry.noteVal} onChange={({ bpm, noteVal }) => patch(entry, { bpm, noteVal })} label={t("tasks.targetTempo")} />
            <MultiChipPicker label={t("tasks.layersToPractice")} options={layerOptions} value={entry.layers} onChange={(layers) => patch(entry, { layers })} emptyHint={t("tasks.defineLayersHint")} />
            <MultiChipPicker label={t("tasks.techniquesToFocus")} options={techniqueOptions} value={entry.techniques} onChange={(techniques) => patch(entry, { techniques })} emptyHint={t("tasks.addTechniquesHint")} />
            <MethodsPicker options={subject?.practiceModifiers} methods={entry.methods} onChange={({ methods }) => patch(entry, { methods })} />
            <RepetitionsEditor rows={entry.repetitions} modifiers={subject?.practiceModifiers} noteVal={entry.noteVal}
              onChange={repetitions => patch(entry, { repetitions, methods: withRepetitionMethods(entry.methods, repetitions, subject?.practiceModifiers) })} />
          </section>
        );
      })}
    </div>
  );
}
