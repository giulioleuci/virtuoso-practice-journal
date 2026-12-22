import { keyInfo, MAJOR_CIRCLE, MINOR_CIRCLE, type Pitch } from "@/domain/constants/keys";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { Div, Button, Span } from "@/ui/html";

/** Ring radius as % of the box: keeps 44px keys clear of each other and of the edge down to ~250px wide. */
const RADIUS = 40;

/** Twelve keys on a ring; the middle names the signature of the chosen key. */
export function CircleOfFifths({ value, minor, onChange }: { value?: Pitch; minor: boolean; onChange: (pitch: Pitch) => void }) {
  const { t } = useI18n();
  const info = value && keyInfo(value, minor);
  return (
    <Div role="radiogroup" aria-label={t("technique.circle")} className="relative mx-auto aspect-square w-full max-w-[272px]">
      <Div className="absolute inset-0 flex items-center justify-center font-numeric text-lg tabular-nums text-muted-foreground" aria-hidden="true">
        {info && (info.signature === 0 ? "0" : t(info.signature > 0 ? "technique.sharps" : "technique.flats", { count: Math.abs(info.signature) }))}
      </Div>
      {(minor ? MINOR_CIRCLE : MAJOR_CIRCLE).map((pitch, i) => {
        const angle = (i / 12) * 2 * Math.PI;
        const selected = pitch === value;
        const relative = !minor && keyInfo(pitch, false)!.relative;
        return (
          <Button key={pitch} type="button" role="radio" aria-checked={selected} aria-label={`${t(`pitch.${pitch}`)}${minor ? "m" : ""}`} onClick={() => onChange(pitch)}
            className={cn("absolute h-11 w-11 -translate-x-1/2 -translate-y-1/2 flex flex-col items-center justify-center rounded-full border text-sm leading-none", selected ? "border-primary bg-primary text-primary-foreground" : "border-input bg-card")}
            style={{ left: `${50 + RADIUS * Math.sin(angle)}%`, top: `${50 - RADIUS * Math.cos(angle)}%` }}>
            <Span>{t(`pitch.${pitch}`)}{minor && "m"}</Span>
            {relative && <Span className={cn("mt-0.5 text-[0.625rem]", selected ? "text-primary-foreground/80" : "text-muted-foreground")}>{t(`pitch.${relative}`)}m</Span>}
          </Button>
        );
      })}
    </Div>
  );
}
