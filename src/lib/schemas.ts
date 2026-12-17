import type { StudyAdaptivity, StudyGroup } from "@/domain/entities/studyRoutine";
/** Centralized Zod schemas shared across forms. */
import { z } from "zod";
import { SUBTASK_ORDERS, TASK_IMPORTANCE, type SubtaskOrder } from "@/domain/entities/task";
import { BPM_MIN, BPM_MAX, NOTE_VALUES } from "@/domain/constants/noteValues";
import { TEMPO_INCREASE_BASES } from "@/domain/entities/tempoProgression";
import { PITCHES, TECHNIQUE_FAMILIES, TECHNIQUE_TYPES } from "@/domain/constants/keys";
import { ACCENTS, CLICK_CHOICES, DROPOUT_STRENGTHS, METERS } from "@/domain/constants/clickLevels";

export const noteValSchema = z.enum(NOTE_VALUES);
export const clickSchema = z.enum(CLICK_CHOICES);
const barsSchema = z.number().int().min(1).max(16);
export const dropoutSchema = z.discriminatedUnion("kind", [
  z.object({ kind: z.literal("bars"), on: barsSchema, off: barsSchema }),
  z.object({ kind: z.literal("random"), strength: z.enum(DROPOUT_STRENGTHS) }),
]);
export const bpmSchema = z.number().int().min(BPM_MIN).max(BPM_MAX);
const ratingSchema = z.number().int().min(1).max(5);

const fixedTempoStep = z.object({ kind: z.literal("fixed"), value: z.number().int().positive().finite(), noteVal: noteValSchema });
const percentTempoStep = z.object({ kind: z.literal("percent"), value: z.number().positive().finite() });
const tempoStepSchema = z.discriminatedUnion("kind", [fixedTempoStep, percentTempoStep]);
export const tempoRuleSchema = z.object({
  enabled: z.boolean(), releaseClick: z.boolean().optional(), successes: z.number().int().positive(), window: z.number().int().positive().optional(),
  minConfidence: ratingSchema, minRelaxation: ratingSchema.optional(), increase: z.discriminatedUnion("kind", [
    fixedTempoStep,
    percentTempoStep.extend({ base: z.enum(TEMPO_INCREASE_BASES).optional() }),
  ]),
  decrease: z.object({ failures: z.number().int().positive(), step: tempoStepSchema }).optional(),
}).refine(v => v.window === undefined || v.window >= v.successes, { path: ["window"], message: "Window must be at least the required successes" })
  .refine(v => v.decrease?.step.kind !== "percent" || v.decrease.step.value < 100, { path: ["decrease"], message: "Decrease must be below 100%" });
const tempoProgressionRefSchema = z.object({ id: z.number().int().positive(), cycle: z.number().int().positive(), minConfidence: ratingSchema, minRelaxation: ratingSchema.optional() });
export const tempoProgressionSchema = z.object({
  id: z.number().int().positive(), owner: z.object({ kind: z.enum(["routine", "recurrence"]), id: z.number().int().positive() }),
  context: z.object({ itemId: z.number().int().positive(), segmentId: z.number().int().positive().optional(), with: z.array(z.number().int().positive()).min(1).optional(), layers: z.array(z.string()), techniques: z.array(z.number().int().positive()) }),
  contextKey: z.string(), tempo: z.object({ bpm: bpmSchema, noteVal: noteValSchema }), click: clickSchema.optional(),
  cycle: z.number().int().positive(), startedAt: z.number().finite().nonnegative(), ruleRevision: z.number().int().positive(),
});

const modifierNameSchema = z.string().trim().min(1).max(120);
export const practiceModifiersSchema = z.array(modifierNameSchema).refine(
  names => new Set(names.map(name => name.toLowerCase())).size === names.length,
);
const repetitionCountSchema = z.number().int().nonnegative();
const repetitionSchema = z.object({
  id: z.string().min(1),
  fragment: z.string().trim().max(120),
  count: repetitionCountSchema,
  bpm: bpmSchema.optional(),
  noteVal: noteValSchema.optional(),
  modifiers: practiceModifiersSchema,
});
const repetitionList = <T extends { id: string }>(rows: T[]) => new Set(rows.map(row => row.id)).size === rows.length;
const plannedRepetitionsSchema = z.array(repetitionSchema.extend({ count: repetitionCountSchema.positive() })).refine(repetitionList);

export const segmentEntrySchema = z.object({
  repetitions: plannedRepetitionsSchema.optional(),
  progression: tempoProgressionRefSchema.optional(),
  segmentId: z.number().int().positive().optional(),
  with: z.array(z.number().int().positive()).min(1).optional(),
  bpm: bpmSchema.optional(),
  noteVal: noteValSchema.optional(),
  click: clickSchema.optional(),
  minutes: z.number().int().min(1).max(180).optional(),
  layers: z.array(z.string()),
  techniques: z.array(z.number()),
  methods: practiceModifiersSchema.optional(),
});

const metronomeExtras = {
  accents: z.array(z.enum(ACCENTS)).min(1).max(12).optional(),
  dropout: dropoutSchema.optional(),
  polyBeats: z.number().int().min(2).max(12).optional(),
};

