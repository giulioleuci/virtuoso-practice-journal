import { dropoutValue, parseDropout } from "@/domain/logic/dropout";
import { cn } from "@/lib/utils";
import { ACCENT_PATTERNS, BEAT_CHOICES, CLICK_CHOICES, DROPOUT_BARS, DROPOUT_STRENGTHS, METERS, type BeatAccent, type ClickLevel, type Dropout, type Meter } from "@/domain/constants/clickLevels";
import { forwardRef, type ReactNode } from "react";
import { View } from "react-native";
import { fade, Tween, turn } from "@/ui/motion";
import { color } from "@/ui/theme";
import { useReducedMotion } from "@/ui/overlay";
import { ChevronDown } from "@/ui/icons";
import { DropdownMenu, DropdownMenuCheckboxItem, DropdownMenuContent, DropdownMenuItem, DropdownMenuLabel, DropdownMenuRadioGroup, DropdownMenuRadioItem, DropdownMenuSeparator, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { useI18n } from "@/lib/i18n";
import { accentAt, audible, barBeats, beatSeconds, beatSubdivisions, nextAccent } from "@/domain/logic/click";
import { meterLabel } from "@/lib/format";
import { Div, Span, Button, type ButtonHtmlProps } from "@/ui/html";
import Svg, { Circle, Line } from "react-native-svg";

const BAR_HEIGHT: Record<BeatAccent, string> = { strong: "h-6", medium: "h-4", weak: "h-2", mute: "h-6 border border-dashed border-muted-foreground/60" };

/** One bar per beat, its height the accent (taller = louder, dashed = silent). Tapping a beat cycles its accent when `onAccents` is set;
 *  a second row of small dots follows the second voice. */
export function BeatDots({ on, pulse, beatsPerBar, click, accents, onAccents, polyBeats, dense = false }: { dense?: boolean; on: boolean; pulse: number; beatsPerBar: number; click?: ClickLevel; accents?: readonly BeatAccent[]; onAccents?: (accents: BeatAccent[]) => void; polyBeats?: number }) {
  const { t } = useI18n();
  const levels = Array.from({ length: beatsPerBar }, (_, i) => accentAt(i, beatsPerBar, accents));
  return (
    <Div className="flex w-full min-w-0 flex-col gap-1 self-center" aria-hidden={onAccents ? undefined : true}>
      <Div className="flex flex-wrap">
        {levels.map((level, i) => {
          const active = on && pulse > 0 && (pulse - 1) % beatsPerBar === i && audible(pulse - 1, beatsPerBar, click);
          const mark = <Div data-beat-mark={active ? pulse : undefined} className={cn("w-2.5 rounded-sm", BAR_HEIGHT[level], level === "strong" ? "bg-primary" : level !== "mute" && "bg-foreground/60", on && !active && "opacity-35")} />;
          const bar = active ? <Tween key={`beat-${pulse}`} ms={300} style={(p) => ({ opacity: fade(p, 1, 0.35) })}>{mark}</Tween> : mark;
          const cell = cn("flex min-w-7 flex-1 items-center justify-center", dense ? "min-h-9" : "min-h-11 max-[699px]:min-h-[44px]");
          return onAccents
            ? <Button key={i} type="button" className={cn(cell, "tap-44 rounded-sm")} aria-label={t("metronome.beatAccent", { beat: i + 1, accent: t(`accent.${level}`) })}
                onClick={() => onAccents(levels.map((a, j) => j === i ? nextAccent(a) : a))}>{bar}</Button>
            : <Span key={i} className={cell}>{bar}</Span>;
        })}
      </Div>
      {!!polyBeats && (
        <Div className="flex justify-center gap-1.5" aria-hidden="true">
          {Array.from({ length: polyBeats }, (_, i) => <Span key={i} className={cn("h-2 w-2 rounded-full border border-muted-foreground/40", on && pulse > 0 && (pulse - 1) % polyBeats === i && "bg-foreground/70")} />)}
        </Div>
      )}
    </Div>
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
  const reduced = useReducedMotion();
  const size = cn("h-16 w-16 self-center", className);
  if (reduced) return <Div className={size} />;
  const ring = (stroke: string, width = 1.5) => <Svg viewBox="-24 -24 48 48" width="100%" height="100%"><Circle r="20" fill="none" stroke={stroke} strokeWidth={width} /></Svg>;
  const layer = { position: "absolute", inset: 0 } as const;
  return (
    <Div className={size} aria-hidden="true">
      <Svg viewBox="-24 -24 48 48" width="100%" height="100%">
        <Circle data-dial-ring={running ? (accent ? "accent" : "beat") : undefined} r="20" fill="none" stroke={color("border")} strokeWidth="1.5" />
        {Array.from({ length: subdivisions }, (_, i) => {
          const angle = (i * 2 * Math.PI) / subdivisions;
          return <Circle key={`${subdivisions}-${i}`} data-tick cx={-20 * Math.cos(angle)} cy={-20 * Math.sin(angle)} r={i ? 2 : 3.5} fill={i ? color("muted-foreground", 0.6) : color("primary")} />;
        })}
      </Svg>
      {running && (
        <Tween key={`ring-${pulse}`} ms={accent ? 350 : 300} style={(p) => ({ ...layer, opacity: fade(p, 1, 0), transform: accent ? [{ scale: fade(p, 1.06, 1) }] : [] })}>
          {accent ? ring(color("primary"), 2.5) : ring(color("muted-foreground", 0.55))}
        </Tween>
      )}
      {/* Fainter than the beat: a ring flash as the hand reaches each subdivision tick. */}
      {running && subdivisionPulse && Array.from({ length: subdivisions - 1 }, (_, k) => (
        <Tween key={`${pulse}-sub-${k}`} ms={250} delay={((k + 1) * ms) / subdivisions} style={(p) => ({ ...layer, opacity: p.interpolate({ inputRange: [0, 0.01, 1], outputRange: [0, 0.3, 0] }) })}>
          <View data-subdivision-pulse style={{ flex: 1 }}>{ring(color("muted-foreground"))}</View>
        </Tween>
      ))}
      <Tween key={running ? pulse : "rest"} ms={running ? ms : 0} style={(p) => ({ ...layer, transform: turn(p) })}>
        <Svg viewBox="-24 -24 48 48" width="100%" height="100%" data-pendulum={running ? pulse : undefined}>
          <Line x1="0" y1="0" x2="-17" y2="0" stroke={color("primary")} strokeWidth="2.5" strokeLinecap="round" />
          <Circle r="3" stroke={color("primary")} fill={accent ? color("primary") : color("background")} strokeWidth="1.5" />
        </Svg>
      </Tween>
    </Div>
  );
}

/** Compact menu trigger: small label over the current choice; shared by the free metronome and practice mode. */
const MenuTrigger = forwardRef<View, Omit<ButtonHtmlProps, "children"> & { label: string; value: ReactNode; valueClassName?: string; wrap?: boolean }>(
  ({ label, value, valueClassName, wrap, className, ...props }, ref) => (
    <Button ref={ref} type="button" {...props} className={cn("flex min-h-12 min-w-0 flex-col items-center justify-start gap-0.5 rounded-sm px-0 pt-1.5 max-[699px]:min-h-[48px] disabled:opacity-40", className)}>
      <Span className="max-w-full truncate text-[0.6875rem] text-muted-foreground">{label}</Span>
      <Span className={cn("flex min-w-0 max-w-full items-center gap-1 text-sm", valueClassName)}><Span className={wrap ? "line-clamp-2 wrap-break-word text-center leading-tight" : "truncate"}>{value}</Span><ChevronDown aria-hidden="true" className="h-3.5 w-3.5 shrink-0 text-muted-foreground" /></Span>
    </Button>
  ),
);
MenuTrigger.displayName = "MenuTrigger";

export function BeatsMenu({ value, onChange, disabled, onPattern, poly, onPoly }: { value: number; onChange: (beats: number) => void; disabled?: boolean; onPattern?: (accents: BeatAccent[]) => void; poly?: number; onPoly?: (beats?: number) => void }) {
  const { t } = useI18n();
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <MenuTrigger label={t("practice.beatsPerBar")} value={value} valueClassName="font-numeric tabular-nums" aria-label={`${t("practice.beatsPerBar")}: ${value}`} disabled={disabled} />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start">
        <DropdownMenuRadioGroup value={String(value)} onValueChange={(v) => onChange(Number(v))}>
          {BEAT_CHOICES.map((n) => <DropdownMenuRadioItem key={n} value={String(n)} className="font-numeric tabular-nums">{n}</DropdownMenuRadioItem>)}
        </DropdownMenuRadioGroup>
        {onPattern && <>
          <DropdownMenuSeparator />
          <DropdownMenuLabel>{t("metronome.patterns")}</DropdownMenuLabel>
          {Object.entries(ACCENT_PATTERNS).map(([name, pattern]) => <DropdownMenuItem key={name} onSelect={() => onPattern([...pattern])}>{t(`pattern.${name}`)}</DropdownMenuItem>)}
        </>}
        {onPoly && <>
          <DropdownMenuSeparator />
          <DropdownMenuLabel>{t("metronome.secondVoice")}</DropdownMenuLabel>
          <DropdownMenuRadioGroup value={String(poly ?? "off")} onValueChange={(v) => onPoly(v === "off" ? undefined : Number(v))}>
            <DropdownMenuRadioItem value="off">{t("metronome.secondVoiceOff")}</DropdownMenuRadioItem>
            {[2, 3, 4, 5, 7].map((n) => <DropdownMenuRadioItem key={n} value={String(n)}>{t("metronome.secondVoiceBeats", { count: n })}</DropdownMenuRadioItem>)}
          </DropdownMenuRadioGroup>
        </>}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

/** Click ladder plus silent bars (fixed on/off cycles or random), in one menu. */
export function ClickMenu({ value, onChange, beatsPerBar, dropout, onDropout }: { value: ClickLevel; onChange: (level: ClickLevel) => void; beatsPerBar: number; dropout?: Dropout; onDropout: (dropout?: Dropout) => void }) {
  const { t } = useI18n();
  const dropoutName = !dropout ? t("dropout.off") : dropout.kind === "random" ? t(`dropout.${dropout.strength}`) : t("dropout.bars", { on: dropout.on, off: dropout.off });
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <MenuTrigger wrap label={t("practice.clickLevel")} value={t(`click.${value}`)} aria-label={`${t("practice.clickLevel")}: ${t(`click.${value}`)}${dropout ? `, ${t("dropout.title")}: ${dropoutName}` : ""}`} />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="min-w-52">
        <DropdownMenuRadioGroup value={value} onValueChange={(v) => onChange(v as ClickLevel)}>
          {CLICK_CHOICES.filter((l) => l !== "1-3" || beatsPerBar === 4 || value === "1-3").map((l) => <DropdownMenuRadioItem key={l} value={l}>{t(`click.${l}`)}</DropdownMenuRadioItem>)}
        </DropdownMenuRadioGroup>
        <DropdownMenuSeparator />
        <DropdownMenuLabel>{t("dropout.title")}</DropdownMenuLabel>
        <DropdownMenuRadioGroup value={dropoutValue(dropout)} onValueChange={(v) => onDropout(parseDropout(v))}>
          <DropdownMenuRadioItem value="off">{t("dropout.off")}</DropdownMenuRadioItem>
          {DROPOUT_STRENGTHS.map((s) => <DropdownMenuRadioItem key={s} value={`random:${s}`}>{t(`dropout.${s}`)}</DropdownMenuRadioItem>)}
          {DROPOUT_BARS.map(([on, off]) => <DropdownMenuRadioItem key={`${on}${off}`} value={`bars:${on}:${off}`}>{t("dropout.bars", { on, off })}</DropdownMenuRadioItem>)}
        </DropdownMenuRadioGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

/** Subdivision choice plus its two opt-in aids (dial flash, soft click), kept in the same menu so they take no extra row. */
export function MeterMenu({ meter, onMeter, pulse, onPulse, clicks, onClicks }: { meter: Meter; onMeter: (meter: Meter) => void; pulse: boolean; onPulse: (on: boolean) => void; clicks: boolean; onClicks: (on: boolean) => void }) {
  const { t } = useI18n();
  const keepOpen = (event: { preventDefault(): void }) => event.preventDefault();
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <MenuTrigger label={t("practice.meter")} value={meterLabel(meter, t, true)} valueClassName="font-numeric tabular-nums" aria-label={`${t("practice.meter")}: ${meterLabel(meter, t)}`} />
      </DropdownMenuTrigger>
      <DropdownMenuContent side="top" align="center" className="w-[min(18rem,calc(100vw-2rem))]">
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
