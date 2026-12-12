import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { I18nContext, translate } from "@/lib/i18n";
import { BeatDots, BeatsMenu, ClickMenu } from "./Metronome";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
beforeEach(() => { vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} }); });
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });
const show = (ui: React.ReactNode) => render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}>{ui}</I18nContext.Provider>);
const open = (name: RegExp) => fireEvent.keyDown(screen.getByRole("button", { name }), { key: "Enter" });

it("cycles a beat's accent on tap", () => {
  const onAccents = vi.fn();
  show(<BeatDots on={false} pulse={0} beatsPerBar={4} onAccents={onAccents} />);
  fireEvent.click(screen.getByRole("button", { name: "Beat 2: Weak" }));
  expect(onAccents).toHaveBeenCalledWith(["strong", "mute", "weak", "weak"]);
});
it("offers offbeat and silent bars in the click menu", () => {
  const onDropout = vi.fn(), onChange = vi.fn();
  show(<ClickMenu value="all" onChange={onChange} beatsPerBar={4} onDropout={onDropout} />);
  open(/^Click/);
  fireEvent.click(screen.getByRole("menuitemradio", { name: t("click.offbeat") }));
  expect(onChange).toHaveBeenCalledWith("offbeat");
  open(/^Click/);
  fireEvent.click(screen.getByRole("menuitemradio", { name: "2 on, 2 off" }));
  expect(onDropout).toHaveBeenCalledWith({ kind: "bars", on: 2, off: 2 });
});
it("applies an accent pattern", () => {
  const onPattern = vi.fn();
  show(<BeatsMenu value={3} onChange={() => {}} onPattern={onPattern} />);
  open(/^Beats/);
  fireEvent.click(screen.getByRole("menuitem", { name: t("pattern.waltz") }));
  expect(onPattern).toHaveBeenCalledWith(["strong", "weak", "weak"]);
});
