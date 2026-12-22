import { beforeEach, describe, expect, it, vi } from "vitest";
import "fake-indexeddb/auto";
import { db } from "./db";
import { presentationReads } from "./presentationReads";
import { taskProgress, weeklyProgress } from "@/domain/logic/progress";

beforeEach(async () => {
  await db.delete();
  await db.open();
});

describe("dexie presentation reads", () => {
  it("offers studies and pieces to programs and filters repertoire by both eligibility and flag", async () => {
    await db.library.bulkAdd([
      { subjectId: 1, kind: "piece", title: "Piece", createdAt: 1 },
      { subjectId: 1, kind: "study", title: "Study", inRepertoire: true, createdAt: 1 },
      { subjectId: 1, kind: "exercise", title: "Exercise", inRepertoire: true, createdAt: 1 },
      { subjectId: 1, kind: "study", title: "Archived", deletedAt: 2, createdAt: 1 },
    ]);
    expect((await presentationReads.read("library.performable")).map(i => i.title)).toEqual(["Piece", "Study"]);
    expect((await presentationReads.read("repertoire.active")).map(i => i.title)).toEqual(["Study"]);
  });
  it("returns collection links for one library item", async () => {
    await db.collectionItems.bulkAdd([
      { position: 0, collectionId: 1, itemId: 7, createdAt: 1 },
      { position: 0, collectionId: 2, itemId: 7, createdAt: 1 },
      { position: 0, collectionId: 1, itemId: 8, createdAt: 1 },
    ]);

    const result = await presentationReads.read("collectionLinks.item", [7]);

    expect(result.map(({ collectionId, itemId }) => ({ collectionId, itemId }))).toEqual([
      { collectionId: 1, itemId: 7 },
      { collectionId: 2, itemId: 7 },
    ]);
  });

  it("returns active diary tasks and their sessions for a date", async () => {
    const taskId = await db.tasks.add({ subjectId: 1, title: "Scales", date: "2026-07-20", plan: [], done: false, createdAt: 1 });
    await db.tasks.add({ subjectId: 1, title: "Deleted", date: "2026-07-20", plan: [], done: false, createdAt: 1, deletedAt: 2 });
    await db.sessions.add({ taskId, date: "2026-07-20", marks: [], createdAt: 1 });

    const result = await presentationReads.read("tasks.diaryDate", ["2026-07-20"]);

    expect(result.tasks.map((task) => task.id)).toEqual([taskId]);
    expect(result.sessionsByTask[taskId]).toHaveLength(1);
  });

  it("returns lesson-scoped assignment reads without exposing tables", async () => {
    const lessonId = await db.lessons.add({ subjectId: 1, date: "2026-07-20", createdAt: 1 });
    await db.assignments.bulkAdd([
      { lessonId, text: "Keep wrist loose", taskIds: [], createdAt: 1 },
      { lessonId: lessonId + 1, text: "Ignore", taskIds: [], createdAt: 1 },
    ]);
    await db.helpRequests.bulkAdd([
      { id: 1, question: "Open", resolved: false, createdAt: 1 },
      { id: 2, question: "Closed", resolved: true, createdAt: 1 },
    ]);

    const [assignments, openCount] = await Promise.all([
      presentationReads.read("assignments.lesson", [lessonId]),
      presentationReads.read("helpRequests.openCount"),
    ]);

    expect(assignments.map((assignment) => assignment.text)).toEqual(["Keep wrist loose"]);
    expect(openCount).toBe(1);
  });

  it("returns null for profile.current when profile is not present, and the profile when it is present", async () => {
    const initialResult = await presentationReads.read("profile.current");
    expect(initialResult).toBeNull();

    await db.profile.put({ id: "me", name: "Ada", onboarded: true, introSeen: true, lang: "en", createdAt: 1, reminderTime: "18:00", reminderFreq: "daily", reminderDays: [], lateRecoveryDays: 2, graceDay: false, groupByPhase: false });
    const updatedResult = await presentationReads.read("profile.current");
    expect(updatedResult).not.toBeNull();
    expect(updatedResult.name).toBe("Ada");
  });
  describe("skip alerts", () => {
    const series = async (days: Record<string, boolean>, today = "2026-12-13", root: object = {}) => {
      const [first, ...rest] = Object.entries(days);
      const base = { subjectId: 1, title: "Scales", plan: [], createdAt: 1 };
      const rootId = await db.tasks.add({ ...base, ...root, date: first[0], done: first[1], recurrence: { kind: "interval", startDate: first[0], everyDays: 1 } } as never) as number;
      for (const [date, done] of rest) await db.tasks.add({ ...base, date, done, recurrenceTaskId: rootId } as never);
      const todayId = (await db.tasks.where("date").equals(today).first())!.id!;
      return (await presentationReads.read("tasks.skipAlerts", [today]))[todayId];
    };
    it("notes a skip before an executed day softly, with no streak", async () => {
      const alert = await series({ "2026-12-11": false, "2026-12-12": true, "2026-12-13": false });
      expect(alert).toMatchObject({ count: 0, recent: { count: 1, partial: 0 }, days: 7 });
    });
    it("takes the look-back days from the series, 0 switching the soft notice off", async () => {
      expect(await series({ "2026-12-05": false, "2026-12-12": true, "2026-12-13": false }, "2026-12-13", { skipWindow: 7 })).toBeUndefined();
      await db.tasks.clear();
      expect(await series({ "2026-12-11": false, "2026-12-12": true, "2026-12-13": false }, "2026-12-13", { skipWindow: 0 })).toBeUndefined();
    });
    it("notes a subtask left out of a practiced occurrence, per section", async () => {
      const plan = [1, 2].map((segmentId) => ({ segmentId, layers: [], techniques: [] }));
      const base = { subjectId: 1, title: "Sonata", plan, createdAt: 1 };
      const rootId = await db.tasks.add({ ...base, date: "2026-12-12", done: false, recurrence: { kind: "interval", startDate: "2026-12-12", everyDays: 1 } } as never) as number;
      const todayId = await db.tasks.add({ ...base, date: "2026-12-13", done: false, recurrenceTaskId: rootId } as never) as number;
      await db.sessions.add({ taskId: rootId, date: "2026-12-12", marks: [{ segmentId: 1, layers: [], techniques: [] }], createdAt: 1 } as never);
      const alert = (await presentationReads.read("tasks.skipAlerts", ["2026-12-13"]))[todayId];
      expect(alert.subtasks).toEqual({ 2: expect.objectContaining({ count: 1, partial: 0, recent: { count: 1, partial: 0 } }) });
      expect(alert.unplanned).toBe(false);
    });
    it("offers the methods added on the fly last time, per subtask", async () => {
      const plan = [{ segmentId: 1, layers: [], techniques: [], methods: ["Dotted"] }, { segmentId: 2, layers: [], techniques: [] }];
      const base = { subjectId: 1, title: "Sonata", plan, createdAt: 1 };
      const rootId = await db.tasks.add({ ...base, date: "2026-12-12", done: true, recurrence: { kind: "interval", startDate: "2026-12-12", everyDays: 1 } } as never) as number;
      const todayId = await db.tasks.add({ ...base, date: "2026-12-13", done: false, recurrenceTaskId: rootId } as never) as number;
      await db.sessions.add({ taskId: rootId, date: "2026-12-12", createdAt: 1, marks: [
        { segmentId: 1, layers: [], techniques: [], methods: ["Dotted", "Accents"] }, { segmentId: 2, layers: [], techniques: [], methods: ["Staccato"] },
      ] } as never);
      expect((await presentationReads.read("tasks.methodHints", ["2026-12-13"]))[todayId]).toEqual([
        { segmentId: 1, with: undefined, methods: ["Accents"] }, { segmentId: 2, with: undefined, methods: ["Staccato"] },
      ]);
    });
    it("offers methods for a task with no planned section", async () => {
      const base = { subjectId: 1, title: "Free", plan: [], createdAt: 1 };
      const rootId = await db.tasks.add({ ...base, date: "2026-12-12", done: true, recurrence: { kind: "interval", startDate: "2026-12-12", everyDays: 1 } } as never) as number;
      const todayId = await db.tasks.add({ ...base, date: "2026-12-13", done: false, recurrenceTaskId: rootId } as never) as number;
      await db.sessions.add({ taskId: rootId, date: "2026-12-12", createdAt: 1, marks: [{ layers: [], techniques: [], methods: ["Dotted"] }] } as never);
      expect((await presentationReads.read("tasks.methodHints", ["2026-12-13"]))[todayId]).toEqual([{ segmentId: undefined, with: undefined, methods: ["Dotted"] }]);
    });
    it("lets a run of skips lapse after its own days, 60 by default", async () => {
      expect(await series({ "2026-10-01": false, "2026-12-13": false })).toBeUndefined();
      await db.tasks.clear();
      expect(await series({ "2026-10-20": false, "2026-12-13": false })).toMatchObject({ count: 1 });
      await db.tasks.clear();
      expect(await series({ "2026-12-01": false, "2026-12-13": false }, "2026-12-13", { skipRunDays: 5 })).toBeUndefined();
    });
    it("flags a subtask skipped in a fully skipped occurrence though a later one was executed", async () => {
      const plan = (...ids: number[]) => ids.map((segmentId) => ({ segmentId, layers: [], techniques: [] }));
      const base = { subjectId: 1, title: "Scales", createdAt: 1 };
      const rootId = await db.tasks.add({ ...base, plan: plan(1), date: "2026-12-11", done: false, recurrence: { kind: "interval", startDate: "2026-12-11", everyDays: 1 } } as never) as number;
      const doneId = await db.tasks.add({ ...base, plan: plan(2), date: "2026-12-12", done: true, recurrenceTaskId: rootId } as never) as number;
      const todayId = await db.tasks.add({ ...base, plan: plan(3), date: "2026-12-13", done: false, recurrenceTaskId: rootId } as never) as number;
      await db.sessions.add({ taskId: doneId, date: "2026-12-12", marks: plan(2), createdAt: 1 } as never);
      const alert = (await presentationReads.read("tasks.skipAlerts", ["2026-12-13"]))[todayId];
      // The task itself is clear; section 1 is only noted, and as not planned today.
      expect(alert).toMatchObject({ count: 0, unplanned: true, subtasks: { 1: { count: 1 } } });
    });
  });
});

