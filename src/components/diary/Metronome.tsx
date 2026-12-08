import { cn } from "@/lib/utils";
import { METERS, type ClickLevel, type Meter } from "@/domain/constants/clickLevels";
import { forwardRef, type ButtonHTMLAttributes, type ReactNode } from "react";
import { ChevronDown } from "lucide-react";
import { DropdownMenu, DropdownMenuCheckboxItem, DropdownMenuContent, DropdownMenuRadioGroup, DropdownMenuRadioItem, DropdownMenuSeparator, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { useI18n } from "@/lib/i18n";
import { audible, barBeats, beatSeconds, beatSubdivisions } from "@/domain/logic/click";
import { meterLabel } from "@/lib/format";

export function BeatDots({ on, pulse, beatsPerBar, click }: { on: boolean; pulse: number; beatsPerBar: number; click?: ClickLevel }) {
  return (
    <div className="flex flex-wrap gap-1.5 self-center" aria-hidden="true">
      {Array.from({ length: beatsPerBar }).map((_, i) => {
        const active = on && pulse > 0 && (pulse - 1) % beatsPerBar === i && audible(pulse - 1, beatsPerBar, click);
        const accent = i === 0;
        return (
          <span key={active ? `beat-${pulse}` : i} data-beat-mark={active ? pulse : undefined} className={cn("h-3.5 w-3.5 rounded-full border", accent ? "border-primary" : "border-muted-foreground/40", active ? cn("animate-beat-flash", accent ? "bg-primary" : "bg-foreground/70") : "bg-transparent")} />
        );
      })}
    </div>
  );
}

/** One clockwise turn per beat from the left mark, where the click sounds; ticks split the turn into the beat's
 *  subdivisions, so the eye counts 2, 3 or the 2s and 3s of an irregular bar. Each beat restarts the turn on its
 *  scheduled pulse, so it cannot drift from the click; reduced motion hides it and the beat dots carry the pulse. */
export function Pendulum({ on, pulse, bpm, beatsPerBar, meter, subdivisionPulse, className }: { on: boolean; pulse: number; bpm: number; beatsPerBar: number; meter?: Meter; subdivisionPulse?: boolean; className?: string }) {
  const beat = Math.max(0, pulse - 1);
  const running = on && pulse > 0;
  const subdivisions = beatSubdivisions(meter, beat);
  const accent = running && beat % barBeats(meter, beatsPerBar) === 0;
  const ms = beatSeconds(meter, beat, bpm) * 1000;
  return (
    <svg viewBox="-24 -24 48 48" className={cn("h-16 w-16 self-center justify-self-center motion-reduce:invisible", className)} aria-hidden="true">
      <circle key={running ? `ring-${pulse}` : "ring"} data-dial-ring={running ? (accent ? "accent" : "beat") : undefined} r="20" strokeWidth="1.5"
        className={cn("fill-none stroke-border", running && (accent ? "animate-dial-accent" : "animate-dial-beat"))} />
      {/* Fainter than the beat: a ring flash as the hand reaches each subdivision tick. */}
      {running && subdivisionPulse && Array.from({ length: subdivisions - 1 }, (_, k) => (
        <circle key={`${pulse}-sub-${k}`} data-subdivision-pulse r="20" strokeWidth="1.5" className="animate-dial-subdivision fill-none stroke-muted-foreground opacity-0"
          style={{ animationDelay: `${((k + 1) * ms) / subdivisions}ms` }} />
      ))}
      {Array.from({ length: subdivisions }, (_, i) => {
        const angle = (i * 2 * Math.PI) / subdivisions;
        return <circle key={`${subdivisions}-${i}`} data-tick cx={-20 * Math.cos(angle)} cy={-20 * Math.sin(angle)} r={i ? 2 : 3.5} className={i ? "fill-muted-foreground/60" : "fill-primary"} />;
      })}
      <g key={running ? pulse : "rest"} data-pendulum={running ? pulse : undefined} className={running ? "animate-turn" : undefined} style={running ? { animationDuration: `${ms}ms` } : undefined}>
        <line x1="0" y1="0" x2="-17" y2="0" className="stroke-primary" strokeWidth="2.5" strokeLinecap="round" />
      </g>
      <circle r="3" className={cn("stroke-primary", accent ? "fill-primary" : "fill-background")} strokeWidth="1.5" />
    </svg>
  );
}

/** Compact menu trigger: small label over the current choice; shared by the free metronome and practice mode. */
export const MenuTrigger = forwardRef<HTMLButtonElement, ButtonHTMLAttributes<HTMLButtonElement> & { label: string; value: ReactNode; valueClassName?: string }>(
  ({ label, value, valueClassName, className, ...props }, ref) => (
    <button ref={ref} type="button" {...props} className={cn("flex min-h-12 min-w-0 flex-col items-center justify-center gap-0.5 rounded-sm px-1 hover:bg-secondary/40 disabled:opacity-40", className)}>
      <span className="max-w-full truncate text-[0.6875rem] text-muted-foreground">{label}</span>
      <span className={cn("flex min-w-0 max-w-full items-center gap-1 text-sm", valueClassName)}><span className="truncate">{value}</span><ChevronDown aria-hidden="true" className="h-3.5 w-3.5 shrink-0 text-muted-foreground" /></span>
    </button>
  ),
);
MenuTrigger.displayName = "MenuTrigger";

export function BeatsMenu({ value, onChange, disabled }: { value: number; onChange: (beats: number) => void; disabled?: boolean }) {
  const { t } = useI18n();
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <MenuTrigger label={t("practice.beatsPerBar")} value={value} valueClassName="font-numeric tabular-nums" aria-label={`${t("practice.beatsPerBar")}: ${value}`} disabled={disabled} />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start">
        <DropdownMenuRadioGroup value={String(value)} onValueChange={(v) => onChange(Number(v))}>
          {[1, 2, 3, 4, 6].map((n) => <DropdownMenuRadioItem key={n} value={String(n)} className="font-numeric tabular-nums">{n}</DropdownMenuRadioItem>)}
        </DropdownMenuRadioGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

/** Subdivision choice plus its two opt-in aids (dial flash, soft click), kept in the same menu so they take no extra row. */
export function MeterMenu({ meter, onMeter, pulse, onPulse, clicks, onClicks }: { meter: Meter; onMeter: (meter: Meter) => void; pulse: boolean; onPulse: (on: boolean) => void; clicks: boolean; onClicks: (on: boolean) => void }) {
  const { t } = useI18n();
  const keepOpen = (event: Event) => event.preventDefault();
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <MenuTrigger label={t("practice.meter")} value={meterLabel(meter, t, true)} valueClassName="font-numeric tabular-nums" aria-label={`${t("practice.meter")}: ${meterLabel(meter, t)}`} />
      </DropdownMenuTrigger>
      <DropdownMenuContent side="top" align="center" className="w-[min(18rem,calc(100vw-2rem))] [--menu-max:20rem]">
        <DropdownMenuRadioGroup value={meter} onValueChange={(v) => onMeter(v as Meter)} className="grid grid-cols-2">
          {METERS.map((m) => <DropdownMenuRadioItem key={m} value={m} className="tabular-nums">{meterLabel(m, t)}</DropdownMenuRadioItem>)}
        </DropdownMenuRadioGroup>
        <DropdownMenuSeparator />
        <DropdownMenuCheckboxItem checked={pulse} onCheckedChange={onPulse} onSelect={keepOpen}>{t("practice.subdivisionPulse")}</DropdownMenuCheckboxItem>
        <DropdownMenuCheckboxItem checked={clicks} onCheckedChange={onClicks} onSelect={keepOpen}>{t("practice.subdivisionClicks")}</DropdownMenuCheckboxItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
