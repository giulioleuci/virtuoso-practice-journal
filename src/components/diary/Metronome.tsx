import { dropoutValue, parseDropout } from "@/domain/logic/dropout";
import { ACCENT_PATTERNS, BEAT_CHOICES, CLICK_CHOICES, DROPOUT_BARS, DROPOUT_STRENGTHS, METERS, type BeatAccent, type ClickLevel, type Dropout, type Meter } from "@/domain/constants/clickLevels";
import { type StyleProp, type ViewStyle, StyleSheet, View } from "react-native";
import { fade, Tween, turn } from "@/ui/motion";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";
import { useReducedMotion } from "@/ui/overlay";
import { ChevronDown } from "@/ui/icons";
import { DropdownMenu, DropdownMenuCheckboxItem, DropdownMenuContent, DropdownMenuItem, DropdownMenuLabel, DropdownMenuRadioGroup, DropdownMenuRadioItem, DropdownMenuSeparator, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { useI18n } from "@/lib/i18n";
import { accentAt, audible, barBeats, beatSeconds, beatSubdivisions, nextAccent } from "@/domain/logic/click";
import { meterLabel } from "@/lib/format";
import Svg, { Circle, Line } from "react-native-svg";
import { Press, Text, type PressProps } from "@/ui/elements";

/** One bar per beat, its height the accent (taller = louder, dashed = silent). Tapping a beat cycles its accent when `onAccents` is set;
 *  a second row of small dots follows the second voice. */
export function BeatDots({ on, pulse, beatsPerBar, click, accents, onAccents, polyBeats, dense = false }: { dense?: boolean; on: boolean; pulse: number; beatsPerBar: number; click?: ClickLevel; accents?: readonly BeatAccent[]; onAccents?: (accents: BeatAccent[]) => void; polyBeats?: number }) {
  const { t } = useI18n();
  const levels = Array.from({ length: beatsPerBar }, (_, i) => accentAt(i, beatsPerBar, accents));
  return (
    <View style={styles.stack} aria-hidden={onAccents ? undefined : true}>
      <View style={styles.rowWrap}>
        {levels.map((level, i) => {
          const active = on && pulse > 0 && (pulse - 1) % beatsPerBar === i && audible(pulse - 1, beatsPerBar, click);
          const mark = <View data-beat-mark={active ? pulse : undefined} style={[styles.beat, styles[level], on && !active && styles.beatOff]} />;
          const bar = active ? <Tween key={`beat-${pulse}`} ms={300} style={(p) => ({ opacity: fade(p, 1, 0.35) })}>{mark}</Tween> : mark;
          return onAccents
            ? <Press key={i} style={[styles.row, dense ? styles.sized : styles.sized2]} aria-label={t("metronome.beatAccent", { beat: i + 1, accent: t(`accent.${level}`) })}
                onPress={() => onAccents(levels.map((a, j) => j === i ? nextAccent(a) : a))} hitSlop={8}>{bar}</Press>
            : <View key={i} style={[styles.row2, dense ? styles.sized : styles.sized2]}>{bar}</View>;
        })}
      </View>
      {!!polyBeats && (<View style={styles.row3} aria-hidden>
          {Array.from({ length: polyBeats }, (_, i) => <View key={i} style={[styles.bordered, on && pulse > 0 && (pulse - 1) % polyBeats === i && styles.panel3]} />)}
        </View>)}
    </View>
  );
}

/** One clockwise turn per beat from the left mark, where the click sounds; ticks split the turn into the beat's
 *  subdivisions, so the eye counts 2, 3 or the 2s and 3s of an irregular bar. Each beat restarts the turn on its
 *  scheduled pulse, so it cannot drift from the click; reduced motion hides it and the beat dots carry the pulse. */
export function Pendulum({ on, pulse, bpm, beatsPerBar, meter, subdivisionPulse, style }: { on: boolean; pulse: number; bpm: number; beatsPerBar: number; meter?: Meter; subdivisionPulse?: boolean; style?: StyleProp<ViewStyle> }) {
  const beat = Math.max(0, pulse - 1);
  const running = on && pulse > 0;
  const subdivisions = beatSubdivisions(meter, beat);
  const accent = running && beat % barBeats(meter, beatsPerBar) === 0;
  const ms = beatSeconds(meter, beat, bpm) * 1000;
  const reduced = useReducedMotion();
  if (reduced) return <View style={[styles.box3, style]} />;
  const ring = (stroke: string, width = 1.5) => <Svg viewBox="-24 -24 48 48" width="100%" height="100%"><Circle r="20" fill="none" stroke={stroke} strokeWidth={width} /></Svg>;
  const layer = { position: "absolute", inset: 0 } as const;
  return (
    <View style={[styles.box3, style]} aria-hidden>
      <Svg viewBox="-24 -24 48 48" width="100%" height="100%">
        <Circle data-dial-ring={running ? (accent ? "accent" : "beat") : undefined} r="20" fill="none" stroke={colors.border} strokeWidth="1.5" />
        {Array.from({ length: subdivisions }, (_, i) => {
          const angle = (i * 2 * Math.PI) / subdivisions;
          return <Circle key={`${subdivisions}-${i}`} data-tick cx={-20 * Math.cos(angle)} cy={-20 * Math.sin(angle)} r={i ? 2 : 3.5} fill={i ? alpha(colors.mutedForeground, 0.6) : colors.primary} />;
        })}
      </Svg>
      {running && (<Tween key={`ring-${pulse}`} ms={accent ? 350 : 300} style={(p) => ({ ...layer, opacity: fade(p, 1, 0), transform: accent ? [{ scale: fade(p, 1.06, 1) }] : [] })}>
          {accent ? ring(colors.primary, 2.5) : ring(alpha(colors.mutedForeground, 0.55))}
        </Tween>)}
      {/* Fainter than the beat: a ring flash as the hand reaches each subdivision tick. */}
      {running && subdivisionPulse && Array.from({ length: subdivisions - 1 }, (_, k) => (
        <Tween key={`${pulse}-sub-${k}`} ms={250} delay={((k + 1) * ms) / subdivisions} style={(p) => ({ ...layer, opacity: p.interpolate({ inputRange: [0, 0.01, 1], outputRange: [0, 0.3, 0] }) })}>
          <View data-subdivision-pulse style={{ flex: 1 }}>{ring(colors.mutedForeground)}</View>
        </Tween>
      ))}
      <Tween key={running ? pulse : "rest"} ms={running ? ms : 0} style={(p) => ({ ...layer, transform: turn(p) })}>
        <Svg viewBox="-24 -24 48 48" width="100%" height="100%" data-pendulum={running ? pulse : undefined}>
          <Line x1="0" y1="0" x2="-17" y2="0" stroke={colors.primary} strokeWidth="2.5" strokeLinecap="round" />
          <Circle r="3" stroke={colors.primary} fill={accent ? colors.primary : colors.background} strokeWidth="1.5" />
        </Svg>
      </Tween>
    </View>
  );
}

/** Compact menu trigger: small label over the current choice; shared by the free metronome and practice mode. */
function MenuTrigger({ label, value, numeric, wrap, style, ...props }: Omit<PressProps, "children"> & { label: string; value: string | number; numeric?: boolean; wrap?: boolean }) {
  return (
    <Press {...props} style={[styles.menuTrigger, style]}>
      <Text style={styles.tinyMuted} numberOfLines={1}>{label}</Text>
      <View style={styles.row4}><Text style={[styles.small, styles.shrink, numeric && styles.numeric, wrap && styles.centered]} numberOfLines={wrap ? 2 : 1}>{value}</Text><ChevronDown size={14} color={colors.mutedForeground} /></View>
    </Press>
  );
}

export function BeatsMenu({ value, onChange, disabled, onPattern, poly, onPoly }: { value: number; onChange: (beats: number) => void; disabled?: boolean; onPattern?: (accents: BeatAccent[]) => void; poly?: number; onPoly?: (beats?: number) => void }) {
  const { t } = useI18n();
  return (
    <DropdownMenu>
      <DropdownMenuTrigger>
        <MenuTrigger label={t("practice.beatsPerBar")} value={value} numeric aria-label={`${t("practice.beatsPerBar")}: ${value}`} disabled={disabled} />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start">
        <DropdownMenuRadioGroup value={String(value)} onValueChange={(v) => onChange(Number(v))}>
          {BEAT_CHOICES.map((n) => <DropdownMenuRadioItem key={n} value={String(n)} textStyle={styles.numeric}>{n}</DropdownMenuRadioItem>)}
        </DropdownMenuRadioGroup>
        {onPattern && <>
          <DropdownMenuSeparator />
          <DropdownMenuLabel>{t("metronome.patterns")}</DropdownMenuLabel>
          {Object.entries(ACCENT_PATTERNS).map(([name, pattern]) => <DropdownMenuItem key={name} onPress={() => onPattern([...pattern])}>{t(`pattern.${name}`)}</DropdownMenuItem>)}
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
      <DropdownMenuTrigger>
        <MenuTrigger wrap label={t("practice.clickLevel")} value={t(`click.${value}`)} aria-label={`${t("practice.clickLevel")}: ${t(`click.${value}`)}${dropout ? `, ${t("dropout.title")}: ${dropoutName}` : ""}`} />
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" style={styles.wideMenu}>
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
  return (
    <DropdownMenu>
      <DropdownMenuTrigger>
        <MenuTrigger label={t("practice.meter")} value={meterLabel(meter, t, true)} numeric aria-label={`${t("practice.meter")}: ${meterLabel(meter, t)}`} />
      </DropdownMenuTrigger>
      <DropdownMenuContent side="top" align="center" width={288}>
        <DropdownMenuRadioGroup value={meter} onValueChange={(v) => onMeter(v as Meter)} style={styles.meters}>
          {METERS.map((m) => <DropdownMenuRadioItem key={m} value={m} style={styles.meter} textStyle={styles.numeric}>{meterLabel(m, t)}</DropdownMenuRadioItem>)}
        </DropdownMenuRadioGroup>
        <DropdownMenuSeparator />
        <DropdownMenuCheckboxItem checked={pulse} onCheckedChange={onPulse} keepOpen>{t("practice.subdivisionPulse")}</DropdownMenuCheckboxItem>
        <DropdownMenuCheckboxItem checked={clicks} onCheckedChange={onClicks} keepOpen>{t("practice.subdivisionClicks")}</DropdownMenuCheckboxItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

const styles = StyleSheet.create({
  meters: { flexDirection: "row", flexWrap: "wrap" },
  meter: { width: "50%" },
  stack: { width: "100%", alignSelf: "center", gap: 4 },
  rowWrap: { flexWrap: "wrap", flexDirection: "row" },
  beat: { width: 10, borderRadius: radius.sm },
  strong: { height: 24, backgroundColor: colors.primary },
  medium: { height: 16, backgroundColor: alpha(colors.foreground, 0.6) },
  weak: { height: 8, backgroundColor: alpha(colors.foreground, 0.6) },
  mute: { height: 24, borderWidth: 1, borderStyle: "dashed", borderColor: alpha(colors.mutedForeground, 0.6) },
  beatOff: { opacity: 0.35 },
  row: { minWidth: 28, flex: 1, alignItems: "center", justifyContent: "center", borderRadius: radius.sm, flexDirection: "row" },
  sized: { minHeight: 36 },
  sized2: { minHeight: 44 },
  row2: { minWidth: 28, flex: 1, alignItems: "center", justifyContent: "center", flexDirection: "row" },
  row3: { justifyContent: "center", flexDirection: "row", gap: 6 },
  bordered: { height: 8, width: 8, borderRadius: radius.full, borderWidth: 1, borderColor: alpha(colors.mutedForeground, 0.4) },
  panel3: { backgroundColor: alpha(colors.foreground, 0.7) },
  box3: { height: 64, width: 64, alignSelf: "center" },
  menuTrigger: { alignItems: "center", justifyContent: "flex-start", borderRadius: radius.sm, paddingHorizontal: 0, paddingTop: 6, minHeight: 48, gap: 2 },
  tinyMuted: { color: colors.mutedForeground, fontSize: 11, lineHeight: 16.5 },
  row4: { maxWidth: "100%", alignItems: "center", flexDirection: "row", gap: 4 },
  shrink: { flexShrink: 1 },
  small: { ...sizes.sm },
  centered: { textAlign: "center", lineHeight: 20 },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  wideMenu: { minWidth: 208 },
});
