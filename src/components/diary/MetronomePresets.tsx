import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { MoreVertical } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { Button } from "@/components/ui/button";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { Input } from "@/components/ui/input";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import type { MetronomePreset } from "@/domain/entities/profile";
import { meterLabel } from "@/lib/format";
import { applicationCommands } from "@/lib/applicationCommands";
import { useI18n } from "@/lib/i18n";
import { profileService } from "@/lib/services";
import { useProfile } from "@/presentation/hooks/useEntities";
import { useDeleteWithUndo } from "@/presentation/utils/deleteWithUndo";
import { useOnChange } from "@/hooks/useOnChange";
import { Grid, Press, Rows, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";

type Props = { open: boolean; onOpenChange: (open: boolean) => void; current: Omit<MetronomePreset, "id" | "name">; onLoad: (preset: MetronomePreset) => void };

/** Saved metronome setups: load, rename, duplicate, delete with undo, and share as a file. */
export function PresetsSheet({ open, onOpenChange, current, onLoad }: Props) {
  const { t } = useI18n();
  const presets = useProfile()?.metronomePresets ?? [];
  const deleteWithUndo = useDeleteWithUndo();
  const store = (next: MetronomePreset[]) => profileService.update({ metronomePresets: next });
  const save = (next: MetronomePreset[]) => store(next).catch(() => toast.error(t("errors.couldNotSave")));
  const suggested = t("metronome.presetName", { beats: current.beatsPerBar, meter: meterLabel(current.meter, t, true), bpm: current.bpm });
  const [name, setName] = useState(suggested);
  useOnChange([open, suggested], () => { if (open) setName(suggested); });
  const [renaming, setRenaming] = useState<{ id: string; value: string }>();

  const rename = () => {
    const value = renaming?.value.trim();
    if (renaming && value) void save(presets.map((p) => p.id === renaming.id ? { ...p, name: value } : p));
    setRenaming(undefined);
  };
  const duplicate = (p: MetronomePreset) => save(presets.flatMap((x) => x.id === p.id ? [x, { ...x, id: crypto.randomUUID(), name: `${x.name} 2` }] : [x]));
  const remove = (p: MetronomePreset) => deleteWithUndo({ remove: () => store(presets.filter((x) => x.id !== p.id)), restore: () => store(presets), message: t("presets.deleted") });
  const importFile = async () => {
    let imported;
    try { imported = await applicationCommands.presets.import(); } catch { return void toast.error(t("presets.importInvalid")); }
    if (!imported) return;
    await save([...presets, ...imported]);
    toast.success(t("presets.imported", { count: imported.length }));
  };
  const exportFile = () => applicationCommands.presets.export(presets);

  return (
    <ResponsiveSheet open={open} onOpenChange={onOpenChange} title={t("metronome.presets")} footer={<View style={styles.stack}>
        <View style={styles.row}>
          <Input aria-label={t("presets.name")} value={name} maxLength={60} onChangeText={setName} onSubmit={() => { if (name.trim()) void save([...presets, { ...current, id: crypto.randomUUID(), name: name.trim() }]); }} />
          <Button onPress={() => { if (name.trim()) void save([...presets, { ...current, id: crypto.randomUUID(), name: name.trim() }]); }}>{t("presets.save")}</Button>
        </View>
        <Grid columns={2} gap={8}>
          <Button variant="outline" onPress={() => void importFile()}>{t("presets.import")}</Button>
          <Button variant="outline" disabled={!presets.length} onPress={() => void exportFile()}>{t("presets.export")}</Button>
        </Grid>
      </View>}>
      {presets.length === 0 && <Text style={styles.smallMuted}>{t("presets.empty")}</Text>}
      <Rows role="list">
        {presets.map((p) => (
          <View key={p.id} style={styles.row2} role="listitem">
            {renaming?.id === p.id ? (<Input autoFocus aria-label={t("presets.rename")} value={renaming.value} maxLength={60} onSubmit={rename} onBlur={() => setRenaming(undefined)} onChangeText={(next) => setRenaming({ id: p.id, value: next })} />) : (<Press style={styles.grow} onPress={() => { onLoad(p); onOpenChange(false); }} textStyle={styles.text}>
                <Text style={styles.smallMedium} numberOfLines={1}>{p.name}</Text>
                <Text style={styles.numericXsMuted}>{p.bpm} · {p.beatsPerBar} · {meterLabel(p.meter, t, true)}</Text>
              </Press>)}
            <DropdownMenu>
              <DropdownMenuTrigger><Button size="icon" variant="ghost" aria-label={`${t("common.more")}: ${p.name}`}><MoreVertical /></Button></DropdownMenuTrigger>
              <DropdownMenuContent align="end">
                <DropdownMenuItem onPress={() => setRenaming({ id: p.id, value: p.name })}>{t("presets.rename")}</DropdownMenuItem>
                <DropdownMenuItem onPress={() => void duplicate(p)}>{t("presets.duplicate")}</DropdownMenuItem>
                <DropdownMenuItem onPress={() => void remove(p)}>{t("presets.delete")}</DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </View>
        ))}
      </Rows>
    </ResponsiveSheet>
  );
}

const styles = StyleSheet.create({
  stack: { width: "100%", gap: 12 },
  row: { flexDirection: "row", gap: 8 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  row2: { alignItems: "center", flexDirection: "row", gap: 4 },
  grow: { minHeight: 48, flex: 1, alignItems: "flex-start", justifyContent: "center" },
  text: { textAlign: "left" },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  numericXsMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.xs },
});
