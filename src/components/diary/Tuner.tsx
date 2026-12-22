import { useEffect } from "react";
import { StyleSheet, View } from "react-native";
import { Mic, MicOff, X, Check, Music2, Square } from "@/ui/icons";
import { Dialog, DialogScreen, DialogTitle } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { useTuner } from "@/hooks/useTuner";
import { useReferenceTone } from "@/hooks/useReferenceTone";
import { toast } from "@/ui/toast";
import { useI18n } from "@/lib/i18n";
import Svg, { Path, Line, G } from "react-native-svg";
import { colors, fonts, sizes, useWide } from "@/ui/theme";
import { Grid, Text } from "@/ui/elements";

const names = ["C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"];

export function Tuner({ onClose }: { onClose: () => void }) {
  const wide = useWide();
  const { t, lang } = useI18n();
  const { status, reading, start, stop } = useTuner();
  const reference = useReferenceTone();
  useEffect(() => { void start(); }, [start]);
  const active = status === "listening";
  const tuned = !!reading && Math.abs(reading.cents) <= 5;
  const needle = reading ? tuned ? colors.success : colors.primary : colors.border;
  const cents = reading ? Math.round(reading.cents) : null;
  const number = new Intl.NumberFormat(lang, { maximumFractionDigits: 1, minimumFractionDigits: 1 });
  const message = status === "denied" || status === "unavailable" || status === "failed" ? t(`tuner.${status}`) : t(active ? "tuner.listening" : status === "starting" ? "tuner.starting" : "tuner.idle");

  return <Dialog open onOpenChange={(open) => { if (!open) onClose(); }}>
    <DialogScreen label={t("tuner.title")}>
        <View style={[styles.rowBetween, wide && styles.paddedWide]}>
          <DialogTitle style={styles.serifDisplay}>{t("tuner.title")}</DialogTitle>
          <Button variant="ghost" size="icon" onPress={onClose} aria-label={t("common.close")} style={!wide && styles.sizedPhone}><X /></Button>
        </View>
        <View style={[styles.stack, wide && styles.stackWide]}>
          <View>
            <Text style={styles.smallMuted}>{t("tuner.chromatic")}</Text>
            <View style={[styles.row, wide && styles.boxWide]} aria-live="off">
              <Text style={[styles.numericDisplayMedium, tuned ? styles.success : styles.foreground]}>{reading ? names[reading.noteIndex][0] : "—"}</Text>
              {reading && names[reading.noteIndex][1] && <Text style={[styles.numericDisplay, tuned ? styles.success : styles.foreground]}>♯</Text>}
              <Text style={[styles.numericDisplayMuted, tuned ? styles.success : styles.foreground]}>{reading?.octave}</Text>
            </View>
            <Text style={styles.numericSmallMuted}>{reading ? `${number.format(reading.frequency)} Hz` : "— Hz"}</Text>
          </View>

          <View style={[styles.stack2, wide && styles.stackWide2]}>
            <View style={styles.box} role="img" aria-label={t("tuner.meter")}>
              <Svg viewBox="0 0 400 150" width="100%" height="100%">
                <Path d="M 35 110 Q 200 -40 365 110" fill="none" stroke={colors.border} strokeWidth="2" />
                {Array.from({ length: 21 }, (_, i) => {
                  const angle = (-60 + i * 6) * Math.PI / 180;
                  return <Line key={i} x1={200 + Math.sin(angle) * 170} y1={190 - Math.cos(angle) * 170} x2={200 + Math.sin(angle) * (i % 5 === 0 ? 146 : 158)} y2={190 - Math.cos(angle) * (i % 5 === 0 ? 146 : 158)} stroke={i === 10 ? colors.success : colors.mutedForeground} strokeWidth={i === 10 ? 3 : 1.5} />;
                })}
                <G transform={`rotate(${reading ? reading.cents * 1.2 : 0} 200 190)`}>
                  <Line x1="200" y1="142" x2="200" y2="38" stroke={needle} strokeWidth="3" strokeLinecap="round" />
                  <Path d="M 195 43 L 200 29 L 205 43 Z" fill={needle} />
                </G>
              </Svg>
            </View>
            <View style={styles.rowBetween2} aria-hidden><Text style={styles.numericXsMuted}>−50</Text><Text style={styles.numericXsMuted}>−25</Text><Text style={styles.numericXsMuted}>0</Text><Text style={styles.numericXsMuted}>+25</Text><Text style={styles.numericXsMuted}>+50</Text></View>
            <Grid columns={3} gap={8} align="center">
              <Text style={[styles.small, reading && reading.cents < -5 ? styles.mediumPrimary : styles.muted]}>♭ {t("tuner.flat")}</Text>
              <View style={[styles.row2, wide && styles.sizedWide]}>
                {tuned && <Check size={16} color={tuned ? colors.success : colors.foreground} />}<Text style={[styles.numericSmall, tuned ? styles.success : styles.foreground]}>{cents === null ? "—" : `${cents > 0 ? "+" : ""}${cents}`} {t("tuner.cents")}</Text>
              </View>
              <Text style={[styles.small, reading && reading.cents > 5 ? styles.mediumPrimary : styles.muted]}>{t("tuner.sharp")} ♯</Text>
            </Grid>
            <Text style={[styles.small2, tuned ? styles.success : styles.muted]}>{tuned ? t("tuner.inTune") : "A4 = 440 Hz"}</Text>
          </View>

          <View style={[styles.ruledStack, wide && styles.stackWide3]}>
            <Text role="status" style={[styles.smallMuted2, wide && styles.sizedWide2]}>{message}</Text>
            <View style={[styles.stack3, wide && styles.rowWide]}>
              <Button disabled={status === "starting"} onPress={() => { reference.stop(); if (active) stop(); else void start(); }} style={styles.padded}>{active ? <MicOff /> : <Mic />}{t(active ? "tuner.stop" : "tuner.start")}</Button>
              <Button variant={reference.playing ? "secondary" : "outline"} disabled={status === "starting"} aria-pressed={reference.playing} onPress={() => { stop(); void reference.toggle().catch(() => toast.error(t("practice.referenceError"))); }} style={styles.padded}>
                {reference.playing ? <Square /> : <Music2 />}{t(reference.playing ? "practice.stopReference" : "practice.playReference")}
              </Button>
            </View>
          </View>
        </View>
    </DialogScreen>
  </Dialog>;
}

