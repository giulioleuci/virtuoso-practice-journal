import "fake-indexeddb/auto";
import { beforeEach, describe, expect, it } from "vitest";
import { db } from "@/infrastructure/dexie/db";
import { sessionRepository } from "@/infrastructure/repositories/dexie/sessionRepository";
import { LogSessionUseCase } from "./logSession";

const baseTask = { id: 1, date: "2026-07-20", subjectId: 1, linkType: "free" as const, title: "Scales", plan: [], done: false, createdAt: 1 };
const sectioned = { ...baseTask, id: 2, linkType: "item" as const, itemId: 9, plan: [1, 2, 3].map((segmentId) => ({ segmentId, layers: [], techniques: [] })) };
const rated = (segmentId?: number) => ({ segmentId, layers: [], techniques: [], mood: 4, focus: 3, confidence: 5 });
const done = async (id: number) => (await db.tasks.get(id))!.done;

beforeEach(async () => {
  await db.delete(); await db.open();
  await db.subjects.add({ id: 1, name: "Piano", type: "instrument", createdAt: 1 });
  await db.library.add({ id: 9, subjectId: 1, kind: "piece", title: "Piece", createdAt: 1 });
  await db.segments.bulkAdd([1, 2, 3].map((id) => ({ id, itemId: 9, label: `S${id}`, position: id, layers: [], createdAt: 1 })));
  await db.tasks.bulkAdd([baseTask, sectioned]);
});

describe("LogSessionUseCase", () => {
  it("stamps the session with the clock and completes the task", async () => {
    await new LogSessionUseCase(sessionRepository, () => 88).execute(baseTask, { date: "2026-07-20", marks: [{ ...rated(), confidence: 3 }] });
    expect(await db.sessions.toArray()).toMatchObject([{ taskId: 1, createdAt: 88, marks: [{ confidence: 3 }], snapshot: { taskTitle: "Scales" } }]);
    expect(await done(1)).toBe(true);
  });

  it("stores duration and reflection", async () => {
    await new LogSessionUseCase(sessionRepository).execute(baseTask, { date: "2026-07-20", marks: [rated()], durationMs: 125000, improved: " runs ", nextFocus: "bar 12" });
    expect(await db.sessions.toArray()).toMatchObject([{ durationMs: 125000, improved: "runs", nextFocus: "bar 12" }]);
  });

  it("rejects a new session with a missing rating or a repeated section and saves nothing", async () => {
    await expect(new LogSessionUseCase(sessionRepository).execute(baseTask, { date: "2026-07-20", marks: [{ layers: [], techniques: [], mood: 4, focus: 3 }] })).rejects.toThrow(/confidence/);
    await expect(new LogSessionUseCase(sessionRepository).execute(sectioned, { date: "2026-07-20", marks: [rated(1), rated(1)] })).rejects.toThrow(/once/);
    expect(await db.sessions.count()).toBe(0);
  });

  it("accepts a result with confidence only: mood and focus are optional and stay missing", async () => {
    await new LogSessionUseCase(sessionRepository).execute(baseTask, { date: "2026-07-20", marks: [{ layers: [], techniques: [], confidence: 2 }] });
    const [session] = await db.sessions.toArray();
    expect(session.marks[0]).toMatchObject({ confidence: 2 });
    expect(session.marks[0].mood).toBeUndefined();
    expect(session.marks[0].focus).toBeUndefined();
  });

  it("stores one rated result per studied section and records the planned ones left out", async () => {
    await new LogSessionUseCase(sessionRepository).execute(sectioned, { date: "2026-07-20", marks: [rated(1), rated(3)] });
    const [session] = await db.sessions.toArray();
    expect(session.marks.map((m) => m.segmentId)).toEqual([1, 3]);
    expect(session.notStudied).toEqual([2]);
    expect(session).toMatchObject({ taskId: 2, itemId: 9, linkType: "item" });
    expect(await done(2)).toBe(false);
  });

  it("completes a task from cumulative coverage and reopens it when a covering session is deleted", async () => {
    const log = new LogSessionUseCase(sessionRepository);
    await log.execute(sectioned, { date: "2026-07-20", marks: [rated(1), rated(2)] });
    const second = await log.execute(sectioned, { date: "2026-07-21", marks: [rated(3)] });
    expect(await done(2)).toBe(true);

    await sessionRepository.deleteWithTaskReset(second, 2);
    expect(await done(2)).toBe(false);
    expect((await db.sessions.toArray())[0].marks).toHaveLength(2);
  });
});
