import { useEffect, useRef, useState } from "react";
import { Volume2, VolumeX, Music2, Square } from "lucide-react";
import { BPM_MAX, BPM_MIN } from "@/domain/constants/noteValues";
import { useI18n } from "@/lib/i18n";
import { useWakeLock } from "@/hooks/useWakeLock";
import { Button } from "@/components/ui/button";
import { PresetsSheet } from "@/components/diary/MetronomePresets";
import { PresetIcon } from "@/lib/icons";
import { Slider } from "@/components/ui/slider";
import { PageHeader } from "@/components/shared/PageHeader";
import { BeatDots, BeatsMenu, ClickMenu, MeterMenu, Pendulum } from "@/components/diary/Metronome";
import type { MetronomeConfig } from "@/domain/entities/profile";
import { barBeats } from "@/domain/logic/click";
import { tap } from "@/domain/logic/tapTempo";
import { metronomeConfigSchema } from "@/lib/schemas";
import { useMetronome } from "@/hooks/useMetronome";
import { useProfile } from "@/presentation/hooks/useEntities";
import { profileService } from "@/lib/services";
import { useReferenceTone } from "@/hooks/useReferenceTone";
import { toast } from "sonner";

const DEFAULT_CONFIG: MetronomeConfig = { beatsPerBar: 1, meter: "simple", click: "all" };
const loadConfig = (): MetronomeConfig => {
  try { const r = metronomeConfigSchema.safeParse(JSON.parse(localStorage.getItem("metronome.config") ?? "null")); return r.success ? r.data : DEFAULT_CONFIG; } catch { return DEFAULT_CONFIG; }
};

