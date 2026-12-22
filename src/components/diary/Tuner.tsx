import { useEffect } from "react";
import { Mic, MicOff, X, Check, Music2, Square } from "@/ui/icons";
import { Dialog, DialogScreen, DialogTitle } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { useTuner } from "@/hooks/useTuner";
import { useReferenceTone } from "@/hooks/useReferenceTone";
import { toast } from "@/ui/toast";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { Header, Div, P, Span } from "@/ui/html";
import Svg, { Path, Line, G } from "react-native-svg";
import { color } from "@/ui/theme";

const names = ["C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"];

export function Tuner({ onClose }: { onClose: () => void }) {
  const { t, lang } = useI18n();
  const { status, reading, start, stop } = useTuner();
  const reference = useReferenceTone();
  useEffect(() => { void start(); }, [start]);
  const active = status === "listening";
  const tuned = !!reading && Math.abs(reading.cents) <= 5;
  const needle = color(reading ? tuned ? "success" : "primary" : "border");
  const cents = reading ? Math.round(reading.cents) : null;
  const number = new Intl.NumberFormat(lang, { maximumFractionDigits: 1, minimumFractionDigits: 1 });
  const message = status === "denied" || status === "unavailable" || status === "failed" ? t(`tuner.${status}`) : t(active ? "tuner.listening" : status === "starting" ? "tuner.starting" : "tuner.idle");

  return <Dialog open onOpenChange={(open) => { if (!open) onClose(); }}>
    <DialogScreen label={t("tuner.title")}>
        <Header className="mx-auto flex w-full max-w-3xl items-center justify-between gap-4 px-5 py-4 max-[699px]:py-1 sm:px-8">
          <DialogTitle className="font-serif text-2xl">{t("tuner.title")}</DialogTitle>
          <Button variant="ghost" size="icon" className="h-11 w-11 max-[699px]:h-12 max-[699px]:min-h-[48px] max-[699px]:w-12 max-[699px]:min-w-[48px]" onClick={onClose} aria-label={t("common.close")}><X /></Button>
        </Header>
        <Div className="mx-auto flex w-full max-w-xl flex-1 flex-col justify-center gap-6 px-6 py-6 max-[699px]:gap-3 max-[699px]:py-2 sm:px-10">
          <Div className="text-center">
            <P className="text-sm text-muted-foreground">{t("tuner.chromatic")}</P>
            <Div className={cn("mt-4 flex h-28 items-baseline justify-center font-numeric max-[699px]:mt-1 max-[699px]:h-26", tuned ? "text-success" : "text-foreground")} aria-live="off">
              <Span className="text-8xl font-medium leading-none">{reading ? names[reading.noteIndex][0] : "—"}</Span>
              {reading && names[reading.noteIndex][1] && <Span className="self-start pt-2 text-4xl">♯</Span>}
              <Span className="ml-1 text-2xl text-muted-foreground">{reading?.octave}</Span>
            </Div>
            <P className="h-6 font-numeric text-sm tabular-nums text-muted-foreground">{reading ? `${number.format(reading.frequency)} Hz` : "— Hz"}</P>
          </Div>

          <Div className="space-y-4 max-[699px]:space-y-2">
            <Div className="w-full aspect-[400/150]" role="img" aria-label={t("tuner.meter")}>
              <Svg viewBox="0 0 400 150" width="100%" height="100%">
                <Path d="M 35 110 Q 200 -40 365 110" fill="none" stroke={color("border")} strokeWidth="2" />
                {Array.from({ length: 21 }, (_, i) => {
                  const angle = (-60 + i * 6) * Math.PI / 180;
                  return <Line key={i} x1={200 + Math.sin(angle) * 170} y1={190 - Math.cos(angle) * 170} x2={200 + Math.sin(angle) * (i % 5 === 0 ? 146 : 158)} y2={190 - Math.cos(angle) * (i % 5 === 0 ? 146 : 158)} stroke={color(i === 10 ? "success" : "muted-foreground")} strokeWidth={i === 10 ? 3 : 1.5} />;
                })}
                <G transform={`rotate(${reading ? reading.cents * 1.2 : 0} 200 190)`}>
                  <Line x1="200" y1="142" x2="200" y2="38" stroke={needle} strokeWidth="3" strokeLinecap="round" />
                  <Path d="M 195 43 L 200 29 L 205 43 Z" fill={needle} />
                </G>
              </Svg>
            </Div>
            <Div className="flex justify-between font-numeric text-xs text-muted-foreground" aria-hidden="true"><Span>−50</Span><Span>−25</Span><Span>0</Span><Span>+25</Span><Span>+50</Span></Div>
            <Div className="grid grid-cols-3 items-center gap-2 text-center text-sm">
              <Span className={cn(reading && reading.cents < -5 ? "font-medium text-primary" : "text-muted-foreground")}>♭ {t("tuner.flat")}</Span>
              <Span className={cn("flex h-12 items-center justify-center gap-1 font-numeric tabular-nums max-[699px]:h-8", tuned ? "text-success" : "text-foreground")}>
                {tuned && <Check className="h-4 w-4" />}{cents === null ? "—" : `${cents > 0 ? "+" : ""}${cents}`} {t("tuner.cents")}
              </Span>
              <Span className={cn(reading && reading.cents > 5 ? "font-medium text-primary" : "text-muted-foreground")}>{t("tuner.sharp")} ♯</Span>
            </Div>
            <P className={cn("h-6 text-center text-sm", tuned ? "text-success" : "text-muted-foreground")}>{tuned ? t("tuner.inTune") : "A4 = 440 Hz"}</P>
          </Div>

          <Div className="space-y-4 border-t border-border pt-6 text-center max-[699px]:space-y-2 max-[699px]:pt-3">
            <P role="status" className="min-h-10 text-sm text-muted-foreground max-[699px]:min-h-6">{message}</P>
            <Div className="flex flex-col justify-center gap-3 max-[699px]:gap-2 sm:flex-row">
              <Button className="min-h-12 gap-2 px-6 max-[699px]:min-h-[48px]" disabled={status === "starting"} onClick={() => { reference.stop(); if (active) stop(); else void start(); }}>{active ? <MicOff /> : <Mic />}{t(active ? "tuner.stop" : "tuner.start")}</Button>
              <Button variant={reference.playing ? "secondary" : "outline"} className="min-h-12 gap-2 px-6 max-[699px]:min-h-[48px]" disabled={status === "starting"} aria-pressed={reference.playing} onClick={() => { stop(); void reference.toggle().catch(() => toast.error(t("practice.referenceError"))); }}>
                {reference.playing ? <Square /> : <Music2 />}{t(reference.playing ? "practice.stopReference" : "practice.playReference")}
              </Button>
            </Div>
          </Div>
        </Div>
    </DialogScreen>
  </Dialog>;
}
