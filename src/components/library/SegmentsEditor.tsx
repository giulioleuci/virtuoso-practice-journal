import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { Plus, X, ArrowUp, ArrowDown } from "@/ui/icons";
import type { LibraryItem, SegmentInput } from "@/domain/entities/library";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label, LabelRow } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { tempoLabel } from "@/lib/format";
import { BpmCoupler } from "./BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { Pager } from "@/components/shared/Pager";
import { usePagination } from "@/hooks/usePagination";
import { useI18n } from "@/lib/i18n";
import { Details, Grid, Press, Summary, Text } from "@/ui/elements";
import { colors, radius, sizes } from "@/ui/theme";

interface Props {
  segments: SegmentInput[];
  onChange: (next: SegmentInput[]) => void;
  itemTempo?: Pick<LibraryItem, "targetBpm" | "noteVal">;
  layerOptions?: { value: string; label: string }[];
  /** Subject-defined techniques. */
  techniqueOptions?: { value: number; label: string }[];
}

export function SegmentsEditor({ segments, onChange, itemTempo, layerOptions = [], techniqueOptions = [] }: Props) {
  const { t } = useI18n();
  const pager = usePagination(segments, 5);
  const [draftLabel, setDraftLabel] = useState("");

  const addSegment = () => {
    const trimmed = draftLabel.trim();
    if (!trimmed) return;
    onChange([...segments, { label: trimmed, position: segments.length, layers: [], techniqueIds: [] }]);
    pager.setPage(Math.floor(segments.length / 5));
    setDraftLabel("");
  };

  const update = (i: number, patch: Partial<SegmentInput>) =>
    onChange(segments.map((s, idx) => (idx === i ? { ...s, ...patch } : s)));

  const remove = (i: number) => onChange(segments.filter((_, idx) => idx !== i).map((s, position) => ({ ...s, position })));

  const move = (i: number, dir: -1 | 1) => {
    const j = i + dir;
    if (j < 0 || j >= segments.length) return;
    const next = segments.slice();
    [next[i], next[j]] = [next[j], next[i]];
    onChange(next.map((s, position) => ({ ...s, position })));
  };

  return (
    <View style={styles.stack}>
      <Label textStyle={styles.xsMediumForeground}>
        {t("segments.label")}
      </Label>

      <View style={styles.cardRow}>
        <Input
          aria-label={t("segments.label")}
          value={draftLabel}
          placeholder={t("segments.placeholder")} onChangeText={setDraftLabel} onSubmit={addSegment} style={styles.box} />
        <Button size="icon" variant="ghost" onPress={addSegment} aria-label={t("common.add")}>
          <Plus />
        </Button>
      </View>

      {segments.length > 0 && (<>
        <View style={styles.ruled} role="list">
          {pager.pageItems.map((s, offset) => {
            const i = pager.page * 5 + offset;
            const labelInvalid = s.label.trim().length === 0;
            const barInvalid = (s.barStart !== undefined || s.barEnd !== undefined) && (s.barStart === undefined || s.barEnd === undefined || s.barEnd < s.barStart || !Number.isInteger(s.barStart) || !Number.isInteger(s.barEnd) || s.barStart < 0);
            return (
              <View key={s.id ?? `new-${i}`} style={styles.bordered} role="listitem">
                <Details>
                  <Summary style={styles.box2} textStyle={styles.smallMedium}>{s.label || t("segments.labelRequired")}</Summary>
                  <View style={styles.stack2}>
                <View style={styles.row}>
                  <Input
                    aria-label={t("segments.label")}
                    maxLength={140}
                    aria-invalid={labelInvalid}
                    value={s.label} onChangeText={(value) => update(i, { label: value })} style={[styles.box3, labelInvalid && styles.destructive]} />
                  <Press onPress={() => move(i, -1)} disabled={i === 0}
                    style={styles.row2} aria-label={t("segments.moveUp")} textStyle={styles.muted}>
                    <ArrowUp />
                  </Press>
                  <Press onPress={() => move(i, 1)} disabled={i === segments.length - 1}
                    style={styles.row2} aria-label={t("segments.moveDown")} textStyle={styles.muted}>
                    <ArrowDown />
                  </Press>
                  <Press onPress={() => remove(i)}
                    aria-label={`${t("common.delete")}: ${s.label}`}
                    style={styles.row2} textStyle={styles.muted}>
                    <X />
                  </Press>
                </View>
                {labelInvalid && <Text style={styles.xsDestructive}>{t("segments.labelRequired")}</Text>}

                <Grid columns={2} gap={12}>
                  {(["barStart", "barEnd"] as const).map(field => <LabelRow key={field} style={styles.stack3} textStyle={styles.xsMedium}>
                    {t(`segments.${field}`)}
                    <Input value={s[field] ?? ""} aria-invalid={barInvalid} aria-describedby={barInvalid ? `bars-${i}` : undefined} number onChangeText={(value) => update(i, { [field]: value === "" ? undefined : Number(value) })} />
                  </LabelRow>)}
                </Grid>
                {barInvalid && <Text id={`bars-${i}`} role="alert" style={styles.xsDestructive2}>{t("segments.barRangeError")}</Text>}
                <LabelRow style={styles.stack4} textStyle={styles.xsMedium}>
                  {t("segments.tempoSource")}
                  <Select value={s.targetBpm !== undefined || s.noteVal !== undefined ? "specific" : "inherited"} onValueChange={(value) => update(i, value === "inherited" ? { targetBpm: undefined, noteVal: undefined } : { targetBpm: itemTempo?.targetBpm ?? 60, noteVal: itemTempo?.noteVal ?? "quarter" })}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent>
                    <SelectItem value="inherited">{t("segments.inherited")}</SelectItem>
                    <SelectItem value="specific">{t("segments.specific")}</SelectItem>
                  </SelectContent></Select>
                </LabelRow>
                {s.targetBpm !== undefined || s.noteVal !== undefined ? <BpmCoupler bpm={s.targetBpm} noteVal={s.noteVal} onChange={({ bpm, noteVal }) => update(i, { targetBpm: bpm, noteVal })} label={t("segments.targetLabel")} /> : <Text style={styles.smallMuted}>{itemTempo?.targetBpm !== undefined ? tempoLabel(itemTempo.noteVal, itemTempo.targetBpm) : t("segments.noInheritedTempo")}</Text>}
                <LabelRow style={styles.stack4} textStyle={styles.xsMedium}>{t("segments.notes")}<Textarea maxLength={2000} value={s.notes ?? ""} onChangeText={(value) => update(i, { notes: value || undefined })} /></LabelRow>

                <MultiChipPicker
                  label={t("tasks.layers")}
                  options={layerOptions}
                  value={s.layers}
                  onChange={(layers) => update(i, { layers })}
                  emptyHint={t("tasks.defineLayersHint")} />

                <MultiChipPicker
                  selectionSummary
                  label={t("tasks.techniques")}
                  options={techniqueOptions}
                  value={s.techniqueIds ?? []}
                  onChange={(techniqueIds) => update(i, { techniqueIds })}
                  emptyHint={t("library.addTechniquesHint2")} />

                  </View>
                </Details>
              </View>
            );
          })}
        </View>
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
        </>)}
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 12 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  cardRow: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.border, borderRadius: radius.md, padding: 8, alignItems: "center", flexDirection: "row", gap: 8 },
  box: { borderBottomWidth: 0, backgroundColor: colors.transparent },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  bordered: { borderBottomWidth: 1, borderColor: colors.border, paddingVertical: 12 },
  box2: { minHeight: 44, paddingVertical: 8 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  stack2: { paddingTop: 8, gap: 12 },
  row: { alignItems: "center", flexDirection: "row", gap: 8 },
  box3: { borderBottomWidth: 0, backgroundColor: colors.transparent, paddingHorizontal: 0 },
  destructive: { color: colors.destructive },
  row2: { height: 44, width: 44, alignItems: "center", justifyContent: "center", flexDirection: "row" },
  muted: { color: colors.mutedForeground },
  xsDestructive: { color: colors.destructive, ...sizes.xs, marginTop: -4 },
  stack3: { gap: 4 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  xsDestructive2: { color: colors.destructive, ...sizes.xs },
  stack4: { gap: 6 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
});
