import { expect, it } from "vitest";
import type { Task } from "@/domain/entities/task";
import { linkedTitle, taskPatch, type TaskEdit } from "./taskForm";

const task: Task = { id: 2, title: "Waltz", subjectId: 1, linkType: "item", itemId: 5, plan: [{ segmentId: 7, layers: [], techniques: [] }], date: "2026-10-05", done: false, createdAt: 1, recurrenceTaskId: 1 };
const untouched: TaskEdit = { subjectId: 1, linkType: "item", itemId: 5, collectionId: undefined, title: "Waltz ", date: task.date, plan: task.plan, importance: "medium", executionNotes: "", segmentIds: [7], planChanged: false };

it("writes only series traits when nothing else changed", () => {
  expect(taskPatch(task, untouched, { tempo: { rule: undefined }, order: "custom" }, false)).toEqual({ patch: { tempoRule: undefined, subtaskOrder: "custom" }, sectionsTouched: false });
});

it("customizes an occurrence only when its own change is not shared", () => {
  const edit = { ...untouched, title: "Waltz, slowly" };
  expect(taskPatch(task, edit, {}, false).patch).toMatchObject({ title: "Waltz, slowly", customized: true });
  expect(taskPatch(task, edit, {}, true).patch).not.toHaveProperty("customized");
  expect(taskPatch(task, untouched, {}, false).patch).not.toHaveProperty("customized");
  expect(taskPatch({ ...task, recurrenceTaskId: undefined }, edit, {}, false).patch).not.toHaveProperty("customized");
  expect(taskPatch(task, { ...untouched, segmentIds: [7, 8] }, {}, true).sectionsTouched).toBe(true);
});

it("names a task after the piece and its sections", () => {
  const t = (key: string, vars?: Record<string, string | number>) => `${vars?.count} ${key}`;
  expect([[], [{ label: "A" }], [{ label: "A" }, { label: "B" }]].map((s) => linkedTitle({ title: "Waltz" }, s, t))).toEqual(["Waltz", "Waltz — A", "Waltz — 2 library.segments"]);
});
