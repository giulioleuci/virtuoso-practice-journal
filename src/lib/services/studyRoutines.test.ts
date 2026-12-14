/**
 * Tests for studyRoutinesService.
 *
 * System time is faked to 2026-05-18 (Monday) so that todayStr() and
 * date-range logic are deterministic regardless of when the tests run.
 *
 * Routines use useSpacedRepetition: false to eliminate Math.random() from
 * sampling (uniformSampleWithoutReplacement returns all items when
 * count >= pool.length, which is enforced by test setup).
 */
import { describe, it, expect, beforeEach, afterEach, vi } from "vitest";
import "fake-indexeddb/auto";
import { db } from "@/infrastructure/dexie/db";
import { studyRoutinesService } from "@/lib/services";
import { planSegmentIds } from "@/domain/logic/plan";
import type { StudyRoutineConfig } from "@/lib/schemas";
import { studyRoutineRepository } from "@/infrastructure/repositories/dexie/studyRoutineRepository";

// Monday 2026-05-18 12:00 UTC
const FAKE_NOW = new Date("2026-05-18T12:00:00.000Z");
const TODAY = "2026-05-18";

beforeEach(async () => {
  // Only fake Date, not timers — fake-indexeddb relies on real timers internally
  vi.useFakeTimers({ toFake: ["Date"] });
  vi.setSystemTime(FAKE_NOW);
  await db.delete();
  await db.open();
});

afterEach(() => {
  vi.useRealTimers();
});

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

async function seedSubject(): Promise<number> {
  return (await db.subjects.add({
    name: "Piano",
    type: "instrument" as const,
    createdAt: Date.now(),
  })) as number;
}

async function seedItem(subjectId: number, title = "Sonata"): Promise<number> {
  return (await db.library.add({
    subjectId,
    kind: "piece",
    title,
    createdAt: Date.now(),
  })) as number;
}

async function seedSegment(itemId: number, label = "Exposition"): Promise<number> {
  return (await db.segments.add({ position: 0,
    itemId,
    label,
    layers: [],
    createdAt: Date.now(),
  })) as number;
}

async function seedCollection(subjectId: number, name = "Studies"): Promise<number> {
  return (await db.collections.add({
    kind: "collection",
    name,
    defaultSubjectId: subjectId,
    createdAt: Date.now(),
    updatedAt: Date.now(),
  })) as number;
}

/** Build a minimal StudyRoutineConfig with sensible defaults. */
function makeConfig(
  subjectId: number,
  pool: StudyRoutineConfig["groups"][0]["pool"],
  overrides: Partial<StudyRoutineConfig> = {},
): StudyRoutineConfig {
  return {
    name: "Routine",
    subjectId,
    groups: [{ id: "g1", name: "Group", pool }],
    // Monday (day 1): pick 1 item from g1
    matrix: { "1": { g1: 1 } },
    weeksAhead: 2,
    repetitionCap: 2,
    useSpacedRepetition: false,
    startDate: TODAY,
    ...overrides,
  };
}

// ---------------------------------------------------------------------------
// create — task generation
// ---------------------------------------------------------------------------

