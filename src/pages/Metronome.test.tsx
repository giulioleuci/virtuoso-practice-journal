import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { I18nContext, translate } from "@/lib/i18n";
import Metronome from "./Metronome";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
beforeEach(() => { vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} }); });
afterEach(() => { cleanup(); localStorage.clear(); });
const show = () => render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><Metronome /></I18nContext.Provider>);

it("steps and clamps the tempo and remembers it", () => {
  show();
  fireEvent.click(screen.getByRole("button", { name: t("practice.bpmIncrease", { step: 5 }) }));
  expect(screen.getByText("85", { selector: "p" })).toBeInTheDocument();
  expect(localStorage.getItem("metronome.bpm")).toBe("85");
  // Query the button once: re-running the accessible-name lookup 100 times made this test time out.
  const decrease = screen.getByRole("button", { name: t("practice.bpmDecrease", { step: 5 }) });
  for (let i = 0; i < 100; i++) fireEvent.click(decrease);
  expect(screen.getByText("1", { selector: "p" })).toBeInTheDocument();
});

const tapAt = (times: number[], press: () => void) => {
  const now = vi.spyOn(performance, "now");
  for (const at of times) { now.mockReturnValue(at); press(); }
  now.mockRestore();
};
it("sets the tempo from four taps", () => {
  show();
  tapAt([0, 500, 1000, 1500], () => fireEvent.click(screen.getByRole("button", { name: t("metronome.tap") })));
  expect(screen.getByText("120", { selector: "p" })).toBeInTheDocument();
});
it("taps with T unless typing", () => {
  show();
  tapAt([0, 500], () => fireEvent.keyDown(document.body, { key: "t" }));
  expect(screen.getByText("120", { selector: "p" })).toBeInTheDocument();
  const input = document.body.appendChild(document.createElement("input"));
  tapAt([2000, 2250], () => fireEvent.keyDown(input, { key: "T" }));
  input.remove();
  expect(screen.getByText("120", { selector: "p" })).toBeInTheDocument();
});
it("remembers beats and accents across visits", () => {
  const first = show();
  fireEvent.keyDown(screen.getByRole("button", { name: new RegExp(`^${t("practice.beatsPerBar")}`) }), { key: "Enter" });
  fireEvent.click(screen.getByRole("menuitemradio", { name: "3" }));
  fireEvent.click(screen.getByRole("button", { name: "Beat 2: Weak" }));
  first.unmount();
  show();
  expect(screen.getByRole("button", { name: `${t("practice.beatsPerBar")}: 3` })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "Beat 2: Silent" })).toBeInTheDocument();
});
