import { dropoutValue, parseDropout } from "@/domain/logic/dropout";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { SlidersHorizontal } from "@/ui/icons";
import { ACCENT_PATTERNS, BEAT_CHOICES, CLICK_CHOICES, DROPOUT_BARS, DROPOUT_STRENGTHS, METERS, type BeatAccent, type ClickLevel, type Dropout, type Meter } from "@/domain/constants/clickLevels";
import { COMPOUND_NOTES, NOTE_GLYPH, SIMPLE_NOTES, type NoteVal } from "@/domain/constants/noteValues";
import { meterLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Switch } from "@/components/ui/switch";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { ChoiceGroup } from "@/components/shared/ChoiceGroup";
import { Details, Grid, Summary, Text } from "@/ui/elements";
import { colors, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

export interface ClickOptionsProps {
  beatsPerBar: number;
  meter: Meter;
  noteVal: NoteVal;
  click: ClickLevel;
  dropout?: Dropout;
  polyBeats?: number;
  subdivisionPulse: boolean;
  subdivisionClicks: boolean;
  onBeats: (beats: number) => void;
  onPattern: (accents: BeatAccent[]) => void;
  onPoly: (beats?: number) => void;
  onMeter: (meter: Meter) => void;
  onNote: (noteVal: NoteVal) => void;
  onLevel: (level: ClickLevel) => void;
  onDropout: (dropout?: Dropout) => void;
  onPulse: (on: boolean) => void;
  onClicks: (on: boolean) => void;
}

/** One quiet row that names the current click setup and opens everything that shapes it in a bottom sheet. */
export function ClickOptions(p: ClickOptionsProps) {
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  const summary = [`${p.beatsPerBar}`, meterLabel(p.meter, t, true), NOTE_GLYPH[p.noteVal], t(`click.${p.click}`)].join(" · ");
  const title = t("practice.clickOptions");
  const dropoutOptions = [
    { value: "off", label: t("dropout.off") },
    ...DROPOUT_STRENGTHS.map((s) => ({ value: `random:${s}`, label: t(`dropout.${s}`) })),
    ...DROPOUT_BARS.map(([on, off]) => ({ value: `bars:${on}:${off}`, label: t("dropout.bars", { on, off }) })),
  ];
  return (
    <>
      <Button size="icon" variant="outline" onPress={() => setOpen(true)} aria-label={`${title}: ${summary}`}>
        <SlidersHorizontal />
      </Button>
      <ResponsiveSheet open={open} onOpenChange={setOpen} title={title} footer={<Button onPress={() => setOpen(false)}>{t("common.close")}</Button>}>
        <View>
          <Text style={styles.xsMediumMuted}>{t("practice.beatsPerBar")}</Text>
          <ChoiceGroup label={t("practice.beatsPerBar")} columns={5} value={p.beatsPerBar} disabled={p.meter.includes("+")} onChange={p.onBeats}
            options={BEAT_CHOICES.map((n) => ({ value: n, label: n }))} />
        </View>
        <View>
          <Text style={styles.xsMediumMuted}>{t("practice.meter")}</Text>
          <ChoiceGroup label={t("practice.meter")} columns={3} value={p.meter} onChange={p.onMeter}
            options={METERS.map((m) => ({ value: m, label: meterLabel(m, t, true), name: meterLabel(m, t) }))} />
        </View>
        <View>
          <Text style={styles.xsMediumMuted}>{t("practice.noteLabel")}</Text>
          <ChoiceGroup label={t("practice.noteLabel")} columns={4} value={p.noteVal} onChange={p.onNote}
            options={[...SIMPLE_NOTES, ...COMPOUND_NOTES].map((nv) => ({ value: nv, label: <Text style={styles.base}>{NOTE_GLYPH[nv]}</Text>, name: t(`note.${nv}`) }))} />
        </View>
        <View>
          <Text style={styles.xsMediumMuted}>{t("practice.clickLevel")}</Text>
          <ChoiceGroup label={t("practice.clickLevel")} columns={2} value={p.click} onChange={p.onLevel}
            options={CLICK_CHOICES.filter((l) => l !== "1-3" || p.beatsPerBar === 4 || p.click === "1-3").map((l) => ({ value: l, label: t(`click.${l}`) }))} />
        </View>
        <LabelRow style={styles.rowBetween} textStyle={styles.small}>{t("practice.subdivisionClicks")}<Switch checked={p.subdivisionClicks} onCheckedChange={p.onClicks} /></LabelRow>
        <LabelRow style={styles.rowBetween} textStyle={styles.small}>{t("practice.subdivisionPulse")}<Switch checked={p.subdivisionPulse} onCheckedChange={p.onPulse} /></LabelRow>
        <Details style={styles.ruled}>
          <Summary style={styles.box} textStyle={styles.smallMediumMuted}>{t("practice.moreClickOptions")}</Summary>
          <View style={styles.stack}>
            <View>
              <Text style={styles.xsMediumMuted}>{t("metronome.patterns")}</Text>
              <Grid columns={3} gap={6}>
                {Object.entries(ACCENT_PATTERNS).map(([name, pattern]) => (
                  <Button key={name} variant="outline" onPress={() => p.onPattern([...pattern])} style={styles.padded} textStyle={styles.small}>{t(`pattern.${name}`)}</Button>
                ))}
              </Grid>
            </View>
            <View>
              <Text style={styles.xsMediumMuted}>{t("metronome.secondVoice")}</Text>
              <ChoiceGroup label={t("metronome.secondVoice")} columns={3} value={String(p.polyBeats ?? "off")} onChange={(v) => p.onPoly(v === "off" ? undefined : Number(v))}
                options={[{ value: "off", label: t("metronome.secondVoiceOff") }, ...[2, 3, 4, 5, 7].map((n) => ({ value: String(n), label: t("metronome.secondVoiceBeats", { count: n }) }))]} />
            </View>
            <View>
              <Text style={styles.xsMediumMuted}>{t("dropout.title")}</Text>
              <ChoiceGroup label={t("dropout.title")} columns={2} value={dropoutValue(p.dropout)} onChange={(v) => p.onDropout(parseDropout(v))} options={dropoutOptions} />
            </View>
          </View>
        </Details>
      </ResponsiveSheet>
    </>
  );
}

const styles = StyleSheet.create({
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs, marginBottom: 6 },
  base: { fontSize: 16, lineHeight: 16 },
  rowBetween: { minHeight: 44, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  small: { ...sizes.sm },
  ruled: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 4 },
  box: { minHeight: 44, paddingVertical: 12 },
  smallMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.sm },
  stack: { paddingVertical: 8, gap: 16 },
  padded: { paddingHorizontal: 6 },
});
