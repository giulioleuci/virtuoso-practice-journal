/* eslint-disable no-restricted-imports -- Integration test exercises the real local persistence. */
import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import Tasks from "./Tasks";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
beforeEach(async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();

});
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

it("offers adding several materials at once from the library", async () => {
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter><Tasks /></MemoryRouter></I18nContext.Provider>);
  expect(await screen.findByRole("link", { name: t("plan.fromLibrary") })).toHaveAttribute("href", "/tasks/bulk");
});

it("keeps a running series visible under the default from-today filter", async () => {
  const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
  await db.tasks.add({ subjectId, title: "Daily scales", date: "2020-01-01", plan: [], done: false, createdAt: 1, recurrence: { kind: "interval", everyXDays: 1 } } as never);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter><Tasks /></MemoryRouter></I18nContext.Provider>);
  expect(await screen.findByText("Daily scales")).toBeInTheDocument();
});

it("offers routine templates under Import and an Export action per routine", async () => {
  const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
  await db.studyRoutines.add({ name: "Daily", subjectId, groups: [], matrix: {}, weeksAhead: 1, repetitionCap: 1, startDate: "2026-12-14", createdAt: 1 } as never);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter initialEntries={["/?tab=routines"]}><Tasks /></MemoryRouter></I18nContext.Provider>);
  fireEvent.keyDown(await screen.findByRole("button", { name: t("routine.import") }), { key: "Enter" });
  expect(await screen.findByRole("menuitem", { name: t("template.technique") })).toBeInTheDocument();
  expect(screen.getByRole("menuitem", { name: t("template.reading") })).toBeInTheDocument();
  fireEvent.keyDown(document, { key: "Escape" });
  fireEvent.keyDown(await screen.findByRole("button", { name: t("routine.more", { name: "Daily" }) }), { key: "Enter" });
  expect(await screen.findByRole("menuitem", { name: t("routine.export") })).toBeInTheDocument();
});
