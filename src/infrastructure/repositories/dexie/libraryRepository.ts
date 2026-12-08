import { db } from "@/infrastructure/dexie/db";
import type { Draft, SegmentEntry } from "@/domain/entities/common";
import type { LibraryItem, SegmentInput } from "@/domain/entities/library";
import { isPerformable } from "@/domain/logic/repertoireReview";
import { now, today } from "@/lib/date";
import { members, planSegmentIds, syncPlan } from "@/domain/logic/plan";
import { libraryItemInputSchema, segmentInputSchema } from "@/lib/schemas";
import { collectionRepository } from "./collectionRepository";
const active = <T extends { deletedAt?: number }>(row: T) => !row.deletedAt;
async function hasSessions(itemId: number) {
  if (await db.sessions.where("itemId").equals(itemId).count()) return true;
  const taskIds = await db.tasks.where("itemId").equals(itemId).primaryKeys() as number[];
  return taskIds.length > 0 && (await db.sessions.where("taskId").anyOf(taskIds).count()) > 0;
}
/** Deletes an unstudied item and every row that points at it; returns those rows so `restore` can undo the whole delete. */
async function hardDelete(itemId: number) {
  return db.transaction("rw", [db.library, db.segments, db.tasks, db.collectionItems, db.performanceItems, db.studyRoutines, db.tempoProgressions, db.helpRequests], async () => {
    const segments = await db.segments.where("itemId").equals(itemId).toArray();
    const sections = new Set(segments.map(segment => segment.id));
    const refersHere = (entry: { type: string; id: number }) => entry.type === "item" ? entry.id === itemId : entry.type === "segment" && sections.has(entry.id);
    const removed = {
      segments,
      tasks: await db.tasks.where("itemId").equals(itemId).toArray(),
      links: await db.collectionItems.where("itemId").equals(itemId).toArray(),
      programme: await db.performanceItems.where("itemId").equals(itemId).toArray(),
      progressions: await db.tempoProgressions.filter(state => state.context.itemId === itemId).toArray(),
      questions: await db.helpRequests.where("itemId").equals(itemId).toArray(),
      routines: await db.studyRoutines.filter(routine => routine.groups.some(group => group.pool.some(refersHere))).toArray(),
    };
    await db.studyRoutines.bulkPut(removed.routines.map(routine => ({ ...routine, groups: routine.groups.map(group => ({ ...group, pool: group.pool.filter(entry => !refersHere(entry)) })) })));
    await db.tempoProgressions.bulkDelete(removed.progressions.map(state => state.id));
    await db.helpRequests.bulkDelete(removed.questions.map(question => question.id!));
    await db.segments.where("itemId").equals(itemId).delete();
    await db.tasks.where("itemId").equals(itemId).delete();
    await db.collectionItems.where("itemId").equals(itemId).delete();
    await db.performanceItems.where("itemId").equals(itemId).delete();
    await db.library.delete(itemId);
    return removed;
  });
}
type Removed = Awaited<ReturnType<typeof hardDelete>>;
export const libraryRepository = {
  list: () => db.library.filter(active).toArray(),
  get: (id: number) => db.library.get(id),
  async upsert(item: Draft<LibraryItem>, segments?: SegmentInput[], collectionIds?: number[]) {
    const data = libraryItemInputSchema.parse(item);
    const inputs = segments?.map(segment => ({ ...segment, ...segmentInputSchema.parse(segment) }));
    const ts = now();
    return db.transaction("rw", [db.library, db.segments, db.subjects, db.techniques, db.tasks, db.sessions, db.recordings, db.collections, db.collectionItems, db.performanceItems, db.helpRequests], async () => {
      const subject = await db.subjects.get(data.subjectId);
      if (!subject || !active(subject)) throw new Error("library.error.subject");
      const existing = item.id === undefined ? [] : await db.segments.where("itemId").equals(item.id).toArray();
      const techniqueIds = [...new Set([...(data.techniqueIds ?? []), ...(inputs ?? existing.filter(active)).flatMap(segment => segment.techniqueIds ?? [])])];
      const techniques = await db.techniques.bulkGet(techniqueIds);
      if (techniques.some(technique => !technique || !active(technique) || technique.subjectId !== data.subjectId)) throw new Error("library.error.techniques");
      const previous = item.id === undefined ? undefined : await db.library.get(item.id);
      if (item.id !== undefined && (!previous || !active(previous))) throw new Error("library.error.missing");
      if (!isPerformable(data.kind) && (item.inRepertoire || previous?.inRepertoire || (item.id !== undefined && await db.performanceItems.where("itemId").equals(item.id).count() > 0))) throw new Error("library.error.performable");
      const byId = new Map(existing.map(segment => [segment.id, segment]));
      const ids = inputs?.flatMap(segment => segment.id === undefined ? [] : [segment.id]) ?? [];
      if (new Set(ids).size !== ids.length || ids.some(id => !byId.has(id))) throw new Error("library.error.segment");
      const id = await db.library.put({ ...previous, ...item, ...data, createdAt: previous?.createdAt ?? item.createdAt ?? ts }) as number;
      if (inputs !== undefined) {
        const retained = new Set(ids);
        const removed = existing.filter(segment => !retained.has(segment.id));
        if (removed.length) {
          const [tasks, sessions, recordings, questions] = await Promise.all([db.tasks.where("itemId").equals(id).toArray(), db.sessions.toArray(), db.recordings.toArray(), db.helpRequests.where("itemId").equals(id).toArray()]);
          const referenced = new Set([
            ...tasks.flatMap(task => planSegmentIds(task.plan)),
            ...sessions.flatMap(session => [...planSegmentIds(session.marks), ...(session.notStudied ?? []), ...(session.snapshot?.segments ?? []).map(segment => Number(segment.id))]),
            ...recordings.map(recording => recording.segmentId),
            ...questions.map(question => question.segmentId),
          ]);
          for (const segment of removed) {
            if (referenced.has(segment.id)) await db.segments.update(segment.id, { deletedAt: segment.deletedAt ?? ts });
            else await db.segments.delete(segment.id);
          }
          // Open tasks from today on drop the removed sections; a plan left empty studies the whole item.
          const gone = new Set(removed.map(segment => segment.id)), studied = new Set(sessions.map(session => session.taskId));
          // A group loses only the removed sections.
          const prune = ({ with: _with, ...entry }: SegmentEntry) => {
            const kept = members({ ...entry, with: _with }).filter(segmentId => !gone.has(segmentId));
            return entry.segmentId === undefined ? [entry] : kept.length ? [{ ...entry, segmentId: kept[0], ...(kept.length > 1 && { with: kept.slice(1) }) }] : [];
          };
          for (const task of tasks.filter(task => !task.done && !task.deletedAt && task.date >= today() && !studied.has(task.id) && planSegmentIds(task.plan).some(segmentId => gone.has(segmentId)))) {
            const plan = task.plan.flatMap(prune);
            await db.tasks.update(task.id!, { plan: plan.length ? plan : syncPlan([], [], data) });
          }
        }
        for (const segment of inputs) await db.segments.put({ ...segment, itemId: id, createdAt: segment.id === undefined ? ts : byId.get(segment.id)!.createdAt, deletedAt: undefined });
      }
      if (collectionIds !== undefined) await collectionRepository.setItemCollections(id, collectionIds);
      return id;
    });
  },
  async remove(id: number) { if (await hasSessions(id)) { await db.library.update(id, { deletedAt: now() }); return "soft" as const; } await hardDelete(id); return "hard" as const; },
  hasSessions, hardDelete,
  dismissWholeHint: async (id: number) => { await db.library.update(id, { wholeHintDismissed: true }); },
  async dismissMergeHint(id: number, pair: string) {
    await db.library.where("id").equals(id).modify(item => { item.mergeHintsDismissed = [...new Set([...(item.mergeHintsDismissed ?? []), pair])]; });
  },
  async restore(item: LibraryItem, removed: Removed) {
    return db.transaction("rw", [db.library, db.segments, db.tasks, db.collectionItems, db.performanceItems, db.studyRoutines, db.tempoProgressions, db.helpRequests], async () => {
      const id = await db.library.put({ ...item, deletedAt: undefined }) as number;
      await db.segments.bulkPut(removed.segments);
      await db.tasks.bulkPut(removed.tasks);
      await db.collectionItems.bulkPut(removed.links);
      await db.performanceItems.bulkPut(removed.programme);
      await db.tempoProgressions.bulkPut(removed.progressions);
      await db.helpRequests.bulkPut(removed.questions);
      await db.studyRoutines.bulkPut(removed.routines);
      return id;
    });
  },
};
