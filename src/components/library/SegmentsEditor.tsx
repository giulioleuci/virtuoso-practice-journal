import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useState } from "react";
import { Plus, X, ArrowUp, ArrowDown } from "@/ui/icons";
import type { LibraryItem, SegmentInput } from "@/domain/entities/library";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { nativeSelect } from "@/components/diary/WhenFields";
import { tempoLabel } from "@/lib/format";
import { BpmCoupler } from "./BpmCoupler";
import { MultiChipPicker } from "@/components/shared/MultiChipPicker";
import { cn } from "@/lib/utils";
import { Pager } from "@/components/shared/Pager";
import { usePagination } from "@/hooks/usePagination";
import { useI18n } from "@/lib/i18n";
import { Div, Ul, Li, Details, Summary, Button as HtmlButton, P, Label as HtmlLabel } from "@/ui/html";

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
    <Div className="space-y-3">
      <Label className="text-xs font-medium text-foreground">
        {t("segments.label")}
      </Label>

      <Div className="paper-card p-2 flex gap-2 items-center">
        <Input
          aria-label={t("segments.label")}
          value={draftLabel}
          onChange={(e) => setDraftLabel(e.target.value)}
          onKeyDown={(e) => e.key === "Enter" && (e.preventDefault(), addSegment())}
          placeholder={t("segments.placeholder")}
          className="border-0 bg-transparent focus-visible:ring-0"
        />
        <Button type="button" size="icon" variant="ghost" onClick={addSegment} aria-label={t("common.add")}>
          <Plus className="h-4 w-4" />
        </Button>
      </Div>

      {segments.length > 0 && (
        <>
        <Ul className="border-t border-border">
          {pager.pageItems.map((s, offset) => {
            const i = pager.page * 5 + offset;
            const labelInvalid = s.label.trim().length === 0;
            const barInvalid = (s.barStart !== undefined || s.barEnd !== undefined) && (s.barStart === undefined || s.barEnd === undefined || s.barEnd < s.barStart || !Number.isInteger(s.barStart) || !Number.isInteger(s.barEnd) || s.barStart < 0);
            return (
              <Li key={s.id ?? `new-${i}`} className="border-b border-border py-3">
                <Details>
                  <Summary className="min-h-11 cursor-pointer py-2 text-sm font-medium wrap-anywhere">{s.label || t("segments.labelRequired")}</Summary>
                  <Div className="space-y-3 pt-2">
                <Div className="flex items-center gap-2">
                  <Input
                    aria-label={t("segments.label")}
                    maxLength={140}
                    aria-invalid={labelInvalid}
                    value={s.label}
                    onChange={(e) => update(i, { label: e.target.value })}
                    className={cn(
                      "min-w-0 border-0 bg-transparent focus-visible:ring-0 px-0 h-11",
                      labelInvalid && "text-destructive"
                    )}
                  />
                  <HtmlButton type="button" onClick={() => move(i, -1)} disabled={i === 0}
                    className="inline-flex h-11 w-11 shrink-0 items-center justify-center text-muted-foreground hover:text-foreground disabled:opacity-30" aria-label={t("segments.moveUp")}>
                    <ArrowUp className="h-4 w-4" />
                  </HtmlButton>
                  <HtmlButton type="button" onClick={() => move(i, 1)} disabled={i === segments.length - 1}
                    className="inline-flex h-11 w-11 shrink-0 items-center justify-center text-muted-foreground hover:text-foreground disabled:opacity-30" aria-label={t("segments.moveDown")}>
                    <ArrowDown className="h-4 w-4" />
                  </HtmlButton>
                  <HtmlButton type="button" onClick={() => remove(i)}
                    aria-label={`${t("common.delete")}: ${s.label}`}
                    className="inline-flex h-11 w-11 shrink-0 items-center justify-center text-muted-foreground hover:text-destructive">
                    <X className="h-4 w-4" />
                  </HtmlButton>
                </Div>
                {labelInvalid && <P className="text-xs text-destructive -mt-1">{t("segments.labelRequired")}</P>}

                <Div className="grid grid-cols-2 gap-3">
                  {(["barStart", "barEnd"] as const).map(field => <HtmlLabel key={field} className="space-y-1 text-xs font-medium">
                    {t(`segments.${field}`)}
                    <Input type="number" inputMode="numeric" min={0} step={1} value={s[field] ?? ""} aria-invalid={barInvalid} aria-describedby={barInvalid ? `bars-${i}` : undefined} onChange={e => update(i, { [field]: e.target.value === "" ? undefined : Number(e.target.value) })} />
                  </HtmlLabel>)}
                </Div>
                {barInvalid && <P id={`bars-${i}`} role="alert" className="text-xs text-destructive">{t("segments.barRangeError")}</P>}
                <HtmlLabel className="grid gap-1.5 text-xs font-medium">
                  {t("segments.tempoSource")}
                  <Select value={s.targetBpm !== undefined || s.noteVal !== undefined ? "specific" : "inherited"} onValueChange={(value) => update(i, value === "inherited" ? { targetBpm: undefined, noteVal: undefined } : { targetBpm: itemTempo?.targetBpm ?? 60, noteVal: itemTempo?.noteVal ?? "quarter" })} ><SelectTrigger className={nativeSelect}><SelectValue /></SelectTrigger><SelectContent>
                    <SelectItem value="inherited">{t("segments.inherited")}</SelectItem>
                    <SelectItem value="specific">{t("segments.specific")}</SelectItem>
                  </SelectContent></Select>
                </HtmlLabel>
                {s.targetBpm !== undefined || s.noteVal !== undefined ? <BpmCoupler bpm={s.targetBpm} noteVal={s.noteVal} onChange={({ bpm, noteVal }) => update(i, { targetBpm: bpm, noteVal })} label={t("segments.targetLabel")} /> : <P className="text-sm text-muted-foreground">{itemTempo?.targetBpm !== undefined ? tempoLabel(itemTempo.noteVal, itemTempo.targetBpm) : t("segments.noInheritedTempo")}</P>}
                <HtmlLabel className="grid gap-1.5 text-xs font-medium">{t("segments.notes")}<Textarea rows={2} maxLength={2000} value={s.notes ?? ""} onChange={e => update(i, { notes: e.target.value || undefined })} /></HtmlLabel>

                <MultiChipPicker
                  label={t("tasks.layers")}
                  options={layerOptions}
                  value={s.layers}
                  onChange={(layers) => update(i, { layers })}
                  emptyHint={t("tasks.defineLayersHint")}
                />

                <MultiChipPicker
                  selectionSummary
                  label={t("tasks.techniques")}
                  options={techniqueOptions}
                  value={s.techniqueIds ?? []}
                  onChange={(techniqueIds) => update(i, { techniqueIds })}
                  emptyHint={t("library.addTechniquesHint2")}
                />

                  </Div>
                </Details>
              </Li>
            );
          })}
        </Ul>
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
        </>
      )}
    </Div>
  );
}
