import { belongsToOwner, tempoContextKey } from "@/domain/logic/tempoProgression";
import type { Task } from "@/domain/entities/task";
import type { z } from "zod";
import { isPerformable } from "@/domain/logic/repertoireReview";
import type { BackupData } from "@/domain/entities/backup";
import { entryKey, members } from "@/domain/logic/plan";
import type { segmentEntrySchema, studyGroupSchema } from "@/lib/schemas";
import { parseBackup, type Rows } from "./backupRows";

function referenceChecks(rows: Rows) {
  const { subjects, techniques, library: items, segments, collections, tasks, sessions, performances: events } = rows;
  const subjectIds = new Set(subjects.map((s) => s.id));
  const itemById = new Map(items.map((item) => [item.id, item]));
  const segmentById = new Map(segments.map((segment) => [segment.id, segment]));
  const collectionIds = new Set(collections.map((c) => c.id));
  const taskIds = new Set(tasks.map((t) => t.id));
  const sessionById = new Map(sessions.map((s) => [s.id, s]));
  const eventById = new Map(events.map((e) => [e.id, e]));
  const techniqueById = new Map(techniques.map((t) => [t.id, t]));
  const checkTechniques = (ids: number[] | undefined, subjectId: number | undefined) => {
    for (const id of ids ?? [])
      requireReference(techniqueById.get(id)?.subjectId === subjectId && techniqueById.has(id), `technique ${id}`);
  };
  const checkEntries = (
    entries: z.infer<typeof segmentEntrySchema>[],
    itemId: number | undefined,
    subjectId: number | undefined
  ) => {
    for (const entry of entries) {
      for (const segmentId of members(entry)) {
        const segment = segmentById.get(segmentId);
        requireReference(
          !!segment && (itemId === undefined ? itemById.get(segment.itemId)?.subjectId === subjectId : segment.itemId === itemId),
          `segment ${segmentId}`
        );
      }
      if (entry.with)
        requireReference(
          new Set(members(entry).map((id) => segmentById.get(id)?.itemId)).size === 1,
          "grouped sections of one item"
        );
      checkTechniques(entry.techniques, subjectId);
    }
  };
  const checkTarget = (
    target: { subjectId?: number; itemId?: number; collectionId?: number; linkType?: string },
    entries: z.infer<typeof segmentEntrySchema>[]
  ) => {
    if (target.subjectId !== undefined) requireReference(subjectIds.has(target.subjectId), "subject");
    if (target.itemId !== undefined) requireReference(itemById.has(target.itemId), "material");
    if (target.collectionId !== undefined)
      requireReference(
        collectionIds.has(target.collectionId) && target.itemId === undefined && !entries.some((e) => e.segmentId !== undefined),
        "collection target"
      );
    if (target.linkType === "item")
      requireReference(target.itemId !== undefined && target.collectionId === undefined, "item target");
    if (target.linkType === "collection")
      requireReference(target.collectionId !== undefined && target.itemId === undefined, "collection target");
    if (target.linkType === "free")
      requireReference(target.itemId === undefined && target.collectionId === undefined, "free target");
    checkEntries(entries, target.itemId, target.subjectId);
  };
  return { subjectIds, itemById, segmentById, collectionIds, taskIds, sessionById, eventById, checkTechniques, checkTarget };
}

type References = ReturnType<typeof referenceChecks>;
const requireReference = (valid: boolean, name: string) => {
  if (!valid) throw new Error(`Invalid backup reference: ${name}`);
};

