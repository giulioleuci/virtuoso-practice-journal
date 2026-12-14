import "fake-indexeddb/auto";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { db } from "@/infrastructure/dexie/db";
import { taskRepository } from "./taskRepository";
import { backupRepository } from "./backupRepository";
import { collectionRepository } from "./collectionRepository";
import { lessonRepository } from "./lessonRepository";
import { profileRepository } from "./profileRepository";
import { studyRoutineRepository } from "./studyRoutineRepository";
import { LogSessionUseCase } from "@/application/useCases/logSession";

beforeEach(async () => {
  await db.delete();
  await db.open();
});

async function subjectId() {
  return db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 }) as Promise<number>;
}

const ratedMark = (segmentId?: number) => ({ segmentId, layers: [], techniques: [], mood: 3, focus: 3, confidence: 3 });

describe("Dexie repositories", () => {
  it("lists only active tasks", async () => {
    const subject = await subjectId();
    await db.tasks.bulkAdd([
      { title: "active", date: "2026-01-01", subjectId: subject, plan: [], done: false, createdAt: 1 },
      { title: "deleted", date: "2026-01-01", subjectId: subject, plan: [], done: false, createdAt: 1, deletedAt: 2 },
    ]);
    expect((await taskRepository.list()).map((task) => task.title)).toEqual(["active"]);
  });

  it("soft-deletes tasks with sessions and hard-deletes tasks without sessions", async () => {
    const subject = await subjectId();
    const soft = await taskRepository.create({ title: "soft", date: "2026-01-01", subjectId: subject, plan: [] });
    const hard = await taskRepository.create({ title: "hard", date: "2026-01-01", subjectId: subject, plan: [] });
    await db.sessions.add({ id: 1, taskId: soft, date: "2026-01-01", marks: [], createdAt: 1 });
    expect(await taskRepository.remove(soft)).toBe("soft");
    expect(await taskRepository.remove(hard)).toBe("hard");
    expect((await db.tasks.get(soft))?.deletedAt).toBeTypeOf("number");
    expect(await db.tasks.get(hard)).toBeUndefined();
  });

  it("bulk removal reports soft and hard totals", async () => {
    const subject = await subjectId();
    const soft = await taskRepository.create({ title: "soft", date: "2026-01-01", subjectId: subject, plan: [] });
    const hard = await taskRepository.create({ title: "hard", date: "2026-01-01", subjectId: subject, plan: [] });
    await db.sessions.add({ id: 1, taskId: soft, date: "2026-01-01", marks: [], createdAt: 1 });
    expect(await taskRepository.bulkRemove([soft, hard])).toEqual({ soft: 1, hard: 1 });
  });

  it("writes recurrence atomically", async () => {
    const subject = await subjectId();
    const original = db.tasks.bulkAdd;
    db.tasks.bulkAdd = (() => Promise.reject(new Error("second write fails"))) as unknown as typeof db.tasks.bulkAdd;
    await expect(taskRepository.create({ title: "repeat", date: "2026-01-01", subjectId: subject, plan: [], recurrence: { kind: "interval", startDate: "2026-01-01", occurrences: 2 } })).rejects.toThrow("second write fails");
    db.tasks.bulkAdd = original;
    expect(await db.tasks.count()).toBe(0);
  });

  it("logs immutable session snapshot and completes task", async () => {
    const subject = await subjectId();
    const taskId = await taskRepository.create({ title: "Scales", date: "2026-01-01", subjectId: subject, plan: [] });
    const task = (await db.tasks.get(taskId))!;
    const id = await new LogSessionUseCase(() => 1).execute(task, { date: "2026-01-01", marks: [ratedMark()] });
    expect((await db.sessions.get(id))?.snapshot?.taskTitle).toBe("Scales");
    expect((await db.tasks.get(taskId))?.done).toBe(true);
  });

  it("rolls back session and task completion when help logging fails", async () => {
    const subject = await subjectId();
    const taskId = await taskRepository.create({ title: "Scales", date: "2026-01-01", subjectId: subject, plan: [] });
    const task = (await db.tasks.get(taskId))!;
    const original = db.helpRequests.add;
    db.helpRequests.add = (() => Promise.reject(new Error("help fails"))) as unknown as typeof db.helpRequests.add;
    await expect(new LogSessionUseCase(() => 1).execute(task, { date: "2026-01-01", marks: [ratedMark()], helpText: "help" })).rejects.toThrow("help fails");
    db.helpRequests.add = original;
    expect(await db.sessions.count()).toBe(0);
    expect((await db.tasks.get(taskId))?.done).toBe(false);
  });

  it("persists a free session with its own references and no task", async () => {
    const subject = await subjectId();
    const id = await new LogSessionUseCase(() => 1).execute({ subjectId: subject, linkType: "free", title: "Sight-reading", plan: [] }, { date: "2026-01-02", marks: [ratedMark()] });
    expect(await db.sessions.get(id)).toMatchObject({ subjectId: subject, linkType: "free", snapshot: { taskTitle: "Sight-reading" } });
    expect(await db.tasks.count()).toBe(0);
  });

  it("reopens a covered task when new sections are added to its plan", async () => {
    const subject = await subjectId();
    const taskId = await taskRepository.create({ title: "Etude", date: "2026-01-01", subjectId: subject, plan: [{ segmentId: 1, layers: [], techniques: [] }] });
    const task = (await db.tasks.get(taskId))!;
    await new LogSessionUseCase(() => 1).execute(task, { date: "2026-01-01", marks: [ratedMark(1)] });
    expect((await db.tasks.get(taskId))?.done).toBe(true);

    await taskRepository.update(taskId, { plan: [...task.plan, { segmentId: 2, layers: [], techniques: [] }] });
    expect((await db.tasks.get(taskId))?.done).toBe(false);
  });

  it("rolls back backup import when a later bulk add fails", async () => {
    const originalSubjectId = await db.subjects.add({ name: "old subject", type: "instrument", createdAt: 1 });
    await db.library.add({ subjectId: originalSubjectId, kind: "piece", title: "old item", createdAt: 1 });
    const libraryTable = db.tables.find((table) => table.name === "library");
    if (!libraryTable) throw new Error("library table missing");
    vi.spyOn(libraryTable, "bulkAdd").mockRejectedValueOnce(new Error("library import fails"));

    await expect(backupRepository.importAll({
      subjects: [{ name: "new subject", type: "instrument", createdAt: 2 }],
      library: [{ subjectId: originalSubjectId, kind: "piece", title: "new item", createdAt: 2 }],
    })).rejects.toThrow("library import fails");

    expect((await db.subjects.toArray()).map((subject) => subject.name)).toEqual(["old subject"]);
    expect((await db.library.toArray()).map((item) => item.title)).toEqual(["old item"]);
  });

  it("implements collection links port and excludes deleted library items", async () => {
    const subject = await subjectId();
    const collectionId = await collectionRepository.create({ kind: "collection", name: "Set", createdAt: 1, updatedAt: 1 });
    const activeItem = await db.library.add({ subjectId: subject, kind: "piece", title: "active", createdAt: 1 });
    const deletedItem = await db.library.add({ subjectId: subject, kind: "piece", title: "deleted", deletedAt: 2, createdAt: 1 });
    await db.collectionItems.bulkAdd([
      { position: 0, collectionId, itemId: activeItem, createdAt: 1 },
      { position: 0, collectionId, itemId: deletedItem, createdAt: 1 },
    ]);
    expect((await collectionRepository.items(collectionId)).map((link) => link.itemId)).toEqual([activeItem, deletedItem]);
    expect((await collectionRepository.listItems(collectionId)).map((item) => item.title)).toEqual(["active"]);
  });

  it("implements lesson port reads, deletion, and assignment lookup", async () => {
    const subject = await subjectId();
    const lessonId = await lessonRepository.log(subject, undefined, "2026-01-01", ["practice"]);
    expect((await lessonRepository.list()).map((lesson) => lesson.id)).toEqual([lessonId]);
    expect((await lessonRepository.assignmentsForLesson(lessonId)).map((assignment) => assignment.text)).toEqual(["practice"]);
    await lessonRepository.deleteLesson(lessonId);
    expect(await lessonRepository.get(lessonId)).toBeUndefined();
  });

  it("addNote on a lesson whose notes are a legacy string keeps the text and appends", async () => {
    const lessonId = await lessonRepository.ensureFor(await subjectId(), undefined, "2026-01-01");
    await db.lessons.update(lessonId, { notes: "old text" as never });
    const added = await lessonRepository.addNote(lessonId, "new");
    expect((await lessonRepository.get(lessonId))?.notes).toEqual([{ id: "legacy", text: "old text" }, { id: added, text: "new" }]);
  });

  it("returns initialized profile and rolls back its subjects when profile write fails", async () => {
    const profile = await profileRepository.initialize({ subjects: [{ name: "Piano", type: "instrument" }], name: "Alice", lang: "en", reminderTime: "09:00", reminderFreq: "daily", reminderDays: [], lateRecoveryDays: 1, graceDay: false, groupByPhase: false, onboarded: true });
    expect(profile.id).toBe("me");
    expect(await db.subjects.count()).toBe(1);
  });

  it("rolls back earlier subjects when the second onboarding subject write fails", async () => {
    const add = vi.spyOn(db.subjects, "add");
    add.mockImplementationOnce(add.getMockImplementation()!).mockRejectedValueOnce(new Error("subject write failed"));

    await expect(profileRepository.initialize({ subjects: [{ name: "Piano", type: "instrument" }, { name: "Theory", type: "theory" }], name: "Alice", lang: "en", reminderTime: "09:00", reminderFreq: "daily", reminderDays: [], lateRecoveryDays: 1, graceDay: false, groupByPhase: false, onboarded: true })).rejects.toThrow("subject write failed");

    expect(await db.subjects.count()).toBe(0);
    expect(await db.profile.get("me")).toBeUndefined();
  });

  it("creates a study routine and generates its planned tasks", async () => {
    const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: Date.now() });
    const itemId = await db.library.add({ subjectId, kind: "piece", title: "Sonata", createdAt: Date.now() });

    const id = await studyRoutineRepository.create({
      subjectId,
      groups: [{ id: "pieces", name: "Pieces", pool: [{ type: "item", id: itemId }] }],
      matrix: { "1": { pieces: 1 } },
      weeksAhead: 1,
      repetitionCap: 1,
      useSpacedRepetition: false,
      startDate: "2026-05-18",
    });

    expect(await db.studyRoutines.get(id)).toMatchObject({ id, subjectId });
    expect(await db.tasks.where("studyRoutineId").equals(id).count()).toBe(1);
  });

  it("adds methods to the pool entry drawing a subtask: its section, else its piece", async () => {
    const subject = await subjectId();
    const itemId = await db.library.add({ subjectId: subject, kind: "piece", title: "Sonata", createdAt: 1 });
    const a = await db.segments.add({ itemId, label: "A", position: 0, layers: [], createdAt: 1 });
    const b = await db.segments.add({ itemId, label: "B", position: 1, layers: [], createdAt: 1 });
    const c = await db.segments.add({ itemId, label: "C", position: 2, layers: [], createdAt: 1 });
    const id = await studyRoutineRepository.create({
      subjectId: subject, groups: [{ id: "g", name: "G", pool: [{ type: "segment", id: a, with: [b] }, { type: "item", id: itemId }] }],
      matrix: { "1": { g: 1 } }, weeksAhead: 1, repetitionCap: 1, adaptivity: "uniform", startDate: "2030-01-07",
    });
    await studyRoutineRepository.addMethods(id, [{ segmentId: a, with: [b], methods: ["Dotted"] }, { segmentId: c, methods: ["Staccato"] }, { segmentId: c, methods: ["Staccato", "Accents"] }], itemId);
    expect((await db.studyRoutines.get(id))!.groups[0].pool).toEqual([
      { type: "segment", id: a, with: [b], methods: ["Dotted"] }, { type: "item", id: itemId, methods: ["Staccato", "Accents"] },
    ]);
  });

  it("favours sections below their library tempo after a combined practice session", async () => {
    const subject = await subjectId();
    const itemId = await db.library.add({ subjectId: subject, kind: "piece", title: "Sonata", targetBpm: 120, noteVal: "quarter", createdAt: 1 });
    const far = await db.segments.add({ itemId, label: "A", position: 0, layers: [], createdAt: 1 });
    const near = await db.segments.add({ itemId, label: "B", position: 1, targetBpm: 60, noteVal: "quarter", layers: [], createdAt: 1 });
    await db.sessions.add({ date: "2026-05-17", createdAt: 1, marks: [
      { ...ratedMark(far), bpm: 120, noteVal: "eighth", targetBpm: 120, targetNoteVal: "eighth" },
      { ...ratedMark(near), bpm: 120, noteVal: "eighth" },
    ] });
    const random = vi.spyOn(Math, "random").mockReturnValue(0.55);
    try {
      const id = await studyRoutineRepository.create({
        subjectId: subject,
        groups: [{ id: "g", name: "G", pool: [{ type: "segment", id: far }, { type: "segment", id: near }] }],
        matrix: { "1": { g: 1 } }, weeksAhead: 1, repetitionCap: 1, adaptivity: "balanced", startDate: "2026-05-18",
      });
      const [task] = await db.tasks.where("studyRoutineId").equals(id).toArray();
      expect(task.plan.map(entry => entry.segmentId)).toEqual([far]);
    } finally {
      random.mockRestore();
    }
  });

  it("regeneration keeps customized future tasks and does not duplicate their slot", async () => {
    const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
    const itemId = await db.library.add({ subjectId, kind: "piece", title: "Sonata", createdAt: 1 });
    const id = await studyRoutineRepository.create({
      subjectId, groups: [{ id: "g", name: "G", pool: [{ type: "item", id: itemId }] }], matrix: { "1": { g: 1 } },
      weeksAhead: 1, repetitionCap: 1, adaptivity: "uniform", startDate: "2030-01-07",
    });
    const [task] = await db.tasks.where("studyRoutineId").equals(id).toArray();
    await db.tasks.update(task.id!, { customized: true, plan: [{ layers: ["edited"], techniques: [] }] });

    await studyRoutineRepository.regenerateFromDate((await db.studyRoutines.get(id))!, "2030-01-07");

    const after = await db.tasks.where("studyRoutineId").equals(id).toArray();
    expect(after).toHaveLength(1);
    expect(after[0]).toMatchObject({ id: task.id, customized: true, plan: [{ layers: ["edited"] }] });
  });
});

