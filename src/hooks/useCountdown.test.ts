import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { act, renderHook } from "@testing-library/react";
import { useCountdown } from "./useCountdown";

beforeEach(() => { vi.useFakeTimers(); });
afterEach(() => { vi.useRealTimers(); });

it("fires from the clock when time jumps, as after a throttled tab", () => {
  const now = Date.now(), done = vi.fn();
  renderHook(() => useCountdown(now + 60000, done));
  vi.setSystemTime(now + 90000);
  act(() => { vi.advanceTimersByTime(250); });
  expect(done).toHaveBeenCalledTimes(1);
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
  renderHook(() => useCountdown(undefined, done));
  act(() => { vi.advanceTimersByTime(5000); });
  expect(done).not.toHaveBeenCalled();
});
