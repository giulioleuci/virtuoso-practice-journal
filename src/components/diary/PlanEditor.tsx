import { StyleSheet, View } from "react-native";
import { Copy, Link2, Unlink } from "@/ui/icons";
import type { Subject, SegmentEntry } from "@/domain/entities/common";
import type { Segment } from "@/domain/entities/library";
import { Input } from "@/components/ui/input";
import { useI18n } from "@/lib/i18n";
import { useSubjectOptions } from "@/presentation/hooks/useSubjectOptions";
import { Button } from "@/components/ui/button";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { entryKey, entryLabel, mergeEntries, orderSubtasks, splitEntry, withRepetitionMethods } from "@/domain/logic/plan";
import type { SubtaskOrder } from "@/domain/entities/task";
import { MethodsPicker } from "./MethodsField";
import { RepetitionsEditor } from "./RepetitionsEditor";
import { SubtaskMoveButtons, SubtaskOrderSelect } from "./SubtaskOrderFields";
import { Text } from "@/ui/elements";
import { colors, fonts, sizes, shared } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** Tempo, layers and techniques planned for each selected section of a task. */
export function PlanEditor({ plan, onChange, sections, subject, order, onOrderChange, onReorder = onChange }: {
  plan: SegmentEntry[]; onChange: (plan: SegmentEntry[]) => void; sections?: Segment[]; subject?: Subject;
  order?: SubtaskOrder; onOrderChange?: (order: SubtaskOrder) => void; onReorder?: (plan: SegmentEntry[]) => void;
}) {
  const { t, lang } = useI18n();
  const { layerOptions, techniqueOptions } = useSubjectOptions(subject);
  const ordered = orderSubtasks(plan, order, sections, lang);
  const patch = (entry: SegmentEntry, p: Partial<SegmentEntry>) => onChange(plan.map(e => e === entry ? { ...e, ...p } : e));
  const join = (a: SegmentEntry, b: SegmentEntry) => onChange(plan.flatMap(e => e === a ? [mergeEntries(a, b)] : e === b ? [] : [e]));
  const split = (group: SegmentEntry) => onChange(plan.flatMap(e => e === group ? splitEntry(group) : [e]));
  const labelOf = (entry: SegmentEntry) => entryLabel(entry, sections) ?? "—";

  return (
    <View style={styles.stack}>
      {order && onOrderChange && <SubtaskOrderSelect value={order} onChange={onOrderChange} />}
      {plan.length > 1 && (<Button style={shared.start} size="sm" variant="outline" onPress={() => onChange(plan.map((e) => ({ ...ordered[0], segmentId: e.segmentId, with: e.with, repetitions: e.repetitions })))}>
          <Copy />{t("tasks.copyFirstToAll")}
        </Button>)}
      {ordered.filter(e => e.segmentId !== undefined).length > 1 && <Text style={styles.xsMuted}>{t("tasks.joinHint")}</Text>}
      {ordered.map((entry, i) => {
        const label = labelOf(entry), previous = ordered[i - 1];
        return (
          <View key={entryKey(entry)} style={styles.ruledStack}>
            {entry.segmentId !== undefined && <View style={styles.rowBetween}>
              <Text style={styles.serifLargeSemibold} role="heading" aria-level={3}>{label}</Text>
              {/* Icons keep the header on one line: unlink splits this group, link joins this subtask with the one above. */}
              {!!entry.with?.length && (<Button size="icon" variant="ghost" aria-label={t("tasks.splitGroupLabel", { label })} onPress={() => split(entry)} textStyle={styles.muted}>
                  <Unlink />
                </Button>)}
              {previous?.segmentId !== undefined && (<Button size="icon" variant="ghost" aria-label={t("tasks.joinNextLabel", { a: labelOf(previous), b: label })} onPress={() => join(previous, entry)} textStyle={styles.muted}>
                  <Link2 />
                </Button>)}
              {order === "custom" && plan.length > 1 && onOrderChange && <SubtaskMoveButtons label={label} index={i} count={plan.length} onMove={to => {
                const next = [...plan];
                [next[i], next[to]] = [next[to], next[i]];
                onReorder(next);
              }} />}
            </View>}
            <LabelRow style={styles.stack2} textStyle={styles.xsMedium}>
              {t("tasks.blockMinutes")}
              <Input value={entry.minutes ?? ""} number onChangeText={(value) => patch(entry, { minutes: value === "" ? undefined : Math.min(180, Math.max(1, Math.round(Number(value)))) })} style={styles.numeric} />
            </LabelRow>
            <BpmCoupler bpm={entry.bpm} noteVal={entry.noteVal} onChange={({ bpm, noteVal }) => patch(entry, { bpm, noteVal })} label={t("tasks.targetTempo")} />
            <MultiChipPicker label={t("tasks.layersToPractice")} options={layerOptions} value={entry.layers} onChange={(layers) => patch(entry, { layers })} emptyHint={t("tasks.defineLayersHint")} />
            <MultiChipPicker label={t("tasks.techniquesToFocus")} options={techniqueOptions} value={entry.techniques} onChange={(techniques) => patch(entry, { techniques })} emptyHint={t("tasks.addTechniquesHint")} />
            <MethodsPicker options={subject?.practiceModifiers} methods={entry.methods} onChange={({ methods }) => patch(entry, { methods })} />
            <RepetitionsEditor rows={entry.repetitions} modifiers={subject?.practiceModifiers} noteVal={entry.noteVal}
              onChange={repetitions => patch(entry, { repetitions, methods: withRepetitionMethods(entry.methods, repetitions, subject?.practiceModifiers) })} />
          </View>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 24 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 16, gap: 16 },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 4 },
  serifLargeSemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.lg, flex: 1 },
  muted: { color: colors.mutedForeground },
  stack2: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], width: 112 },
});
