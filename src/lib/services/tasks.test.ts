import { describe, it, expect, beforeEach, afterEach, vi } from "vitest";
import "fake-indexeddb/auto";
import { db } from "@/infrastructure/dexie/db";
import { tasksService } from "@/lib/services";

beforeEach(async () => {
  await db.delete();
  await db.open();
});

async function seedSubject() {
  return (await db.subjects.add({
    name: "Piano",
    type: "instrument" as const,
    createdAt: 1_000_000,
  })) as number;
}

// ---------------------------------------------------------------------------
// Create — no recurrence
// ---------------------------------------------------------------------------

describe("tasksService.create — no recurrence", () => {
  it("creates exactly one task with correct fields", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({
      title: "Scales",
      date: "2025-03-01",
      subjectId,
      plan: [],
    });
    const task = await db.tasks.get(id);
    expect(task).toBeDefined();
    expect(task!.title).toBe("Scales");
    expect(task!.date).toBe("2025-03-01");
    expect(task!.done).toBe(false);
    expect(task!.subjectId).toBe(subjectId);
    expect(task!.recurrenceTaskId).toBeUndefined();
    expect(task!.recurrence).toBeUndefined();
    expect(await db.tasks.count()).toBe(1);
  });

  it("stores optional fields when provided", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({
      title: "Etude",
      date: "2025-03-01",
      subjectId,
      plan: [{ bpm: 120, noteVal: "quarter", layers: ["aural"], techniques: [] }],
    });
    const task = await db.tasks.get(id);
    expect(task!.plan).toEqual([{ bpm: 120, noteVal: "quarter", layers: ["aural"], techniques: [] }]);
  });
});

// ---------------------------------------------------------------------------
// Create — weekdays recurrence
// ---------------------------------------------------------------------------

describe("tasksService.create — weekdays recurrence", () => {
  it("creates one task per matching day within the date range", async () => {
    const subjectId = await seedSubject();
    const firstId = await tasksService.create({
      title: "Etude",
      date: "2025-01-06",
      subjectId,
      plan: [],
      recurrence: {
        kind: "weekdays",
        days: [1, 3], // Mon, Wed
        startDate: "2025-01-06",
        endDate: "2025-01-15",
      },
    });
    // Mon Jan 6, Wed Jan 8, Mon Jan 13, Wed Jan 15
    expect(await db.tasks.count()).toBe(4);

    const first = await db.tasks.get(firstId);
    expect(first!.date).toBe("2025-01-06");
    expect(first!.recurrence).toBeDefined();
    expect(first!.recurrence!.kind).toBe("weekdays");
    expect(first!.recurrenceTaskId).toBeUndefined();

    const children = await db.tasks.where("recurrenceTaskId").equals(firstId).toArray();
    expect(children).toHaveLength(3);
    const dates = children.map((t) => t.date).sort();
    expect(dates).toEqual(["2025-01-08", "2025-01-13", "2025-01-15"]);
  });

  it("child tasks inherit task fields but not recurrence property", async () => {
    const subjectId = await seedSubject();
    const firstId = await tasksService.create({
      title: "Arpeggios",
      date: "2025-01-06",
      subjectId,
      plan: [{ bpm: 80, layers: [], techniques: [] }],
      recurrence: {
        kind: "weekdays",
        days: [1],
        startDate: "2025-01-06",
        occurrences: 3,
      },
    });
    const children = await db.tasks.where("recurrenceTaskId").equals(firstId).toArray();
    expect(children).toHaveLength(2);
    for (const child of children) {
      expect(child.title).toBe("Arpeggios");
      expect(child.plan[0].bpm).toBe(80);
      expect(child.subjectId).toBe(subjectId);
      expect(child.recurrence).toBeUndefined();
      expect(child.recurrenceTaskId).toBe(firstId);
    }
  });

  it("throws when no days are specified", async () => {
    const subjectId = await seedSubject();
    await expect(
      tasksService.create({
        title: "Etude",
        date: "2025-01-01",
        subjectId,
        plan: [],
        recurrence: { kind: "weekdays", days: [], startDate: "2025-01-01" },
      }),
    ).rejects.toThrow("Recurrence produced no dates");
    expect(await db.tasks.count()).toBe(0);
  });

  it("respects occurrences cap", async () => {
    const subjectId = await seedSubject();
    const firstId = await tasksService.create({
      title: "Piece",
      date: "2025-01-01",
      subjectId,
      plan: [],
      recurrence: {
        kind: "weekdays",
        days: [0, 1, 2, 3, 4, 5, 6],
        startDate: "2025-01-01",
        occurrences: 5,
      },
    });
    expect(await db.tasks.count()).toBe(5);
    const children = await db.tasks.where("recurrenceTaskId").equals(firstId).toArray();
    expect(children).toHaveLength(4);
  });

  it("single occurrence creates one task with recurrence, no children", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({
      title: "Solo",
      date: "2025-01-06",
      subjectId,
      plan: [],
      recurrence: {
        kind: "weekdays",
        days: [1],
        startDate: "2025-01-06",
        occurrences: 1,
      },
    });
    expect(await db.tasks.count()).toBe(1);
    const task = await db.tasks.get(id);
    expect(task!.recurrence).toBeDefined();
    expect(task!.recurrenceTaskId).toBeUndefined();
  });
});

