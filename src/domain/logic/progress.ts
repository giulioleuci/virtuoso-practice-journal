import { compareTempos,convertTempo } from "./tempo";
import { RATING_KEYS, type SegmentEntry } from "../entities/common";
import type { Session } from "../entities/session";
import { covers, entryFor } from "./plan";
import { meanRating } from "./sessionMetrics";

export interface ProgressWeek {
  weekKey: string;
  /** Best verified tempo in quarter-note BPM (null if none complete). */
  bpm: number | null;
  /** Average confidence 1..5 (null if none rated). */
  confidence: number | null;
  /** Average mood 1..5, session means first (null if none rated). */
  mood: number | null;
  /** Average focus 1..5, session means first (null if none rated). */
  focus: number | null;
  /** Average relaxation 1..5, session means first (null if none rated). */
  relaxation: number | null;
  /** Distinct days with at least one session (0..7). */
  activeDays: number;
  /** Percentage of BPM-tracked sessions reaching their target (null if none). */
  goalRate: number | null;
}

export interface ProgressTask { id?: number; subjectId: number; itemId?: number; plan?: SegmentEntry[] }

export interface ProgressFilter { subjectId?: number; itemId?: number; segmentId?: number; from?: string; to?: string }

function mondayKey(date: string): string {
  const [y, m, d] = date.split("-").map(Number);
  const dt = new Date(Date.UTC(y, (m ?? 1) - 1, d ?? 1));
  dt.setUTCDate(dt.getUTCDate() - ((dt.getUTCDay() + 6) % 7));
  return dt.toISOString().slice(0, 10);
}

/** Weekly progress series for one subject (or all if subjectId undefined), oldest first, last `weeks` weeks ending at `today`. */
export function weeklyProgress(
  sessions: Pick<Session, "taskId" | "subjectId" | "itemId" | "date" | "marks">[],
  tasks: ProgressTask[],
  filter: number | undefined | ProgressFilter,
  weeks: number,
  today: string,
): ProgressWeek[] {
  const f: ProgressFilter = typeof filter === "object" ? filter : { subjectId: filter };
  const taskById = new Map(tasks.map((t) => [t.id, t]));
  const end = mondayKey(today);
  const keys: string[] = [];
  const base = new Date(`${end}T00:00:00Z`);
  for (let i = weeks - 1; i >= 0; i--) {
    const d = new Date(base);
    d.setUTCDate(d.getUTCDate() - 7 * i);
    keys.push(d.toISOString().slice(0, 10));
  }
  const acc = new Map(keys.map((k) => [k, { bpm: null as number | null, confidence: [] as number[], mood: [] as number[], focus: [] as number[], relaxation: [] as number[], days: new Set<string>(), hit: 0, tracked: 0 }]));
  for (const s of sessions) {
    const task = s.taskId === undefined ? undefined : taskById.get(s.taskId);
    if (f.subjectId != null && s.subjectId !== f.subjectId) continue;
    if (f.itemId != null && s.itemId !== f.itemId) continue;
    if (f.from && s.date < f.from) continue;
    if (f.to && s.date > f.to) continue;
    const marks = f.segmentId != null ? s.marks.filter((m) => covers(m, f.segmentId!)) : s.marks;
    if (f.segmentId != null && !marks.length) continue;
    const a = acc.get(mondayKey(s.date));
    if (!a) continue;
    a.days.add(s.date);
    // Session first, then week: a task with many sections weighs as one observation.
    for (const key of RATING_KEYS) { const value = meanRating(marks, key); if (value) a[key].push(value); }
    for (const m of marks) {
      if (!m.bpm || !m.noteVal) continue;
      const reached = { bpm: m.bpm,noteVal: m.noteVal };
      a.bpm = Math.max(a.bpm ?? 0,convertTempo(reached,"quarter"));
      const planned = entryFor(task?.plan ?? [],m);
      const target = m.targetBpm !== undefined && m.targetNoteVal !== undefined ? { bpm: m.targetBpm,noteVal: m.targetNoteVal } : m.targetBpm === undefined && m.targetNoteVal === undefined && planned?.bpm !== undefined && planned.noteVal !== undefined ? { bpm: planned.bpm,noteVal: planned.noteVal } : undefined;
      if (target) { a.tracked++; if (compareTempos(reached,target) >= 0) a.hit++; }
    }
  }
  const avg = (xs: number[]) => (xs.length ? Math.round((xs.reduce((x, y) => x + y, 0) / xs.length) * 100) / 100 : null);
  return keys.map((k) => {
    const a = acc.get(k)!;
    return {
      weekKey: k,
      bpm: a.bpm,
      confidence: avg(a.confidence),
      mood: avg(a.mood),
      focus: avg(a.focus),
      relaxation: avg(a.relaxation),
      activeDays: a.days.size,
      goalRate: a.tracked ? Math.round((a.hit / a.tracked) * 100) : null,
    };
  });
}
