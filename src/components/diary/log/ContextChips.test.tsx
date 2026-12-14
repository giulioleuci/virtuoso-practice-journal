/* eslint-disable no-restricted-imports -- Integration test exercises the real local persistence. */
import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import type { Task } from "@/domain/entities/task";
import { ContextChips } from "./ContextChips";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
let task: Task;
beforeEach(async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
  const id = await db.tasks.add({ subjectId, title: "Sonata", date: "2026-12-14", plan: [], done: false, createdAt: 1 });
  task = (await db.tasks.get(id))!;
});
afterEach(() => { cleanup(); vi.restoreAllMocks(); vi.unstubAllGlobals(); });

const show = (props: Partial<Parameters<typeof ContextChips>[0]> = {}) => render(
  <I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter>
    <ContextChips task={task} showTempo={false} onRestart={() => {}} onInitialized={() => {}} {...props} />
  </MemoryRouter></I18nContext.Provider>,
);

it("renders nothing without a previous session or tempo rule", async () => {
  const { container } = show();
  await new Promise((r) => setTimeout(r, 50));
  expect(container).toBeEmptyDOMElement();
});

it("shows the last session as a chip with its tempo and opens a sheet that can restart from it", async () => {
  await db.sessions.add({ taskId: task.id, date: "2020-01-01", marks: [{ layers: [], techniques: [], bpm: 76, noteVal: "quarter", confidence: 4 }], createdAt: 1 } as never);
  const onRestart = vi.fn();
  show({ onRestart });
  const chip = await screen.findByRole("button", { name: /= 76/ });
  fireEvent.click(chip);
  fireEvent.click(await screen.findByRole("button", { name: t("logPage.restartFrom") }));
  expect(onRestart).toHaveBeenCalledOnce();
});