// ---------------------------------------------------------------------------
// Create — interval recurrence
// ---------------------------------------------------------------------------

describe("tasksService.create — interval recurrence", () => {
  it("creates tasks at the specified interval", async () => {
    const subjectId = await seedSubject();
    const firstId = await tasksService.create({
      title: "Exercise",
      date: "2025-01-01",
      subjectId,
      plan: [],
      recurrence: {
        kind: "interval",
        everyXDays: 7,
        startDate: "2025-01-01",
        occurrences: 4,
      },
    });
    expect(await db.tasks.count()).toBe(4);
    const first = await db.tasks.get(firstId);
    expect(first!.date).toBe("2025-01-01");
    expect(first!.recurrence).toBeDefined();

    const children = await db.tasks.where("recurrenceTaskId").equals(firstId).toArray();
    expect(children).toHaveLength(3);
    const dates = children.map((t) => t.date).sort();
    expect(dates).toEqual(["2025-01-08", "2025-01-15", "2025-01-22"]);
  });

  it("defaults everyXDays to 1 when undefined", async () => {
    const subjectId = await seedSubject();
    await tasksService.create({
      title: "Daily",
      date: "2025-01-01",
      subjectId,
      plan: [],
      recurrence: {
        kind: "interval",
        startDate: "2025-01-01",
        occurrences: 3,
      },
    });
    const tasks = await db.tasks.toArray();
    const dates = tasks.map((t) => t.date).sort();
    expect(dates).toEqual(["2025-01-01", "2025-01-02", "2025-01-03"]);
  });

  it("respects endDate boundary", async () => {
    const subjectId = await seedSubject();
    await tasksService.create({
      title: "Bounded",
      date: "2025-01-01",
      subjectId,
      plan: [],
      recurrence: {
        kind: "interval",
        everyXDays: 3,
        startDate: "2025-01-01",
        endDate: "2025-01-10",
      },
    });
    const tasks = await db.tasks.toArray();
    const dates = tasks.map((t) => t.date).sort();
    expect(dates).toEqual(["2025-01-01", "2025-01-04", "2025-01-07", "2025-01-10"]);
  });
});

// ---------------------------------------------------------------------------
// byDate
// ---------------------------------------------------------------------------

