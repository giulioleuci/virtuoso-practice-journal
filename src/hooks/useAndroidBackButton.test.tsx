import { act, cleanup, render } from "@testing-library/react";
import { device } from "@/test/native/react-native";
import { afterEach, expect, it, vi } from "vitest";
import { HistoryTracker, MemoryRouter, useLocation, useNavigate } from "@/ui/router";
import { toast } from "@/ui/toast";
import { useAndroidBackButton } from "./useAndroidBackButton";

vi.mock("@/ui/toast", () => ({ toast: vi.fn() }));
afterEach(() => { cleanup(); vi.useRealTimers(); });

it("backs up a local step, then the history, then asks for a second press to exit", () => {
  vi.useFakeTimers();
  const step = vi.fn(() => false);
  let path = "", go: ReturnType<typeof useNavigate>;
  function Screen() {
    useAndroidBackButton("Back again to exit", step);
    path = useLocation().pathname;
    go = useNavigate();
    return null;
  }
  render(<MemoryRouter><HistoryTracker /><Screen /></MemoryRouter>);
  act(() => { void go("/library"); });
  const back = () => { let handled = false; act(() => { handled = device.emit("hardwareBackPress"); }); return handled; };

  step.mockReturnValueOnce(true);
  expect(back()).toBe(true);
  expect(path).toBe("/library");
  expect(back()).toBe(true);
  expect(path).toBe("/");
  expect(back()).toBe(true);
  expect(toast).toHaveBeenCalledExactlyOnceWith("Back again to exit", { duration: 2000 });
  vi.advanceTimersByTime(2500);
  expect(back()).toBe(true); // too late: it asks again
  expect(back()).toBe(false); // the system closes the app
});
