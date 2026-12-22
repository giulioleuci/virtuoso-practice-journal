import { useState } from "react";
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
import { Div, Form, P, Ul, Li, Button as HtmlButton, Span } from "@/ui/html";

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
    <ResponsiveSheet open={open} onOpenChange={onOpenChange} title={t("metronome.presets")} footer={
      <Div className="grid w-full gap-3">
        <Form className="flex gap-2" onSubmit={(e) => { e.preventDefault(); if (name.trim()) void save([...presets, { ...current, id: crypto.randomUUID(), name: name.trim() }]); }}>
          <Input aria-label={t("presets.name")} value={name} maxLength={60} onChange={(e) => setName(e.target.value)} className="min-h-11" />
          <Button type="submit" className="min-h-11 shrink-0">{t("presets.save")}</Button>
        </Form>
        <Div className="grid grid-cols-2 gap-2">
          <Button type="button" variant="outline" className="min-h-11" onClick={() => void importFile()}>{t("presets.import")}</Button>
          <Button type="button" variant="outline" className="min-h-11" disabled={!presets.length} onClick={() => void exportFile()}>{t("presets.export")}</Button>
        </Div>
      </Div>
    }>
      {presets.length === 0 && <P className="text-sm text-muted-foreground">{t("presets.empty")}</P>}
      <Ul className="divide-y divide-border">
        {presets.map((p) => (
          <Li key={p.id} className="flex items-center gap-1">
            {renaming?.id === p.id ? (
              <Input autoFocus aria-label={t("presets.rename")} value={renaming.value} maxLength={60} className="min-h-11"
                onChange={(e) => setRenaming({ id: p.id, value: e.target.value })} onBlur={() => setRenaming(undefined)}
                onKeyDown={(e) => { if (e.key === "Enter" && !e.nativeEvent.isComposing) rename(); if (e.key === "Escape") setRenaming(undefined); }} />
            ) : (
              <HtmlButton type="button" className="flex min-h-12 min-w-0 flex-1 flex-col items-start justify-center text-left" onClick={() => { onLoad(p); onOpenChange(false); }}>
                <Span className="max-w-full truncate text-sm font-medium">{p.name}</Span>
                <Span className="font-numeric text-xs tabular-nums text-muted-foreground">{p.bpm} · {p.beatsPerBar} · {meterLabel(p.meter, t, true)}</Span>
              </HtmlButton>
            )}
            <DropdownMenu>
              <DropdownMenuTrigger asChild><Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0" aria-label={`${t("common.more")}: ${p.name}`}><MoreVertical /></Button></DropdownMenuTrigger>
              <DropdownMenuContent align="end">
                <DropdownMenuItem onSelect={() => setRenaming({ id: p.id, value: p.name })}>{t("presets.rename")}</DropdownMenuItem>
                <DropdownMenuItem onSelect={() => void duplicate(p)}>{t("presets.duplicate")}</DropdownMenuItem>
                <DropdownMenuItem onSelect={() => void remove(p)}>{t("presets.delete")}</DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </Li>
        ))}
      </Ul>
    </ResponsiveSheet>
  );
}
