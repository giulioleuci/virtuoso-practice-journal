import { act, renderHook } from "@testing-library/react";
import { device } from "@/test/native/react-native";
import { expect, it } from "vitest";
import { useKeyboardInset } from "./useKeyboardInset";


it("follows the keyboard and stops listening on unmount", () => {
  const { result, unmount } = renderHook(() => useKeyboardInset());
  expect(result.current).toBe(0);
  act(() => { device.emit("keyboardDidShow", { endCoordinates: { height: 340 } }); });
  expect(result.current).toBe(340);
  act(() => { device.emit("keyboardDidHide"); });
  expect(result.current).toBe(0);
  unmount();
  expect(device.listeners).toHaveLength(0);
});
