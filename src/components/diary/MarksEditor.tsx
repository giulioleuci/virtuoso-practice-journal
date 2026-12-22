import { StyleSheet, View } from "react-native";
import { ApplyRatings } from "@/components/diary/ApplyRatings";
import { markRows, type MarkEditorProps } from "@/components/diary/markRows";
import { withRepetitionMethods } from "@/domain/logic/plan";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { useI18n } from "@/lib/i18n";
import { BpmCoupler } from "@/components/library/BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { RatingFields } from "@/components/shared/RatingFields";
import { AssistedChoice, MethodChips } from "./MethodsField";
import { RepetitionsEditor } from "./RepetitionsEditor";
import { Switch } from "@/components/ui/switch";
import { Details, Rows, Summary, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** One row per section: tempo and confidence first, optional context and skills on demand. */
export function MarksEditor(props: MarkEditorProps) {
  const { marks, onChange, layerOptions, techniqueOptions, modifiers, isTheory, showTempo = !isTheory } = props;
  const { t } = useI18n();
  const { rows, patch, setStudied } = markRows(props);

  return (
    <Rows pad={20}>
      {rows.map(({ id, label }) => {
        const m = marks.find((x) => x.segmentId === id);
        return (
          <View key={id ?? "whole"} aria-label={label || undefined} style={styles.stack} role="region">
            {id !== undefined && (<View style={styles.rowBetween}>
                <Text style={styles.serifLargeSemibold} role="heading" aria-level={2}>{label}</Text>
                <LabelRow style={styles.row} textStyle={styles.small}>
                  <Switch checked={!!m} onCheckedChange={(on) => setStudied(id, on)} aria-label={`${label}: ${t("rating.studied")}`} />
                  {m ? t("rating.studied") : t("rating.notStudied")}
                </LabelRow>
              </View>)}
            {m && (<>
                <RatingFields mark={m} onChange={(p) => patch(id, p)} requireRatings={false}>
                  {showTempo && (
                    <Details open={m.bpm !== undefined || m.targetBpm !== undefined} style={styles.ruled}>
                      <Summary style={styles.box} textStyle={styles.smallMedium}>{t(m.bpm === undefined && m.targetBpm === undefined ? "session.addTempo" : "session.bpmReached")}</Summary>
                      {m.targetBpm !== undefined && <Text style={styles.numericXsMuted}>{t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</Text>}
                      <BpmCoupler bpm={m.bpm} noteVal={m.noteVal} onChange={({ bpm, noteVal }) => patch(id, { bpm, noteVal })} label={t("session.bpmReached")} />
                    </Details>
                  )}
                </RatingFields>
                <ApplyRatings mark={m} marks={marks} onChange={onChange} />
                <RepetitionsEditor mode="log" rows={m.repetitions} modifiers={modifiers} noteVal={m.noteVal ?? m.targetNoteVal} onChange={repetitions => patch(id, { repetitions, methods: withRepetitionMethods(m.methods, repetitions, modifiers) })} />
                <MethodChips options={modifiers} methods={m.methods} assisted={m.assisted} onChange={(p) => patch(id, p)} />
                <AssistedChoice methods={m.methods} assisted={m.assisted} onChange={(p) => patch(id, p)} />
                <Details open={isTheory} style={styles.ruled2}>
                  <Summary style={styles.box2} textStyle={styles.smallMediumMuted}>
                    {t("session.editWorkedOn", { layers: m.layers.length, techniques: m.techniques.length })}
                  </Summary>
                  <View style={styles.stack2}>
                    <MultiChipPicker label={t("session.layers")} options={layerOptions} value={m.layers} onChange={(layers) => patch(id, { layers })} />
                    <MultiChipPicker label={t("session.techniquesPracticed")} options={techniqueOptions} value={m.techniques} onChange={(techniques) => patch(id, { techniques })} />
                  </View>
                </Details>
              </>)}
          </View>
        );
      })}
    </Rows>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 20 },
  rowBetween: { flexWrap: "wrap", alignItems: "baseline", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  serifLargeSemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 18, lineHeight: 22.5, flexShrink: 1 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
  small: { ...sizes.sm },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  box: { minHeight: 48, paddingVertical: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, marginBottom: 8 },
  ruled2: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 12 },
  box2: { minHeight: 44, paddingVertical: 12 },
  smallMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.sm },
  stack2: { marginTop: 12, gap: 16 },
});
