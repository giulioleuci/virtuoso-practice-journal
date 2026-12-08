import { useMemo } from "react";
import { Copy } from "lucide-react";
import type { Subject, SegmentEntry } from "@/domain/entities/common";
import type { Segment } from "@/domain/entities/library";
import { getSubjectLayers, getSubjectLayerLabel } from "@/lib/domain/subjectLayers";
import { useI18n } from "@/lib/i18n";
import { useTechniques } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { orderSubtasks } from "@/domain/logic/plan";
import type { SubtaskOrder } from "@/domain/entities/task";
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

  return (
    <div className="space-y-6">
      {order && onOrderChange && <SubtaskOrderSelect value={order} onChange={onOrderChange} />}
      {plan.length > 1 && (
        <Button type="button" size="sm" variant="outline" onClick={() => onChange(plan.map((e) => ({ ...ordered[0], segmentId: e.segmentId, repetitions: e.repetitions })))}>
          <Copy />{t("tasks.copyFirstToAll")}
        </Button>
      )}
      {ordered.map((entry, i) => {
        const label = sections?.find(s => s.id === entry.segmentId)?.label ?? "—";
        return (
          <section key={entry.segmentId ?? "whole"} className="space-y-4 border-t border-border pt-4 first:border-t-0 first:pt-0">
            {entry.segmentId !== undefined && <div className="flex items-center justify-between gap-2">
              <h3 className="font-serif text-lg font-semibold">{label}</h3>
              {order === "custom" && plan.length > 1 && onOrderChange && <SubtaskMoveButtons label={label} index={i} count={plan.length} onMove={to => {
                const next = [...plan];
                [next[i], next[to]] = [next[to], next[i]];
                onReorder(next);
              }} />}
            </div>}
            <BpmCoupler bpm={entry.bpm} noteVal={entry.noteVal} onChange={({ bpm, noteVal }) => patch(entry, { bpm, noteVal })} label={t("tasks.targetTempo")} />
            <MultiChipPicker label={t("tasks.layersToPractice")} options={layerOptions} value={entry.layers} onChange={(layers) => patch(entry, { layers })} emptyHint={t("tasks.defineLayersHint")} />
            <MultiChipPicker label={t("tasks.techniquesToFocus")} options={techniqueOptions} value={entry.techniques} onChange={(techniques) => patch(entry, { techniques })} emptyHint={t("tasks.addTechniquesHint")} />
            <RepetitionsEditor rows={entry.repetitions} modifiers={subject?.practiceModifiers} noteVal={entry.noteVal} onChange={repetitions => patch(entry, { repetitions })} />
          </section>
        );
      })}
    </div>
  );
}