describe("tasksService.byDate", () => {
  it("returns only tasks for the given date", async () => {
    const subjectId = await seedSubject();
    await tasksService.create({ title: "A", date: "2025-01-01", subjectId, plan: [] });
    await tasksService.create({ title: "B", date: "2025-01-02", subjectId, plan: [] });
    await tasksService.create({ title: "C", date: "2025-01-01", subjectId, plan: [] });

    const jan1 = await tasksService.byDate("2025-01-01");
    expect(jan1.map((t) => t.title).sort()).toEqual(["A", "C"]);

    const jan2 = await tasksService.byDate("2025-01-02");
    expect(jan2.map((t) => t.title)).toEqual(["B"]);
  });

  it("excludes soft-deleted tasks", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({ title: "Deleted", date: "2025-01-01", subjectId, plan: [] });
    await db.tasks.update(id, { deletedAt: Date.now() });
    expect(await tasksService.byDate("2025-01-01")).toHaveLength(0);
  });

  it("returns empty array for a date with no tasks", async () => {
    expect(await tasksService.byDate("2025-01-01")).toEqual([]);
  });
});

// ---------------------------------------------------------------------------
// list
// ---------------------------------------------------------------------------

describe("tasksService.list", () => {
  it("returns all non-deleted tasks across dates", async () => {
    const subjectId = await seedSubject();
    await tasksService.create({ title: "A", date: "2025-01-01", subjectId, plan: [] });
    await tasksService.create({ title: "B", date: "2025-06-15", subjectId, plan: [] });
    const tasks = await tasksService.list();
    expect(tasks).toHaveLength(2);
  });

  it("excludes soft-deleted tasks", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({ title: "Keep", date: "2025-01-01", subjectId, plan: [] });
    await tasksService.create({ title: "Active", date: "2025-01-01", subjectId, plan: [] });
    await db.tasks.update(id, { deletedAt: Date.now() });
    const tasks = await tasksService.list();
    expect(tasks).toHaveLength(1);
    expect(tasks[0].title).toBe("Active");
  });
});

// ---------------------------------------------------------------------------
// toggleDone
// ---------------------------------------------------------------------------

describe("tasksService.toggleDone", () => {
  it("marks a task done then undone", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({ title: "Practice", date: "2025-01-01", subjectId, plan: [] });
    expect((await db.tasks.get(id))!.done).toBe(false);

    await tasksService.toggleDone(id, true);
    expect((await db.tasks.get(id))!.done).toBe(true);

    await tasksService.toggleDone(id, false);
    expect((await db.tasks.get(id))!.done).toBe(false);
  });
});

// ---------------------------------------------------------------------------
// update
// ---------------------------------------------------------------------------

describe("tasksService.update", () => {
  it("patches specified fields without touching others", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({
      title: "Old title",
      date: "2025-01-01",
      subjectId,
      plan: [{ bpm: 80, layers: [], techniques: [] }],
    });
    await tasksService.update(id, { title: "New title", plan: [{ bpm: 120, layers: [], techniques: [] }] });
    const task = await db.tasks.get(id);
    expect(task!.title).toBe("New title");
    expect(task!.plan[0].bpm).toBe(120);
    expect(task!.date).toBe("2025-01-01");
    expect(task!.subjectId).toBe(subjectId);
  });

  it("carries an importance change to later undone, uncustomized occurrences of the series", async () => {
    const subjectId = await seedSubject();
    const root = await tasksService.create({
      title: "Serie", date: "2025-01-01", subjectId, plan: [],
      recurrence: { kind: "interval", everyXDays: 1, startDate: "2025-01-01", occurrences: 5 },
    });
    const kids = (await db.tasks.where("recurrenceTaskId").equals(root).sortBy("date")).map(t => t.id!);
    await db.tasks.update(kids[1], { customized: true });
    await db.tasks.update(kids[2], { done: true });
    await tasksService.update(root, { importance: "high" });
    const got = await Promise.all(kids.map(id => db.tasks.get(id)));
    expect(got.map(t => t!.importance)).toEqual(["high", undefined, undefined, "high"]);
  });
});

// ---------------------------------------------------------------------------
// remove
// ---------------------------------------------------------------------------

