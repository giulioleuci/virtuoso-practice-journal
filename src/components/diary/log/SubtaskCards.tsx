import { StyleSheet, View } from "react-native";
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
import { Rows, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** One compact card per subtask (or one whole-scope card): studied switch, the confidence stars on one row, a tempo row and a "More" row for everything optional. */
export function SubtaskCards(props: MarkEditorProps) {
  const { marks, onChange, layerOptions, techniqueOptions, modifiers, isTheory, showTempo = !isTheory, showErrors = false } = props;
  const { t } = useI18n();
  const { rows, patch, setStudied } = markRows(props);
  const studied = rows.filter(({ id }) => marks.some((m) => m.segmentId === id)).length;

  return (
    <View>
      {rows.length > 1 && <Text style={styles.xsMediumMuted} aria-live="polite">{t("log.partsStudied", { done: studied, total: rows.length })}</Text>}
      <Rows pad={16}>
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
            <View key={id ?? "whole"} aria-label={label || undefined} style={styles.stack} role="region">
              {id !== undefined && (<View style={styles.rowBetween}>
                  <Text style={styles.serifLargeSemibold} role="heading" aria-level={2}>{label}</Text>
                  <LabelRow style={styles.row} textStyle={styles.small}>
                    <Switch checked={!!m} onCheckedChange={(on) => setStudied(id, on)} aria-label={`${label}: ${t("rating.studied")}`} />
                    {m ? t("rating.studied") : t("rating.notStudied")}
                  </LabelRow>
                </View>)}
              {m && (<>
                  <RatingFields mark={m} onChange={(p) => patch(id, p)} compact part="confidence" showErrors={showErrors} />
                  {showTempo && (<EditSection label={t("session.bpmReached")} title={`${label ? `${label} · ` : ""}${t("session.bpmReached")}`}
                      summary={m.bpm !== undefined ? <Text style={styles.numeric}>{tempoLabel(m.noteVal, m.bpm)}{m.targetBpm !== undefined && <Text style={styles.muted}> · {t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</Text>}</Text> : t("session.addTempo")}>
                      {m.targetBpm !== undefined && <Text style={styles.numericXsMuted}>{t("diary.targetBpm", { note: NOTE_GLYPH[m.targetNoteVal ?? "quarter"], bpm: m.targetBpm })}</Text>}
                      <BpmCoupler bpm={m.bpm} noteVal={m.noteVal} onChange={({ bpm, noteVal }) => patch(id, { bpm, noteVal })} label={t("session.bpmReached")} />
                    </EditSection>)}
                  <MethodChips options={modifiers} methods={m.methods} assisted={m.assisted} onChange={(p) => patch(id, p)} />
                  <AssistedChoice methods={m.methods} assisted={m.assisted} showError={showErrors} onChange={(p) => patch(id, p)} />
                  <EditSection label={t("log.other")} title={`${label ? `${label} · ` : ""}${t("log.other")}`} summary={more ? <Text style={styles.text} numberOfLines={2}>{more}</Text> : "—"}>
                    <RatingFields mark={m} onChange={(p) => patch(id, p)} compact part="extras" />
                    <RepetitionsEditor mode="log" rows={m.repetitions} modifiers={modifiers} noteVal={m.noteVal ?? m.targetNoteVal} onChange={(repetitions) => patch(id, { repetitions, methods: withRepetitionMethods(m.methods, repetitions, modifiers) })} />
                    <MultiChipPicker label={t("session.layers")} options={layerOptions} value={m.layers} onChange={(layers) => patch(id, { layers })} />
                    <MultiChipPicker label={t("session.techniquesPracticed")} options={techniqueOptions} value={m.techniques} onChange={(techniques) => patch(id, { techniques })} />
                    <ApplyRatings mark={m} marks={marks} onChange={onChange} />
                  </EditSection>
                </>)}
            </View>
          );
        })}
      </Rows>
    </View>
  );
}

const styles = StyleSheet.create({
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs, marginBottom: 8 },
  stack: { gap: 4 },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  serifLargeSemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 18, lineHeight: 22.5, flexShrink: 1 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8 },
  small: { ...sizes.sm },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  muted: { fontWeight: "400", color: colors.mutedForeground },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
  text: { fontWeight: "400" },
});