describe("studyRoutinesService.create — task generation", () => {
  it("keeps a mixed manual as one collection activity with the routine subject", async () => {
    const subjectId = await seedSubject();
    const collectionId = await seedCollection(subjectId);
    await db.collections.update(collectionId, { kind: "manual" });
    const theory = await db.library.add({ subjectId, kind: "theory", title: "Theory", createdAt: 1 });
    const study = await db.library.add({ subjectId, kind: "study", title: "Study", createdAt: 1 });
    await db.collectionItems.bulkAdd([{ collectionId, itemId: theory, position: 0, createdAt: 1 }, { collectionId, itemId: study, position: 1, createdAt: 1 }]);
    const id = await studyRoutinesService.create(makeConfig(subjectId, [{ type: "collection", id: collectionId }], { weeksAhead: 1 }));
    const tasks = await db.tasks.where("studyRoutineId").equals(id).toArray();
    expect(tasks).toHaveLength(1);
    expect(tasks[0]).toMatchObject({ collectionId, subjectId, linkType: "collection", plan: [] });
    expect(tasks[0].itemId).toBeUndefined();
  });
  it("rejects an empty horizon", async () => {
    await expect(studyRoutinesService.create({ ...makeConfig(await seedSubject(), []), weeksAhead: 0 })).rejects.toThrow("week");
  });
  it("resolves inherited section targets and copies plans for each generated activity", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    await db.library.update(itemId, { targetBpm: 88, noteVal: "quarter" });
    const segmentId = await seedSegment(itemId);
    const id = await studyRoutinesService.create(makeConfig(subjectId, [{ type: "segment", id: segmentId }]));
    const tasks = await db.tasks.where("studyRoutineId").equals(id).toArray();
    expect(tasks.length).toBeGreaterThan(0);
    for (const task of tasks) expect(task.plan[0]).toMatchObject({ segmentId, bpm: 88, noteVal: "quarter", layers: [] });
  });
  it("creates the routine record and returns its id", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }]),
    );
    const routine = await db.studyRoutines.get(routineId);
    expect(routine).toBeDefined();
    expect(routine!.subjectId).toBe(subjectId);
  });

  it("generates tasks tagged with studyRoutineId", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }]),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks.length).toBeGreaterThan(0);
    for (const t of tasks) {
      expect(t.studyRoutineId).toBe(routineId);
      expect(t.done).toBe(false);
      expect(t.subjectId).toBe(subjectId);
    }
  });

  it("only generates tasks on days specified in the matrix", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // Monday-only matrix, startDate = Monday
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 1 } }, // Only Monday
        weeksAhead: 1,
      }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // 1 week from 2026-05-18: covers May 18 (Mon) to May 24 (Sun). Only Monday = May 18.
    expect(tasks).toHaveLength(1);
    expect(tasks[0].date).toBe("2026-05-18");
    expect(tasks[0].itemId).toBe(itemId);
  });

  it("generates the correct number of tasks across multiple weeks", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // Monday + Wednesday (days 1, 3), weeksAhead = 2
    // 2026-05-18 Mon, 2026-05-20 Wed, 2026-05-25 Mon, 2026-05-27 Wed
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 1 }, "3": { g1: 1 } },
        weeksAhead: 2,
      }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks).toHaveLength(4);
    const dates = tasks.map((t) => t.date).sort();
    expect(dates).toEqual(["2026-05-18", "2026-05-20", "2026-05-25", "2026-05-27"]);
  });

  it("does not generate tasks beyond startDate + weeksAhead * 7 days", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        // Every day
        matrix: {
          "0": { g1: 1 }, "1": { g1: 1 }, "2": { g1: 1 },
          "3": { g1: 1 }, "4": { g1: 1 }, "5": { g1: 1 }, "6": { g1: 1 },
        },
        weeksAhead: 1,
        // cap high enough that the item can appear every day
        repetitionCap: 7,
      }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // 1 week = 7 days: May 18 (Mon) through May 24 (Sun)
    expect(tasks).toHaveLength(7);
    const dates = tasks.map((t) => t.date).sort();
    expect(dates[0]).toBe("2026-05-18");
    expect(dates[6]).toBe("2026-05-24");
  });

  it("respects repetitionCap — item does not appear more than cap times per week", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // Monday + Wednesday + Friday, cap = 1 → item can appear at most once per week
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 1 }, "3": { g1: 1 }, "5": { g1: 1 } },
        repetitionCap: 1,
        weeksAhead: 2,
      }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // cap=1 → only 1 task per week; 2 weeks → 2 tasks total
    expect(tasks).toHaveLength(2);
    // Each week's task should be the only one for that week
    const week1Tasks = tasks.filter((t) => t.date >= "2026-05-18" && t.date <= "2026-05-24");
    const week2Tasks = tasks.filter((t) => t.date >= "2026-05-25" && t.date <= "2026-05-31");
    expect(week1Tasks).toHaveLength(1);
    expect(week2Tasks).toHaveLength(1);
  });

  it("cap resets each week — item can appear up to cap times in each new week", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // Mon + Wed, cap = 2 → item can appear twice per week (fills both days)
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 1 }, "3": { g1: 1 } },
        repetitionCap: 2,
        weeksAhead: 2,
      }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // cap=2, 2 days per week, 2 weeks → all 4 slots filled
    expect(tasks).toHaveLength(4);
  });

  it("sets task title and itemId from library for item pool entries", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId, "Moonlight Sonata");
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], { weeksAhead: 1 }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks[0].itemId).toBe(itemId);
    expect(tasks[0].title).toBe("Moonlight Sonata");
    expect(tasks[0].linkType).toBe("item");
  });

  it("generates no tasks when pool items are missing from the database", async () => {
    const subjectId = await seedSubject();
    // itemId 9999 does not exist in the DB
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: 9999 }]),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks).toHaveLength(0);
  });

  it("generates no tasks when matrix is empty", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], { matrix: {} }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks).toHaveLength(0);
  });

  it("handles segment pool entries — merges multiple segments from same item into one task", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId, "Concerto");
    const seg1 = await seedSegment(itemId, "Movement 1");
    const seg2 = await seedSegment(itemId, "Movement 2");
    // Both segments in same group, count=2 → both selected, merged into one task
    const routineId = await studyRoutinesService.create({
      ...makeConfig(subjectId, [
        { type: "segment", id: seg1 },
        { type: "segment", id: seg2 },
      ]),
      matrix: { "1": { g1: 2 } }, // request 2 items on Monday
      weeksAhead: 1,
    });
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // Two segments from the same parent → merged into one task
    expect(tasks).toHaveLength(1);
    expect(tasks[0].itemId).toBe(itemId);
    expect(planSegmentIds(tasks[0].plan).sort()).toEqual([seg1, seg2].sort());
  });

  it("handles collection pool entries", async () => {
    const subjectId = await seedSubject();
    const colId = await seedCollection(subjectId, "Études");
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "collection", id: colId }], { weeksAhead: 1 }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks).toHaveLength(1);
    expect(tasks[0].collectionId).toBe(colId);
    expect(tasks[0].linkType).toBe("collection");
    expect(tasks[0].title).toBe("Études");
  });

  it("handles multiple groups in the matrix independently", async () => {
    const subjectId = await seedSubject();
    const item1 = await seedItem(subjectId, "Piece A");
    const item2 = await seedItem(subjectId, "Piece B");
    const routineId = await studyRoutinesService.create({
      name: "Routine",
      subjectId,
      groups: [
        { id: "g1", name: "Group 1", pool: [{ type: "item", id: item1 }] },
        { id: "g2", name: "Group 2", pool: [{ type: "item", id: item2 }] },
      ],
      // Monday: 1 from g1 AND 1 from g2
      matrix: { "1": { g1: 1, g2: 1 } },
      weeksAhead: 1,
      repetitionCap: 2,
      useSpacedRepetition: false,
      startDate: TODAY,
    });
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // 1 week, 1 Monday → 2 tasks (one per group)
    expect(tasks).toHaveLength(2);
    const itemIds = tasks.map((t) => t.itemId).sort();
    expect(itemIds).toEqual([item1, item2].sort());
  });
});

