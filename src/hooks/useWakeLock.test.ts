import { renderHook } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { useWakeLock } from "./useWakeLock";

const lock = vi.hoisted(() => ({ activateKeepAwakeAsync: vi.fn(async (_tag: string) => {}), deactivateKeepAwake: vi.fn(async (_tag: string) => {}) }));
vi.mock("expo-keep-awake", () => lock);

it("holds the screen awake only while enabled, and releases its own lock", () => {
  const { rerender, unmount } = renderHook(({ on }) => useWakeLock(on), { initialProps: { on: false } });
  expect(lock.activateKeepAwakeAsync).not.toHaveBeenCalled();
  rerender({ on: true });
  const [tag] = lock.activateKeepAwakeAsync.mock.calls[0];
  rerender({ on: false });
  expect(lock.deactivateKeepAwake).toHaveBeenCalledExactlyOnceWith(tag);
  rerender({ on: true });
  unmount();
  expect(lock.deactivateKeepAwake).toHaveBeenCalledTimes(2);
});
