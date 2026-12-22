import { describe, expect, it } from "vitest";
import type { Session } from "../entities/session";
import type { Task } from "../entities/task";
import { taskProgress, weeklyProgress } from "./progress";

const entry = { layers: [], techniques: [],noteVal: "quarter" as const };
const tasks = [{ id: 1, subjectId: 10, plan: [{ ...entry, bpm: 100 }] }, { id: 2, subjectId: 20 }];
const sessions = [
  { taskId: 1, subjectId: 10, date: "2026-10-05", marks: [{ ...entry, bpm: 90, confidence: 2 }] },
  { taskId: 1, subjectId: 10, date: "2026-10-06", marks: [{ ...entry, bpm: 100, confidence: 5 }] },
  { taskId: 1, subjectId: 10, date: "2026-10-06", marks: [{ ...entry, bpm: 95 }] },
  { taskId: 2, subjectId: 20, date: "2026-10-07", marks: [{ ...entry, bpm: 200, confidence: 4 }] },
];

describe("weeklyProgress", () => {
  it("aggregates per subject for the current week", () => {
    const [w] = weeklyProgress(sessions, tasks, 10, 1, "2026-10-08");
    expect(w).toEqual({ weekKey: "2026-10-05", bpm: 100, confidence: 3.5, mood: null, focus: null, relaxation: null, activeDays: 2, goalRate: 33 });
  });
  it("does not fill a partial historical target from a later plan", () => {
    const result = { ...sessions[0], marks: [{ ...entry, bpm: 110, targetBpm: 120 }] };
    expect(weeklyProgress([result], tasks, 10, 1, "2026-10-08")[0].goalRate).toBeNull();
  });
  it("returns empty weeks oldest first", () => {
    const res = weeklyProgress(sessions, tasks, undefined, 2, "2026-10-08");
    expect(res[0]).toMatchObject({ weekKey: "2026-09-28", bpm: null, activeDays: 0 });
    expect(res[1].activeDays).toBe(3);
  });
  it("filters marks by segment", () => {
    const seg = [{ taskId: 1, subjectId: 10, date: "2026-10-05", marks: [{ ...entry, segmentId: 7, bpm: 80 }, { ...entry, segmentId: 8, bpm: 120 }] }];
    expect(weeklyProgress(seg, tasks, { segmentId: 7 }, 1, "2026-10-08")[0].bpm).toBe(80);
  });
  it("averages mood and focus per session first, then per week", () => {
    const rated = [
      { taskId: 1, subjectId: 10, date: "2026-10-05", marks: [{ ...entry, mood: 1, focus: 2 }, { ...entry, mood: 1, focus: 2 }, { ...entry, mood: 1, focus: 2 }] },
      { taskId: 1, subjectId: 10, date: "2026-10-06", marks: [{ ...entry, mood: 5, focus: 4 }] },
    ];
    expect(weeklyProgress(rated, tasks, 10, 1, "2026-10-08")[0]).toMatchObject({ mood: 3, focus: 3 });
  });
});

it("compares reached and historical planned figures exactly, without inventing missing figures", () => {
  const sessions = [{ subjectId: 1,date: "2026-10-22",marks: [
    { ...entry,bpm: 100,noteVal: "eighth" as const,targetBpm: 50,targetNoteVal: "quarter" as const },
    { ...entry,bpm: 33,noteVal: "dotted-quarter" as const,targetBpm: 50,targetNoteVal: "quarter" as const },
    { ...entry,bpm: 400,noteVal: undefined,targetBpm: 1,targetNoteVal: "quarter" as const },
  ] }];
  expect(weeklyProgress(sessions,[],1,1,"2026-10-22")[0]).toMatchObject({ bpm: 50,goalRate: 50 });
});

it("measures a task by the latest result of each planned section, against the section's goal before the material's", () => {
  const mark = (segmentId: number, bpm: number, confidence?: number) => ({ ...entry, segmentId, bpm, confidence });
  const history = [
    { id: 1, itemId: 5, date: "2026-10-05", createdAt: 1, marks: [mark(7, 30, 1), mark(8, 60, 4), mark(9, 10, 1)] },
    { id: 2, itemId: 5, date: "2026-10-06", createdAt: 2, marks: [mark(7, 40, 2)] },
    { id: 3, itemId: 6, date: "2026-10-07", createdAt: 3, marks: [mark(7, 200, 5)] },
  ] as Session[];
  const task = { id: 1, itemId: 5, subjectId: 1, plan: [{ ...entry, segmentId: 7, with: [8] }] } as unknown as Task;
  const items = [{ id: 5, targetBpm: 120, noteVal: "quarter" }] as never, segments = [{ id: 7, targetBpm: 80, noteVal: "quarter" }, { id: 8 }] as never;
  expect(taskProgress(task, history, items, segments)).toEqual({ attained: 0.5, confidence: 3, relaxation: undefined });
  expect(taskProgress({ ...task, itemId: undefined }, history, items, segments)).toEqual({});
});