// ---------------------------------------------------------------------------
// remove
// ---------------------------------------------------------------------------

describe("studyRoutinesService.remove", () => {
  it("hard-deletes future undone tasks", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // startDate = TODAY → tasks in the future (today onwards)
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 1 }, "3": { g1: 1 } },
        weeksAhead: 2,
      }),
    );
    const before = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(before.length).toBeGreaterThan(0);

    await studyRoutinesService.remove(routineId);

    const after = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(after).toHaveLength(0);
  });

  it("preserves tasks that are already marked done", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], { weeksAhead: 1 }),
    );
    const [task] = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    await db.tasks.update(task.id!, { done: true });

    await studyRoutinesService.remove(routineId);

    const remaining = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(remaining).toHaveLength(1);
    expect(remaining[0].done).toBe(true);
  });

  it("preserves past undone tasks (date before today)", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }]),
    );
    // Manually insert a task with a past date for this routine
    const pastId = (await db.tasks.add({
      studyRoutineId: routineId,
      subjectId,
      date: "2026-05-11", // last Monday — before today
      title: "Past task",
      plan: [],
      done: false,
      createdAt: Date.now(),
    })) as number;

    await studyRoutinesService.remove(routineId);

    // Past undone task is kept (date < today)
    expect(await db.tasks.get(pastId)).toBeDefined();
  });

  it("soft-deletes the routine record itself", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }]),
    );
    await studyRoutinesService.remove(routineId);
    const routine = await db.studyRoutines.get(routineId);
    expect(routine).toBeDefined();
    expect(routine!.deletedAt).toBeDefined();
  });
});

