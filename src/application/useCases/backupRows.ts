import type { TempoProgression } from "@/domain/entities/tempoProgression";
import type { SegmentMark } from "@/domain/entities/common";
import { sessionTempoIndexes } from "@/domain/entities/session";
import { z } from "zod";
import { THEORY_LAYERS } from "@/domain/constants/theoryLayers";
import type { BackupData } from "@/domain/entities/backup";
import {
  assistedNeedsMethods,
  oneEntryPerSection,
  sectionRepetitionsSchema,
  practiceModifiersSchema,
  collectionInputSchema,
  collectionLinkInputSchema,
  libraryItemInputSchema,
  segmentInputSchema,
  segmentMarkSchema,
  taskInputSchema,
  taskLinkTypeSchema,
  studyGroupSchema,
  subtaskOrderSchema,
  tempoRuleSchema,
  tempoProgressionSchema,
  metronomePresetSchema,
} from "@/lib/schemas";

const SUPPORTED_VERSIONS = [4, 5, 6];
const id = z.number().int().positive();
const day = z.string().regex(/^\d{4}-\d{2}-\d{2}$/);
const skipLevels = z.tuple([z.number().int().min(1), z.number().int().min(1), z.number().int().min(1)]).optional();
const skipWindow = z.number().int().min(0).max(99).optional();
const skipRunDays = z.number().int().min(1).max(365).optional();
const row = z.object({ id, createdAt: z.number(), deletedAt: z.number().optional() }).passthrough();
const backupSchema = z.object({
  version: z.number().optional(),
  exportedAt: z.number().optional(),
  data: z.record(z.string(), z.array(z.record(z.string(), z.unknown()))),
});
const snapshotSegment = z
  .object({
    id: z.string().regex(/^\d+$/),
    label: z.string(),
    barStart: z.number().int().nonnegative().optional(),
    barEnd: z.number().int().nonnegative().optional(),
  })
  .refine(
    (v) =>
      (v.barStart === undefined && v.barEnd === undefined) ||
      (v.barStart !== undefined && v.barEnd !== undefined && v.barEnd >= v.barStart)
  );
