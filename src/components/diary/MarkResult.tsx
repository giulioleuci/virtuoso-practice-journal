import type { ReactNode } from "react";
import type { SegmentMark } from "@/domain/entities/common";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { useTechniques } from "@/presentation/hooks/useEntities";

/** What one session recorded for a subtask: tempo, confidence, methods, techniques, notes. `lead` opens the header row, `children` follow it. */
export function MarkResult({ mark: m, lead, children }: { mark: SegmentMark; lead?: ReactNode; children?: ReactNode }) {
  const { t } = useI18n();
  const techniques = useTechniques();
  return (
    <>
      <div className="flex flex-wrap items-center gap-x-4 gap-y-1">
        {lead}
        {m.bpm != null && <span className="text-sm font-medium tabular-nums">{tempoLabel(m.noteVal, m.bpm)}</span>}
        {m.assisted && <span className="text-xs font-medium">{t("methods.assisted")}</span>}
        {m.click && m.click !== "all" && <span className="text-xs text-muted-foreground">{t(`click.${m.click}`)}</span>}
        {m.mood != null && <span className="text-xs tabular-nums text-muted-foreground">{t("rating.mood")} {m.mood}</span>}
        {m.focus != null && <span className="text-xs tabular-nums text-muted-foreground">{t("rating.focus")} {m.focus}</span>}
        {m.relaxation != null && <span className="text-xs tabular-nums text-muted-foreground">{t("rating.relaxation")} {m.relaxation}</span>}
        {m.confidence != null && <span className="text-xs tabular-nums text-muted-foreground">{confidenceLabel(m.confidence)}</span>}
      </div>
      {children}
      {m.targetBpm !== undefined && <p className="text-xs text-muted-foreground">{t("library.targetTempo")}: {tempoLabel(m.targetNoteVal, m.targetBpm)}</p>}
      {!!m.methods?.length && <p className="text-xs text-muted-foreground">{t("methods.used", { names: m.methods.join(", ") })}</p>}
      {(!!m.layers.length || !!m.techniques.length) && (
        <p className="mt-1 flex flex-wrap gap-x-3 text-xs text-muted-foreground">
          {m.layers.map((l) => <span key={l}>{l}</span>)}
          {m.techniques.map((tid) => {
            const n = techniques?.find((x) => x.id === tid)?.name;
            return n ? <span key={tid}>{n}</span> : null;
          })}
        </p>
      )}
      {m.notes && <p className="mt-1 whitespace-pre-line wrap-break-word text-xs text-muted-foreground">{m.notes}</p>}
      {m.confidence != null && (
        <span className="mt-2 block h-1.5 w-full max-w-xs overflow-hidden rounded-full bg-secondary" aria-hidden>
          <span className={cn("block h-full rounded-full", m.confidence >= 4 ? "bg-primary" : m.confidence >= 2 ? "bg-primary/50" : "bg-muted-foreground/40")} style={{ width: `${m.confidence * 20}%` }} />
        </span>
      )}
    </>
  );
}
