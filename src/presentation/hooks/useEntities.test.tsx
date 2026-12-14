import { afterEach, describe, expect, it, vi } from "vitest";
import { renderHook, waitFor } from "@testing-library/react";
import { presentationReads } from "@/lib/applicationCommands";
import {
  useAllTasks,
  useCollectionItems,
  useItem,
  useLessons,
  useProfile,
  useSegmentsByItem,
  useSessionsInRange,
  useTasksInRange,
} from "./useEntities";

let listener: (() => void) | undefined;
/** Stubs stored data by operation name; `notify` changes it and fires the live-read subscription. */
function stubReads(values: Map<string, unknown>) {
  vi.spyOn(presentationReads, "read").mockImplementation(((operation: string) => Promise.resolve(values.get(operation))) as typeof presentationReads.read);
  vi.spyOn(presentationReads, "watch").mockImplementation((reader, next, error) => { const run = () => void reader().then(next, error); listener = run; run(); return () => { listener = undefined; }; });
  return { notify(updates: Record<string, unknown>) { Object.entries(updates).forEach(([operation, value]) => values.set(operation, value)); listener?.(); } };
}
afterEach(() => vi.restoreAllMocks());

describe("presentation entity adapters", () => {
  it("distinguishes a missing item from a pending lookup", async () => {
    stubReads(new Map());
    const { result } = renderHook(() => useItem(999));
    expect(result.current).toBeUndefined();
    await waitFor(() => expect(result.current).toBeNull());
  });

  it.each([
    ["task range", () => useTasksInRange("2026-07-01", "2026-07-31"), "tasks.range", [{ id: 1 }], [{ id: 2 }]],
    ["library item", () => useItem(7), "library.item", { id: 7, title: "Prelude" }, { id: 7, title: "Fugue" }],
    ["item segment", () => useSegmentsByItem(7), "library.segments", [{ id: 1, label: "A" }], [{ id: 2, label: "B" }]],
    ["collection", () => useCollectionItems(3), "collections.items", [{ id: 1, itemId: 7 }], [{ id: 2, itemId: 8 }]],
    ["history", () => useAllTasks(), "tasks.all", [{ id: 1, title: "Old" }], [{ id: 2, title: "New" }]],
    ["session", () => useSessionsInRange("2026-07-01", "2026-07-31"), "sessions.range", [{ id: 1 }], [{ id: 2 }]],
    ["lesson", () => useLessons(), "lessons.all", [{ id: 1 }], [{ id: 2 }]],
    ["profile", () => useProfile(), "profile.current", { id: "me", name: "Ada" }, { id: "me", name: "Grace" }],
  ])("updates %s DTO after fake subscription notification", async (_label, useEntity, operation, initial, updated) => {
    const reads = stubReads(new Map([[operation, initial]]));

    const { result } = renderHook(useEntity as () => unknown);
    await waitFor(() => expect(result.current).toEqual(initial));

    reads.notify({ [operation]: updated });
    await waitFor(() => expect(result.current).toEqual(updated));
  });
});