describe("tasksService.remove", () => {
  it("hard-deletes a task that has no sessions", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({ title: "No sessions", date: "2025-01-01", subjectId, plan: [] });
    const result = await tasksService.remove(id);
    expect(result).toBe("hard");
    expect(await db.tasks.get(id)).toBeUndefined();
  });

  it("soft-deletes a task that has at least one session", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({ title: "Has session", date: "2025-01-01", subjectId, plan: [] });
    await db.sessions.add({ taskId: id, date: "2025-01-01", marks: [], createdAt: Date.now() });
    const result = await tasksService.remove(id);
    expect(result).toBe("soft");
    const task = await db.tasks.get(id);
    expect(task).toBeDefined();
    expect(task!.deletedAt).toBeDefined();
  });
});

// ---------------------------------------------------------------------------
// bulkRemove
// ---------------------------------------------------------------------------

describe("tasksService.bulkRemove", () => {
  it("returns zeros for empty input", async () => {
    expect(await tasksService.bulkRemove([])).toEqual({ soft: 0, hard: 0 });
  });

  it("hard-deletes tasks without sessions", async () => {
    const subjectId = await seedSubject();
    const id1 = await tasksService.create({ title: "A", date: "2025-01-01", subjectId, plan: [] });
    const id2 = await tasksService.create({ title: "B", date: "2025-01-02", subjectId, plan: [] });
    const result = await tasksService.bulkRemove([id1, id2]);
    expect(result).toEqual({ soft: 0, hard: 2 });
    expect(await db.tasks.get(id1)).toBeUndefined();
    expect(await db.tasks.get(id2)).toBeUndefined();
  });

  it("soft-deletes tasks that have sessions", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({ title: "With session", date: "2025-01-01", subjectId, plan: [] });
    await db.sessions.add({ taskId: id, date: "2025-01-01", marks: [], createdAt: Date.now() });
    const result = await tasksService.bulkRemove([id]);
    expect(result).toEqual({ soft: 1, hard: 0 });
    expect((await db.tasks.get(id))!.deletedAt).toBeDefined();
  });

  it("mixes soft and hard deletes correctly", async () => {
    const subjectId = await seedSubject();
    const hardId = await tasksService.create({ title: "No session", date: "2025-01-01", subjectId, plan: [] });
    const softId = await tasksService.create({ title: "Has session", date: "2025-01-02", subjectId, plan: [] });
    await db.sessions.add({ taskId: softId, date: "2025-01-02", marks: [], createdAt: Date.now() });

    const result = await tasksService.bulkRemove([hardId, softId]);
    expect(result.hard).toBe(1);
    expect(result.soft).toBe(1);
    expect(await db.tasks.get(hardId)).toBeUndefined();
    const softTask = await db.tasks.get(softId);
    expect(softTask!.deletedAt).toBeDefined();
  });
});

// ---------------------------------------------------------------------------
// skip / unskip
// ---------------------------------------------------------------------------

describe("tasksService.skip / unskip", () => {
  it("sets skipped=true then false", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({ title: "Scales", date: "2025-01-01", subjectId, plan: [] });

    await tasksService.skip(id);
    expect((await db.tasks.get(id))!.skipped).toBe(true);

    await tasksService.unskip(id);
    expect((await db.tasks.get(id))!.skipped).toBe(false);
  });
});

// ---------------------------------------------------------------------------
// carryOver
// ---------------------------------------------------------------------------

describe("tasksService.carryOver", () => {
  it("creates a copy on the target date and marks the original skipped", async () => {
    const subjectId = await seedSubject();
    const id = await tasksService.create({
      title: "Etude",
      date: "2025-01-01",
      subjectId,
      plan: [{ bpm: 80, layers: [], techniques: [] }],
    });
    const original = (await db.tasks.get(id))!;

    const newId = await tasksService.carryOver(original, "2025-01-02");

    expect(newId).not.toBe(id);
    expect(await db.tasks.count()).toBe(2);

    const copy = (await db.tasks.get(newId))!;
    expect(copy.date).toBe("2025-01-02");
    expect(copy.title).toBe("Etude");
    expect(copy.plan[0].bpm).toBe(80);
    expect(copy.done).toBe(false);
    expect(copy.skipped).toBeFalsy();

    const skippedOriginal = (await db.tasks.get(id))!;
    expect(skippedOriginal.skipped).toBe(true);
  });
});

