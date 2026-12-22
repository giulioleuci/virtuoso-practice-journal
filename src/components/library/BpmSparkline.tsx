import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { useSessionsInRange } from "@/presentation/hooks/useEntities";
import { shiftDay, today as todayKey } from "@/lib/date";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useMemo } from "react";
import { convertTempo } from "@/domain/logic/tempo";
import { topMark } from "@/domain/logic/sessionMetrics";
import { useI18n } from "@/lib/i18n";
import { Div, Span } from "@/ui/html";
import Svg, { Path } from "react-native-svg";
import { color } from "@/ui/theme";

const weeks = 8;

/**
 * Compact sparkline showing best BPM reached per week for sessions linked to
 * tasks belonging to a given library item.
 */
export function BpmSparkline({ itemId }: { itemId: number }) {
  const { t } = useI18n();
  const taskCount = usePresentationRead("tasks.itemCount", [itemId]);
  // One read of the weeks drawn, shared by every card of the list.
  const sessions = useSessionsInRange(shiftDay(todayKey(), -weeks * 7));

  const { points, max, min } = useMemo(() => {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const buckets: (number | null)[] = Array(weeks).fill(null);
    for (const s of sessions ?? []) {
      if (s.itemId !== itemId) continue;
      const mark = topMark(s.marks);
      const bpm = mark?.bpm !== undefined && mark.noteVal ? convertTempo({ bpm: mark.bpm,noteVal: mark.noteVal },"quarter") : undefined;
      if (!bpm) continue;
      const sd = new Date(s.date);
      const diffDays = Math.floor((today.getTime() - sd.getTime()) / 86400000);
      const wkIdx = weeks - 1 - Math.floor(diffDays / 7);
      if (wkIdx < 0 || wkIdx >= weeks) continue;
      const cur = buckets[wkIdx];
      buckets[wkIdx] = cur == null ? bpm : Math.max(cur, bpm);
    }

    const filled: number[] = [];
    let last = 0;
    for (const v of buckets) {
      if (v != null) last = v;
      filled.push(last);
    }
    const nonZero = filled.filter((v) => v > 0);
    return {
      points: filled,
      max: nonZero.length ? Math.max(...nonZero) : 0,
      min: nonZero.length ? Math.min(...nonZero) : 0,
    };
  }, [sessions, itemId]);

  if (!taskCount || max === 0) return null;

  const w = 80, h = 22;
  const range = Math.max(1, max - min);
  const step = points.length > 1 ? w / (points.length - 1) : w;
  const path = points
    .map((v, i) => {
      const y = v === 0 ? h : h - ((v - min) / range) * (h - 2) - 1;
      return `${i === 0 ? "M" : "L"}${(i * step).toFixed(1)},${y.toFixed(1)}`;
    })
    .join(" ");

  return (
    <Div className="flex items-center gap-1.5" title={t("library.bpmSparklineTitle", { min, max, count: weeks })}>
      <Svg width={80} height={20} viewBox={`0 0 ${w} ${h}`} preserveAspectRatio="none">
        <Path d={path} fill="none" stroke={color("primary")} strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
      </Svg>
      <Span className="text-xs text-muted-foreground tabular-nums">{NOTE_GLYPH.quarter} = {max}</Span>
    </Div>
  );
}
