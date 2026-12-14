import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { act, renderHook } from "@testing-library/react";
import { usePracticeClock } from "./usePracticeClock";

beforeEach(() => { vi.useFakeTimers(); });
afterEach(() => { vi.useRealTimers(); vi.restoreAllMocks(); });
const visibility = (state: "visible" | "hidden") => {
  vi.spyOn(document, "visibilityState", "get").mockReturnValue(state);
  document.dispatchEvent(new Event("visibilitychange"));
};

it("counts the time that passes", () => {
  const { result } = renderHook(() => usePracticeClock(0, false));
  act(() => { vi.advanceTimersByTime(3000); });
  expect(result.current.read()).toBe(3000);
});
it("leaves out the time the app is hidden", () => {
  const { result } = renderHook(() => usePracticeClock(0, false));
  act(() => visibility("hidden"));
  act(() => { vi.advanceTimersByTime(5000); });
  act(() => visibility("visible"));
  act(() => { vi.advanceTimersByTime(1000); });
  expect(result.current.read()).toBe(1000);
});
it("does not advance while paused and resumes from where it stopped", () => {
  const { result, rerender } = renderHook(({ paused }) => usePracticeClock(2000, paused), { initialProps: { paused: true } });
  act(() => { vi.advanceTimersByTime(4000); });
  expect(result.current.read()).toBe(2000);
  rerender({ paused: false });
  act(() => { vi.advanceTimersByTime(1000); });
  expect(result.current.read()).toBe(3000);
});
