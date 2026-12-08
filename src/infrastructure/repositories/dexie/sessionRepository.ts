import { segmentMarkSchema } from "@/lib/schemas";
import type { SegmentMark } from "@/domain/entities/common";
import { sessionContext } from "@/domain/logic/sessionContext";
import { db } from "@/infrastructure/dexie/db";
import { browserAudio } from "@/infrastructure/audio/browserAudio";
import { sessionTempoIndexes, type Recording, type Session } from "@/domain/entities/session";
import type { Task } from "@/domain/entities/task";
import type { SessionTarget } from "@/domain/entities/session";
import { planCovered, planSegmentIds } from "@/domain/logic/plan";
import { now } from "@/lib/date";
export async function buildSessionSnapshot(task: SessionTarget) {
  const segmentIds = planSegmentIds(task.plan);
  const techniqueIds = [...new Set(task.plan.flatMap((entry) => entry.techniques))];
  const [subject, item, segments, techniques, collection] = await Promise.all([
    db.subjects.get(task.subjectId),
    task.itemId ? db.library.get(task.itemId) : undefined,
    segmentIds.length ? db.segments.where("id").anyOf(segmentIds).toArray() : [],
    techniqueIds.length ? db.techniques.where("id").anyOf(techniqueIds).toArray() : [],
    task.collectionId ? db.collections.get(task.collectionId) : undefined,
  ]);
  return {
    taskTitle: task.title,
    subjectName: subject?.name ?? "—",
    itemTitle: item?.title,
    itemComposer: item?.composer,
    segments: segments.length ? segments.map((segment) => ({ id: String(segment.id), label: segment.label, barStart: segment.barStart, barEnd: segment.barEnd })) : undefined,
    collectionName: collection?.name,
    techniqueNames: techniques.map((technique) => technique.name),
  };
}
/** Completion follows the sections covered by all of the task's sessions. Call inside a rw transaction on tasks + sessions. */
async function syncTaskDone(taskId: number) {
  const [task, sessions] = await Promise.all([db.tasks.get(taskId), db.sessions.where("taskId").equals(taskId).toArray()]);
  if (task) await db.tasks.update(taskId, { done: planCovered(task.plan, sessions) });
}
async function validateProgressionReferences(marks: SegmentMark[]) {
  segmentMarkSchema.array().parse(marks);
  for (const mark of marks) if (mark.progression) {
    const state = await db.tempoProgressions.get(mark.progression.id);
    if (!state || mark.progression.cycle > state.cycle) throw new Error("Invalid tempo progression reference");
  }
}
const logTransaction = {
  async createSession(session: Omit<Session, "id">) {
    await validateProgressionReferences(session.marks);
    return db.sessions.add({ ...session, ...sessionTempoIndexes(session.marks) }) as Promise<number>;
  },
  createRecording: async (recording: Omit<Recording, "id">) => { await db.recordings.add(recording); },
  /** Re-derives `done` from the cumulative section coverage of the task's sessions. */
  syncTaskDone,
  createHelpRequest: async (request: { sessionId: number; taskId?: number; itemId?: number; segmentId?: number; question: string; createdAt: number }) => { await db.helpRequests.add({ ...request, resolved: false }); },
};
export const sessionRepository = {
  list: () => db.sessions.toArray(), byTask: (taskId: number) => db.sessions.where("taskId").equals(taskId).toArray(),
  async log(task: Task, date: string, input: Omit<Session, "id" | "taskId" | "snapshot" | "createdAt">) {
    const snapshot = await buildSessionSnapshot(task);
    return this.transaction(tx => tx.createSession({ taskId: task.id!,...sessionContext(task),...input,date,snapshot,createdAt: now() }));
  },
  async update(id: number, patch: Partial<Session>) {
    await db.transaction("rw", [db.tasks, db.sessions, db.tempoProgressions], async () => {
      if (patch.marks) await validateProgressionReferences(patch.marks);
      await db.sessions.update(id, { ...patch, ...(patch.marks ? sessionTempoIndexes(patch.marks) : {}) });
      const taskId = (await db.sessions.get(id))?.taskId;
      if (patch.marks && taskId !== undefined) await syncTaskDone(taskId);
    });
  },
  remove: async (id: number) => { await db.sessions.delete(id); },
  buildSnapshot: buildSessionSnapshot,
  transaction<T>(operation: (transaction: typeof logTransaction) => Promise<T>) {
    return db.transaction("rw", [db.tasks, db.sessions, db.helpRequests, db.recordings, db.tempoProgressions], async () => await operation(logTransaction));
  },
  async deleteWithTaskReset(id: number, taskId?: number) {
    const clips = await db.transaction("rw", db.tasks, db.sessions, db.recordings, async () => {
      const rows = await db.recordings.where("sessionId").equals(id).toArray();
      await db.recordings.bulkDelete(rows.flatMap((row) => (row.id === undefined ? [] : [row.id])));
      await db.sessions.delete(id);
      if (taskId !== undefined) await syncTaskDone(taskId);
      return rows;
    });
    await browserAudio.discard(clips.map((clip) => clip.uid));
  },
  async deleteByTaskAndDate(taskId: number, date: string) { await db.transaction("rw", db.tasks, db.sessions, async () => { const rows = await db.sessions.where("taskId").equals(taskId).and((session) => session.date === date).toArray(); await db.sessions.bulkDelete(rows.map((row) => row.id)); await db.tasks.update(taskId, { done: false }); }); },
};
