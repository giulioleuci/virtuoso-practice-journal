import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { ChevronRight, Pencil, Plus, Trash2 } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { BPM_MAX, BPM_MIN, NOTE_GLYPH, NOTE_VALUES } from "@/domain/constants/noteValues";
import type { NoteVal, PracticeRepetition } from "@/domain/entities/common";
import { useI18n } from "@/lib/i18n";
import { usePagination } from "@/hooks/usePagination";
import { Pager } from "@/components/shared/Pager";
import { NativeSelect, Option } from "@/components/ui/select";
import { Details, Grid, Press, Rows, Summary, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";
import { Checkbox } from "@/components/ui/checkbox";

interface Props {
  rows?: PracticeRepetition[];
  modifiers?: string[];
  onChange: (rows: PracticeRepetition[]) => void;
  mode?: "plan" | "log" | "practice";
  noteVal?: NoteVal;
}

export function RepetitionsEditor({ rows = [], modifiers = [], onChange, mode = "plan", noteVal = "quarter" }: Props) {
  const { t } = useI18n();
  const [editing, setEditing] = useState<string>();
  const patch = (id: string, value: Partial<PracticeRepetition>) =>
    onChange(rows.map(row => row.id === id ? { ...row, ...value } : row));
  const add = () => {
    const id = crypto.randomUUID();
    onChange([...rows, { id, fragment: "", count: mode === "plan" ? 1 : 0, modifiers: [] }]);
    setEditing(id);
  };

  const body = <>
      <Rows>
        {rows.map(row => {
          const label = row.fragment.trim() || t("reps.whole");
          const isEditing = editing === row.id;
          const options = [...modifiers.map(name => row.modifiers.find(selected => selected.toLowerCase() === name.toLowerCase()) ?? name),
            ...row.modifiers.filter(name => !modifiers.some(option => option.toLowerCase() === name.toLowerCase()))];
          return (
            <View key={row.id} style={styles.padded}>
              <View style={styles.row}>
                <Press style={styles.grow} aria-expanded={isEditing} onPress={() => setEditing(isEditing ? undefined : row.id)} textStyle={styles.text}>
                  <View style={styles.row2}>
                    <Text style={styles.smallMedium}>{label}</Text>
                    <Pencil style={styles.spaced} size={14} color={colors.mutedForeground} />
                  </View>
                  <Text style={styles.xsMuted}>
                    {[...row.modifiers, row.bpm === undefined ? undefined : `${NOTE_GLYPH[row.noteVal ?? noteVal]} ${row.bpm} BPM`].filter(Boolean).join(" · ") || t("reps.details")}
                  </Text>
                </Press>
                <View style={styles.row3}>
                  <Input
                    aria-label={`${t("reps.count")} · ${label}`} value={row.count} number onChangeText={(value) => {
                      const count = parseFloat(value);
                      if (!value) patch(row.id, { count: mode === "plan" ? 1 : 0 });
                      else if (Number.isSafeInteger(count) && count >= (mode === "plan" ? 1 : 0)) patch(row.id, { count });
                    }} style={styles.numeric} />
                  {row.targetCount !== undefined && <Text style={styles.numericXsMuted} aria-label={t("reps.goal", { n: row.targetCount })}>/ {row.targetCount}</Text>}
                </View>
                {mode === "practice" && <Button variant="outline"
                  aria-label={`${t("reps.increment")} · ${label}`} disabled={row.count >= Number.MAX_SAFE_INTEGER}
                  onPress={() => patch(row.id, { count: row.count + 1 })} style={styles.padded2} textStyle={styles.numeric2}>+1</Button>}
              </View>
              {isEditing && <View style={styles.stack}>
                <LabelRow style={styles.stack2} textStyle={styles.small}>
                  {t("reps.fragment")}
                  <Input value={row.fragment} placeholder={t("reps.whole")} maxLength={120} onChangeText={(value) => patch(row.id, { fragment: value })} style={styles.sized} />
                </LabelRow>
                <Grid columns={2} gap={8}>
                  <LabelRow style={styles.stack2} textStyle={styles.small}>
                    {t("reps.bpm")}
                    <Input value={row.bpm ?? ""} placeholder="—" number onChangeText={(value) => {
                        const bpm = parseFloat(value);
                        if (!value) patch(row.id, { bpm: undefined, noteVal: undefined });
                        else if (Number.isInteger(bpm) && bpm >= BPM_MIN && bpm <= BPM_MAX) patch(row.id, { bpm, noteVal: row.noteVal ?? noteVal });
                      }} style={styles.numeric3} />
                  </LabelRow>
                  <LabelRow style={styles.stack2} textStyle={styles.small}>
                    {t("practice.noteLabel")}
                    <NativeSelect disabled={row.bpm === undefined} value={row.noteVal ?? noteVal} onValueChange={(value) => patch(row.id, { noteVal: value as NoteVal })}>
                      {NOTE_VALUES.map(note => <Option key={note} value={note}>{NOTE_GLYPH[note]} {t(`note.${note}`)}</Option>)}
                    </NativeSelect>
                  </LabelRow>
                </Grid>
                <ModifierChoices key={row.id} options={options} selected={row.modifiers} onChange={modifiers => patch(row.id, { modifiers })} />
                <Button variant="ghost" onPress={() => onChange(rows.filter(entry => entry.id !== row.id))} style={styles.box} textStyle={styles.destructive}>
                  <Trash2 />{t("common.remove")}
                </Button>
              </View>}
            </View>
          );
        })}
      </Rows>
      <Button variant="outline" onPress={add} style={styles.spaced2}><Plus />{t("reps.add")}</Button>
    </>;
  // Practice mode shows the fragments in their own tab, already titled and counted there.
  if (mode === "practice") return <View>{body}</View>;

  return (
    <Details style={styles.ruled}>
      <Summary style={styles.rowBetween} marker={false} textStyle={styles.smallMedium2}>
        <View style={styles.box2}><Text>{t("reps.title")}</Text>{rows.length > 0 && <Text style={styles.numericMuted}>{rows.reduce((total, row) => total + row.count, 0)}</Text>}</View>
        <ChevronRight color={colors.mutedForeground} />
      </Summary>
      {body}
    </Details>
  );
}

/** Modifier checkboxes, four per page so a long subject list never buries the row's other fields. */
function ModifierChoices({ options, selected, onChange }: { options: string[]; selected: string[]; onChange: (modifiers: string[]) => void }) {
  const { t } = useI18n();
  const pager = usePagination(options, 4);
  return (
    <View role="group">
      <Text style={styles.small}>{t("reps.modifiers")}</Text>
      {!options.length && <Text style={styles.smallMuted}>{t("reps.configure")}</Text>}
      {pager.pageItems.map(name => <LabelRow key={name} style={styles.borderedRow} textStyle={styles.small}>
        <Checkbox checked={selected.includes(name)} onCheckedChange={(checked) => onChange(checked ? [...selected, name] : selected.filter(value => value !== name))} style={styles.sized2} />
        {name}
      </LabelRow>)}
      <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} style={styles.padded3} />
    </View>
  );
}