function checkLibrary({ techniques, library: items, segments, collections, collectionItems: links }: Rows, refs: References) {
  const { subjectIds, itemById, collectionIds, checkTechniques } = refs;
  for (const technique of techniques) requireReference(subjectIds.has(technique.subjectId), "technique subject");
  for (const item of items) {
    requireReference(subjectIds.has(item.subjectId), "material subject");
    if (item.inRepertoire) requireReference(isPerformable(item.kind), "repertoire material");
    checkTechniques(item.techniqueIds, item.subjectId);
  }
  for (const segment of segments) {
    requireReference(itemById.has(segment.itemId), "segment material");
    checkTechniques(segment.techniqueIds, itemById.get(segment.itemId)?.subjectId);
  }
  for (const collection of collections)
    if (collection.defaultSubjectId !== undefined)
      requireReference(subjectIds.has(collection.defaultSubjectId), "collection subject");
  const membership = new Set<string>();
  for (const link of links) {
    requireReference(itemById.has(link.itemId) && collectionIds.has(link.collectionId), "membership");
    const key = `${link.collectionId}:${link.itemId}`;
    requireReference(!membership.has(key), "duplicate membership");
    membership.add(key);
  }
}

function checkSessions({ tasks, sessions }: Rows, refs: References) {
  const { taskIds, segmentById, checkTarget } = refs;
  for (const task of tasks) checkTarget(task, task.plan);
  for (const session of sessions) {
    checkTarget(session, session.marks);
    if (session.taskId !== undefined) requireReference(taskIds.has(session.taskId), "session task");
    for (const segmentId of session.notStudied ?? [])
      requireReference(
        session.itemId !== undefined && segmentById.get(segmentId)?.itemId === session.itemId,
        "not-studied segment"
      );
    for (const segment of session.snapshot?.segments ?? [])
      requireReference(
        session.itemId !== undefined && segmentById.get(Number(segment.id))?.itemId === session.itemId,
        "snapshot segment"
      );
  }
}

function checkRecordings({ recordings }: Rows, { sessionById, segmentById }: References) {
  const uids = new Set<string>();
  for (const recording of recordings) {
    const session = sessionById.get(recording.sessionId);
    if (!session) throw new Error(`Recording ${recording.uid} points at missing session ${recording.sessionId}`);
    requireReference(!uids.has(recording.uid), "duplicate recording UID");
    uids.add(recording.uid);
    if (recording.segmentId !== undefined)
      requireReference(
        session?.itemId !== undefined && segmentById.get(recording.segmentId)?.itemId === session.itemId,
        "recording segment"
      );
  }
}

function checkPerformances({ performanceItems: programs, performances: events }: Rows, refs: References) {
  const { itemById, eventById, subjectIds } = refs;
  const programmeKeys = new Set<string>();
  for (const program of programs) {
    const item = itemById.get(program.itemId),
      event = eventById.get(program.eventId);
    requireReference(!!item && isPerformable(item.kind) && !!event, "programme material");
    const key = `${program.eventId}:${program.itemId}`;
    requireReference(!programmeKeys.has(key), "duplicate programme item");
    programmeKeys.add(key);
  }
  for (const event of events)
    if (event.subjectId !== undefined) requireReference(subjectIds.has(event.subjectId), "performance subject");
}

function checkPoolEntry(entry: z.infer<typeof studyGroupSchema>["pool"][number], subjectId: number, refs: References) {
  const { itemById, segmentById, collectionIds } = refs;
  if (entry.type === "item") requireReference(itemById.get(entry.id)?.subjectId === subjectId, "routine material");
  if (entry.type === "segment")
    for (const id of members({ segmentId: entry.id, with: entry.with }))
      requireReference(
        segmentById.get(id)?.itemId === segmentById.get(entry.id)?.itemId &&
          itemById.get(segmentById.get(id)?.itemId)?.subjectId === subjectId,
        "routine section"
      );
  if (entry.type === "collection") requireReference(collectionIds.has(entry.id), "routine collection");
  for (const section of entry.repetitions ?? []) {
    const valid =
      entry.type === "segment"
        ? section.segmentId === entry.id
        : section.segmentId === undefined || (entry.type === "item" && segmentById.get(section.segmentId)?.itemId === entry.id);
    requireReference(valid, "routine repetition section");
  }
}