// ---------------------------------------------------------------------------
// regenerateFromDate
// ---------------------------------------------------------------------------

describe("studyRoutinesService.regenerateFromDate", () => {
  it("deletes future undone tasks from the given date and regenerates them", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const config = makeConfig(subjectId, [{ type: "item", id: itemId }], {
      matrix: { "1": { g1: 1 } }, // Monday only
      weeksAhead: 2,
    });
    const routineId = await studyRoutinesService.create(config);
    const routine = await db.studyRoutines.get(routineId);

    const originalTasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    const originalIds = new Set(originalTasks.map((t) => t.id!));

    await studyRoutinesService.regenerateFromDate(routine!, TODAY);

    const newTasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // Old tasks should be gone; new tasks should exist
    const newIds = new Set(newTasks.map((t) => t.id!));
    // Tasks after today are redrawn; today's own task is never touched.
    for (const t of originalTasks) expect(newIds.has(t.id!)).toBe(t.date <= TODAY);
    expect(newTasks.length).toBeGreaterThan(0);
  });

  it("preserves done tasks when regenerating", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], { weeksAhead: 1 }),
    );
    const routine = await db.studyRoutines.get(routineId);
    const [task] = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    await db.tasks.update(task.id!, { done: true });

    await studyRoutinesService.regenerateFromDate(routine!, TODAY);

    const doneTask = await db.tasks.get(task.id!);
    expect(doneTask).toBeDefined();
    expect(doneTask!.done).toBe(true);
  });

  it("seed counters from done tasks reduce available cap in the same week", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // cap=1, Mon+Wed+Fri; item can appear only once per week
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 1 }, "3": { g1: 1 }, "5": { g1: 1 } },
        repetitionCap: 1,
        weeksAhead: 2,
      }),
    );
    const routine = await db.studyRoutines.get(routineId);
    const beforeTasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // With cap=1: 1 task per week × 2 weeks = 2 tasks total
    expect(beforeTasks).toHaveLength(2);

    // Mark Monday's task (week 1) as done
    const week1Task = beforeTasks.find((t) => t.date === "2026-05-18")!;
    await db.tasks.update(week1Task.id!, { done: true });

    // Regenerate from Wednesday (same week as the done Monday task)
    // Seed counter sees Monday's done task → item already at cap=1 for week 1
    // So no new tasks are generated for Wed/Fri of week 1
    await studyRoutinesService.regenerateFromDate(routine!, "2026-05-20"); // Wednesday

    const afterTasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    const week1Undone = afterTasks.filter((t) => !t.done && t.date >= "2026-05-18" && t.date <= "2026-05-24");
    // Item already hit cap=1 for week 1 → no new undone tasks in week 1 (Wed/Fri slots blocked)
    expect(week1Undone).toHaveLength(0);
    // Subsequent weeks regenerate normally: cap resets per week, so 1 Monday task per week
    // generate runs for weeksAhead * 7 = 14 days from fromDate (May 20), covering weeks 2 and 3
    const laterUndone = afterTasks.filter((t) => !t.done && t.date >= "2026-05-25");
    expect(laterUndone.length).toBeGreaterThan(0);
  });

  it("undone tasks before fromDate are preserved untouched", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 1 } }, // Monday only
        weeksAhead: 2,
      }),
    );
    const routine = await db.studyRoutines.get(routineId);

    // Before: week 1 (May 18) and week 2 (May 25) tasks exist
    const before = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(before.map((t) => t.date).sort()).toEqual(["2026-05-18", "2026-05-25"]);
    const week1Id = before.find((t) => t.date === "2026-05-18")!.id!;

    // Regenerate from week 2 start (May 25) — only affects May 25+ tasks
    await studyRoutinesService.regenerateFromDate(routine!, "2026-05-25");

    // Week 1 task (May 18) is before fromDate → not deleted, still present
    const week1Task = await db.tasks.get(week1Id);
    expect(week1Task).toBeDefined();
    expect(week1Task!.date).toBe("2026-05-18");

    // Week 2 tasks are regenerated (old May 25 task replaced by new one)
    const after = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    const afterDates = after.filter((t) => !t.done).map((t) => t.date).sort();
    expect(afterDates).toContain("2026-05-18"); // week 1 preserved
    expect(afterDates).toContain("2026-05-25"); // week 2 regenerated
  });
});

