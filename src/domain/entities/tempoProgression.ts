import type { ClickLevel } from "../constants/clickLevels";
import type { SegmentEntry, SegmentMark, Tempo, TempoStep } from "./common";
export type TempoOwner = { kind: "routine" | "recurrence"; id: number };
export type TempoContext = { itemId: number; segmentId?: number; layers: string[]; techniques: number[] };
export type TempoProgressionRule = { enabled: boolean; /** Offer to wean off the metronome once the target tempo holds; absent = keep the click. */ releaseClick?: boolean; successes: number; window?: number; minConfidence: number; increase: TempoStep; decrease?: { failures: number; step: TempoStep } };
export type TempoProgressionRef = { id: number; cycle: number; minConfidence: number };
export type TempoProgression = { id: number; owner: TempoOwner; context: TempoContext; contextKey: string; tempo: Tempo; click?: ClickLevel; cycle: number; startedAt: number; ruleRevision: number };
export type TempoObservation = { sessionId: number; taskId?: number; date: string; createdAt: number; context: TempoContext; mark: SegmentMark };
export type TempoEvaluation = { evaluated: number; successes: number; trailingSuccesses: number; trailingFailures: number; suggestion?: { direction: "increase" | "decrease"; tempo: Tempo; click?: ClickLevel; reason: "successes" | "failures" }; beatsPerBar?: number; blocked?: "tempo-out-of-range" };
export type TempoPlanUpdate = { taskId: number; date: string; plan: SegmentEntry[] };
export type TempoPlanExclusion = { taskId: number; reason: "source" | "studied" | "customized" | "closed" | "past" };

export type TempoOwnerData = { owner: TempoOwner; rule?: TempoProgressionRule; ruleRevision: number; states: TempoProgression[]; tasks: import("./task").Task[]; observations: TempoObservation[]; segments: import("./library").Segment[]; items: import("./library").LibraryItem[] };