function checkProgressions({ tempoProgressions: states, studyRoutines: routines, tasks, sessions }: Rows, refs: References) {
  const { segmentById, itemById, checkTechniques } = refs;
  const routineById = new Map(routines.map((r) => [r.id, r]));
  const roots = new Map(tasks.filter((t) => t.recurrence && t.recurrenceTaskId === undefined).map((t) => [t.id, t]));
  const stateById = new Map(states.map((state) => [state.id, state]));
  const identities = new Set<string>();
  for (const state of states) {
    const root = state.owner.kind === "routine" ? routineById.get(state.owner.id) : roots.get(state.owner.id);
    requireReference(!!root && state.ruleRevision <= (root.tempoRuleRevision ?? 0), "progression owner/revision");
    requireReference(itemById.has(state.context.itemId), "progression material");
    for (const segmentId of members(state.context))
      requireReference(segmentById.get(segmentId)?.itemId === state.context.itemId, "progression section");
    checkTechniques(state.context.techniques, itemById.get(state.context.itemId)?.subjectId);
    requireReference(state.contextKey === tempoContextKey(state.context), "progression context key");
    const identity = JSON.stringify([state.owner, state.contextKey]);
    requireReference(!identities.has(identity), "duplicate progression context");
    identities.add(identity);
  }

  const checkPlan = (itemId: number | undefined, entries: z.infer<typeof segmentEntrySchema>[], task?: Task) => {
    for (const entry of entries)
      if (entry.progression) {
        const state = stateById.get(entry.progression.id);
        if (task) requireReference(!!state && belongsToOwner(task, state.owner), "progression task owner");
        const entryItemId = entry.segmentId === undefined ? itemId : segmentById.get(entry.segmentId)?.itemId;
        requireReference(
          !!state &&
            entry.progression.cycle <= state.cycle &&
            entryItemId === state.context.itemId &&
            entryKey(entry) === entryKey(state.context),
          "progression reference"
        );
      }
  };
  for (const task of tasks) {
    checkPlan(task.itemId, task.plan, task as unknown as Task);
    if (task.tempoRule)
      requireReference(
        !!task.recurrence && task.recurrenceTaskId === undefined && task.tempoRuleRevision !== undefined,
        "rule on recurrence root"
      );
    if (task.recurrenceTaskId !== undefined) requireReference(roots.has(task.recurrenceTaskId), "recurrence root");
  }
  for (const session of sessions) checkPlan(session.itemId, session.marks);
}

function checkReferences(rows: Rows, questions: ReturnType<typeof parseBackup>["questions"]) {
  const refs = referenceChecks(rows);
  checkLibrary(rows, refs);
  checkSessions(rows, refs);
  checkRecordings(rows, refs);
  checkPerformances(rows, refs);
  for (const routine of rows.studyRoutines) {
    requireReference(refs.subjectIds.has(routine.subjectId), "routine subject");
    for (const group of routine.groups) {
      for (const entry of group.pool) checkPoolEntry(entry, routine.subjectId, refs);
    }
  }
  checkProgressions(rows, refs);
  for (const question of questions) {
    if (question.segmentId !== undefined)
      requireReference(
        question.itemId !== undefined && refs.segmentById.get(question.segmentId)?.itemId === question.itemId,
        "question section"
      );
  }
}

export interface ImportSummary {
  recordings: number;
  available: number;
}

export class ImportBackupUseCase {
  constructor(
    private readonly repository: { importAll(data: BackupData): Promise<void> },
    private readonly files: { pick(): Promise<string | null> },
    private readonly audio: { available(uids: string[]): Promise<Set<string>> }
  ) {}

  /** Validate the whole graph before replacing any table; incompatible fixture formats have no adapter. */
  async importContent(text: string): Promise<ImportSummary> {
    const { data, rows, questions } = parseBackup(text);
    checkReferences(rows, questions);
    for (const [table, records] of Object.entries(rows)) if (table in data) data[table] = records;
    const { recordings } = rows;
    await this.repository.importAll(data);
    const available = recordings.length ? (await this.audio.available(recordings.map((r) => r.uid))).size : 0;
    return { recordings: recordings.length, available };
  }

  async execute(): Promise<ImportSummary | null> {
    const text = await this.files.pick();
    return text === null ? null : this.importContent(text);
  }
}
