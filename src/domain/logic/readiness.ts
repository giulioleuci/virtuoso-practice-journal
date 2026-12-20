import { compareTempos, isClean } from "./tempo";
import { covers } from "./plan";
/** What the practice log shows about a repertoire piece: coverage, latest results and their dates. Deliberately no score. */
import type { NoteVal, SegmentMark } from "../entities/common";
import type { LibraryItem, Segment } from "../entities/library";
import type { Session } from "../entities/session";

interface Tempo { bpm: number; noteVal?: NoteVal; date: string }

interface SectionEvidence {
  /** Undefined for a piece tracked as a whole. */
  segmentId?: number;
  label: string;
  lastStudied?: string;
  lastConfidence?: { value: number; date: string };
  lastTempo?: Tempo;
  /** Latest result reached with study methods, shown apart: it never counts as confidence, tempo or best. */
  lastAssisted?: Tempo & { confidence?: number; methods: string[] };
}

export interface PieceEvidence {
  /** Current sections of the piece; 0 means the piece is tracked as a whole. */
  total: number;
  /** Current sections with at least one confidence rating. */
  rated: number;
  sections: SectionEvidence[];
  lastStudied?: string;
  /** Labels of current sections never studied. */
  toDo: string[];
  /** Labels whose latest confidence is 1 or 2 ("" for a whole piece). */
  lowConfidence: string[];
  /** Best complete result per note value, ordered by equivalent musical velocity. */
  best: Tempo[];
  targetBpm?: number;
}

/** Oldest first; same-day sessions by creation time, then id, so "latest" is stable. */
const chronological = (sessions: Session[]) =>
  sessions.toSorted((a, b) => a.date.localeCompare(b.date) || a.createdAt - b.createdAt || a.id - b.id);

function recordEvidence(row: SectionEvidence, mark: SegmentMark, date: string) {
  row.lastStudied = date;
  const { bpm, noteVal, confidence } = mark;
  if (!isClean(mark)) {
    if (bpm) row.lastAssisted = { bpm, noteVal, date, confidence, methods: mark.methods ?? [] };
    return;
  }
  if (confidence !== undefined) row.lastConfidence = { value: confidence, date };
  if (bpm) row.lastTempo = { bpm, noteVal, date };
}

function evidenceFor(ordered: Session[], segmentId: number | undefined, label: string): SectionEvidence {
  const row: SectionEvidence = { segmentId, label };
  for (const s of ordered) for (const m of s.marks) {
    if (segmentId !== undefined && !covers(m, segmentId)) continue;
    recordEvidence(row, m, s.date);
  }
  return row;
}

export function pieceEvidence(item: Pick<LibraryItem, "targetBpm">, segments: Pick<Segment, "id" | "label">[], sessions: Session[]): PieceEvidence {
  const ordered = chronological(sessions);
  const sections = segments.length ? segments.map((s) => evidenceFor(ordered, s.id, s.label)) : [evidenceFor(ordered, undefined, "")];
  const best = new Map<NoteVal, Tempo>();
  for (const s of ordered) for (const m of s.marks) {
    const noteVal = m.noteVal;
    if (noteVal === undefined || !isClean(m)) continue;
    if (m.bpm && m.bpm > (best.get(noteVal)?.bpm ?? 0)) best.set(noteVal, { bpm: m.bpm, noteVal, date: s.date });
  }
  return {
    total: segments.length,
    rated: segments.length ? sections.filter((r) => r.lastConfidence).length : 0,
    sections,
    lastStudied: ordered.at(-1)?.date,
    toDo: segments.length ? sections.filter((r) => !r.lastStudied).map((r) => r.label) : [],
    lowConfidence: sections.filter((r) => r.lastConfidence && r.lastConfidence.value <= 2).map((r) => r.label),
    best: [...best.values()].sort((a,b) => compareTempos({ bpm: b.bpm,noteVal: b.noteVal! },{ bpm: a.bpm,noteVal: a.noteVal! })),
    targetBpm: item.targetBpm,
  };
}