// ---------------------------------------------------------------------------
// bulkSetDone
// ---------------------------------------------------------------------------

describe("tasksService.bulkSetDone", () => {
  it("marks multiple tasks done", async () => {
    const subjectId = await seedSubject();
    const id1 = await tasksService.create({ title: "A", date: "2025-01-01", subjectId, plan: [] });
    const id2 = await tasksService.create({ title: "B", date: "2025-01-01", subjectId, plan: [] });

    await tasksService.bulkSetDone([id1, id2], true);

    expect((await db.tasks.get(id1))!.done).toBe(true);
    expect((await db.tasks.get(id2))!.done).toBe(true);
  });

  it("marks multiple tasks not done", async () => {
    const subjectId = await seedSubject();
    const id1 = await tasksService.create({ title: "A", date: "2025-01-01", subjectId, plan: [] });
    const id2 = await tasksService.create({ title: "B", date: "2025-01-01", subjectId, plan: [] });
    await tasksService.bulkSetDone([id1, id2], true);

    await tasksService.bulkSetDone([id1, id2], false);

    expect((await db.tasks.get(id1))!.done).toBe(false);
    expect((await db.tasks.get(id2))!.done).toBe(false);
  });

  it("is a no-op for an empty list", async () => {
    await tasksService.bulkSetDone([], true);
    expect(await db.tasks.count()).toBe(0);
  });
});

// ---------------------------------------------------------------------------
// removeSeries
// ---------------------------------------------------------------------------

describe("tasksService.removeSeries", () => {
  it("deletes the root task and all its recurrence children", async () => {
    const subjectId = await seedSubject();
    const rootId = await tasksService.create({
      title: "Exercise",
      date: "2025-01-06",
      subjectId,
      plan: [],
      recurrence: {
        kind: "weekdays",
        days: [1],
        startDate: "2025-01-06",
        occurrences: 3,
      },
    });

    expect(await db.tasks.count()).toBe(3);

    const { soft, hard } = await tasksService.removeSeries(rootId);

    expect(soft).toBe(0);
    expect(hard).toBe(3);
    expect(await db.tasks.count()).toBe(0);
  });
});

