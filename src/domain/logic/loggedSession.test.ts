import { expect, it } from "vitest";
import type { Session } from "../entities/session";
import { isNewestOfMaterial, loggedSections, notStudiedIds } from "./loggedSession";

const session = (s: Partial<Session>) => ({ id: 1, date: "2026-10-05", createdAt: 1, marks: [], ...s }) as Session;
const mark = (segmentId: number, group?: number[]) => ({ segmentId, with: group, layers: [], techniques: [] });

it("knows the newest session of a material, or of the task without one", () => {
  const first = session({ itemId: 5, taskId: 1 }), later = session({ id: 2, itemId: 5, taskId: 2, createdAt: 2 });
  expect([isNewestOfMaterial(first, [first, later]), isNewestOfMaterial(later, [first, later])]).toEqual([false, true]);
  const free = session({ id: 3 }), otherFree = session({ id: 4, createdAt: 9 });
  expect(isNewestOfMaterial(free, [free, otherFree])).toBe(true);
});

it("shows a group as one row and lists the planned sections left out", () => {
  const logged = session({ marks: [mark(7, [8])], snapshot: { taskTitle: "", subjectName: "", segments: [{ id: "7", label: "A" }, { id: "8", label: "B" }, { id: "9", label: "C" }] } });
  const rows = loggedSections(logged, (s) => s.label);
  expect(rows).toEqual([{ id: 7, label: "A + B" }, { id: 9, label: "C" }]);
  expect(notStudiedIds(rows.map((r) => r.id), logged.marks)).toEqual([9]);
  expect(notStudiedIds([], logged.marks)).toBeUndefined();
});