const styles = StyleSheet.create({
  rowBetween: { width: "100%", maxWidth: 768, alignItems: "center", justifyContent: "space-between", paddingHorizontal: 20, paddingVertical: 4, flexDirection: "row", gap: 16, alignSelf: "center" },
  paddedWide: { paddingHorizontal: 32, paddingVertical: 16 },
  serifDisplay: { fontFamily: fonts.serif, ...sizes.xl2 },
  sizedPhone: { height: 48, width: 48 },
  stack: { width: "100%", maxWidth: 576, flex: 1, justifyContent: "center", paddingHorizontal: 24, paddingVertical: 8, gap: 12, alignSelf: "center" },
  stackWide: { paddingHorizontal: 40, paddingVertical: 24, gap: 24 },
  smallMuted: { textAlign: "center", color: colors.mutedForeground, ...sizes.sm },
  row: { alignItems: "baseline", justifyContent: "center", marginTop: 4, height: 104, flexDirection: "row" },
  boxWide: { marginTop: 16, height: 112 },
  numericDisplayMedium: { textAlign: "center", fontFamily: fonts.numeric, fontWeight: "500", ...sizes.xl8, flexShrink: 1 },
  success: { color: colors.success },
  foreground: { color: colors.foreground },
  numericDisplay: { textAlign: "center", fontFamily: fonts.numeric, ...sizes.xl4, alignSelf: "flex-start", paddingTop: 8, flexShrink: 1 },
  numericDisplayMuted: { textAlign: "center", fontFamily: fonts.numeric, color: colors.mutedForeground, ...sizes.xl2, marginLeft: 4, flexShrink: 1 },
  numericSmallMuted: { textAlign: "center", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.sm, height: 24 },
  stack2: { gap: 8 },
  stackWide2: { gap: 16 },
  box: { width: "100%", aspectRatio: 400 / 150 },
  rowBetween2: { justifyContent: "space-between", flexDirection: "row" },
  numericXsMuted: { fontFamily: fonts.numeric, color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  small: { textAlign: "center", ...sizes.sm },
  mediumPrimary: { fontWeight: "500", color: colors.primary },
  muted: { color: colors.mutedForeground },
  row2: { alignItems: "center", justifyContent: "center", height: 32, flexDirection: "row", gap: 4 },
  sizedWide: { height: 48 },
  numericSmall: { textAlign: "center", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, flexShrink: 1 },
  small2: { textAlign: "center", ...sizes.sm, height: 24 },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 12, gap: 8 },
  stackWide3: { paddingTop: 24, gap: 16 },
  smallMuted2: { textAlign: "center", color: colors.mutedForeground, ...sizes.sm, minHeight: 24 },
  sizedWide2: { minHeight: 40 },
  stack3: { justifyContent: "center", gap: 8 },
  rowWide: { flexDirection: "row", gap: 12 },
  padded: { paddingHorizontal: 24 },
});
