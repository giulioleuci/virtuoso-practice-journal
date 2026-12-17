import type { SubtaskOrder } from "./task";

export type StudyPoolEntry = (
  | { type: "item"; id: number }
  | { type: "segment"; id: number; /** Other sections drawn together with `id` as one subtask. */ with?: number[] }
  | { type: "collection"; id: number }
) & {
  repetitions?: Pick<import("./common").SegmentEntry, "segmentId" | "repetitions">[];
  /** Study methods planned on every section this entry draws. */
  methods?: string[];
};

export interface StudyGroup {
  id: string;
  name: string;
  pool: StudyPoolEntry[];
  /** Optional per-group weekly repetition cap, overriding the routine cap. */
  repetitionCap?: number;
  /** Fold everything the group draws on a day into one task whose sections span several library items. */
  combine?: boolean;
  /** Importance given to every task the group generates. */
  importance?: import("./task").TaskImportance;
}

/** How strongly the draw favours entries that need more practice. */
export type StudyAdaptivity = "uniform" | "balanced" | "aggressive" | "obsessive";

/** Practice history for one pool entry. */
export interface StudyPoolStat {
  /** Recency-weighted average confidence 1-5, or null when there is no history. */
  confidence: number | null;
  /** Fraction of the target tempo still to reach, from the last comparable session. */
  tempoShortfall?: number;
  /** Local `YYYY-MM-DD` key of the last logged session, when known. */
  lastPracticed?: string;
  sessions: number;
}

export interface StudyRoutine {
  tempoRule?: import("./tempoProgression").TempoProgressionRule;
  tempoRuleRevision?: number;
  id: number;
  name?: string;
  parentTaskId?: number;
  subjectId: number;
  groups: StudyGroup[];
  matrix: Record<string, Record<string, number>>;
  weeksAhead: number;
  repetitionCap: number;
  subtaskOrder?: SubtaskOrder;
  /** @deprecated Legacy boolean flag; superseded by `adaptivity`. */
  useSpacedRepetition?: boolean;
  adaptivity?: StudyAdaptivity;
  /** Avoid drawing the same entry two days in a row. */
  avoidBackToBack?: boolean;
  /** Own thresholds for the skipped-task notice; absent = Settings. */
  skipLevels?: import("@/domain/logic/skipAlert").SkipLevels;
  skipWindow?: number;
  /** Days back a run of skips still counts (the loud notice). */
  skipRunDays?: number;
  startDate: string;
  /** Last date (inclusive) whose tasks are written to the DB. */
  materializedUntil?: string;
  createdAt: number;
  deletedAt?: number;
}

export type StudyRoutineInput = Omit<StudyRoutine, "id" | "createdAt" | "deletedAt">;