export const metronomeConfigSchema = z.object({
  beatsPerBar: z.number().int().min(1).max(12), meter: z.enum(METERS), click: clickSchema, ...metronomeExtras,
});

export const metronomePresetSchema = metronomeConfigSchema.extend({ id: z.string().min(1).max(64), name: z.string().trim().min(1).max(60), bpm: bpmSchema });
export const presetFileSchema = z.object({ kind: z.literal("virtuoso-metronome-presets"), version: z.literal(1), presets: z.array(metronomePresetSchema).max(100) });

export const segmentMarkSchema = segmentEntrySchema.extend({
  assisted: z.boolean().optional(),
  repetitions: z.array(repetitionSchema.extend({ targetCount: repetitionCountSchema.positive().optional() })).refine(repetitionList).optional(),
  confidence: ratingSchema.optional(),
  mood: ratingSchema.optional(),
  focus: ratingSchema.optional(),
  relaxation: ratingSchema.optional(),
  notes: z.string().max(2000).optional(),
  targetBpm: bpmSchema.optional(),
  targetNoteVal: noteValSchema.optional(),
  beatsPerBar: z.number().int().min(1).max(12).optional(),
  meter: z.enum(METERS).optional(),
  ...metronomeExtras,
  subdivisionPulse: z.boolean().optional(),
  subdivisionClicks: z.boolean().optional(),
});

/** Every section belongs to one subtask at most, grouped or not. */
export const oneEntryPerSection = (marks: { segmentId?: number; with?: number[] }[]) => {
  const ids = marks.flatMap((m): (number | "whole")[] => m.segmentId === undefined ? ["whole"] : [m.segmentId, ...(m.with ?? [])]);
  return new Set(ids).size === ids.length && marks.every((m) => m.segmentId !== undefined || !m.with);
};

/** A result reached with study methods names them. */
export const assistedNeedsMethods = (marks: { assisted?: boolean; methods?: string[] }[]) => marks.every((m) => !m.assisted || !!m.methods?.length);

/** Edits of stored sessions: historical marks may lack ratings. */
export const sessionInputSchema = z.object({
  notes: z.string().trim().max(2000).optional(),
  durationMs: z.number().int().min(0).max(86_400_000).optional(),
  improved: z.string().trim().max(2000).optional(),
  nextFocus: z.string().trim().max(2000).optional(),
  marks: z.array(segmentMarkSchema).refine(oneEntryPerSection, "Each section appears once").refine(assistedNeedsMethods, "Assisted results need methods"),
});

/** A progression that asks for relaxation needs it rated. */
const relaxationRated = (marks: { relaxation?: number; progression?: { minRelaxation?: number } }[]) => marks.every((m) => m.progression?.minRelaxation === undefined || m.relaxation !== undefined);

/** New sessions: at least one studied entry, each with a confidence rating; mood and focus are optional, relaxation only when the progression rule uses it. */
export const newSessionInputSchema = sessionInputSchema.extend({
  marks: z.array(segmentMarkSchema.required({ confidence: true })).min(1).refine(oneEntryPerSection, "Each section appears once").refine(assistedNeedsMethods, "Assisted results need methods").refine(relaxationRated, "Relaxation is required"),
});

export const taskLinkTypeSchema = z.enum(["free", "item", "collection"]);
export const subtaskOrderSchema = z.enum(SUBTASK_ORDERS);

export const taskInputSchema = z.object({
  title: z.string().trim().min(1).max(140),
  date: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  subjectId: z.number().int().positive(),
  linkType: taskLinkTypeSchema.optional(),
  itemId: z.number().int().positive().optional(),
  collectionId: z.number().int().positive().optional(),
  plan: z.array(segmentEntrySchema).refine(oneEntryPerSection, "Each section appears once"),
  subtaskOrder: subtaskOrderSchema.optional(),
  executionNotes: z.string().trim().max(2000).optional(),
  importance: z.enum(TASK_IMPORTANCE).optional(),
}).refine(
  (v) => {
    // Mutual exclusivity: collection ⇒ no item/segments; segments ⇒ requires item
    const hasSegments = v.plan.some((e) => e.segmentId !== undefined);
    if (v.collectionId && (v.itemId || hasSegments)) return false;
    if (hasSegments && !v.itemId && v.linkType !== "free") return false;
    return true;
  },
  { message: "Invalid link: collection excludes item; segments require an item" },
);

const colorKeySchema = z.enum(["terracotta", "sage", "gold", "blue", "plum", "coral", "amber", "teal", "indigo", "slate"]);
export const libraryKindSchema = z.enum(["piece", "study", "technique", "exercise", "theory"]);

export const collectionKindSchema = z.enum(["manual", "collection"]);
const completeTempo = (v: { targetBpm?: number; noteVal?: string }) => (v.targetBpm === undefined) === (v.noteVal === undefined);

