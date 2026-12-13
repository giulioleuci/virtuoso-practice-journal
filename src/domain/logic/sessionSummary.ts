import type { SegmentMark, Tempo } from "../entities/common";
import type { Session } from "../entities/session";
import { entryKey, lastMarkFor } from "./plan";
import { normalizedTempo } from "./tempo";

export interface SummaryRow {
  key: string;
  label: string;
  tempo: Tempo;
  previous?: Tempo;
  /** Share of the target tempo reached, rounded; absent without a target. */
  targetPct?: number;
  reachedTarget: boolean;
  /** Faster than every earlier tempo of this section (and there was at least one). */
  record: boolean;
  confidence?: number;
  previousConfidence?: number;
}

const tempoOf = (m?: SegmentMark): Tempo | undefined => m?.bpm && m.noteVal ? { bpm: m.bpm, noteVal: m.noteVal } : undefined;

/** One row per logged section that has a tempo, compared with its previous result and its history; tempos compare by normalized speed. */
export function sessionSummary(marks: SegmentMark[], previous: SegmentMark[], history: Session[], label: (m: SegmentMark) => string): SummaryRow[] {
  return marks.flatMap((m) => {
    const tempo = tempoOf(m);
    if (!tempo) return [];
    const before = lastMarkFor(previous, m);
    const key = entryKey(m);
    const earlier = history.flatMap((s) => s.marks).filter((x) => entryKey(x) === key).flatMap((x) => tempoOf(x) ?? []).map(normalizedTempo);
    const target = m.targetBpm && m.targetNoteVal ? { bpm: m.targetBpm, noteVal: m.targetNoteVal } : undefined;
    const targetPct = target && Math.round(normalizedTempo(tempo) / normalizedTempo(target) * 100);
    return [{ key, label: label(m), tempo, previous: tempoOf(before), targetPct, reachedTarget: (targetPct ?? 0) >= 100,
      record: earlier.length > 0 && normalizedTempo(tempo) > Math.max(...earlier), confidence: m.confidence, previousConfidence: before?.confidence }];
  });
}
