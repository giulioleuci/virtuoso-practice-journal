import type { BeatAccent, ClickLevel, Dropout, Meter } from "../constants/clickLevels";
import type { Lang, ReminderFreq } from "./common";

/** The free metronome's whole setup (tempo aside), remembered between visits and saved in presets. */
export interface MetronomeConfig {
  beatsPerBar: number;
  meter: Meter;
  click: ClickLevel;
  accents?: BeatAccent[];
  dropout?: Dropout;
  polyBeats?: number;
}

/** A saved metronome setup with its tempo, kept in the profile so backups carry it. */
export interface MetronomePreset extends MetronomeConfig {
  id: string;
  name: string;
  bpm: number;
}

export interface Profile {
  id: "me";
  name: string;
  lang: Lang;
  reminderTime: string;
  reminderFreq: ReminderFreq;
  reminderDays: number[];
  reminderEnabled?: boolean;
  reminderPreset?: "gentle" | "motivational" | "playful" | "minimal" | "custom";
  reminderCustomTitle?: string;
  reminderCustomBody?: string;
  reminderIncludeContext?: boolean;
  /** Task alerts: "HH:MM" for both kinds, default 09:00. */
  alertTime?: string;
  /** Alert on days with open recurring tasks (off unless enabled in settings). */
  recurringAlertEnabled?: boolean;
  /** Weekdays 0..6 (0 = Sun) for recurring-task alerts; empty or missing = every day. */
  recurringAlertDays?: number[];
  /** Alert after `missedAlertAfter` planned practice days in a row without practice (off unless enabled in settings). */
  missedAlertEnabled?: boolean;
  missedAlertAfter?: number;
  lateRecoveryDays: number;
  carryoverDays?: number;
  /** Skipped occurrences in a row that raise the notice to level 1, 2 and 3; absent = 1, 3, 5. */
  skipLevels?: import("@/domain/logic/skipAlert").SkipLevels;
  /** Days looked back for the soft "sometimes skipped" notice; absent = 7, 0 = off. */
  skipWindow?: number;
  /** Days back a run of skips still counts (the loud notice). */
  skipRunDays?: number;
  graceDay: boolean;
  groupByPhase: boolean;
  hideHeroQuote?: boolean;
  /** Metronome defaults; a section practiced with its own choice keeps it. */
  metronomeSubdivisionPulse?: boolean;
  metronomeSubdivisionClicks?: boolean;
  /** Bars counted in before the metronome starts (0, 1 or 2); absent = 1. */
  metronomeCountIn?: number;
  metronomePresets?: MetronomePreset[];
  /** Skip the summary sheet shown after saving a session. */
  hideSessionSummary?: boolean;
  /** Offer structured scale, arpeggio and cadence fields when adding technique or exercise material. */
  structuredTechnique?: boolean;
  weekStartsOn?: number;
  onboarded: boolean;
  introSeen?: boolean;
  createdAt: number;
}

export type OnboardingInput = Omit<Profile, "id" | "createdAt"> & {
  subjects: Array<Pick<import("./common").Subject, "name" | "type">>;
};
