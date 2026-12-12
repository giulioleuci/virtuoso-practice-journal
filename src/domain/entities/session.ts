import type { SegmentMark } from "./common";
import type { TaskLinkType } from "./task";

export interface SessionSnapshot {
  taskTitle: string;
  subjectName: string;
  itemTitle?: string;
  itemComposer?: string;
  segments?: { id: string; label: string; barStart?: number; barEnd?: number }[];
  collectionName?: string;
  techniqueNames?: string[];
}

export interface Session {
  tempoProgressionIds?: number[];
  tempoSegmentIds?: number[];
  id: number;
  /** Set only when the session was opened from a planned task. */
  taskId?: number;
  /** Absent only on legacy sessions whose task no longer exists. */
  subjectId?: number;
  linkType?: TaskLinkType;
  itemId?: number;
  collectionId?: number;
  date: string;
  notes?: string;
  /** Time actually spent practicing, from the practice clock or edited by hand. */
  durationMs?: number;
  /** What got better / what to work on next time, in the musician's words. */
  improved?: string;
  nextFocus?: string;
  /** One entry per studied section, or a single whole-scope entry. */
  marks: SegmentMark[];
  /** Sections of the task's plan declared not studied in this session. */
  notStudied?: number[];
  snapshot?: SessionSnapshot;
  createdAt: number;
}

/** Metadata of a device-local audio clip; the audio itself lives outside every backup and is found by `uid`. */
export interface Recording {
  id?: number;
  /** Random UUID: the only link between metadata and local audio, immune to numeric id collisions on import. */
  uid: string;
  sessionId: number;
  segmentId?: number;
  date: string;
  title?: string;
  mimeType: string;
  /** Clip length for the player; never study time. */
  durationMs: number;
  createdAt: number;
}

export const sessionTempoIndexes = (marks: SegmentMark[]) => ({
  tempoProgressionIds: [...new Set(marks.flatMap(m => m.progression ? [m.progression.id] : []))].sort((a,b) => a-b),
  tempoSegmentIds: [...new Set(marks.flatMap(m => m.segmentId === undefined ? [] : [m.segmentId, ...(m.with ?? [])]))].sort((a,b) => a-b),
});

/** What a session is about: the task it was opened from (`id` set) or a free choice of subject and content. */
export type SessionTarget = Pick<import("./task").Task, "subjectId" | "linkType" | "itemId" | "collectionId" | "title" | "plan"> & { id?: number };

export type SessionLogInput = Pick<Session, "date" | "notes" | "marks" | "durationMs" | "improved" | "nextFocus"> & {
  helpText?: string;
  /** Section of the target item the question is about. */
  helpSegmentId?: number;
  clips?: import("./audio").AudioDraft[];
};
