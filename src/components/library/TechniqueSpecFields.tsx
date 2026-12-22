import { StyleSheet, View } from "react-native";
import { isMinorSpec, keyInfo, TECHNIQUE_FAMILIES, TECHNIQUE_TYPES, type TechniqueSpec } from "@/domain/constants/keys";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Label, LabelRow } from "@/components/ui/label";
import { Switch } from "@/components/ui/switch";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { CircleOfFifths } from "./CircleOfFifths";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { Text } from "@/ui/elements";
import { colors, fonts, sizes, shared } from "@/ui/theme";

/** Scale, arpeggio or cadence in a key. A chosen family always carries a complete spec, so what is shown is what is saved. */
export function TechniqueSpecFields({ value, onChange, modifierOptions }: { value?: TechniqueSpec; onChange: (next: TechniqueSpec | undefined) => void; modifierOptions: string[] }) {
  const { t } = useI18n();
  const info = value && keyInfo(value.tonic, isMinorSpec(value));
  const patch = (change: Partial<TechniqueSpec>) => value && onChange({ ...value, ...change });
  return (
    <View style={styles.ruledStack}>
      <View style={styles.row} role="group">
        {TECHNIQUE_FAMILIES.map((family) => (
          <Button key={family} variant="outline" aria-pressed={value?.family === family}
            onPress={() => value?.family !== family && onChange({ family, tonic: value?.tonic ?? "C", type: TECHNIQUE_TYPES[family][0], modifiers: value?.modifiers })} style={[styles.grow, (value?.family === family) && styles.panel]} textStyle={(value?.family === family) && styles.primaryForeground}>
            {t(`technique.family.${family}`)}
          </Button>
        ))}
      </View>
      {value && <>
        <LabelRow style={styles.stack} textStyle={styles.xsMedium}>{t("technique.type")}
            <Select value={value.type} onValueChange={(type) => patch({ type })}><SelectTrigger aria-label={t("technique.type")}><SelectValue /></SelectTrigger>
              <SelectContent>{TECHNIQUE_TYPES[value.family].map((type) => <SelectItem key={type} value={type}>{t(`technique.${value.family}.${type}`)}</SelectItem>)}</SelectContent></Select>
        </LabelRow>
        <Text style={styles.xsMedium}>{t("technique.tonic")}</Text>
        <CircleOfFifths value={value.tonic} minor={isMinorSpec(value)} onChange={(tonic) => patch({ tonic })} />
        {value.family === "cadence" && (<View style={styles.rowBetween}>
            <Label htmlFor="technique-minor" textStyle={styles.small}>{t("technique.minor")}</Label>
            <Switch id="technique-minor" checked={value.minor === true} onCheckedChange={(minor) => patch({ minor })} />
          </View>)}
        {info && <Text style={styles.numericXsMuted}>{t("technique.keyInfo", {
          signature: info.signature === 0 ? "0" : t(info.signature > 0 ? "technique.sharps" : "technique.flats", { count: Math.abs(info.signature) }),
          relative: `${t(`pitch.${info.relative}`)}${isMinorSpec(value) ? "" : "m"}`,
          one: t(`pitch.${info.chords.one}`), four: t(`pitch.${info.chords.four}`), five: t(`pitch.${info.chords.five}`),
        })}</Text>}
        {modifierOptions.length > 0 && <MultiChipPicker label={t("technique.modifiers")} options={modifierOptions.map((m) => ({ value: m, label: m }))} value={value.modifiers ?? []} onChange={(modifiers) => patch({ modifiers: modifiers.length ? modifiers : undefined })} />}
        <Button style={shared.start} variant="ghost" onPress={() => onChange(undefined)}>{t("technique.clear")}</Button>
      </>}
    </View>
  );
}

const styles = StyleSheet.create({
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 16, gap: 12 },
  row: { flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  panel: { backgroundColor: colors.primary },
  primaryForeground: { color: colors.primaryForeground },
  stack: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  rowBetween: { minHeight: 44, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  small: { ...sizes.sm },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
});
