import type { ReactNode } from "react";
import type { SegmentMark } from "@/domain/entities/common";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { useTechniques } from "@/presentation/hooks/useEntities";
import { Div, Span, P } from "@/ui/html";

/** What one session recorded for a subtask: tempo, confidence, methods, techniques, notes. `lead` opens the header row, `children` follow it. */
export function MarkResult({ mark: m, lead, children }: { mark: SegmentMark; lead?: ReactNode; children?: ReactNode }) {
  const { t } = useI18n();
  const techniques = useTechniques();
  return (
    <>
      <Div className="flex flex-wrap items-center gap-x-4 gap-y-1">
        {lead}
        {m.bpm != null && <Span className="text-sm font-medium tabular-nums">{tempoLabel(m.noteVal, m.bpm)}</Span>}
        {m.assisted && <Span className="text-xs font-medium">{t("methods.assisted")}</Span>}
        {m.click && m.click !== "all" && <Span className="text-xs text-muted-foreground">{t(`click.${m.click}`)}</Span>}
        {m.mood != null && <Span className="text-xs tabular-nums text-muted-foreground">{t("rating.mood")} {m.mood}</Span>}
        {m.focus != null && <Span className="text-xs tabular-nums text-muted-foreground">{t("rating.focus")} {m.focus}</Span>}
        {m.relaxation != null && <Span className="text-xs tabular-nums text-muted-foreground">{t("rating.relaxation")} {m.relaxation}</Span>}
        {m.confidence != null && <Span className="text-xs tabular-nums text-muted-foreground">{confidenceLabel(m.confidence)}</Span>}
      </Div>
      {children}
      {m.targetBpm !== undefined && <P className="text-xs text-muted-foreground">{t("library.targetTempo")}: {tempoLabel(m.targetNoteVal, m.targetBpm)}</P>}
      {!!m.methods?.length && <P className="text-xs text-muted-foreground">{t("methods.used", { names: m.methods.join(", ") })}</P>}
      {(!!m.layers.length || !!m.techniques.length) && (
        <P className="mt-1 flex flex-wrap gap-x-3 text-xs text-muted-foreground">
          {m.layers.map((l) => <Span key={l}>{l}</Span>)}
          {m.techniques.map((tid) => {
            const n = techniques?.find((x) => x.id === tid)?.name;
            return n ? <Span key={tid}>{n}</Span> : null;
          })}
        </P>
      )}
      {m.notes && <P className="mt-1 whitespace-pre-line wrap-break-word text-xs text-muted-foreground">{m.notes}</P>}
      {m.confidence != null && (
        <Span className="mt-2 block h-1.5 w-full max-w-xs overflow-hidden rounded-full bg-secondary" aria-hidden>
          <Span className={cn("block h-full rounded-full", m.confidence >= 4 ? "bg-primary" : m.confidence >= 2 ? "bg-primary/50" : "bg-muted-foreground/40")} style={{ width: `${m.confidence * 20}%` }} />
        </Span>
      )}
    </>
  );
}
