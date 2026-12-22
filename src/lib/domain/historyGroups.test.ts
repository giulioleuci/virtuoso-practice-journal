import { expect, it } from "vitest";
import type { Session } from "@/domain/entities/session";
import { groupSessions, type HistoryGrouping, type SortDirection } from "./historyGroups";

const names = { items: new Map(), segments: new Map([[7, { id: 7, label: "Intro" }]]), collections: new Map() } as never;
const session = (id: number, date: string, extra: Partial<Session>) => ({ id, date, subjectId: 1, createdAt: id, marks: [], ...extra }) as Session;
const mark = (segmentId: number) => ({ segmentId, layers: [], techniques: [] });
const sessions = [
  session(1, "2026-10-01", { itemId: 1, marks: [mark(7)], snapshot: { itemTitle: "Ballade" } as never }),
  session(2, "2026-10-02", { itemId: 2, subjectId: 2, marks: [mark(7)], snapshot: { itemTitle: "Hanon" } as never }),
  session(3, "2026-10-03", { itemId: 1, snapshot: { itemTitle: "Ballade" } as never }),
];
const group = (by: HistoryGrouping, direction: SortDirection) => groupSessions(sessions, by, direction, names, (key) => key, "en").map((g) => [g.label, g.sub, g.sessions.map((s) => s.id), g.subjectIds]);

it("places each group by its latest session, in both directions", () => {
  expect(group("item", "newest")).toEqual([["Ballade", undefined, [3, 1], [1]], ["Hanon", undefined, [2], [2]]]);
  expect(group("item", "oldest")).toEqual([["Hanon", undefined, [2], [2]], ["Ballade", undefined, [1, 3], [1]]]);
});

it("drops the material from a section shared by several and gathers sessions without sections", () => {
  expect(group("segment", "newest")).toEqual([["history.noSegment", "Ballade", [3], [1]], ["Intro", undefined, [2, 1], [1, 2]]]);
});
