import { afterEach, describe, expect, it, vi } from "vitest";
import { act, renderHook, waitFor } from "@testing-library/react";
import { presentationReads } from "@/lib/applicationCommands";
import { usePresentationRead, usePresentationReader } from "./usePresentationQuery";

let listener: (() => void) | undefined;
/** Stubs stored data by operation name; `notify` changes it and fires the live-read subscription. */
function stubReads(values: Map<string, unknown>) {
  vi.spyOn(presentationReads, "read").mockImplementation(((operation: string) => Promise.resolve(values.get(operation))) as typeof presentationReads.read);
  vi.spyOn(presentationReads, "subscribe").mockImplementation((next) => { listener = next; return () => { listener = undefined; }; });
  return { notify(updates: Record<string, unknown>) { Object.entries(updates).forEach(([operation, value]) => values.set(operation, value)); listener?.(); } };
}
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

  it("updates task date and range DTOs after fake subscription notification", async () => {
    const reads = stubReads(new Map([
      ["tasks.date", [{ id: 1, date: "2026-07-20" }]],
      ["tasks.range", [{ id: 1, date: "2026-07-20" }]],
    ]));
    const { result } = renderHook(() => usePresentationRead<{ id: number; date: string }[]>("tasks.date", ["2026-07-20"]));
    await waitFor(() => expect(result.current).toEqual([{ id: 1, date: "2026-07-20" }]));
    reads.notify({ "tasks.date": [{ id: 2, date: "2026-07-20" }], "tasks.range": [{ id: 2, date: "2026-07-20" }] });
    await waitFor(() => expect(result.current).toEqual([{ id: 2, date: "2026-07-20" }]));
  });

  it.each([
    ["tasks.diaryDate", { tasks: [{ id: 1 }], sessionsByTask: {} }, { tasks: [{ id: 2 }], sessionsByTask: { 2: [{ id: 3 }] } }],
    ["library.item", { id: 1, title: "Prelude" }, { id: 1, title: "Fugue" }],
    ["library.segments", [{ id: 1, label: "A" }], [{ id: 1, label: "B" }]],
    ["collections.items", [{ id: 1, itemId: 4 }], [{ id: 2, itemId: 5 }]],
    ["sessions.all", [{ id: 1, date: "2026-07-19" }], [{ id: 2, date: "2026-07-20" }]],
    ["lessons.all", [{ id: 1, date: "2026-07-19" }], [{ id: 2, date: "2026-07-20" }]],
    ["profile.current", { id: "me", name: "Ada" }, { id: "me", name: "Grace" }],
  ])("updates %s DTO after fake notification", async (operation, initial, updated) => {
    const reads = stubReads(new Map([[operation, initial]]));
    const { result } = renderHook(() => usePresentationRead<unknown>(operation));
    await waitFor(() => expect(result.current).toEqual(initial));
    reads.notify({ [operation]: updated });
    await waitFor(() => expect(result.current).toEqual(updated));
  });
});

it("ignores an older read finishing after a newer invalidation and ignores reads after unmount",async()=>{
  const pending:((value:string)=>void)[]=[];
  let notify=()=>{};
  vi.spyOn(presentationReads,"read").mockImplementation((()=>new Promise(resolve=>pending.push(resolve as (value:string)=>void))) as typeof presentationReads.read);
  vi.spyOn(presentationReads,"subscribe").mockImplementation(next=>{notify=next;return()=>{};});
  const view=renderHook(()=>usePresentationRead<string>("tempo.progression"));
  act(()=>notify());
  await act(async()=>pending[1]("current"));
  await act(async()=>pending[0]("obsolete"));
  expect(view.result.current).toBe("current");
  act(()=>notify());view.unmount();
  await act(async()=>pending[2]("after-unmount"));
  const next=renderHook(()=>usePresentationRead<string>("tempo.progression"));
  expect(next.result.current).toBe("current");next.unmount();
});
