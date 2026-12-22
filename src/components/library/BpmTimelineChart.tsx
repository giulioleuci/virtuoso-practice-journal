import { convertTempo } from "@/domain/logic/tempo";
import { covers } from "@/domain/logic/plan";
import { useMemo, useState } from "react";
import { PlotChart } from "@/components/shared/PlotChart";
import type { NoteVal } from "@/domain/entities/common";
import type { Session } from "@/domain/entities/session";
import { useI18n } from "@/lib/i18n";
import { formatDate } from "@/lib/date";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { meanConfidence, topMark } from "@/domain/logic/sessionMetrics";
import { Slider } from "@/components/ui/slider";
import { useOnChange } from "@/hooks/useOnChange";
import { P, Div, Ul, Li, Span } from "@/ui/html";

interface Props {
  sessions: Session[];
  targetBpm?: number;
  targetNoteVal?: NoteVal;
  /** Chart only the marks of this section. */
  segmentId?: number;
}

/**
 * Interactive tempo timeline for a single piece: a BPM line over time with a
 * scrubber that reveals the confidence and notes logged on that date.
 */
export function BpmTimelineChart({ sessions, targetBpm, targetNoteVal, segmentId }: Props) {
  const { t, lang } = useI18n();
  const commonNote = targetNoteVal ?? "quarter";

  const points = useMemo(
    () =>
      sessions
        .toSorted((a, b) => a.date.localeCompare(b.date) || a.createdAt - b.createdAt)
        .flatMap((session) => {
          const marks = segmentId === undefined ? session.marks : session.marks.filter((m) => covers(m, segmentId));
          return [...new Set(marks.filter(m => m.bpm !== undefined && m.noteVal !== undefined).map(m => m.noteVal!))].flatMap(figure => {
            const top = topMark(marks.filter(m => m.noteVal === figure));
            return top?.bpm ? [{ date: session.date, bpm: convertTempo({ bpm: top.bpm,noteVal: top.noteVal! },commonNote), originalBpm: top.bpm, noteVal: top.noteVal, confidence: meanConfidence(marks), label: formatDate(session.date, lang, "dayMonth"), session }] : [];
          });
        }),
    [sessions, lang, segmentId, commonNote],
  );

  const [index, setIndex] = useState(0);

  useOnChange([points.length], () => setIndex(points.length ? points.length - 1 : 0));

  if (points.length === 0) {
    return <P className="text-sm text-muted-foreground">{t("drilldown.noBpmData")}</P>;
  }

  const active = points[Math.min(index, points.length - 1)];
  const first = points[0];
  const comparable = true;
  const target = targetBpm !== undefined && targetNoteVal ? convertTempo({ bpm: targetBpm,noteVal: targetNoteVal },commonNote) : undefined;
  const sameTargetFigure = target !== undefined;
  const mixedFigures = new Set(points.map(p => p.noteVal ?? "quarter")).size > 1;
  const delta = active.bpm - first.bpm;
  const maxBpm = Math.max(target ?? 0, ...points.map((point) => point.bpm));
  const chartPoints = points.map((point, position) => ({ ...point, position }))
    .filter((_, position) => position % Math.ceil(points.length / 200) === 0 || position === points.length - 1 || position === index);

  return (
    <Div className="space-y-3">
      {targetBpm !== undefined && <P className="text-xs text-muted-foreground">{t("library.targetTempo")}: {tempoLabel(targetNoteVal, targetBpm)}</P>}
      <P className="text-xs text-muted-foreground">{t("tempo.reference",{ note: t(`note.${commonNote}`) })}</P>
      {mixedFigures && <Ul className="max-h-64 overflow-y-auto divide-y divide-border">{points.map(point => <Li key={`${point.session.id}:${point.noteVal ?? "quarter"}`} className="flex justify-between gap-3 py-2 text-sm tabular-nums"><Span>{formatDate(point.date, lang, "medium")}</Span><Span>{tempoLabel(point.noteVal, point.originalBpm)}</Span></Li>)}</Ul>}
      <Div className="h-40" aria-hidden="true">
        <PlotChart domain={[0, Math.ceil((maxBpm + 10) / 10) * 10]} xMax={Math.max(1, points.length - 1)} xLabel={(x) => points[x]?.label ?? ""}
          data={chartPoints.map((point) => ({ x: point.position, y: point.bpm }))}
          refY={targetBpm && sameTargetFigure ? target : undefined} refX={Math.min(index, points.length - 1)} />
      </Div>

      {points.length > 1 && (
        <Slider
          value={[Math.min(index, points.length - 1)]}
          min={0}
          max={points.length - 1}
          step={1}
          onValueChange={([value]) => setIndex(value)}
          aria-label={t("drilldown.scrub")}
          aria-valuetext={`${formatDate(active.date, lang, "medium")}: ${tempoLabel(active.noteVal, active.originalBpm)}${active.confidence === undefined ? "" : ` · ${confidenceLabel(active.confidence)}`}`}
        />
      )}

      <Div className="rounded-lg border border-border p-3 space-y-1.5" aria-live="polite">
        <Div className="flex items-baseline justify-between gap-2">
          <Span className="text-sm font-medium">{formatDate(active.date, lang, "medium")}</Span>
          <Span className="text-sm tabular-nums font-medium">
            {tempoLabel(active.noteVal, active.originalBpm)}
          </Span>
        </Div>
        <P className="text-xs text-muted-foreground tabular-nums">{tempoLabel(commonNote,active.bpm)} ·
          {comparable ? t("drilldown.sinceStart", { delta: `${delta >= 0 ? "+" : ""}${delta}` }) : ""}
          {targetBpm && sameTargetFigure ? ` · ${t("drilldown.ofTarget", { pct: Math.round((active.bpm / target!) * 100) })}` : ""}
        </P>
        {active.confidence !== undefined && <P className="text-xs tabular-nums">{confidenceLabel(active.confidence)}</P>}
        {active.session.notes ? (
          <P className="text-xs text-muted-foreground wrap-break-word whitespace-pre-line">{active.session.notes}</P>
        ) : (
          <P className="text-xs text-muted-foreground italic">{t("drilldown.noNotes")}</P>
        )}
      </Div>
    </Div>
  );
}