const sessionRow = row.extend({
  taskId: id.optional(),
  subjectId: id.optional(),
  itemId: id.optional(),
  collectionId: id.optional(),
  linkType: taskLinkTypeSchema.optional(),
  date: day,
  marks: z.array(segmentMarkSchema).refine(oneEntryPerSection).refine(assistedNeedsMethods),
  durationMs: z.number().int().min(0).max(86_400_000).optional(),
  improved: z.string().max(2000).optional(),
  nextFocus: z.string().max(2000).optional(),
  notStudied: z.array(id).optional(),
  snapshot: z
    .object({ taskTitle: z.string(), subjectName: z.string(), segments: z.array(snapshotSegment).optional() })
    .passthrough()
    .optional(),
});
/** Clip metadata only: audio payloads, paths and URLs are never imported. */
const recordingRow = z
  .object({
    id: id.optional(),
    uid: z.string().uuid(),
    sessionId: id,
    segmentId: id.optional(),
    date: day,
    title: z.string().max(160).optional(),
    mimeType: z.string().regex(/^audio\//),
    durationMs: z.number().nonnegative(),
    createdAt: z.number(),
  })
  .strict();
const subjectRow = row.extend({
  name: z.string().min(1),
  type: z.enum(["instrument", "theory", "composition", "other"]),
  layers: z.array(z.string()).optional(),
  practiceModifiers: practiceModifiersSchema.optional(),
});
const techniqueRow = row.extend({ subjectId: id, name: z.string().min(1) });
const libraryRow = row.extend({ inRepertoire: z.boolean().optional() });
const segmentRow = row.extend({ itemId: id });
const collectionRow = row.extend({ updatedAt: z.number() });
const linkRow = row.extend({ collectionId: id, itemId: id, position: z.number().int().nonnegative() });
const taskRow = row.extend({
  skipLevels,
  skipWindow,
  skipRunDays,
  done: z.boolean(),
  seriesRepetitions: sectionRepetitionsSchema.optional(),
  tempoRule: tempoRuleSchema.optional(),
  tempoRuleRevision: id.optional(),
  studyRoutineId: id.optional(),
  recurrenceTaskId: id.optional(),
  recurrence: z
    .object({ kind: z.enum(["weekdays", "interval"]), startDate: day })
    .passthrough()
    .optional(),
});
const routineRow = row.extend({
  skipLevels,
  skipWindow,
  skipRunDays,
  subjectId: id,
  groups: z.array(studyGroupSchema),
  subtaskOrder: subtaskOrderSchema.optional(),
  tempoRule: tempoRuleSchema.optional(),
  tempoRuleRevision: id.optional(),
});
const eventRow = row.extend({
  name: z.string().trim().min(1),
  kind: z.enum(["concert", "exam", "audition"]),
  subjectId: id.optional(),
  date: day,
});
const programRow = row.extend({ eventId: id, itemId: id });

const profileKey = z.object({ id: z.literal("me") });
const recordingKey = z.object({ id: id.optional() });
const numericKey = z.object({ id });
const questionRow = z.object({ itemId: id.optional(), segmentId: id.optional() }).passthrough();
const tables = new Set([
  "profile",
  "subjects",
  "techniques",
  "library",
  "segments",
  "collections",
  "collectionItems",
  "tasks",
  "sessions",
  "recordings",
  "performances",
  "performanceItems",
  "studyRoutines",
  "recurrences",
  "lessons",
  "assignments",
  "helpRequests",
  "tempoProgressions",
]);
const keySchemaFor = (table: string) => {
  if (table === "profile") return profileKey;
  return table === "recordings" ? recordingKey : numericKey;
};

function checkTableIds(data: BackupData) {
  for (const [table, rows] of Object.entries(data)) {
    if (!tables.has(table)) throw new Error(`Unknown backup table: ${table}`);
    const ids = new Set<number | string>();
    const keySchema = keySchemaFor(table);
    for (const value of rows) {
      const key = keySchema.parse(value).id;
      if (key === undefined) continue;
      if (ids.has(key)) throw new Error(`Duplicate ${table} ID: ${key}`);
      ids.add(key);
    }
  }
}

function parseRows(data: BackupData, version: number) {
  for (const value of data.profile ?? [])
    z.object({ metronomePresets: z.array(metronomePresetSchema).optional(), skipLevels, skipWindow, skipRunDays })
      .passthrough()
      .parse(value);
  const subjects = (data.subjects ?? []).map((value) => {
    const subject = subjectRow.parse(value);
    if (subject.type === "theory" && (subject.layers === undefined || (version === 4 && !subject.layers.length)))
      subject.layers = [...THEORY_LAYERS];
    return subject;
  });
  const techniques = (data.techniques ?? []).map((value) => techniqueRow.parse(value));
  const items = (data.library ?? []).map((value) => {
    const current = libraryRow.parse(value);
    delete current.studyStatus;
    return { ...current, ...libraryItemInputSchema.parse(current) };
  });
  const segments = (data.segments ?? []).map((value) => ({ ...segmentRow.parse(value), ...segmentInputSchema.parse(value) }));
  const collections = (data.collections ?? []).map((value) => ({
    ...collectionRow.parse(value),
    ...collectionInputSchema.parse(value),
  }));
  const links = (data.collectionItems ?? []).map((value) => ({
    ...linkRow.parse(value),
    ...collectionLinkInputSchema.parse(value),
  }));
  const tasks = (data.tasks ?? []).map((value) => ({ ...taskRow.parse(value), ...taskInputSchema.parse(value) }));
  const sessions = (data.sessions ?? []).map((value) => {
    const session = sessionRow.parse(value);
    return { ...session, ...sessionTempoIndexes(session.marks as SegmentMark[]) };
  });
  const states = (data.tempoProgressions ?? []).map((value) => tempoProgressionSchema.parse(value) as TempoProgression);
  const routines = (data.studyRoutines ?? []).map((value) => routineRow.parse(value));
  const events = (data.performances ?? []).map((value) => eventRow.parse(value));
  const programs = (data.performanceItems ?? []).map((value) => programRow.parse(value));
  const recordings = z.array(recordingRow).parse(data.recordings ?? []);
  return {
    subjects,
    techniques,
    library: items,
    segments,
    collections,
    collectionItems: links,
    tasks,
    sessions,
    performances: events,
    performanceItems: programs,
    recordings,
    studyRoutines: routines,
    tempoProgressions: states,
  };
}

export function parseBackup(text: string) {
  const parsed = backupSchema.parse(JSON.parse(text));
  if (!SUPPORTED_VERSIONS.includes(parsed.version)) throw new Error(`Unsupported backup version: ${parsed.version}`);
  const data: BackupData = { ...parsed.data };
  checkTableIds(data);
  const rows = parseRows(data, parsed.version);
  const questions = (data.helpRequests ?? []).map(value => questionRow.parse(value));
  return { data, rows, questions };
}

export type Rows = ReturnType<typeof parseRows>;
