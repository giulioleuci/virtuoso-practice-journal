import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { act, renderHook } from "@testing-library/react";
import { useCountdown } from "./useCountdown";

beforeEach(() => { vi.useFakeTimers(); });
afterEach(() => { vi.useRealTimers(); });

it("reads the remaining time from the clock, not from ticks", () => {
  const now = Date.now();
  const { result } = renderHook(() => useCountdown(now + 60000, () => {}));
  vi.setSystemTime(now + 30000);
  act(() => { vi.advanceTimersByTime(250); });
  expect(result.current).toBe(30000 - 250);
});
it("calls onDone once when the time is up", () => {
  const now = Date.now(), done = vi.fn();
  renderHook(() => useCountdown(now + 60000, done));
  act(() => { vi.advanceTimersByTime(59000); });
  expect(done).not.toHaveBeenCalled();
  act(() => { vi.advanceTimersByTime(5000); });
  expect(done).toHaveBeenCalledTimes(1);
});
it("does nothing without an end", () => {
  const done = vi.fn();
  const { result } = renderHook(() => useCountdown(undefined, done));
  act(() => { vi.advanceTimersByTime(5000); });
  expect(result.current).toBeUndefined();
  expect(done).not.toHaveBeenCalled();
});