describe("tasksService.create — rolling window", () => {
  afterEach(() => vi.useRealTimers());
  const at = (day: string) => { vi.useFakeTimers({ toFake: ["Date"] }); vi.setSystemTime(new Date(`${day}T12:00:00`)); };

  it("applies repetitions to untouched future occurrences and to the extended series", async () => {
    at("2026-10-28");
    const plan = [{ bpm: 80, layers: [], techniques: [], repetitions: [{ id: "opening", fragment: "Bars 1–2", count: 3, modifiers: ["Dotted"] }] }];
    const root = await tasksService.create({ title: "Etude", subjectId: await seedSubject(), plan, date: "2026-10-28",
      recurrence: { kind: "interval", everyXDays: 1, startDate: "2026-10-28" } });
    const children = await db.tasks.where("recurrenceTaskId").equals(root).sortBy("date");
    await db.tasks.update(children[1].id!, { customized: true });
    await db.sessions.add({ taskId: children[2].id!, date: children[2].date, marks: [], createdAt: 0 });
    const next = [{ ...plan[0], bpm: 90, repetitions: [{ ...plan[0].repetitions[0], count: 5 }] }];
    await tasksService.update(children[0].id!, { plan: next, customized: true }, undefined, true);
    expect((await db.tasks.get(root))?.plan).toEqual(plan);
    expect((await db.tasks.get(children[1].id!))?.plan).toEqual(plan);
    expect((await db.tasks.get(children[2].id!))?.plan).toEqual(plan);
    expect((await db.tasks.get(children[3].id!))?.plan[0]).toMatchObject({ bpm: 80, repetitions: next[0].repetitions });
    await tasksService.extendSeries("2026-11-07");
    const extended = await db.tasks.where("recurrenceTaskId").equals(root).sortBy("date");
    expect(extended.length).toBeGreaterThan(children.length);
    expect(extended.at(-1)?.plan[0]).toMatchObject({ bpm: 80, repetitions: next[0].repetitions });
  });

  it("turns a sectioned series into whole-piece practice from the edited occurrence on, including dates written later", async () => {
    at("2026-10-28");
    const subjectId = await seedSubject();
    const sections = [{ segmentId: 1, bpm: 60, layers: [], techniques: [] }, { segmentId: 2, bpm: 70, layers: [], techniques: [] }];
    const root = await tasksService.create({ title: "Sonata", subjectId, linkType: "item", itemId: 5, plan: sections, date: "2026-10-28",
      recurrence: { kind: "interval", everyXDays: 1, startDate: "2026-10-28" } });
    const children = await db.tasks.where("recurrenceTaskId").equals(root).sortBy("date");
    const whole = [{ bpm: 90, layers: [], techniques: [] }];
    await tasksService.update(children[1].id!, { plan: whole, itemId: 5 }, undefined, true);
    expect((await db.tasks.get(children[0].id!))?.plan).toEqual(sections);
    expect((await db.tasks.get(children[1].id!))?.customized).toBeUndefined();
    expect((await db.tasks.get(children[2].id!))?.plan).toEqual(whole);
    await tasksService.extendSeries("2026-11-07");
    expect((await db.tasks.where("recurrenceTaskId").equals(root).sortBy("date")).at(-1)?.plan).toEqual(whole);
  });

  it("writes only a 14-day window of a long recurrence and stamps the root", async () => {
    at("2026-10-28");
    const id = await tasksService.create({ title: "Scales", subjectId: await seedSubject(), plan: [], date: "2026-10-28", recurrence: { kind: "weekdays", days: [0, 1, 2, 3, 4, 5, 6], startDate: "2026-10-28", endDate: "2027-06-30" } });
    expect(await db.tasks.count()).toBe(15);
    expect((await db.tasks.get(id))!.materializedUntil).toBe("2026-11-11");
  });

  it("clamps an invalid interval step and caps requested occurrences to the window", async () => {
    at("2026-07-20");
    const subjectId = await seedSubject();
    await tasksService.create({ title: "A", subjectId, plan: [], date: "2026-07-20", recurrence: { kind: "interval", everyXDays: 0, startDate: "2026-07-20" } });
    expect((await db.tasks.orderBy("date").toArray()).map((t) => t.date).slice(0, 2)).toEqual(["2026-07-20", "2026-07-21"]);
    expect(await db.tasks.count()).toBe(15);
    await tasksService.create({ title: "B", subjectId, plan: [], date: "2026-07-20", recurrence: { kind: "interval", everyXDays: 1, startDate: "2026-07-20", occurrences: 10_000 } });
    expect(await db.tasks.count()).toBe(30);
  });
});

