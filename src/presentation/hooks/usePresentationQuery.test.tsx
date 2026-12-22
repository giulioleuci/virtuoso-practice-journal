import { afterEach, describe, expect, it, vi } from "vitest";
import { act, renderHook, waitFor } from "@testing-library/react";
import { stubReads } from "@/test/stubReads";
import type { ReadOperation } from "@/lib/applicationCommands";
import { presentationCache, usePresentationRead, usePresentationReader } from "./usePresentationQuery";

afterEach(() => vi.restoreAllMocks());

describe("presentation query adapter", () => {
  it("does not show a previous reader result while another item is loading", async () => {
    stubReads(new Map());
    let finish: (value: string) => void = () => {};
    const { result, rerender } = renderHook(({ id }) => usePresentationReader(() => id === 1 ? Promise.resolve("first") : new Promise<string>(resolve => { finish = resolve; }), [id]), { initialProps: { id: 1 } });
    await waitFor(() => expect(result.current).toBe("first"));
    rerender({ id: 2 });
    expect(result.current).toBeUndefined();
    await act(async () => finish("second"));
    expect(result.current).toBe("second");
  });

  it("updates task range DTOs after fake subscription notification", async () => {
    const reads = stubReads(new Map([["tasks.range", [{ id: 1, date: "2026-07-20" }]]]));
    const { result } = renderHook(() => usePresentationRead("tasks.range", ["2026-07-20", "2026-07-20"]));
    await waitFor(() => expect(result.current).toEqual([{ id: 1, date: "2026-07-20" }]));
    reads.notify({ "tasks.range": [{ id: 2, date: "2026-07-20" }] });
    await waitFor(() => expect(result.current).toEqual([{ id: 2, date: "2026-07-20" }]));
  });

  it("shows the last skip alerts saved by a previous launch before the live read answers", async () => {
    const alerts = { 7: { count: 2, partial: 0 } };
    stubReads(new Map([["tasks.skipAlerts", alerts]]));
    const first = renderHook(() => usePresentationRead("tasks.skipAlerts", ["2026-07-20"]));
    await waitFor(() => expect(first.result.current).toEqual(alerts));
    presentationCache.clear(); // a restart: memory is empty, storage is not
    stubReads(new Map());
    const second = renderHook(() => usePresentationRead("tasks.skipAlerts", ["2026-07-20"]));
    expect(second.result.current).toEqual(alerts);
    const other = renderHook(() => usePresentationRead("tasks.skipAlerts", ["2026-07-21"]));
    expect(other.result.current).toBeUndefined();
  });

  it.each([
    ["tasks.diaryDate", { tasks: [{ id: 1 }], sessionsByTask: {} }, { tasks: [{ id: 2 }], sessionsByTask: { 2: [{ id: 3 }] } }],
    ["library.item", { id: 1, title: "Prelude" }, { id: 1, title: "Fugue" }],
    ["library.segments", [{ id: 1, label: "A" }], [{ id: 1, label: "B" }]],
    ["collections.items", [{ id: 1, itemId: 4 }], [{ id: 2, itemId: 5 }]],
    ["sessions.range", [{ id: 1, date: "2026-07-19" }], [{ id: 2, date: "2026-07-20" }]],
    ["lessons.all", [{ id: 1, date: "2026-07-19" }], [{ id: 2, date: "2026-07-20" }]],
    ["profile.current", { id: "me", name: "Ada" }, { id: "me", name: "Grace" }],
  ])("updates %s DTO after fake notification", async (operation, initial, updated) => {
    const reads = stubReads(new Map([[operation, initial]]));
    const { result } = renderHook(() => usePresentationRead(operation as ReadOperation));
    await waitFor(() => expect(result.current).toEqual(initial));
    reads.notify({ [operation]: updated });
    await waitFor(() => expect(result.current).toEqual(updated));
  });
});