// ---------------------------------------------------------------------------
// update
// ---------------------------------------------------------------------------

describe("studyRoutinesService.update", () => {
  describe("scope", () => {
    const daily = { "0": { g1: 1 }, "1": { g1: 1 }, "2": { g1: 1 }, "3": { g1: 1 }, "4": { g1: 1 }, "5": { g1: 1 }, "6": { g1: 1 } };
    const redrawn = async (rangeOf?: (dates: string[]) => { from: string; to?: string }) => {
      const subjectId = await seedSubject();
      const itemId = await seedItem(subjectId);
      const routineId = await studyRoutinesService.create(makeConfig(subjectId, [{ type: "item", id: itemId }], { matrix: daily, weeksAhead: 2 }));
      const before = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
      await studyRoutinesService.update(routineId, { repetitionCap: 6 }, rangeOf?.(before.map(t => t.date).sort()));
      const ids = new Set((await db.tasks.where("studyRoutineId").equals(routineId).toArray()).map(t => t.id!));
      return before.filter(t => !ids.has(t.id!)).map(t => t.date).sort();
    };

    it("redraws the days after today by default", async () => {
      const gone = await redrawn();
      expect(gone[0]).toBe("2026-05-19");
      expect(gone).not.toContain(TODAY);
    });

    it("redraws today and the days after it", async () => {
      expect((await redrawn(() => ({ from: TODAY })))[0]).toBe(TODAY);
    });

    it("redraws only the chosen day", async () => {
      let day = "";
      const gone = await redrawn(dates => ({ from: (day = dates.find(date => date > TODAY)!), to: day }));
      expect(gone).toEqual([day]);
    });

    it("keeps what lies beyond a closed range", async () => {
      const subjectId = await seedSubject();
      const itemId = await seedItem(subjectId);
      const routineId = await studyRoutinesService.create(makeConfig(subjectId, [{ type: "item", id: itemId }], { matrix: daily, weeksAhead: 2 }));
      const until = (await db.studyRoutines.get(routineId))!.materializedUntil;
      await studyRoutinesService.update(routineId, { repetitionCap: 6 }, { from: TODAY, to: TODAY });
      expect((await db.studyRoutines.get(routineId))!.materializedUntil).toBe(until);
    });
  });

  it("persists the patch to the routine record", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }]),
    );
    await studyRoutinesService.update(routineId, { weeksAhead: 4 });
    const routine = await db.studyRoutines.get(routineId);
    expect(routine!.weeksAhead).toBe(4);
  });

  it("regenerates tasks from tomorrow after an update", async () => {
    const subjectId = await seedSubject();
    const item1 = await seedItem(subjectId, "Original");
    const item2 = await seedItem(subjectId, "Added");
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: item1 }], {
        matrix: { "1": { g1: 1 } },
        weeksAhead: 2,
      }),
    );
    const before = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(before.every((t) => t.itemId === item1)).toBe(true);

    // Update the pool to use item2 instead
    await studyRoutinesService.update(routineId, {
      groups: [{ id: "g1", name: "Group", pool: [{ type: "item", id: item2 }] }],
    });

    const after = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    const future = after.filter((t) => t.date > TODAY);
    expect(future.length).toBeGreaterThan(0);
    expect(future.every((t) => t.itemId === item2)).toBe(true);
    expect(after.filter((t) => t.date <= TODAY).every((t) => t.itemId === item1)).toBe(true);
  });

  it("propagates a group importance change to future tasks, sparing customized ones", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], { matrix: { "1": { g1: 1 } }, weeksAhead: 2 }),
    );
    const [first] = await db.tasks.where("studyRoutineId").equals(routineId).sortBy("date");
    await db.tasks.update(first.id!, { customized: true, importance: "low" });

    await studyRoutinesService.update(routineId, { groups: [{ id: "g1", name: "Group", pool: [{ type: "item", id: itemId }], importance: "warmup" }] });

    const after = await db.tasks.where("studyRoutineId").equals(routineId).sortBy("date");
    expect(after[0].importance).toBe("low");
    expect(after.slice(1).every((t) => t.importance === "warmup")).toBe(true);
  });

  it("returns early without crashing when routine does not exist", async () => {
    await expect(studyRoutinesService.update(9999, { weeksAhead: 3 })).resolves.toBeUndefined();
  });
});