export const techniqueSpecSchema = z.object({
  family: z.enum(TECHNIQUE_FAMILIES), tonic: z.enum(PITCHES), type: z.string(), minor: z.boolean().optional(), modifiers: z.array(z.string().max(60)).max(20).optional(),
}).superRefine((spec, ctx) => { if (!TECHNIQUE_TYPES[spec.family].includes(spec.type)) ctx.addIssue({ code: "custom", path: ["type"], message: "Unknown type for this family" }); });

export const libraryItemInputSchema = z.object({
  subjectId: z.number().int().positive(),
  kind: libraryKindSchema,
  title: z.string().trim().min(1).max(140),
  composer: z.string().trim().max(120).optional(),
  catalog: z.string().trim().max(60).optional(),
  notes: z.string().trim().max(2000).optional(),
  startBpm: bpmSchema.optional(),
  targetBpm: bpmSchema.optional(),
  noteVal: noteValSchema.optional(),
  techniqueIds: z.array(z.number().int().positive()).optional(),
  technique: techniqueSpecSchema.optional(),
  tags: z.array(z.string()).optional(),
  isFavorite: z.boolean().optional(),
}).refine(completeTempo, { path: ["targetBpm"], message: "BPM and note value must be set together" });

export const segmentInputSchema = z.object({
  id: z.number().int().positive().optional(),
  label: z.string().trim().min(1).max(140),
  position: z.number().int().nonnegative(),
  barStart: z.number().int().nonnegative().optional(),
  barEnd: z.number().int().nonnegative().optional(),
  notes: z.string().trim().max(2000).optional(),
  targetBpm: bpmSchema.optional(),
  noteVal: noteValSchema.optional(),
  layers: z.array(z.string()),
  techniqueIds: z.array(z.number().int().positive()).optional(),
}).refine(completeTempo, { path: ["targetBpm"], message: "BPM and note value must be set together" })
  .refine(v => (v.barStart === undefined && v.barEnd === undefined) || (v.barStart !== undefined && v.barEnd !== undefined && v.barEnd >= v.barStart), { path: ["barEnd"], message: "Specify a complete, ordered bar range" });

export const collectionLinkInputSchema = z.object({
  reference: z.string().trim().max(120).optional(),
  pageStart: z.number().int().positive().optional(),
  pageEnd: z.number().int().positive().optional(),
}).refine(v => v.pageEnd === undefined || (v.pageStart !== undefined && v.pageEnd >= v.pageStart), { path: ["pageEnd"], message: "Specify an ordered page range" });

export const collectionInputSchema = z.object({
  kind: collectionKindSchema,
  name: z.string().trim().min(1).max(120),
  composer: z.string().trim().max(120).optional(),
  catalog: z.string().trim().max(60).optional(),
  edition: z.string().trim().max(120).optional(),
  notes: z.string().trim().max(2000).optional(),
  color: colorKeySchema.optional(),
  defaultSubjectId: z.number().int().positive().optional(),
});
export type CollectionInput = z.infer<typeof collectionInputSchema>;

export const sectionRepetitionsSchema = z.array(z.object({
  segmentId: z.number().int().positive().optional(),
  repetitions: plannedRepetitionsSchema.optional(),
  methods: practiceModifiersSchema.optional(),
})).refine(entries => new Set(entries.map(entry => entry.segmentId)).size === entries.length);
const poolEntrySchema = z.object({
  id: z.number().int().positive(),
  repetitions: sectionRepetitionsSchema.optional(),
  methods: practiceModifiersSchema.optional(),
});

export const studyGroupSchema = z.object({
  id: z.string(),
  name: z.string().trim().min(1).max(80),
  pool: z.array(z.discriminatedUnion("type", [
    poolEntrySchema.extend({ type: z.literal("item") }),
    poolEntrySchema.extend({ type: z.literal("segment"), with: z.array(z.number().int().positive()).min(1).optional() }),
    poolEntrySchema.extend({ type: z.literal("collection") }),
  ])),
  repetitionCap: z.number().int().min(1).optional(),
  combine: z.boolean().optional(),
  importance: z.enum(TASK_IMPORTANCE).optional(),
});
export type StudyGroupInput = StudyGroup;

export interface StudyRoutineConfig {
  tempoRule?: import("@/domain/entities/tempoProgression").TempoProgressionRule;
  skipLevels?: import("@/domain/logic/skipAlert").SkipLevels;
  skipWindow?: number;
  /** Days back a run of skips still counts (the loud notice). */
  skipRunDays?: number;
  name: string;
  subjectId: number;
  groups: StudyGroupInput[];
  matrix: Record<string, Record<string, number>>;
  weeksAhead: number;
  repetitionCap: number;
  subtaskOrder?: SubtaskOrder;
  useSpacedRepetition?: boolean;
  adaptivity?: StudyAdaptivity;
  avoidBackToBack?: boolean;
  startDate: string;
}

/** Tiny helper: returns string[] of error messages (empty = valid). */
export function flattenErrors<T>(res: z.ZodSafeParseResult<T>): string[] {
  if (res.success) return [];
  return res.error.issues.map((i) => `${i.path.join(".") || "value"}: ${i.message}`);
}
