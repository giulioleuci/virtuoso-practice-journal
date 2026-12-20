import type { NoteVal } from "../constants/noteValues";
import type { BeatAccent, ClickLevel, Dropout, Meter } from "../constants/clickLevels";

export type { NoteVal };
export type Tempo = { bpm: number; noteVal: NoteVal };
export type TempoProgressionRef = { id: number; cycle: number; minConfidence: number; minRelaxation?: number };
export type TempoStep = { kind: "fixed"; value: number; noteVal: NoteVal } | { kind: "percent"; value: number };
export type Lang = "en" | "it" | "es" | "de";
export type SubjectType = "instrument" | "theory" | "composition" | "other";
export type LibraryKind = "piece" | "study" | "technique" | "exercise" | "theory";
export type CollectionKind = "manual" | "collection";
export type ColorKey = "terracotta" | "sage" | "gold" | "blue" | "plum" | "coral" | "amber" | "teal" | "indigo" | "slate";
export type ReminderFreq = "daily" | "weekdays" | "custom";

export type SkipLevels = [number, number, number];
export interface SkipSettings {
  /** Skipped occurrences in a row that raise the notice to level 1, 2 and 3; absent = 1, 3, 5. */
  skipLevels?: SkipLevels;
  /** Days looked back for the soft "sometimes skipped" notice; absent = 7, 0 = off. */
  skipWindow?: number;
  /** Days back a run of skips still counts (the loud notice). */
  skipRunDays?: number;
}

export interface PracticeRepetition {
  id: string;
  /** Empty for the whole section. Otherwise a musician-entered label, e.g. bars 12–14, left hand. */
  fragment: string;
  count: number;
  bpm?: number;
  noteVal?: NoteVal;
  modifiers: string[];
  targetCount?: number;
}

/** What is planned (task) or what was done (session) on one section; `segmentId` is empty for a whole-task entry. */
export interface SegmentEntry {
  repetitions?: PracticeRepetition[];
  progression?: TempoProgressionRef;
  segmentId?: number;
  /** Other sections studied together with `segmentId` as one subtask. */
  with?: number[];
  bpm?: number;
  noteVal?: NoteVal;
  /** Plan = planned click level, mark = level actually played; absent means every beat. */
  click?: ClickLevel;
  /** Minutes this subtask lasts in a timed block (practice mode moves on when they are up). */
  minutes?: number;
  layers: string[];
  techniques: number[];
  /** Study methods (names from `Subject.practiceModifiers`): planned for the section, or used while studying it. They change how the
   *  section is played and are dropped in performance. */
  methods?: string[];
}

/** Result of practicing one section: reached tempo, four 1-5 ratings and the planned target at that time. */
export interface SegmentMark extends SegmentEntry {
  /** The tempo and confidence were reached with `methods`. Absent or false: a clean result, even with `methods` listed. */
  assisted?: boolean;
  confidence?: number;
  /** 1 very negative … 5 very positive: how working on the section felt. */
  mood?: number;
  /** 1 very low … 5 very high: how well attention held. */
  focus?: number;
  /** 1 very tense … 5 completely relaxed: how loose the body was while playing the section. */
  relaxation?: number;
  /** Free text about how working on this section went. */
  notes?: string;
  targetBpm?: number;
  targetNoteVal?: NoteVal;
  /** Beats per bar the section was practiced in (1-12). */
  beatsPerBar?: number;
  /** Beat subdivision the section was practiced in; absent = simple. */
  meter?: Meter;
  /** Loudness per beat of the bar; absent or a different length = strong downbeat, weak beats. */
  accents?: BeatAccent[];
  /** Silent bars while practicing the section. */
  dropout?: Dropout;
  /** A second voice sounding every N beats (2-12). */
  polyBeats?: number;
  /** Section's own metronome choices; absent = the profile default. */
  subdivisionPulse?: boolean;
  subdivisionClicks?: boolean;
}

/** The four per-section ratings in display order; each is an integer 1-5. */
export const RATING_KEYS = ["mood", "focus", "relaxation", "confidence"] as const;
export type RatingKey = typeof RATING_KEYS[number];

export interface Subject {
  id?: number;
  name: string;
  type: SubjectType;
  layers?: string[];
  practiceModifiers?: string[];
  color?: ColorKey;
  customColor?: string;
  createdAt: number;
  deletedAt?: number;
}

export interface Technique {
  id: number;
  subjectId: number;
  name: string;
  createdAt: number;
  deletedAt?: number;
}

export type Draft<T extends { id?: number }> = Omit<T, "id"> & { id?: number };