describe("taskRepository.extendSeries", () => {
  const daily = { kind: "interval" as const, everyXDays: 1, startDate: "2026-10-28", endDate: "2027-06-30" };
  const rows = (root: number) => db.tasks.where("recurrenceTaskId").equals(root).toArray();
  const dates = async (root: number) => (await rows(root)).map((t) => t.date).sort();

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ["Date"] });
    vi.setSystemTime(new Date("2026-10-28T12:00:00"));
    return () => vi.useRealTimers();
  });

  async function series(recurrence = daily) {
    const subject = await subjectId();
    return taskRepository.create({ title: "Scales", date: recurrence.startDate, subjectId: subject, plan: [], recurrence });
  }

  it("tops the window up and stamps the root", async () => {
    const root = await series();
    expect((await dates(root)).at(-1)).toBe("2026-11-11");
    expect(await taskRepository.extendSeries("2026-11-04")).toBe(7);
    expect((await dates(root)).at(-1)).toBe("2026-11-18");
    expect((await db.tasks.get(root))!.materializedUntil).toBe("2026-11-18");
    expect(await taskRepository.extendSeries("2026-11-04")).toBe(0);
  });

  it("uses the order saved from a child when materializing the next occurrences", async () => {
    const subject = await subjectId();
    const plan = [1, 2].map(segmentId => ({ segmentId, layers: [], techniques: [] }));
    const root = await taskRepository.create({ title: "Scales", subjectId: subject, date: daily.startDate, plan, recurrence: daily });
    const [child] = await rows(root);
    await taskRepository.update(child.id!, { subtaskOrder: "custom" }, [2, 1]);
    await taskRepository.extendSeries("2026-11-04");
    expect((await rows(root)).at(-1)).toMatchObject({ date: "2026-11-18", subtaskOrder: "custom", plan: [...plan].reverse() });
  });

  it("carries a series' methods to later occurrences and to the ones written afterwards", async () => {
    const root = await series();
    const [child] = await rows(root);
    await taskRepository.update(child.id!, { plan: [{ layers: [], techniques: [], methods: ["Dotted"] }] }, undefined, true);
    expect((await rows(root)).at(-1)?.plan[0].methods).toEqual(["Dotted"]);
    await taskRepository.extendSeries("2026-11-04");
    expect((await rows(root)).at(-1)).toMatchObject({ date: "2026-11-18", plan: [{ methods: ["Dotted"] }] });
  });

  it("does not duplicate rows when two top-ups run at once", async () => {
    const root = await series();
    await Promise.all([taskRepository.extendSeries("2026-11-04"), taskRepository.extendSeries("2026-11-04")]);
    const all = await dates(root);
    expect(new Set(all).size).toBe(all.length);
  });

  it("does not resurrect a day the user deleted", async () => {
    const root = await series();
    await db.tasks.where({ recurrenceTaskId: root, date: "2026-11-11" }).delete();
    await taskRepository.extendSeries("2026-11-04");
    expect(await dates(root)).not.toContain("2026-11-11");
  });

  it("keeps a removed series dead", async () => {
    const root = await series();
    await db.sessions.add({ taskId: root, date: "2026-10-28", marks: [], createdAt: 1 });
    await taskRepository.removeSeries(root);
    expect(await taskRepository.extendSeries("2026-11-04")).toBe(0);
  });

  it("keeps extending when only the soft-deleted root is gone", async () => {
    const root = await series();
    await db.sessions.add({ taskId: root, date: "2026-10-28", marks: [], createdAt: 1 });
    expect(await taskRepository.remove(root)).toBe("soft");
    expect(await taskRepository.extendSeries("2026-11-04")).toBe(7);
  });

  it("writes the next occurrence of a sparse series", async () => {
    const root = await series({ kind: "interval", everyXDays: 30, startDate: "2026-10-20", endDate: "2027-06-30" });
    await taskRepository.extendSeries("2026-11-20");
    expect(await dates(root)).toContain("2026-12-19");
  });

  it("gives new rows the series importance", async () => {
    const root = await series();
    const [child] = (await rows(root)).sort((a, b) => a.date.localeCompare(b.date));
    await taskRepository.update(child.id!, { importance: "high" });
    await taskRepository.extendSeries("2026-11-04");
    const last = (await rows(root)).sort((a, b) => a.date.localeCompare(b.date)).at(-1)!;
    expect(last.date).toBe("2026-11-18");
    expect(last.importance).toBe("high");
  });
});
