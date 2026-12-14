import { useState } from "react";
import { ChevronRight, SlidersHorizontal } from "lucide-react";
import { ACCENT_PATTERNS, BEAT_CHOICES, CLICK_CHOICES, DROPOUT_BARS, DROPOUT_STRENGTHS, METERS, type BeatAccent, type ClickLevel, type Dropout, type DropoutStrength, type Meter } from "@/domain/constants/clickLevels";
import { COMPOUND_NOTES, NOTE_GLYPH, SIMPLE_NOTES, type NoteVal } from "@/domain/constants/noteValues";
import { meterLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Switch } from "@/components/ui/switch";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { ChoiceGroup } from "@/components/shared/ChoiceGroup";

const dropoutValue = (d?: Dropout) => !d ? "off" : d.kind === "random" ? `random:${d.strength}` : `bars:${d.on}:${d.off}`;
const parseDropout = (v: string): Dropout | undefined => {
  const [kind, a, b] = v.split(":");
  return kind === "random" ? { kind, strength: a as DropoutStrength } : kind === "bars" ? { kind, on: Number(a), off: Number(b) } : undefined;
};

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
  onClick: (level: ClickLevel) => void;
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
  const heading = "mb-1.5 text-xs font-medium text-muted-foreground";
  return (
    <>
      <Button type="button" variant="ghost" onClick={() => setOpen(true)} aria-label={`${title}: ${summary}`}
        className="h-11 w-full justify-start gap-2 px-1 font-normal text-muted-foreground hover:text-foreground max-[699px]:h-[44px]">
        <SlidersHorizontal aria-hidden="true" className="h-4 w-4 shrink-0" />
        <span aria-hidden="true" className="min-w-0 flex-1 truncate text-left text-sm tabular-nums">{summary}</span>
        <ChevronRight aria-hidden="true" className="h-4 w-4 shrink-0" />
      </Button>
      <ResponsiveSheet open={open} onOpenChange={setOpen} title={title} footer={<Button onClick={() => setOpen(false)}>{t("common.close")}</Button>}>
        <div>
          <p className={heading}>{t("practice.beatsPerBar")}</p>
          <ChoiceGroup label={t("practice.beatsPerBar")} columns={5} value={p.beatsPerBar} disabled={p.meter.includes("+")} onChange={p.onBeats}
            options={BEAT_CHOICES.map((n) => ({ value: n, label: n }))} />
        </div>
        <div>
          <p className={heading}>{t("practice.meter")}</p>
          <ChoiceGroup label={t("practice.meter")} columns={3} value={p.meter} onChange={p.onMeter}
            options={METERS.map((m) => ({ value: m, label: meterLabel(m, t, true), name: meterLabel(m, t) }))} />
        </div>
        <div>
          <p className={heading}>{t("practice.noteLabel")}</p>
          <ChoiceGroup label={t("practice.noteLabel")} columns={4} value={p.noteVal} onChange={p.onNote}
            options={[...SIMPLE_NOTES, ...COMPOUND_NOTES].map((nv) => ({ value: nv, label: <span className="text-base leading-none">{NOTE_GLYPH[nv]}</span>, name: t(`note.${nv}`) }))} />
        </div>
        <div>
          <p className={heading}>{t("practice.clickLevel")}</p>
          <ChoiceGroup label={t("practice.clickLevel")} columns={2} value={p.click} onChange={p.onClick}
            options={CLICK_CHOICES.filter((l) => l !== "1-3" || p.beatsPerBar === 4 || p.click === "1-3").map((l) => ({ value: l, label: t(`click.${l}`) }))} />
        </div>
        <label className="flex min-h-11 items-center justify-between gap-3 text-sm">{t("practice.subdivisionClicks")}<Switch checked={p.subdivisionClicks} onCheckedChange={p.onClicks} /></label>
        <label className="flex min-h-11 items-center justify-between gap-3 text-sm">{t("practice.subdivisionPulse")}<Switch checked={p.subdivisionPulse} onCheckedChange={p.onPulse} /></label>
        <details className="border-t border-border pt-1">
          <summary className="min-h-11 cursor-pointer py-3 text-sm font-medium text-muted-foreground hover:text-foreground">{t("practice.moreClickOptions")}</summary>
          <div className="space-y-4 pb-2 pt-2">
            <div>
              <p className={heading}>{t("metronome.patterns")}</p>
              <div className="grid grid-cols-3 gap-1.5">
                {Object.entries(ACCENT_PATTERNS).map(([name, pattern]) => (
                  <Button key={name} type="button" variant="outline" className="h-auto min-h-11 whitespace-normal px-1.5 text-sm" onClick={() => p.onPattern([...pattern])}>{t(`pattern.${name}`)}</Button>
                ))}
              </div>
            </div>
            <div>
              <p className={heading}>{t("metronome.secondVoice")}</p>
              <ChoiceGroup label={t("metronome.secondVoice")} columns={3} value={String(p.polyBeats ?? "off")} onChange={(v) => p.onPoly(v === "off" ? undefined : Number(v))}
                options={[{ value: "off", label: t("metronome.secondVoiceOff") }, ...[2, 3, 4, 5, 7].map((n) => ({ value: String(n), label: t("metronome.secondVoiceBeats", { count: n }) }))]} />
            </div>
            <div>
              <p className={heading}>{t("dropout.title")}</p>
              <ChoiceGroup label={t("dropout.title")} columns={2} value={dropoutValue(p.dropout)} onChange={(v) => p.onDropout(parseDropout(v))} options={dropoutOptions} />
            </div>
          </div>
        </details>
      </ResponsiveSheet>
    </>
  );
}
