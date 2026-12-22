import { useState } from "react";
import { ChevronRight, Pencil, Plus, Trash2 } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { BPM_MAX, BPM_MIN, NOTE_GLYPH, NOTE_VALUES } from "@/domain/constants/noteValues";
import type { NoteVal, PracticeRepetition } from "@/domain/entities/common";
import { useI18n } from "@/lib/i18n";
import { nativeSelect } from "./WhenFields";
import { usePagination } from "@/hooks/usePagination";
import { Pager } from "@/components/shared/Pager";
import { Div, Button as HtmlButton, Span, Label, Details, Summary, Fieldset, Legend, P } from "@/ui/html";
import { NativeSelect, Option } from "@/components/ui/select";
import { Input as HtmlInput } from "@/ui/input";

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
      <Div className="divide-y divide-border">
        {rows.map(row => {
          const label = row.fragment.trim() || t("reps.whole");
          const isEditing = editing === row.id;
          const options = [...modifiers.map(name => row.modifiers.find(selected => selected.toLowerCase() === name.toLowerCase()) ?? name),
            ...row.modifiers.filter(name => !modifiers.some(option => option.toLowerCase() === name.toLowerCase()))];
          return (
            <Div key={row.id} className="min-w-0 py-2">
              <Div className="flex min-w-0 items-center gap-2">
                <HtmlButton type="button" className="min-h-12 min-w-0 flex-1 rounded-sm py-1 text-left hover:bg-accent/40" aria-expanded={isEditing} onClick={() => setEditing(isEditing ? undefined : row.id)}>
                  <Span className="flex items-start gap-1.5 text-sm font-medium">
                    <Span className="min-w-0 wrap-anywhere">{label}</Span>
                    <Pencil className="mt-0.5 h-3.5 w-3.5 shrink-0 text-muted-foreground" aria-hidden />
                  </Span>
                  <Span className="block wrap-anywhere text-xs text-muted-foreground">
                    {[...row.modifiers, row.bpm === undefined ? undefined : `${NOTE_GLYPH[row.noteVal ?? noteVal]} ${row.bpm} BPM`].filter(Boolean).join(" · ") || t("reps.details")}
                  </Span>
                </HtmlButton>
                <Div className="flex shrink-0 items-center gap-1">
                  <Input className="h-12 w-17 px-2 text-center font-numeric tabular-nums" type="number" inputMode="numeric"
                    aria-label={`${t("reps.count")} · ${label}`} min={mode === "plan" ? 1 : 0} max={Number.MAX_SAFE_INTEGER} value={row.count}
                    onChange={event => {
                      const count = event.target.valueAsNumber;
                      if (!event.target.value) patch(row.id, { count: mode === "plan" ? 1 : 0 });
                      else if (Number.isSafeInteger(count) && count >= (mode === "plan" ? 1 : 0)) patch(row.id, { count });
                    }} />
                  {row.targetCount !== undefined && <Span className="font-numeric tabular-nums text-xs text-muted-foreground" aria-label={t("reps.goal", { n: row.targetCount })}>/ {row.targetCount}</Span>}
                </Div>
                {mode === "practice" && <Button type="button" variant="outline" className="h-12 min-w-12 shrink-0 px-2 font-numeric"
                  aria-label={`${t("reps.increment")} · ${label}`} disabled={row.count >= Number.MAX_SAFE_INTEGER}
                  onClick={() => patch(row.id, { count: row.count + 1 })}>+1</Button>}
              </Div>
              {isEditing && <Div className="grid gap-3 pb-2 pt-3">
                <Label className="grid gap-1 text-sm">
                  {t("reps.fragment")}
                  <Input className="h-12" value={row.fragment} placeholder={t("reps.whole")} maxLength={120} onChange={event => patch(row.id, { fragment: event.target.value })} />
                </Label>
                <Div className="grid grid-cols-2 gap-2">
                  <Label className="grid gap-1 text-sm">
                    {t("reps.bpm")}
                    <Input className="h-12 font-numeric" type="number" inputMode="numeric" min={BPM_MIN} max={BPM_MAX} value={row.bpm ?? ""} placeholder="—"
                      onChange={event => {
                        const bpm = event.target.valueAsNumber;
                        if (!event.target.value) patch(row.id, { bpm: undefined, noteVal: undefined });
                        else if (Number.isInteger(bpm) && bpm >= BPM_MIN && bpm <= BPM_MAX) patch(row.id, { bpm, noteVal: row.noteVal ?? noteVal });
                      }} />
                  </Label>
                  <Label className="grid min-w-0 gap-1 text-sm">
                    {t("practice.noteLabel")}
                    <NativeSelect className={nativeSelect} disabled={row.bpm === undefined} value={row.noteVal ?? noteVal} onChange={event => patch(row.id, { noteVal: event.target.value as NoteVal })}>
                      {NOTE_VALUES.map(note => <Option key={note} value={note}>{NOTE_GLYPH[note]} {t(`note.${note}`)}</Option>)}
                    </NativeSelect>
                  </Label>
                </Div>
                <ModifierChoices key={row.id} options={options} selected={row.modifiers} onChange={modifiers => patch(row.id, { modifiers })} />
                <Button type="button" variant="ghost" className="min-h-12 justify-self-start text-destructive" onClick={() => onChange(rows.filter(entry => entry.id !== row.id))}>
                  <Trash2 />{t("common.remove")}
                </Button>
              </Div>}
            </Div>
          );
        })}
      </Div>
      <Button type="button" variant="outline" className="my-2 min-h-12 whitespace-normal" onClick={add}><Plus />{t("reps.add")}</Button>
    </>;
  // Practice mode shows the fragments in their own tab, already titled and counted there.
  if (mode === "practice") return <Div className="min-w-0">{body}</Div>;

  return (
    <Details className="group/repetitions min-w-0 border-t border-border">
      <Summary className="flex min-h-12 cursor-pointer list-none items-center justify-between gap-2 text-sm font-medium [&::-webkit-details-marker]:hidden">
        <Span>{t("reps.title")}{rows.length > 0 && <Span className="ml-2 font-numeric text-muted-foreground">{rows.reduce((total, row) => total + row.count, 0)}</Span>}</Span>
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground group-open/repetitions:rotate-90" aria-hidden />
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
    <Fieldset className="min-w-0">
      <Legend className="text-sm">{t("reps.modifiers")}</Legend>
      {!options.length && <P className="mt-1 text-sm text-muted-foreground">{t("reps.configure")}</P>}
      {pager.pageItems.map(name => <Label key={name} className="flex min-h-12 cursor-pointer items-center gap-3 border-b border-border py-2 text-sm wrap-anywhere">
        <HtmlInput type="checkbox" className="h-5 w-5 shrink-0 accent-primary" checked={selected.includes(name)}
          onChange={event => onChange(event.target.checked ? [...selected, name] : selected.filter(value => value !== name))} />
        {name}
      </Label>)}
      <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} className="pt-1" />
    </Fieldset>
  );
}