// ---------------------------------------------------------------------------
// Edge cases
// ---------------------------------------------------------------------------

describe("studyRoutinesService — edge cases", () => {
  it("multiple routines for the same subject generate independent tasks", async () => {
    const subjectId = await seedSubject();
    const item1 = await seedItem(subjectId, "A");
    const item2 = await seedItem(subjectId, "B");
    const r1 = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: item1 }], { weeksAhead: 1 }),
    );
    const r2 = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: item2 }], { weeksAhead: 1 }),
    );
    const t1 = await db.tasks.where("studyRoutineId").equals(r1).toArray();
    const t2 = await db.tasks.where("studyRoutineId").equals(r2).toArray();
    expect(t1.every((t) => t.itemId === item1)).toBe(true);
    expect(t2.every((t) => t.itemId === item2)).toBe(true);
    // Tasks from the two routines don't overlap
    const ids1 = new Set(t1.map((t) => t.id!));
    const ids2 = new Set(t2.map((t) => t.id!));
    for (const id of ids2) expect(ids1.has(id)).toBe(false);
  });

  it("count = 0 for a group in the matrix generates no tasks for that group", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 0 } }, // zero count
        weeksAhead: 1,
      }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks).toHaveLength(0);
  });

  it("requesting more items than pool size clamps to pool size", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // Only 1 item in pool but count=5 requested
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: itemId }], {
        matrix: { "1": { g1: 5 } },
        repetitionCap: 5,
        weeksAhead: 1,
      }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // Only 1 unique item → only 1 task per day
    expect(tasks).toHaveLength(1);
  });

  it("duplicate pool entries are deduplicated during resolution", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    // Same item appears twice in the pool
    const routineId = await studyRoutinesService.create(
      makeConfig(subjectId, [
        { type: "item", id: itemId },
        { type: "item", id: itemId },
      ], { weeksAhead: 1 }),
    );
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    // After dedup, only 1 unique item → 1 task on Monday
    expect(tasks).toHaveLength(1);
  });

  it("keeps the library target in the plan; the last reached tempo only seeds practice", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    await db.library.update(itemId, { targetBpm: 100, noteVal: "quarter" });
    const segmentId = await seedSegment(itemId);
    await db.sessions.add({ subjectId, itemId, date: "2026-05-10", marks: [{ segmentId, bpm: 72, noteVal: "eighth", layers: [], techniques: [], confidence: 3 }], createdAt: 1 });
    const routineId = await studyRoutinesService.create(makeConfig(subjectId, [{ type: "segment", id: segmentId }]));
    const tasks = await db.tasks.where("studyRoutineId").equals(routineId).toArray();
    expect(tasks.length).toBeGreaterThan(0);
    for (const task of tasks) expect(task.plan[0]).toMatchObject({ segmentId, bpm: 100, noteVal: "quarter" });
  });
});

