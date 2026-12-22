import { expect, it } from "vitest";
import type { Assignment, Lesson, LessonRecurrence } from "@/domain/entities/lesson";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { SegmentEntry, SegmentMark } from "@/domain/entities/common";
import { openHomework } from "@/domain/logic/assignments";
import { fasterThanPlan } from "@/domain/logic/plan";
import { monthGrid, monthStart } from "@/lib/date";
import { sessionActivity } from "./analytics";
import { lessonAgenda } from "./lessonSchedule";
import { bulkTasks, presetRecurrence } from "./taskPresets";

const entry = { layers: [], techniques: [] };

it("lays a month out in Monday-first weeks", () => {
  const cells = monthGrid("2026-10-18");
  expect([cells.length % 7, cells.indexOf("2026-10-01"), cells.filter(Boolean).length]).toEqual([0, 3, 31]);
  expect([monthStart("2026-01-31", 1), monthStart("2026-01-31", -1)]).toEqual(["2026-02-01", "2025-12-01"]);
});

it("counts sessions per day, this week and in the asked range", () => {
  const sessions = ["2026-09-30", "2026-10-05", "2026-10-05", "2026-10-07"].map((date) => ({ date }));
  const all = sessionActivity(sessions, undefined, undefined, "2026-10-07");
  expect([all.daily.length, all.recent.length, all.thisWeek, all.total]).toEqual([84, 14, 3, 4]);
  const range = sessionActivity(sessions, "2026-10-05", "2026-10-08", "2026-10-07");
  expect(range.daily.map((d) => d.count)).toEqual([2, 0, 1, -1]);
  expect(range.weeks[0][0]).toEqual({ key: "2026-10-05", count: 2 });
  // A start still to come has no days, but must not break the charts.
  expect(sessionActivity(sessions, "2026-11-01", undefined, "2026-10-07").daily).toEqual([]);
});

it("puts each teacher's next lesson first and the others after, by hour", () => {
  const teacher = (id: number, startTime: string) => ({ id, subjectId: 1, teacher: `T${id}`, startDate: "2026-10-01", schedules: [{ dayOfWeek: 1, startTime, endTime: "20:00", frequency: "weekly" }] }) as LessonRecurrence;
  const { next, later } = lessonAgenda([teacher(1, "18:00"), teacher(2, "09:00")], new Date(2026, 9, 5));
  expect(next.map((l) => [l.rec.id, l.date])).toEqual([[2, "2026-10-05"], [1, "2026-10-05"]]);
  expect(later.map((l) => l.rec.id)).toEqual([2, 1, 2, 1]);
});

it("finds the homework one teacher is still waiting for", () => {
  const homework = [{ id: 1, lessonId: 1, taskIds: [], createdAt: 2 }, { id: 2, lessonId: 1, taskIds: [9], createdAt: 1 }, { id: 3, lessonId: 2, taskIds: [], createdAt: 3 }] as unknown as Assignment[];
  const lessons = [{ id: 1, recurrenceId: 1, subjectId: 1 }, { id: 2, recurrenceId: 2, subjectId: 1 }] as Lesson[];
  expect(openHomework({ id: 1, subjectId: 1 }, homework, lessons, []).map((a) => a.id)).toEqual([2, 1]);
  expect(openHomework({ id: 1, subjectId: 1 }, homework, lessons, [{ id: 9, done: true }] as never).map((a) => a.id)).toEqual([1]);
});

it("offers as progress only a tempo faster than planned", () => {
  const plan: SegmentEntry[] = [{ ...entry, segmentId: 1, bpm: 80, noteVal: "quarter" }, { ...entry, segmentId: 2, bpm: 80, noteVal: "quarter" }];
  const marks: SegmentMark[] = [{ ...entry, segmentId: 1, bpm: 50, noteVal: "half" }, { ...entry, segmentId: 2, bpm: 70, noteVal: "quarter" }];
  expect(fasterThanPlan(plan, marks)).toEqual([1]);
});

it("plans picked materials, in picking order only for a custom series", () => {
  const items = [{ id: 1, subjectId: 1, title: "Waltz" }, { id: 2, subjectId: 1, title: "Aria" }] as LibraryItem[];
  const segments = [{ id: 10, itemId: 1, label: "A" }, { id: 11, itemId: 1, label: "B" }, { id: 20, itemId: 2, label: "Theme" }] as Segment[];
  const daily = presetRecurrence("daily", "2026-10-05"), picked = new Set([11, 10, 20]);
  const plans = (order: "library" | "custom", recurrence = daily) => bulkTasks(items, segments, picked, "2026-10-05", recurrence, order).map((task) => task.plan.map((e) => e.segmentId));
  expect(plans("custom")).toEqual([[11, 10], [20]]);
  expect(plans("library")).toEqual([[10, 11], [20]]);
  expect(bulkTasks(items, segments, picked, "2026-10-05", undefined, "custom").map((task) => [task.title, task.plan[0].segmentId, task.subtaskOrder])).toEqual([["Waltz", 10, undefined], ["Aria — Theme", 20, undefined]]);
});
