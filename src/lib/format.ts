import type { Meter } from "@/domain/constants/clickLevels";
import { meterGroups } from "@/domain/logic/click";
import type { NoteVal, SegmentEntry, SegmentMark } from "@/domain/entities/common";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { firstTempo } from "@/domain/logic/plan";
import { meanConfidence, topMark } from "@/domain/logic/sessionMetrics";

/** "♩ = 96" */
export const tempoLabel = (noteVal: NoteVal | undefined, bpm: number): string => `${noteVal ? NOTE_GLYPH[noteVal] : "?"} = ${bpm}`;

/** "★ 4" or "★ 3.5" for a mean confidence. */
export const confidenceLabel = (confidence: number): string => `★ ${Number.isInteger(confidence) ? confidence : confidence.toFixed(1)}`;

/** Target tempo of a task plan, when it has one. */
export function planTempoLabel(plan: SegmentEntry[]): string | undefined {
  const entry = firstTempo(plan);
  return entry?.bpm ? tempoLabel(entry.noteVal, entry.bpm) : undefined;
}

/** One-line result of a session: top tempo and mean confidence, e.g. "♩ = 96 · ★ 4". */
export function sessionLabel(marks: SegmentMark[]): string {
  const tempos = [...new Set(marks.filter(m => m.bpm !== undefined).map(m => m.noteVal))].map(note => topMark(marks.filter(m => (m.noteVal) === note))).flatMap(mark => mark?.bpm ? [tempoLabel(mark.noteVal, mark.bpm)] : []);
  tempos.push(...marks.filter(m => m.bpm !== undefined && m.noteVal === undefined).map(m => tempoLabel(undefined,m.bpm!)));
  const confidence = meanConfidence(marks);
  return [...tempos, confidence ? confidenceLabel(confidence) : undefined].filter(Boolean).join(" · ");
}

/** "Simple · 2", "Compound · 3", "2+3 · 5" (groups · subdivisions per bar); short gives "Simple", "Compound", "2+3" for tight triggers. */
export function meterLabel(meter: Meter, t: (key: string) => string, short = false): string {
  if (meter === "simple" || meter === "compound") return short ? t(`meter.${meter}`) : `${t(`meter.${meter}`)} · ${meter === "simple" ? 2 : 3}`;
  return short ? meter : `${meter} · ${meterGroups(meter).reduce((a, b) => a + b, 0)}`;
}
