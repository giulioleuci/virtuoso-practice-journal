/* eslint-disable no-restricted-imports -- Uses real queries for the modal's context. */
import "fake-indexeddb/auto";
import { afterEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import { PracticeMode } from "./PracticeMode";
import { addDays, dayKey, today } from "@/lib/date";
import type { Task } from "@/domain/entities/task";

afterEach(() => { cleanup(); vi.unstubAllGlobals(); localStorage.clear(); });
// The full text needs a wide screen; phones carry it on the section's chip.
const width = window.innerWidth;
afterEach(() => { window.innerWidth = width; });
it("flags a subtask left out of the last practiced occurrence of the series", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  window.innerWidth = 1024;
  await db.delete(); await db.open();
  await db.library.add({ id: 1, title: "Sonata", subjectId: 1, kind: "piece", createdAt: 1 });
  await db.segments.bulkAdd([1, 2].map(id => ({ id, itemId: 1, label: `Section ${id}`, position: id, layers: [], createdAt: 1 })));
  const yesterday = dayKey(addDays(new Date(), -1));
  const plan = [1, 2].map(segmentId => ({ segmentId, layers: [], techniques: [] }));
  const base = { title: "Sonata drill", subjectId: 1, itemId: 1, plan, done: false, createdAt: 1 };
  await db.tasks.add({ ...base, id: 1, date: yesterday, recurrence: { kind: "interval", startDate: yesterday, everyDays: 1 } } as Task);
  const task: Task = { ...base, id: 2, date: today(), recurrenceTaskId: 1 };
  await db.tasks.add(task);
  await db.sessions.add({ taskId: 1, itemId: 1, date: yesterday, marks: [{ segmentId: 1, layers: [], techniques: [] }], createdAt: 1 } as never);
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={task} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  // Section 1 is current and was studied; section 2 carries the cue on its chip.
  expect(await screen.findByRole("img", { name: t("diary.skipSection", { count: 1, label: "Section 2" }) }, { timeout: 8000 })).toBeInTheDocument();
  expect(screen.queryByText(t("diary.skipSection", { count: 1, label: "Section 2" }))).not.toBeInTheDocument();
  // On the left-out subtask itself the full text shows.
  fireEvent.click(screen.getByRole("button", { name: /Section 2/ }));
  expect(await screen.findByText(t("diary.skipSection", { count: 1, label: "Section 2" }))).toBeInTheDocument();
});
