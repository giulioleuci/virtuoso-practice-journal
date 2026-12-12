/* eslint-disable no-restricted-imports -- Uses real queries for the modal's context. */
import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import { today } from "@/lib/date";
import type { Task } from "@/domain/entities/task";
import { PracticeMode } from "./PracticeMode";

const metronome = { on: false, pulse: 0, count: 0, toggle: vi.fn(), restart: vi.fn(), cue: vi.fn() };
vi.mock("@/hooks/useMetronome", () => ({ useMetronome: () => metronome }));

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
const entry = { layers: [], techniques: [] };
const task: Task = { id: 1, title: "Scales", subjectId: 1, plan: [{ ...entry, segmentId: 1, minutes: 1 }, { ...entry, segmentId: 2 }], date: today(), done: false, createdAt: 1 };
const indicator = (n: number) => t("session.segmentIndicator", { current: String(n), total: "2" });

beforeEach(async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  Object.assign(metronome, { on: false, pulse: 0 });
  Object.values(metronome).forEach((v) => typeof v === "function" && v.mockClear());
  await db.delete(); await db.open();
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={task} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  await screen.findByText(indicator(1));
});
afterEach(() => { cleanup(); vi.restoreAllMocks(); vi.unstubAllGlobals(); localStorage.clear(); });

/** Jumps the wall clock forward; the countdown reads it on its next 250 ms tick. */
const pass = (ms: number) => { const base = Date.now(); vi.spyOn(Date, "now").mockReturnValue(base + ms); };

it("moves to the next section when a block's minutes are up and cues the change", async () => {
  pass(61000);
  expect(await screen.findByText(indicator(2))).toBeInTheDocument();
  expect(metronome.cue).toHaveBeenCalled();
});
it("restarts the count-in on a manual move but not on an automatic one while the metronome runs", async () => {
  metronome.on = true; metronome.pulse = 1;
  pass(61000);
  expect(await screen.findByText(indicator(2))).toBeInTheDocument();
  expect(metronome.restart).not.toHaveBeenCalled();
  fireEvent.click(screen.getByRole("button", { name: t("practice.prevSection") }));
  expect(metronome.restart).toHaveBeenCalledTimes(1);
});