describe("tasksService.studyWhole", () => {
  it("switches the task and later open tasks of the item to the whole piece, collapses same-day sections and updates the routine pool", async () => {
    const subjectId = await seedSubject();
    const itemId = await db.library.add({ subjectId, kind: "piece", title: "Sonata", targetBpm: 100, noteVal: "quarter", createdAt: 1 }) as number;
    const [a, b] = await db.segments.bulkAdd([{ itemId, label: "A", position: 0, layers: [], createdAt: 1 }, { itemId, label: "B", position: 1, layers: [], createdAt: 1 }] as never, { allKeys: true }) as number[];
    const routineId = await db.studyRoutines.add({ subjectId, groups: [{ id: "g", name: "G", pool: [{ type: "segment", id: a }, { type: "segment", id: b }, { type: "item", id: 99 }] }], matrix: {}, weeksAhead: 1, repetitionCap: 7, startDate: "2999-01-01", createdAt: 1 } as never) as number;
    const entry = (segmentId: number) => ({ segmentId, layers: [], techniques: [] });
    const add = (date: string, segmentId: number, extra = {}) => db.tasks.add({ subjectId, linkType: "item", itemId, title: "Sonata", date, plan: [entry(segmentId)], done: false, createdAt: 1, studyRoutineId: routineId, ...extra }) as Promise<number>;
    const current = await add("2999-01-01", a), sameDay = await add("2999-01-01", b), later = await add("2999-01-02", b), studied = await add("2999-01-03", a), done = await add("2999-01-04", a, { done: true });
    await db.sessions.add({ taskId: studied, itemId, date: "2026-10-17", marks: [], createdAt: 1 });
    const whole = [{ segmentId: undefined, bpm: 100, noteVal: "quarter", layers: [], techniques: [] }];
    expect(await tasksService.studyWhole(current)).toEqual(whole);
    expect((await db.tasks.get(later))?.plan).toEqual(whole);
    expect(await db.tasks.get(sameDay)).toBeUndefined();
    expect((await db.tasks.get(studied))?.plan).toEqual([entry(a)]);
    expect((await db.tasks.get(done))?.plan).toEqual([entry(a)]);
    expect((await db.studyRoutines.get(routineId))?.groups[0].pool).toEqual([{ type: "item", id: 99 }, { type: "item", id: itemId }]);
  });
});

describe("tasksService.mergeSubtasks", () => {
  it("joins two subtasks in the task and later open, unstudied tasks of the item, leaving routine tasks alone", async () => {
    const subjectId = await seedSubject();
    const itemId = await db.library.add({ subjectId, kind: "piece", title: "Sonata", createdAt: 1 }) as number;
    const [a, b, c] = await db.segments.bulkAdd([0, 1, 2].map(position => ({ itemId, label: "ABC"[position], position, layers: [], createdAt: 1 })) as never, { allKeys: true }) as number[];
    const entry = (segmentId: number, bpm: number, layers: string[] = []) => ({ segmentId, bpm, noteVal: "quarter" as const, layers, techniques: [] });
    const add = (date: string, extra = {}) => db.tasks.add({ subjectId, linkType: "item", itemId, title: "Sonata", date, plan: [entry(a, 90, ["rh"]), entry(b, 80, ["lh"]), entry(c, 70)], done: false, createdAt: 1, ...extra }) as Promise<number>;
    const current = await add("2999-01-01"), later = await add("2999-01-02"), studied = await add("2999-01-03"), routine = await add("2999-01-04", { studyRoutineId: 1 });
    await db.sessions.add({ taskId: studied, itemId, date: "2026-10-17", marks: [], createdAt: 1 });
    const merged = [{ segmentId: a, with: [b], bpm: 80, noteVal: "quarter", layers: ["rh", "lh"], techniques: [] }, entry(c, 70)];
    expect(await tasksService.mergeSubtasks(current, [`${a}`, `${b}`])).toEqual(merged);
    expect((await db.tasks.get(later))?.plan).toEqual(merged);
    expect((await db.tasks.get(studied))?.plan).toHaveLength(3);
    expect((await db.tasks.get(routine))?.plan).toHaveLength(3);
    // Three or more at once, at the slowest planned tempo.
    expect(await tasksService.mergeSubtasks(later, [`${a}+${b}`, `${c}`])).toEqual([{ segmentId: a, with: [b, c], bpm: 70, noteVal: "quarter", layers: ["rh", "lh"], techniques: [] }]);
    const three = await add("2999-01-05");
    expect(await tasksService.mergeSubtasks(three, [`${a}`, `${b}`, `${c}`])).toEqual([{ segmentId: a, with: [b, c], bpm: 70, noteVal: "quarter", layers: ["rh", "lh"], techniques: [] }]);
  });
});
