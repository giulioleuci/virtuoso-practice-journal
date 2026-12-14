import type { TechniqueSpec } from "@/domain/constants/keys";
import type { Meter } from "@/domain/constants/clickLevels";
import { meterGroups } from "@/domain/logic/click";
import type { NoteVal, SegmentEntry, SegmentMark } from "@/domain/entities/common";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { firstTempo } from "@/domain/logic/plan";
import { meanConfidence, topMark } from "@/domain/logic/sessionMetrics";
import { today } from "@/lib/date";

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

const SIMPLE_SUBDIVISIONS: Partial<Record<Meter, number>> = { simple: 2, compound: 3, sixteenths: 4, sextuplets: 6 };

/** "Simple · 2", "Compound · 3", "2+3 · 5" (groups · subdivisions per bar); short gives "Simple", "Compound", "2+3" for tight triggers. */
export function meterLabel(meter: Meter, t: (key: string) => string, short = false): string {
  if (meter === "3:2") return short ? meter : t("meter.quarterTriplet");
  if (meter in SIMPLE_SUBDIVISIONS) return short ? t(`meter.${meter}`) : `${t(`meter.${meter}`)} · ${SIMPLE_SUBDIVISIONS[meter]}`;
  return short ? meter : `${meter} · ${meterGroups(meter).reduce((a, b) => a + b, 0)}`;
}

/** "D major scale", "Perfect cadence in B♭ minor": the title generated from a structured technique. */
export function techniqueTitle(spec: TechniqueSpec, t: (key: string, vars?: Record<string, string | number>) => string): string {
  const tonic = t(`pitch.${spec.tonic}`), type = t(`technique.${spec.family}.${spec.type}`);
  return t(`technique.title.${spec.family}`, spec.family === "cadence" ? { type, tonic, mode: t(spec.minor ? "technique.minorMode" : "technique.major") } : { tonic, type });
}

/** "m:ss", or "h:mm:ss" from one hour. */
export function formatClock(ms: number): string {
  const total = Math.floor(ms / 1000), h = Math.floor(total / 3600), m = Math.floor(total / 60) % 60, s = total % 60;
  return h ? `${h}:${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}` : `${m}:${String(s).padStart(2, "0")}`;
}

/** "Today", "Yesterday" or "N days ago" for a day key. */
export function daysAgoLabel(dateStr: string, t: (k: string, v?: Record<string, number>) => string): string {
  const todayKey = today();
  if (dateStr === todayKey) return t("common.today");
  const diff = Math.round(
    (new Date(todayKey).getTime() - new Date(dateStr).getTime()) / 86400000
  );
  if (diff === 1) return t("session.lastSessionYesterday");
  return t("session.lastSessionDaysAgo", { count: diff });
}
