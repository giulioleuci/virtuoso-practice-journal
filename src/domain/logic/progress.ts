import { compareTempos, convertTempo, goalOf } from "./tempo";
import { RATING_KEYS, type SegmentEntry, type SegmentMark, type Tempo } from "../entities/common";
import type { LibraryItem, Segment } from "../entities/library";
import type { Session } from "../entities/session";
import type { Task } from "../entities/task";
import { covers, entryFor, latestMarks, members } from "./plan";
import { meanConfidence, meanRating, tempoAttainment } from "./sessionMetrics";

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

type ProgressSession = Pick<Session, "taskId" | "subjectId" | "itemId" | "date" | "marks">;

function sessionMarks(s: ProgressSession, f: ProgressFilter) {
  if (f.subjectId != null && s.subjectId !== f.subjectId) return;
  if (f.itemId != null && s.itemId !== f.itemId) return;
  if (f.from && s.date < f.from) return;
  if (f.to && s.date > f.to) return;
  if (f.segmentId == null) return s.marks;
  const marks = s.marks.filter(m => covers(m, f.segmentId!));
  return marks.length ? marks : undefined;
}

function targetFor(mark: SegmentMark, plan: SegmentEntry[]): Tempo | undefined {
  if (mark.targetBpm !== undefined && mark.targetNoteVal !== undefined) {
    return { bpm: mark.targetBpm, noteVal: mark.targetNoteVal };
  }
  // Only legacy results with neither target field can use the current plan.
  if (mark.targetBpm !== undefined || mark.targetNoteVal !== undefined) return;
  const planned = entryFor(plan, mark);
  if (planned?.bpm !== undefined && planned.noteVal !== undefined) return { bpm: planned.bpm, noteVal: planned.noteVal };
}

function addTempos(week: { bpm: number | null; tracked: number; hit: number }, marks: SegmentMark[], plan: SegmentEntry[]) {
  for (const mark of marks) {
    if (!mark.bpm || !mark.noteVal) continue;
    const reached = { bpm: mark.bpm, noteVal: mark.noteVal };
    week.bpm = Math.max(week.bpm ?? 0, convertTempo(reached, "quarter"));
    const target = targetFor(mark, plan);
    if (!target) continue;
    week.tracked++;
    if (compareTempos(reached, target) >= 0) week.hit++;
  }
}

/** Weekly progress series for one subject (or all if subjectId undefined), oldest first, last `weeks` weeks ending at `today`. */
export function weeklyProgress(
  sessions: ProgressSession[],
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
    const marks = sessionMarks(s, f);
    if (!marks) continue;
    const a = acc.get(mondayKey(s.date));
    if (!a) continue;
    a.days.add(s.date);
    // Session first, then week: a task with many sections weighs as one observation.
    for (const key of RATING_KEYS) { const value = meanRating(marks, key); if (value) a[key].push(value); }
    const task = s.taskId === undefined ? undefined : taskById.get(s.taskId);
    addTempos(a, marks, task?.plan ?? []);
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

/** Where a task stands: mean tempo reached against its goals (1 = there) and mean ratings, each absent without results. */
export interface TaskProgress { attained?: number; confidence?: number; relaxation?: number }

/** Latest result per subtask over the whole history of the task's material (or of the task itself, if free-form), measured against the
 *  section's goal tempo, else the material's, else the target saved with the result. */
export function taskProgress(task: Task, sessions: Session[], items: LibraryItem[], segments: Segment[]): TaskProgress {
  const history = sessions.filter((s) => (task.itemId !== undefined ? s.itemId === task.itemId : s.taskId === task.id));
  // A whole-piece entry covers every section; a group covers each of its members.
  const inPlan = (m: SegmentMark) => !task.plan.length || task.plan.some((e) => !members(e).length || members(m).some((id) => covers(e, id)));
  const latest = (has?: (m: SegmentMark) => boolean) => [...latestMarks(history, has).values()].filter(inPlan);
  const item = items.find((i) => i.id === task.itemId);
  return {
    attained: tempoAttainment(latest(), (m) => goalOf(segments.find((x) => x.id === m.segmentId)) ?? goalOf(item)),
    confidence: meanConfidence(latest((m) => m.confidence !== undefined)),
    relaxation: meanRating(latest((m) => m.relaxation !== undefined), "relaxation"),
  };
}
