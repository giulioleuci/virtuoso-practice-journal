import { StyleSheet, View } from "react-native";
import { COMPOUND_NOTES, NOTE_GLYPH, SIMPLE_NOTES, type NoteVal } from "@/domain/constants/noteValues";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useI18n } from "@/lib/i18n";
import { FullRow, Grid, Press, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

interface Props {
  bpm: number | undefined;
  noteVal: NoteVal | undefined;
  onChange: (next: { bpm?: number; noteVal?: NoteVal }) => void;
  label?: string;
}

/** Tempo input: a bpm number plus the note value it is counted in (simple, then dotted for compound meters). */
export function BpmCoupler({ bpm, noteVal, onChange, label }: Props) {
  const { t } = useI18n();
  const note = (n: NoteVal) => (
    <Press
      key={n}
      aria-label={t(`note.${n}`)}
      aria-pressed={noteVal === n}
      onPress={() => onChange({ bpm, noteVal: n })}
      style={[styles.centered, noteVal === n && styles.panel]} textStyle={[styles.large, noteVal === n ? styles.primaryForeground : styles.foreground]}>
      {NOTE_GLYPH[n]}
    </Press>
  );
  return (
    <View style={styles.stack}>
      <Label textStyle={styles.xsMediumForeground}>{label ?? t("library.targetTempo")}</Label>
      <View style={styles.cardStack}>
        <View style={styles.row}>
          <Input
            value={bpm ?? ""}
            placeholder="—"
            aria-label={label ?? t("library.targetTempo")} number onChangeText={(value) => onChange({ bpm: value ? Number(value) : undefined, noteVal })} style={styles.numericDisplay} />
          <Text style={styles.xsMuted}>BPM</Text>
        </View>
        <Grid style={styles.ruled} role="group" aria-label={t("note.group")} columns={5} gap={4}>
          {SIMPLE_NOTES.map(note)}
          <FullRow><View aria-hidden style={styles.panel2} /></FullRow>
          {COMPOUND_NOTES.map(note)}
        </Grid>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  centered: { height: 44, minWidth: 44, borderRadius: radius.md, paddingHorizontal: 4, alignItems: "center", justifyContent: "center" },
  panel: { backgroundColor: colors.primary },
  large: { fontSize: 18, lineHeight: 18 },
  primaryForeground: { color: colors.primaryForeground },
  foreground: { color: colors.foreground },
  stack: { gap: 8 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  cardStack: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.border, borderRadius: radius.md, padding: 8, gap: 4 },
  row: { alignItems: "center", paddingHorizontal: 8, flexDirection: "row", gap: 8 },
  numericDisplay: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xl2, width: 96, borderBottomWidth: 0, backgroundColor: colors.transparent, paddingHorizontal: 0 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  ruled: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 4 },
  panel2: { height: 1, backgroundColor: colors.border },
});
