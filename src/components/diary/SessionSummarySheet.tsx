import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { convertTempo } from "@/domain/logic/tempo";
import type { SummaryRow } from "@/domain/logic/sessionSummary";
import { useTweenedNumber } from "@/hooks/useTweenedNumber";
import { CompleteIcon, TrendIcon } from "@/lib/icons";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";

function Row({ row }: { row: SummaryRow }) {
  const { t } = useI18n();
  const { tempo, previous, targetPct } = row;
  const width = useTweenedNumber(Math.min(100, targetPct ?? 0), 0);
  const delta = previous && Math.round(tempo.bpm - convertTempo(previous, tempo.noteVal));
  return (
    <li className="space-y-1.5 py-3">
      <p className="font-medium">{row.label}</p>
      <p className="flex flex-wrap items-baseline gap-x-2 font-numeric tabular-nums">
        {previous && <span className="text-muted-foreground">{NOTE_GLYPH[previous.noteVal]} {previous.bpm} →</span>}
        <span className="text-lg">{NOTE_GLYPH[tempo.noteVal]} {tempo.bpm}</span>
        {!!delta && <span className={cn("text-sm", delta > 0 ? "text-success" : "text-muted-foreground")}>{delta > 0 ? `+${delta}` : delta}</span>}
      </p>
      {targetPct !== undefined && (
        <div className="flex items-center gap-2">
          <div role="img" aria-label={t("summary.ofTarget", { pct: targetPct })} className="h-1.5 flex-1 rounded-full bg-muted"><div className="h-full rounded-full bg-primary" style={{ width: `${width}%` }} /></div>
          <span className="w-10 text-right font-numeric text-xs tabular-nums text-muted-foreground">{targetPct}%</span>
        </div>
      )}
      <div className="flex flex-wrap gap-x-4 text-xs text-success">
        {row.reachedTarget && <span className="inline-flex items-center gap-1"><CompleteIcon className="h-3.5 w-3.5" />{t("summary.targetReached")}</span>}
        {row.record && <span className="inline-flex items-center gap-1"><TrendIcon className="h-3.5 w-3.5" />{t("summary.personalBest")}</span>}
        {!previous && <span className="text-muted-foreground">{t("summary.first")}</span>}
      </div>
    </li>
  );
}

/** What changed since the last time, shown right after saving. */
export function SessionSummarySheet({ open, rows, onClose, onOpenSession, onDontShow }: { open: boolean; rows: SummaryRow[]; onClose: () => void; onOpenSession: () => void; onDontShow: () => void }) {
  const { t } = useI18n();
  return (
    <ResponsiveSheet open={open} onOpenChange={(o) => { if (!o) onClose(); }} title={t("summary.title")} footer={
      <div className="flex w-full flex-wrap justify-end gap-2">
        <Button type="button" variant="ghost" className="min-h-11" onClick={onDontShow}>{t("summary.dontShow")}</Button>
        <Button type="button" variant="outline" className="min-h-11" onClick={onOpenSession}>{t("toast.openSession")}</Button>
        <Button type="button" className="min-h-11" onClick={onClose}>{t("summary.continue")}</Button>
      </div>
    }>
      <ul className="divide-y divide-border">{rows.map((row) => <Row key={row.key} row={row} />)}</ul>
    </ResponsiveSheet>
  );
}