describe("studyRoutinesService — rolling window", () => {
  const everyDay = Object.fromEntries([0, 1, 2, 3, 4, 5, 6].map((d) => [String(d), { g1: 1 }]));
  const long = (subjectId: number, itemId: number, over: Partial<StudyRoutineConfig> = {}) =>
    makeConfig(subjectId, [{ type: "item", id: itemId }], { matrix: everyDay, weeksAhead: 49, repetitionCap: 7, ...over });
  const dates = async (routineId: number) => (await db.tasks.where("studyRoutineId").equals(routineId).toArray()).map((t) => t.date).sort();

  it("writes only 14 days ahead and stamps the routine", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const id = await studyRoutinesService.create(long(subjectId, itemId));
    expect((await dates(id)).at(-1)).toBe("2026-06-01");
    expect((await db.studyRoutines.get(id))!.materializedUntil).toBe("2026-06-01");
  });

  it("regenerating keeps the same window end and leaves done tasks alone", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const id = await studyRoutinesService.create(long(subjectId, itemId));
    const doneId = (await db.tasks.where("studyRoutineId").equals(id).first())!.id!;
    await db.tasks.update(doneId, { done: true });
    await studyRoutinesService.regenerateFromDate((await db.studyRoutines.get(id))!, "2026-05-20");
    const all = await dates(id);
    expect(all.at(-1)).toBe("2026-06-01");
    expect((await db.tasks.get(doneId))!.done).toBe(true);
  });

  it("extend writes the next days, holds the weekly cap and avoids back-to-back across the boundary", async () => {
    const subjectId = await seedSubject();
    const a = await seedItem(subjectId, "A");
    const b = await seedItem(subjectId, "B");
    const id = await studyRoutinesService.create(
      makeConfig(subjectId, [{ type: "item", id: a }, { type: "item", id: b }], { matrix: everyDay, weeksAhead: 49, repetitionCap: 4, avoidBackToBack: true }),
    );
    expect(await studyRoutineRepository.extend("2026-05-25")).toBeGreaterThan(0);
    const tasks = (await db.tasks.where("studyRoutineId").equals(id).toArray()).sort((x, y) => x.date.localeCompare(y.date));
    expect(tasks.at(-1)!.date).toBe("2026-06-08");
    const perWeek = new Map<string, number>();
    for (const t of tasks) { const k = `${Math.floor((Date.parse(t.date) - Date.parse("2026-05-18")) / (7 * 864e5))}|${t.itemId}`; perWeek.set(k, (perWeek.get(k) ?? 0) + 1); }
    for (const n of perWeek.values()) expect(n).toBeLessThanOrEqual(4);
    for (let i = 1; i < tasks.length; i++) if (Date.parse(tasks[i].date) - Date.parse(tasks[i - 1].date) === 864e5) expect(tasks[i].itemId).not.toBe(tasks[i - 1].itemId);
    expect(await studyRoutineRepository.extend("2026-05-25")).toBe(0);
  });

  it("extend adds nothing once the routine has ended", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    await studyRoutinesService.create(long(subjectId, itemId, { weeksAhead: 2 }));
    expect(await studyRoutineRepository.extend("2026-08-01")).toBe(0);
  });

  it("a routine starting later gets its own window", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const id = await studyRoutinesService.create(long(subjectId, itemId, { startDate: "2026-12-01" }));
    const all = await dates(id);
    expect(all[0]).toBe("2026-12-01");
    expect(all.at(-1)).toBe("2026-12-15");
  });
});

describe("studyRoutinesService.mergeSections", () => {
  it("draws two pool sections as one subtask from the given day on, leaving earlier tasks alone", async () => {
    const subjectId = await seedSubject();
    const itemId = await seedItem(subjectId);
    const [a, b, c] = [await seedSegment(itemId, "A"), await seedSegment(itemId, "B"), await seedSegment(itemId, "C")];
    const pool = [a, b, c].map(id => ({ type: "segment" as const, id }));
    // Every day draws the whole pool.
    const daily = Object.fromEntries([0, 1, 2, 3, 4, 5, 6].map(d => [String(d), { g1: 3 }]));
    const id = await studyRoutinesService.create(makeConfig(subjectId, pool, { matrix: daily, repetitionCap: 7, weeksAhead: 1 }));
    await studyRoutinesService.mergeSections(id, [pool[0], pool[1]], "2026-05-19");
    expect((await db.studyRoutines.get(id))?.groups[0].pool).toEqual([{ type: "segment", id: a, with: [b] }, { type: "segment", id: c }]);
    const plans = async (date: string) => (await db.tasks.where("date").equals(date).toArray()).map(t => t.plan.map(e => [e.segmentId, e.with]));
    // Sections of one piece drawn on one day share a task.
    expect(await plans(TODAY)).toEqual([[[a, undefined], [b, undefined], [c, undefined]]]);
    expect(await plans("2026-05-19")).toEqual([[[a, [b]], [c, undefined]]]);
  });
});
