import { storageKeys } from "@/lib/storageKeys";
import { z } from "zod";
import { segmentMarkSchema } from "@/lib/schemas";
import type { SegmentMark } from "@/domain/entities/common";
import type { AudioDraft } from "@/domain/entities/audio";

export interface SessionDraft {
  marks: SegmentMark[];
  notes: string;
  /** Practice clock reading, kept so a reload resumes the time. */
  durationMs?: number;
  improved?: string;
  nextFocus?: string;
  clips: AudioDraft[];
  needHelp: boolean;
  helpText: string;
  helpSegmentId?: number;
  subjectId?: number;
  itemId?: number;
  title?: string;
  date?: string;
}

const draftSchema = z.object({
  marks: z.array(segmentMarkSchema.extend({ bpm: z.number().optional() })),
  notes: z.string(),
  durationMs: z.number().int().min(0).optional(),
  improved: z.string().optional(),
  nextFocus: z.string().optional(),
  clips: z.array(z.object({ uid: z.string(), mimeType: z.string(), durationMs: z.number().nonnegative(), segmentId: z.number().optional(), title: z.string().optional() })),
  needHelp: z.boolean(),
  helpText: z.string(),
  helpSegmentId: z.number().optional(),
  subjectId: z.number().optional(),
  itemId: z.number().optional(),
  title: z.string().optional(),
  date: z.string().optional(),
});
/** Whether the musician has entered anything worth discarding: ratings, notes, recordings, a question or a title. Tempos, layers and techniques seeded from the plan do not count. */
export const draftHasContent = (d: SessionDraft): boolean =>
  !!(d.notes.trim() || d.improved?.trim() || d.nextFocus?.trim() || d.clips.length || d.needHelp || d.title?.trim() || d.marks.some((m) => m.confidence || m.mood || m.focus || m.relaxation || m.notes?.trim() || m.repetitions?.some(row => row.count || row.targetCount === undefined)));
export const sessionDraftKey = (scope: string) => `virtuoso-session-${scope}`;
export const taskDraftScope = (task: { id?: number; createdAt: number }) => `task-${task.id}-${task.createdAt}`;

export function readSessionDraft(scope: string): SessionDraft | undefined {
  try {
    const result = draftSchema.safeParse(JSON.parse(localStorage.getItem(sessionDraftKey(scope)) ?? "null"));
    return result.success ? result.data as SessionDraft : undefined;
  } catch { return undefined; }
}

// Ratings used to be drafted on their own, one key per task: still read once, dropped when the session is saved or discarded.
const legacyMarksKey = (taskId: number) => `virtuoso-marks-${taskId}`;
export function readLegacyMarks(taskId: number): SegmentMark[] | undefined {
  try {
    const old = segmentMarkSchema.array().safeParse(JSON.parse(localStorage.getItem(legacyMarksKey(taskId)) ?? "null"));
    return old.success ? old.data as SegmentMark[] : undefined;
  } catch { return undefined; /* A corrupt legacy draft must not prevent logging. */ }
}
export function dropLegacyMarks(taskId: number) {
  try { localStorage.removeItem(legacyMarksKey(taskId)); } catch { /* Storage blocked: the session itself is safe. */ }
}

/** An explicit data wipe must also remove unsaved personal notes and old rating drafts. */
export function clearSessionDrafts() {
  for (const key of storageKeys()) {
    if (key.startsWith("virtuoso-session-") || key.startsWith("virtuoso-marks-")) localStorage.removeItem(key);
  }
}