describe("reads that must not grow with the years", () => {
  const task = (date: string, extra: object = {}) => ({ subjectId: 1, title: "Scales", date, plan: [], done: false, createdAt: 1, ...extra }) as never;
  const session = (date: string, extra: object = {}) => ({ date, marks: [], createdAt: 1, ...extra }) as never;

  it("plans running series, however old, beside the tasks from a day on", async () => {
    const recurrence = { kind: "interval", everyXDays: 1, startDate: "2020-01-01" };
    const root = await db.tasks.add(task("2020-01-01", { recurrence }));
    const past = await db.tasks.add(task("2020-01-02", { recurrenceTaskId: root }));
    const next = await db.tasks.add(task("2026-12-13", { recurrenceTaskId: root }));
    await db.tasks.add(task("2026-12-14", { deletedAt: 1 }));
    const ids = async (...args: [boolean, string?]) => (await presentationReads.read("tasks.plan", args)).map((row) => row.id);
    expect(await ids(false, "2026-12-13")).toEqual([root, next]);
    expect(await ids(true)).toEqual([root]);
    expect(await ids(false)).toEqual([root, past, next]);
  });
  it("lists the live tasks linked to homework only", async () => {
    const [linked, deleted] = [await db.tasks.add(task("2020-01-01")), await db.tasks.add(task("2020-01-01", { deletedAt: 1 }))];
    await db.tasks.add(task("2020-01-01"));
    await db.assignments.add({ lessonId: 1, text: "x", taskIds: [linked, deleted, 999], createdAt: 1 } as never);
    expect((await presentationReads.read("tasks.assigned")).map((row) => row.id)).toEqual([linked]);
  });
  it("counts sessions and lists the days practiced once each, within a range", async () => {
    await db.sessions.bulkAdd([session("2026-12-02"), session("2026-12-01"), session("2026-12-02"), session("2026-12-05")]);
    expect(await presentationReads.read("sessions.days")).toEqual([{ date: "2026-12-01" }, { date: "2026-12-02" }, { date: "2026-12-05" }]);
    expect(await presentationReads.read("sessions.days", ["2026-12-02", "2026-12-04"])).toEqual([{ date: "2026-12-02" }]);
    expect(await presentationReads.read("sessions.count", [undefined, "2026-12-02"])).toBe(3);
    expect(await presentationReads.read("sessions.firstDay")).toBe("2026-12-01");
  });
  it("tells whether a session is the newest of its material", async () => {
    const [old, fresh, other] = [await db.sessions.add(session("2026-12-01", { itemId: 7 })), await db.sessions.add(session("2026-12-02", { itemId: 7 })), await db.sessions.add(session("2026-12-03", { itemId: 8 }))];
    const latest = async (id: number) => (await presentationReads.read("sessions.one", [id]))?.latest;
    expect([await latest(old), await latest(fresh), await latest(other), await latest(999)]).toEqual([false, true, true, undefined]);
  });
  it("draws a day's progress and its weeks as the whole history would", async () => {
    const mark = (bpm: number) => ({ bpm, noteVal: "quarter", targetBpm: 100, targetNoteVal: "quarter", confidence: 4, layers: [], techniques: [] });
    const itemId = await db.library.add({ subjectId: 1, kind: "piece", title: "Etude", targetBpm: 100, noteVal: "quarter", createdAt: 1 } as never);
    const ofPiece = await db.tasks.add(task("2026-12-16", { itemId })), free = await db.tasks.add(task("2026-12-16"));
    await db.sessions.bulkAdd([
      session("2021-01-01", { itemId, marks: [mark(50)] }), session("2026-12-14", { itemId, marks: [mark(80)] }), session("2026-12-20", { itemId, marks: [mark(90)] }),
      session("2026-12-15", { taskId: free, marks: [mark(100)] }),
    ]);
    const all = await db.sessions.toArray(), tasks = await db.tasks.toArray(), items = await db.library.toArray();
    const progress = await presentationReads.read("tasks.progress", ["2026-12-16"]);
    expect(progress).toEqual(Object.fromEntries(tasks.map((row) => [row.id, taskProgress(row, all, items, [])])));
    expect(progress[ofPiece]?.attained).toBe(0.9);
    // The week of a midweek end counts to its Sunday; four weeks back start on a Monday.
    for (const end of ["2026-12-16", "2026-12-20", "2026-12-14"]) expect(await presentationReads.read("progress.weekly", [{ itemId }, 4, end])).toEqual(weeklyProgress(all, tasks, { itemId }, 4, end));
  });
});

it("watch re-reads only when a table it read changes", async () => {
  const seen: number[] = [];
  const stop = presentationReads.watch(() => presentationReads.read("subjects.active"), (rows) => seen.push(rows.length), () => {});
  await vi.waitFor(() => expect(seen).toEqual([0]));
  await db.tasks.add({ subjectId: 1, title: "x", date: "2026-12-13", done: false, createdAt: 1 } as never);
  await new Promise((r) => setTimeout(r, 50));
  expect(seen).toEqual([0]);
  await db.subjects.add({ name: "Piano" } as never);
  await vi.waitFor(() => expect(seen).toEqual([0, 1]));
  stop();
});
