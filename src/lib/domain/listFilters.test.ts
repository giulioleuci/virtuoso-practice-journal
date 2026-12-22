import { expect, it } from "vitest";
import type { LibraryItem } from "@/domain/entities/library";
import type { Task } from "@/domain/entities/task";
import { filterLibrary, filterPlan, matchesSearch, sortLibrary } from "./listFilters";

const items = [
  { id: 1, subjectId: 1, kind: "repertoire", title: "Waltz", composer: "Chopin", inRepertoire: true, createdAt: 1 },
  { id: 2, subjectId: 1, kind: "exercise", title: "Etude", composer: "Chopin", techniqueIds: [4], createdAt: 2 },
  { id: 3, subjectId: 2, kind: "exercise", title: "Aria", isFavorite: true, createdAt: 3 },
] as LibraryItem[];
const ids = (list: { id?: number }[]) => list.map((x) => x.id);

it("searches, filters and sorts library items", () => {
  expect([matchesSearch(" cho ", "Waltz", "Chopin"), matchesSearch("", "x"), matchesSearch("bach", "Waltz", undefined)]).toEqual([true, true, false]);
  expect(ids(filterLibrary(items, { subjectId: 1, techniqueId: 4 }))).toEqual([2]);
  expect(ids(filterLibrary(items, { collectionId: 9 }, [{ collectionId: 9, itemId: 3, position: 0 }] as never))).toEqual([3]);
  expect(ids(sortLibrary(items, "composer", "en"))).toEqual([3, 2, 1]);
  expect(ids(sortLibrary(items, "recent", "en", { repertoire: true }))).toEqual([1, 3, 2]);
});

it("keeps running series among the upcoming tasks and puts done ones last", () => {
  const tasks = [
    { id: 1, title: "Old", date: "2026-10-01", done: false }, { id: 2, title: "Series", date: "2026-10-01", done: false, recurrence: {} },
    { id: 3, title: "Done", date: "2026-10-09", done: true }, { id: 4, title: "Next", date: "2026-10-08", done: false },
  ] as Task[];
  const all = { seriesOnly: false, upcomingOnly: true, status: "all", query: "" } as const;
  expect(ids(filterPlan(tasks, all, "2026-10-05"))).toEqual([2, 4, 3]);
  expect(ids(filterPlan(tasks, { ...all, status: "active", seriesOnly: true }, "2026-10-05"))).toEqual([2]);
});
