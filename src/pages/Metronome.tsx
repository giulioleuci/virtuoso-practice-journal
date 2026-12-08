import { useState } from "react";
import { Volume2, VolumeX, Music2, Square } from "lucide-react";
import { BPM_MAX, BPM_MIN } from "@/domain/constants/noteValues";
import { useI18n } from "@/lib/i18n";
import { useWakeLock } from "@/hooks/useWakeLock";
import { Button } from "@/components/ui/button";
import { Slider } from "@/components/ui/slider";
import { PageHeader } from "@/components/shared/PageHeader";
import { BeatDots, BeatsMenu, MeterMenu, Pendulum } from "@/components/diary/Metronome";
import type { Meter } from "@/domain/constants/clickLevels";
import { barBeats } from "@/domain/logic/click";
import { useMetronome } from "@/hooks/useMetronome";
import { useProfile } from "@/presentation/hooks/useEntities";
import { profileService } from "@/lib/services";
import { useReferenceTone } from "@/hooks/useReferenceTone";
import { toast } from "sonner";

const STEPS = [-5, -1, 1, 5];

/** Free-practice metronome: no task, no log, just tempo and meter. */
export default function Metronome() {
  const { t } = useI18n();
  const [bpm, setBpm] = useState(() => { try { return Number(localStorage.getItem("metronome.bpm")) || 80; } catch { return 80; } });
  const [beats, setBeatsPerBar] = useState(1);
  const [meter, setMeter] = useState<Meter>("simple");
  const beatsPerBar = barBeats(meter, beats);
  const [muted, setMuted] = useState(false);
  // The free metronome edits the profile defaults that tasks start from.
  const profile = useProfile();
  const subdivisionPulse = profile?.metronomeSubdivisionPulse === true, subdivisionClicks = profile?.metronomeSubdivisionClicks === true;
  const save = (patch: Parameters<typeof profileService.update>[0]) => profileService.update(patch).catch(() => toast.error(t("errors.couldNotSave")));
  const { on, pulse, toggle } = useMetronome({ bpm, beatsPerBar, muted, meter, subdivisionClicks });
  const reference = useReferenceTone();
  useWakeLock(on || reference.playing);
  const change = (next: number) => {
    const value = Math.min(BPM_MAX, Math.max(BPM_MIN, next));
    setBpm(value);
    try { localStorage.setItem("metronome.bpm", String(value)); } catch { /* private mode: tempo just isn't remembered */ }
  };

  return (
    <div className="pb-24">
      <PageHeader title={t("practice.metronome")} actions={
        <Button type="button" size="icon" variant="outline" className="h-11 w-11" onClick={() => setMuted((m) => !m)} aria-pressed={muted} aria-label={muted ? t("practice.unmute") : t("practice.mute")}>
          {muted ? <VolumeX /> : <Volume2 />}
        </Button>
      } />

      <section aria-label={t("practice.metronome")} className="mx-auto grid max-w-[34rem] gap-4 rounded-lg bg-card p-5 shadow-soft min-[700px]:p-8">
        <div className="flex flex-col items-center gap-3">
          <Pendulum on={on} pulse={pulse} bpm={bpm} beatsPerBar={beatsPerBar} meter={meter} subdivisionPulse={subdivisionPulse} className="h-32 w-32" />
          <BeatDots on={on} pulse={pulse} beatsPerBar={beatsPerBar} />
        </div>

        <p className="text-center font-numeric text-[6rem] leading-none tabular-nums min-[700px]:text-[8rem]" aria-live="off">{bpm}</p>

        <div className="grid grid-cols-4 gap-2">
          {STEPS.map((d) => (
            <Button key={d} type="button" variant="outline" className="tabular-nums" onClick={() => change(bpm + d)}
              aria-label={t(d < 0 ? "practice.bpmDecrease" : "practice.bpmIncrease", { step: Math.abs(d) })}>
              {d > 0 ? `+${d}` : d}
            </Button>
          ))}
        </div>
        <Slider value={[bpm]} min={BPM_MIN} max={BPM_MAX} step={1} onValueChange={(v) => change(v[0])} aria-label={t("practice.bpmUnit")} />

        <div className="grid grid-cols-2 gap-1 border-t border-border pt-2">
          <BeatsMenu value={beatsPerBar} onChange={setBeatsPerBar} disabled={meter.includes("+")} />
          <MeterMenu meter={meter} onMeter={setMeter} pulse={subdivisionPulse} onPulse={(v) => void save({ metronomeSubdivisionPulse: v })} clicks={subdivisionClicks} onClicks={(v) => void save({ metronomeSubdivisionClicks: v })} />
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
