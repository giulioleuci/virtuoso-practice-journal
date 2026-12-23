import { act, renderHook } from "@testing-library/react";
import { expect, it } from "vitest";
import { useLock } from "./useLock";

it("lets one write in at a time, before any redraw", () => {
  const { result } = renderHook(() => useLock());
  const [, set] = result.current;
  act(() => { expect([set(true), set(true)]).toEqual([true, false]); });
  expect(result.current[0]).toBe(true);
  act(() => { set(false); expect(set(true)).toBe(true); });
});
