import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { convertTempo } from "@/domain/logic/tempo";
import type { SummaryRow } from "@/domain/logic/sessionSummary";
import { CompleteIcon, TrendIcon } from "@/lib/icons";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { Li, P, Span, Div, Ul } from "@/ui/html";

function Row({ row }: { row: SummaryRow }) {
  const { t } = useI18n();
  const { tempo, previous, targetPct } = row;
  const delta = previous && Math.round(tempo.bpm - convertTempo(previous, tempo.noteVal));
  return (
    <Li className="space-y-1.5 py-3">
      <P className="font-medium">{row.label}</P>
      <P className="flex flex-wrap items-baseline gap-x-2 font-numeric tabular-nums">
        {previous && <Span className="text-muted-foreground">{NOTE_GLYPH[previous.noteVal]} {previous.bpm} →</Span>}
        <Span className="text-lg">{NOTE_GLYPH[tempo.noteVal]} {tempo.bpm}</Span>
        {!!delta && <Span className={cn("text-sm", delta > 0 ? "text-success" : "text-muted-foreground")}>{delta > 0 ? `+${delta}` : delta}</Span>}
      </P>
      {targetPct !== undefined && (
        <Div className="flex items-center gap-2">
          <Div role="img" aria-label={t("summary.ofTarget", { pct: targetPct })} className="h-1.5 flex-1 rounded-full bg-muted"><Div className="h-full animate-bar-grow rounded-full bg-primary motion-reduce:animate-none" style={{ width: `${Math.min(100, targetPct)}%` }} /></Div>
          <Span className="w-10 text-right font-numeric text-xs tabular-nums text-muted-foreground">{targetPct}%</Span>
        </Div>
      )}
      <Div className="flex flex-wrap gap-x-4 text-xs text-success">
        {row.reachedTarget && <Span className="inline-flex items-center gap-1"><CompleteIcon className="h-3.5 w-3.5" />{t("summary.targetReached")}</Span>}
        {row.record && <Span className="inline-flex items-center gap-1"><TrendIcon className="h-3.5 w-3.5" />{t("summary.personalBest")}</Span>}
        {!previous && <Span className="text-muted-foreground">{t("summary.first")}</Span>}
      </Div>
    </Li>
  );
}

/** What changed since the last time, shown right after saving. */
export function SessionSummarySheet({ open, rows, onClose, onOpenSession, onDontShow }: { open: boolean; rows: SummaryRow[]; onClose: () => void; onOpenSession: () => void; onDontShow: () => void }) {
  const { t } = useI18n();
  return (
    <ResponsiveSheet open={open} onOpenChange={(o) => { if (!o) onClose(); }} title={t("summary.title")} footer={
      <Div className="flex w-full flex-wrap justify-end gap-2">
        <Button type="button" variant="ghost" className="min-h-11" onClick={onDontShow}>{t("summary.dontShow")}</Button>
        <Button type="button" variant="outline" className="min-h-11" onClick={onOpenSession}>{t("toast.openSession")}</Button>
        <Button type="button" className="min-h-11" onClick={onClose}>{t("summary.continue")}</Button>
      </Div>
    }>
      <Ul className="divide-y divide-border">{rows.map((row) => <Row key={row.key} row={row} />)}</Ul>
    </ResponsiveSheet>
  );
}
