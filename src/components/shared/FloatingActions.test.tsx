import { act, render, screen } from "@testing-library/react";
import { device } from "@/test/native/react-native";
import { afterEach, expect, it, vi } from "vitest";
import { Button } from "@/components/ui/button";
import { MemoryRouter, Outlet, Route, Routes } from "@/ui/router";
import { FloatingActions } from "./FloatingActions";

vi.mock("react-native-safe-area-context", async (original) => ({ ...(await original<object>()), useSafeAreaInsets: () => ({ top: 30, right: 0, bottom: 24, left: 0 }) }));
const { innerWidth: width, innerHeight: height } = window;
afterEach(() => { window.innerWidth = width; window.innerHeight = height; });

const show = (navHeight?: number, props = {}) => {
  const bar = <FloatingActions role="toolbar" aria-label="Bar" {...props}><Button>Save</Button></FloatingActions>;
  render(<MemoryRouter><Routes>{navHeight === undefined ? <Route index element={bar} /> : <Route element={<Outlet context={{ navHeight }} />}><Route index element={bar} /></Route>}</Routes></MemoryRouter>);
  return screen.getByRole("toolbar", { name: "Bar" });
};

it("floats above the bottom navigation and the system bar while the navigation shows", () => {
  expect(show(64)).toHaveStyle({ position: "absolute", bottom: "100px" });
});

it("drops to the system bar when the navigation hides or the screen has none", () => {
  expect(show(0)).toHaveStyle({ bottom: "36px" });
});

it("ignores the navigation on a full screen, and assumes it outside the app shell", () => {
  expect(show(64, { fullScreen: true })).toHaveStyle({ bottom: "36px" });
});

it("assumes the navigation shows outside the app shell", () => {
  expect(show()).toHaveStyle({ bottom: "108px" });
});

it("sits on the keyboard, whose height leaves out the system bar, while it is open", () => {
  const bar = show(64);
  act(() => { device.emit("keyboardDidShow", { endCoordinates: { height: 300 } }); });
  expect(bar).toHaveStyle({ bottom: "332px" });
});

it("stands beside the sidebar on wide screens", () => {
  window.innerWidth = 1200;
  expect(show(0)).toHaveStyle({ left: "240px" });
});

it("joins the page on a full screen in short landscape, where it would cover the controls", () => {
  Object.assign(window, { innerWidth: 915, innerHeight: 412 });
  expect(show(64, { fullScreen: true })).toHaveStyle({ position: "relative" });
});