const styles = StyleSheet.create({
  padded: { paddingVertical: 8 },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  grow: { minHeight: 48, flex: 1, borderRadius: radius.sm, paddingVertical: 4 },
  text: { textAlign: "left" },
  row2: { alignItems: "flex-start", flexDirection: "row", gap: 6 },
  smallMedium: { fontWeight: "500", ...sizes.sm, flexShrink: 1 },
  spaced: { marginTop: 2 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  row3: { alignItems: "center", flexDirection: "row", gap: 4 },
  numeric: { textAlign: "center", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], height: 48, width: 68, paddingHorizontal: 8 },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  padded2: { minWidth: 48, paddingHorizontal: 8 },
  numeric2: { fontFamily: fonts.numeric },
  stack: { paddingBottom: 8, paddingTop: 12, gap: 12 },
  stack2: { gap: 4 },
  small: { ...sizes.sm },
  sized: { height: 48 },
  numeric3: { fontFamily: fonts.numeric, height: 48 },
  box: { alignSelf: "flex-start" },
  destructive: { color: colors.destructive },
  spaced2: { marginVertical: 8, alignSelf: "flex-start" },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  rowBetween: { minHeight: 48, alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  smallMedium2: { fontWeight: "500", ...sizes.sm },
  box2: { flexShrink: 1 },
  numericMuted: { fontFamily: fonts.numeric, color: colors.mutedForeground, marginLeft: 8 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, marginTop: 4 },
  borderedRow: { minHeight: 48, alignItems: "center", borderBottomWidth: 1, borderColor: colors.border, paddingVertical: 8, flexDirection: "row", gap: 12 },
  sized2: { height: 20, width: 20 },
  padded3: { paddingTop: 4 },
});
