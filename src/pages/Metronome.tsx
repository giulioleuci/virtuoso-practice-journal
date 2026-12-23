import { useRef, useState } from "react";
import { StyleSheet, View, useWindowDimensions } from "react-native";
import { Volume2, VolumeX, Music2, Square } from "@/ui/icons";
import { BPM_MIN, SLIDER_BPM_MAX } from "@/domain/constants/noteValues";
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
import { clampBpm } from "@/domain/logic/tempo";
import { useMetronome } from "@/hooks/useMetronome";
import { useProfile } from "@/presentation/hooks/useEntities";
import { useReferenceTone } from "@/hooks/useReferenceTone";
import { toast } from "@/ui/toast";
import { Grid, Text } from "@/ui/elements";
import { colors, fonts, radius, shadows, sizes, useWide, vh } from "@/ui/theme";

const DEFAULT_CONFIG: MetronomeConfig = { beatsPerBar: 1, meter: "simple", click: "all" };

/** Free-practice metronome: no task, no log, just tempo and meter. */
export default function Metronome() {
  const wide = useWide();
  const { height } = useWindowDimensions();
  const digits = wide ? 128 : Math.min(96, height * 0.11);
  const { t } = useI18n();
  const [bpm, setBpm] = useState(80);
  const [config, setConfig] = useState(DEFAULT_CONFIG);
  const { meter, click } = config;
  const beatsPerBar = barBeats(meter, config.beatsPerBar);
  const configure = (patch: Partial<MetronomeConfig>) => {
    setConfig({ ...config, ...patch });
  };
  const [muted, setMuted] = useState(false);
  const [presetsOpen, setPresetsOpen] = useState(false);
  // Like the rest of the free metronome, the subdivision aids start off every visit.
  const profile = useProfile();
  const [subdivisionPulse, setSubdivisionPulse] = useState(false);
  const [subdivisionClicks, setSubdivisionClicks] = useState(false);
  const { on, pulse, count, toggle } = useMetronome({ bpm, beatsPerBar, muted, click, meter, subdivisionClicks, accents: config.accents, dropout: config.dropout, polyBeats: config.polyBeats, countIn: profile?.metronomeCountIn ?? 1 });
  const reference = useReferenceTone();
  useWakeLock(on || reference.playing);
  const change = (next: number) => setBpm(clampBpm(next));
  const taps = useRef<number[]>([]);
  const tapTempo = () => { const r = tap(taps.current, performance.now()); taps.current = r.taps; if (r.bpm) change(r.bpm); };
  return (
    <View>
      <PageHeader title={t("practice.metronome")} actions={<View style={styles.row}>
          <Button size="icon" variant="outline" onPress={() => setPresetsOpen(true)} aria-label={t("metronome.presets")}><PresetIcon /></Button>
          <Button size="icon" variant="outline" onPress={() => setMuted((m) => !m)} aria-pressed={muted} aria-label={muted ? t("practice.unmute") : t("practice.mute")}>
            {muted ? <VolumeX /> : <Volume2 />}
          </Button>
        </View>} />
      <PresetsSheet open={presetsOpen} onOpenChange={setPresetsOpen} current={{ ...config, beatsPerBar, bpm }}
        onLoad={({ bpm: tempo, beatsPerBar: beats, meter: m, click: c, accents, dropout, polyBeats }) => { change(tempo); configure({ beatsPerBar: beats, meter: m, click: c, accents, dropout, polyBeats }); }} />

      <View aria-label={t("practice.metronome")} style={[styles.cardStack, wide && styles.stackWide]} role="region">
        <View style={styles.stack}>
          <Pendulum on={on} pulse={pulse} bpm={bpm} beatsPerBar={beatsPerBar} meter={meter} subdivisionPulse={subdivisionPulse} style={wide && styles.dialWide} />
          <BeatDots on={on} pulse={pulse} beatsPerBar={beatsPerBar} click={click} accents={config.accents} onAccents={(accents) => configure({ accents })} polyBeats={config.polyBeats} />
        </View>

        <Text testID="tempo" style={[styles.numeric, { fontSize: digits, lineHeight: digits }]} aria-live="off">{count > 0 ? <Text aria-hidden style={styles.muted}>{count}</Text> : bpm}</Text>

        <Grid columns={5} gap={8}>
          {[-5, -1, 0, 1, 5].map((d) => d === 0
            ? <Button key="tap" variant="outline" onPress={tapTempo} style={styles.step}><Text numberOfLines={1} adjustsFontSizeToFit>{t("metronome.tap")}</Text></Button>
            : <Button key={d} variant="outline" onPress={() => change(bpm + d)} style={styles.step}
                aria-label={t(d < 0 ? "practice.bpmDecrease" : "practice.bpmIncrease", { step: Math.abs(d) })} textStyle={styles.numeric2}>
                {d > 0 ? `+${d}` : d}
              </Button>)}
        </Grid>
        <Slider value={[Math.min(bpm, SLIDER_BPM_MAX)]} min={BPM_MIN} max={SLIDER_BPM_MAX} step={1} onValueChange={(v) => change(v[0])} aria-label={t("practice.bpmUnit")} />

        <Grid style={styles.ruled} columns={3} gap={4}>
          <BeatsMenu value={beatsPerBar} onChange={(n) => configure({ beatsPerBar: n, accents: undefined })} disabled={meter.includes("+")}
            onPattern={(accents) => configure({ beatsPerBar: accents.length, accents })} poly={config.polyBeats} onPoly={(polyBeats) => configure({ polyBeats })} />
          <MeterMenu meter={meter} onMeter={(m) => configure({ meter: m, accents: undefined })} pulse={subdivisionPulse} onPulse={setSubdivisionPulse} clicks={subdivisionClicks} onClicks={setSubdivisionClicks} />
          <ClickMenu value={click} onChange={(level) => configure({ click: level })} beatsPerBar={beatsPerBar} dropout={config.dropout} onDropout={(dropout) => configure({ dropout })} />
        </Grid>

        <Grid columns={2} gap={8}>
          <Button onPress={() => { reference.stop(); toggle(); }} aria-pressed={on} textStyle={styles.base}>{on ? t("practice.stop") : t("practice.start")}</Button>
          <Button variant={reference.playing ? "secondary" : "outline"} aria-pressed={reference.playing} onPress={() => {
            if (on) toggle();
            void reference.toggle().catch(() => toast.error(t("practice.referenceError")));
          }} style={styles.padded} textStyle={styles.text}>
            {reference.playing ? <Square /> : <Music2 />}
            {t(reference.playing ? "practice.stopReference" : "practice.playReference")}
          </Button>
        </Grid>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  step: { paddingHorizontal: 0 },
  dialWide: { width: Math.min(128, vh(13)), height: Math.min(128, vh(13)) },
  row: { flexDirection: "row", gap: 8 },
  cardStack: { maxWidth: 544, borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft, gap: 12, width: "100%", alignSelf: "center" },
  stackWide: { padding: 32, gap: 16 },
  stack: { alignItems: "center", gap: 12 },
  numeric: { textAlign: "center", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  muted: { color: colors.mutedForeground },
  numeric2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  ruled: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 8 },
  base: { ...sizes.base },
  padded: { paddingHorizontal: 8 },
  text: { lineHeight: 16.25 },
});
