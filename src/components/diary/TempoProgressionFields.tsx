import { useEffect, useId, useState } from "react";
import { StyleSheet, View } from "react-native";
import type { NoteVal, TempoStep } from "@/domain/entities/common";
import { TEMPO_INCREASE_BASES, type TempoIncreaseBase, type TempoProgressionRule } from "@/domain/entities/tempoProgression";
import { NOTE_VALUES } from "@/domain/constants/noteValues";
import { tempoRuleSchema } from "@/lib/schemas";
import { useI18n } from "@/lib/i18n";
import { Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import { NativeSelect, Option } from "@/components/ui/select";
import { Grid, Text } from "@/ui/elements";
import { colors, fonts, sizes, useWide } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

type Draft = { successes: string; window: string; confidence: string; relaxation: string; increaseKind: "fixed" | "percent"; increaseValue: string; increaseBase: TempoIncreaseBase; increaseNote: NoteVal; decrease: boolean; failures: string; decreaseKind: "fixed" | "percent"; decreaseValue: string; decreaseNote: NoteVal; releaseClick: boolean };
export function TempoProgressionFields({ value, onChange, onValidityChange, disabled }: { value?: TempoProgressionRule; onChange: (value: TempoProgressionRule | undefined) => void; onValidityChange: (valid: boolean) => void; disabled?: boolean }) {
  const wide = useWide();
  const { t } = useI18n(), id = useId();
  const [enabled,setEnabled] = useState(value?.enabled ?? false);
  const [draft,setDraft] = useState<Draft>({ successes: String(value?.successes ?? 3), window: value?.window === undefined ? "" : String(value.window), confidence: String(value?.minConfidence ?? 4), relaxation: value?.minRelaxation === undefined ? "" : String(value.minRelaxation), increaseKind: value?.increase.kind ?? "fixed", increaseValue: String(value?.increase.value ?? 2), increaseBase: value?.increase.base ?? "gap", increaseNote: value?.increase.kind === "fixed" ? value.increase.noteVal : "quarter", decrease: !!value?.decrease, failures: String(value?.decrease?.failures ?? 2), decreaseKind: value?.decrease?.step.kind ?? "percent", decreaseValue: String(value?.decrease?.step.value ?? 5), decreaseNote: value?.decrease?.step.kind === "fixed" ? value.decrease.step.noteVal : "quarter", releaseClick: !!value?.releaseClick });
  const parse = (d: Draft) => {
    const step = (kind: "fixed" | "percent", amount: string, noteVal: NoteVal): TempoStep => kind === "fixed" ? { kind,value: Number(amount),noteVal } : { kind,value: Number(amount) };
    return tempoRuleSchema.safeParse({ enabled: true, releaseClick: d.releaseClick || undefined, successes: Number(d.successes), window: d.window === "" ? undefined : Number(d.window), minConfidence: Number(d.confidence), minRelaxation: d.relaxation === "" ? undefined : Number(d.relaxation), increase: { ...step(d.increaseKind,d.increaseValue,d.increaseNote), base: d.increaseKind === "percent" ? d.increaseBase : undefined }, decrease: d.decrease ? { failures: Number(d.failures), step: step(d.decreaseKind,d.decreaseValue,d.decreaseNote) } : undefined });
  };
  const valid = !enabled || parse(draft).success;
  useEffect(() => { onValidityChange(valid); return () => onValidityChange(true); }, [valid,onValidityChange]);
  const change = (patch: Partial<Draft>) => { const next = { ...draft,...patch }; setDraft(next); const parsed = parse(next); if (parsed.success) onChange({ ...parsed.data,enabled } as TempoProgressionRule); };
  const number = (key: "successes" | "window" | "confidence" | "relaxation" | "failures" | "increaseValue" | "decreaseValue", label: string, suffix?: string, decimal?: boolean) => <LabelRow style={styles.stack} textStyle={styles.small}>{t(`tempo.${label}`)}<View style={styles.row}><Input value={draft[key]} number={decimal ? "decimal" : true} onChangeText={(value) => change({ [key]: value })} />{suffix && <Text style={styles.box}>{suffix}</Text>}</View></LabelRow>;
  const stepFields = (prefix: "increase" | "decrease") => {
    const kind = prefix === "increase" ? draft.increaseKind : draft.decreaseKind;
    return <Grid columns={wide ? 2 : 1} gap={12}>
      <LabelRow style={styles.stack} textStyle={styles.small}>{t(`tempo.${prefix}Kind`)}<NativeSelect value={kind} onValueChange={(value) => change({ [`${prefix}Kind`]: value })}><Option value="fixed">{t("tempo.fixed")}</Option><Option value="percent">{t("tempo.percent")}</Option></NativeSelect></LabelRow>
      {number(`${prefix}Value`,`${prefix}Value`, kind === "percent" ? "%" : undefined, kind === "percent")}
      {prefix === "increase" && kind === "percent" && <LabelRow style={styles.stack} textStyle={styles.small}>{t("tempo.increaseBase")}<NativeSelect value={draft.increaseBase} onValueChange={(value) => change({ increaseBase: value as TempoIncreaseBase })}>{TEMPO_INCREASE_BASES.map(base => <Option key={base} value={base}>{t(`tempo.base.${base}`)}</Option>)}</NativeSelect></LabelRow>}
      {kind === "fixed" && <LabelRow style={styles.stack} textStyle={styles.small}>{t(`tempo.${prefix}Note`)}<NativeSelect value={draft[`${prefix}Note`]} onValueChange={(value) => change({ [`${prefix}Note`]: value })}>{NOTE_VALUES.map(note => <Option key={note} value={note}>{t(`note.${note}`)}</Option>)}</NativeSelect></LabelRow>}
    </Grid>;
  };
  return <View style={styles.ruledStack} role="group" pointerEvents={disabled ? "none" : "auto"}>
    <View style={styles.rowBetween}><LabelRow htmlFor={`${id}-enabled`} style={styles.grow} textStyle={styles.serifDisplaySemibold}>{t("tempo.title")}</LabelRow><Switch id={`${id}-enabled`} checked={enabled} onCheckedChange={on => { setEnabled(on); if (!on) onChange(value ? { ...value,enabled: false } : undefined); else { const result=parse(draft); if(result.success) onChange(result.data as TempoProgressionRule); } }} /></View>
    {enabled && <>
      <Grid columns={wide ? 2 : 1} gap={12}>{number("successes","successes")}{number("window","window")}{number("confidence","confidence")}{number("relaxation","relaxation")}</Grid>
      <Text style={styles.smallMuted}>{t("tempo.relaxationHint")}</Text>
      {draft.window === "" && <Text style={styles.smallMuted}>{t("tempo.consecutive")}</Text>}
      <Text style={styles.serifMedium} role="heading" aria-level={3}>{t("tempo.increase")}</Text>{stepFields("increase")}
      <View style={styles.rowBetween}><LabelRow htmlFor={`${id}-decrease`} style={styles.grow}>{t("tempo.decrease")}</LabelRow><Switch id={`${id}-decrease`} checked={draft.decrease} onCheckedChange={decrease => change({ decrease })} /></View>
      {draft.decrease && <>{number("failures","failures")}{stepFields("decrease")}</>}
      <View style={styles.rowBetween}><LabelRow htmlFor={`${id}-release`} style={styles.grow}>{t("tempo.releaseClick")}<Text style={styles.xsMuted}>{t("tempo.releaseClickHint")}</Text></LabelRow><Switch id={`${id}-release`} checked={draft.releaseClick} onCheckedChange={releaseClick => change({ releaseClick })} /></View>
      {!valid && <Text role="alert" style={styles.smallDestructive}>{t("tempo.invalidRule")}</Text>}
    </>}
  </View>;
}

const styles = StyleSheet.create({
  stack: { gap: 6 },
  small: { ...sizes.sm },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  box: { flexShrink: 1 },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingVertical: 20, gap: 16 },
  rowBetween: { minHeight: 44, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 16 },
  grow: { flex: 1 },
  serifDisplaySemibold: { fontFamily: fonts.serif, fontWeight: "600", ...sizes.xl },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  serifMedium: { fontFamily: fonts.serif, fontWeight: "500" },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  smallDestructive: { color: colors.destructive, ...sizes.sm },
});