/** Free-practice metronome: no task, no log, just tempo and meter. */
export default function Metronome() {
  const { t } = useI18n();
  const [bpm, setBpm] = useState(() => { try { return Number(localStorage.getItem("metronome.bpm")) || 80; } catch { return 80; } });
  const [config, setConfig] = useState(loadConfig);
  const { meter, click } = config;
  const beatsPerBar = barBeats(meter, config.beatsPerBar);
  const configure = (patch: Partial<MetronomeConfig>) => {
    const next = { ...config, ...patch };
    setConfig(next);
    try { localStorage.setItem("metronome.config", JSON.stringify(next)); } catch { /* private mode: the setup just isn't remembered */ }
  };
  const [muted, setMuted] = useState(false);
  const [presetsOpen, setPresetsOpen] = useState(false);
  // The free metronome edits the profile defaults that tasks start from.
  const profile = useProfile();
  const subdivisionPulse = profile?.metronomeSubdivisionPulse === true, subdivisionClicks = profile?.metronomeSubdivisionClicks === true;
  const save = (patch: Parameters<typeof profileService.update>[0]) => profileService.update(patch).catch(() => toast.error(t("errors.couldNotSave")));
  const { on, pulse, count, toggle } = useMetronome({ bpm, beatsPerBar, muted, click, meter, subdivisionClicks, accents: config.accents, dropout: config.dropout, polyBeats: config.polyBeats, countIn: profile?.metronomeCountIn ?? 1 });
  const reference = useReferenceTone();
  useWakeLock(on || reference.playing);
  const change = (next: number) => {
    const value = Math.min(BPM_MAX, Math.max(BPM_MIN, next));
    setBpm(value);
    try { localStorage.setItem("metronome.bpm", String(value)); } catch { /* private mode: tempo just isn't remembered */ }
  };
  const taps = useRef<number[]>([]);
  const tapTempo = () => { const r = tap(taps.current, performance.now()); taps.current = r.taps; if (r.bpm) change(r.bpm); };
  // The T key taps too, unless the musician is typing somewhere.
  const onTap = useRef(tapTempo);
  onTap.current = tapTempo;
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key.toLowerCase() !== "t" || e.repeat || e.ctrlKey || e.metaKey || e.altKey || (e.target as Element).closest?.("input, textarea, select, [contenteditable='true']")) return;
      onTap.current();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  return (
    <div>
      <PageHeader title={t("practice.metronome")} actions={
        <div className="flex gap-2">
          <Button type="button" size="icon" variant="outline" className="h-11 w-11" onClick={() => setPresetsOpen(true)} aria-label={t("metronome.presets")}><PresetIcon /></Button>
          <Button type="button" size="icon" variant="outline" className="h-11 w-11" onClick={() => setMuted((m) => !m)} aria-pressed={muted} aria-label={muted ? t("practice.unmute") : t("practice.mute")}>
            {muted ? <VolumeX /> : <Volume2 />}
          </Button>
        </div>
      } />
      <PresetsSheet open={presetsOpen} onOpenChange={setPresetsOpen} current={{ ...config, beatsPerBar, bpm }}
        onLoad={({ bpm: tempo, beatsPerBar: beats, meter: m, click: c, accents, dropout, polyBeats }) => { change(tempo); configure({ beatsPerBar: beats, meter: m, click: c, accents, dropout, polyBeats }); }} />

      <section aria-label={t("practice.metronome")} className="mx-auto grid max-w-[34rem] grid-cols-1 gap-3 rounded-lg bg-card p-4 shadow-soft min-[700px]:gap-4 min-[700px]:p-8">
        <div className="flex flex-col items-center gap-3">
          <Pendulum on={on} pulse={pulse} bpm={bpm} beatsPerBar={beatsPerBar} meter={meter} subdivisionPulse={subdivisionPulse} className="h-[min(8rem,13svh)] w-[min(8rem,13svh)]" />
          <BeatDots on={on} pulse={pulse} beatsPerBar={beatsPerBar} click={click} accents={config.accents} onAccents={(accents) => configure({ accents })} polyBeats={config.polyBeats} />
        </div>

        <p className="text-center font-numeric text-[min(6rem,11svh)] leading-none tabular-nums min-[700px]:text-[8rem]" aria-live="off">{count > 0 ? <span aria-hidden="true" className="text-muted-foreground">{count}</span> : bpm}</p>

        <div className="grid grid-cols-5 gap-2">
          {[-5, -1, 0, 1, 5].map((d) => d === 0
            ? <Button key="tap" type="button" variant="outline" onClick={tapTempo}>{t("metronome.tap")}</Button>
            : <Button key={d} type="button" variant="outline" className="tabular-nums" onClick={() => change(bpm + d)}
                aria-label={t(d < 0 ? "practice.bpmDecrease" : "practice.bpmIncrease", { step: Math.abs(d) })}>
                {d > 0 ? `+${d}` : d}
              </Button>)}
        </div>
        <Slider value={[bpm]} min={BPM_MIN} max={BPM_MAX} step={1} onValueChange={(v) => change(v[0])} aria-label={t("practice.bpmUnit")} />

        <div className="grid grid-cols-3 gap-1 border-t border-border pt-2">
          <BeatsMenu value={beatsPerBar} onChange={(n) => configure({ beatsPerBar: n, accents: undefined })} disabled={meter.includes("+")}
            onPattern={(accents) => configure({ beatsPerBar: accents.length, accents })} poly={config.polyBeats} onPoly={(polyBeats) => configure({ polyBeats })} />
          <MeterMenu meter={meter} onMeter={(m) => configure({ meter: m, accents: undefined })} pulse={subdivisionPulse} onPulse={(v) => void save({ metronomeSubdivisionPulse: v })} clicks={subdivisionClicks} onClicks={(v) => void save({ metronomeSubdivisionClicks: v })} />
          <ClickMenu value={click} onChange={(level) => configure({ click: level })} beatsPerBar={beatsPerBar} dropout={config.dropout} onDropout={(dropout) => configure({ dropout })} />
        </div>

        <div className="grid grid-cols-2 gap-2">
          <Button type="button" className="h-12 text-base" onClick={() => { reference.stop(); toggle(); }} aria-pressed={on}>{on ? t("practice.stop") : t("practice.start")}</Button>
          <Button type="button" variant={reference.playing ? "secondary" : "outline"} className="h-12 min-w-0 gap-2 whitespace-normal px-2 leading-tight" aria-pressed={reference.playing} onClick={() => {
            if (on) toggle();
            void reference.toggle().catch(() => toast.error(t("practice.referenceError")));
          }}>
            {reference.playing ? <Square className="h-4 w-4 shrink-0" /> : <Music2 className="h-4 w-4 shrink-0" />}
            {t(reference.playing ? "practice.stopReference" : "practice.playReference")}
          </Button>
        </div>
      </section>
    </div>
  );
}
