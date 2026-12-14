/* eslint-disable no-restricted-imports -- Integration test exercises the real local persistence. */
import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import NewTaskPage from "./NewTaskPage";
import EditTaskPage from "./EditTaskPage";

const t = (key: string, vars?: Record<string, string | number>) => translate("it", key, vars);
let subjectId: number, itemId: number, segmentIds: number[];
beforeEach(async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();

  subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
  itemId = await db.library.add({ subjectId, kind: "piece", title: "Ballata", createdAt: 1 });
  segmentIds = [await db.segments.add({ itemId, label: "A", position: 0, layers: [], createdAt: 1 }), await db.segments.add({ itemId, label: "B", position: 1, layers: [], createdAt: 1 })];
});
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

const show = (path: string, state?: unknown) => render(<I18nContext.Provider value={{ lang: "it", setLang: () => {}, t }}>
  <MemoryRouter initialEntries={[{ pathname: path, state }]}><Routes>
    <Route path="/tasks/new" element={<NewTaskPage />} /><Route path="/tasks/edit/:id" element={<EditTaskPage />} />
  </Routes></MemoryRouter></I18nContext.Provider>);

it("names every field, stays calm until submit, then points at what is missing", async () => {
  show("/tasks/new");
  expect(await screen.findByRole("combobox", { name: t("common.subject") })).toBeInTheDocument();
  expect(screen.getByRole("textbox", { name: t("common.title") })).toBeInTheDocument();
  expect(screen.getByRole("textbox", { name: t("tasks.executionNotes") })).toBeInTheDocument();
  expect(document.getElementById("task-errors")).toBeNull();
  const add = screen.getByRole("button", { name: t("tasks.addTask") });
  expect(add).toBeEnabled();
  fireEvent.click(add);
  const subject = screen.getByRole("combobox", { name: t("common.subject") });
  await waitFor(() => expect(subject).toHaveFocus());
  expect(subject).toHaveAttribute("aria-invalid", "true");
  expect(subject).toHaveAttribute("aria-describedby", "task-errors");
  expect(document.getElementById("task-errors")).toHaveTextContent(t("errors.pickSubject"));
  expect(await db.tasks.count()).toBe(0);
});

it("titles a multi-section task in the app language", async () => {
  show("/tasks/new", { prefill: { itemSubjectId: subjectId, itemId, segmentIds } });
  await waitFor(() => expect(screen.getByRole("textbox", { name: t("common.title") })).toHaveValue(`Ballata — ${t("library.segments", { count: 2 })}`));
});

it("plans theory work with the subject's custom aspects", async () => {
  await db.subjects.update(subjectId, { type: "theory", layers: ["Contesto storico", "Ascolto"] });
  await db.library.update(itemId, { kind: "theory" });
  show("/tasks/new", { prefill: { itemSubjectId: subjectId, itemId } });
  await screen.findByRole("button", { name: t("common.removeItem", { label: "Contesto storico" }) });
  expect(screen.queryByText("library.mastery.Contesto storico")).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: t("common.removeItem", { label: "Ascolto" }) }));
  fireEvent.click(screen.getByRole("button", { name: t("tasks.addTask") }));
  await waitFor(async () => expect((await db.tasks.toArray())[0]?.plan[0].layers).toEqual(["Contesto storico"]));
});

it("labels the edit form the same way", async () => {
  const id = await db.tasks.add({ subjectId, title: "Scale", date: "2026-10-20", plan: [], done: false, createdAt: 1 });
  show(`/tasks/edit/${id}`);
  expect(await screen.findByRole("textbox", { name: t("common.title") })).toHaveValue("Scale");
  expect(screen.getByRole("combobox", { name: t("common.subject") })).toBeInTheDocument();
});

it("schedules a one-off task on the day picked in the form", async () => {
  show("/tasks/new", { prefill: { itemSubjectId: subjectId, itemId } });
  await waitFor(() => expect(screen.getByRole("textbox", { name: t("common.title") })).toHaveValue("Ballata"));
  fireEvent.change(screen.getByLabelText(t("common.date")), { target: { value: "2026-11-03" } });
  fireEvent.click(screen.getByRole("button", { name: t("tasks.addTask") }));
  await waitFor(async () => expect((await db.tasks.toArray())[0]?.date).toBe("2026-11-03"));
});

it("keeps a title the musician typed when the sections change", async () => {
  show("/tasks/new", { prefill: { itemSubjectId: subjectId, itemId, segmentIds } });
  const title = screen.getByRole("textbox", { name: t("common.title") });
  await waitFor(() => expect(title).toHaveValue(`Ballata — ${t("library.segments", { count: 2 })}`));
  fireEvent.change(title, { target: { value: "Solo la ripresa" } });
  fireEvent.click(await screen.findByRole("button", { name: t("common.removeItem", { label: "B" }) }));
  await new Promise((r) => setTimeout(r, 50));
  expect(title).toHaveValue("Solo la ripresa");
});

it("names the repeat row and every weekday, with their state", async () => {
  show("/tasks/new");
  fireEvent.click(await screen.findByRole("button", { name: new RegExp(`^${t("recurrence.repeat")}`) }));
  fireEvent.click(screen.getByRole("radio", { name: t("recurrence.specificDays") }));
  const monday = screen.getByRole("button", { name: /lunedì/i });
  expect(monday).toHaveAttribute("aria-pressed");
  expect(monday).toHaveClass("min-h-12");
});

it("shows legacy series sections in piece order and saves a custom order for every occurrence", async () => {
  const plan = [...segmentIds].reverse().map(segmentId => ({ segmentId, layers: [], techniques: [] }));
  const task = { subjectId, itemId, linkType: "item" as const, title: "Ballata", date: "2026-10-20", plan, done: false, createdAt: 1 };
  const root = await db.tasks.add({ ...task, recurrence: { kind: "interval", everyXDays: 1, startDate: task.date } });
  const child = await db.tasks.add({ ...task, date: "2026-10-21", recurrenceTaskId: root });
  show(`/tasks/edit/${child}`);
  await openPlan();
  const order = await screen.findByRole("combobox", { name: t("tasks.subtaskOrder") });
  await screen.findByRole("heading", { name: "A", level: 3 });
  const headings = () => screen.getAllByRole("heading", { level: 3 }).map(h => h.textContent);
  expect(order).toHaveValue("library");
  expect(headings()).toEqual(["A", "B"]);

  fireEvent.change(order, { target: { value: "custom" } });
  expect(headings()).toEqual(["B", "A"]);
  fireEvent.click(screen.getByRole("button", { name: `${t("segments.moveDown")}: B` }));
  expect(headings()).toEqual(["A", "B"]);
  done();
  fireEvent.click(screen.getByRole("button", { name: t("common.save") }));
  await waitFor(async () => expect((await db.tasks.toArray()).map(task => ({
    order: task.subtaskOrder, sections: task.plan.map(entry => entry.segmentId), customized: task.customized,
  }))).toEqual([
    { order: "custom", sections: segmentIds, customized: undefined },
    { order: "custom", sections: segmentIds, customized: undefined },
  ]));
});

const seriesDays = async () => {
  const plan = segmentIds.map(segmentId => ({ segmentId, layers: [], techniques: [] }));
  const task = { subjectId, itemId, linkType: "item" as const, title: "Ballata", date: "2999-10-20", plan, done: false, createdAt: 1 };
  const root = await db.tasks.add({ ...task, recurrence: { kind: "interval", everyXDays: 1, startDate: task.date } });
  const before = await db.tasks.add({ ...task, date: "2999-10-21", recurrenceTaskId: root });
  const child = await db.tasks.add({ ...task, date: "2999-10-22", recurrenceTaskId: root });
  const later = await db.tasks.add({ ...task, date: "2999-10-23", recurrenceTaskId: root });
  return { before, child, later };
};
const openPlan = async () => fireEvent.click(await screen.findByRole("button", { name: new RegExp(`^${t("practice.segmentsLabel")}`) }));
const done = () => fireEvent.click(screen.getByRole("button", { name: t("schedule.done") }));
const rename = (title: string) => fireEvent.change(screen.getByRole("textbox", { name: t("common.title") }), { target: { value: title } });
const scopeRow = () => screen.findByRole("button", { name: new RegExp(`^${t("scope.label")}`) });
const chooseScope = async (mode: string) => {
  fireEvent.click(await scopeRow());
  fireEvent.click(screen.getByRole("radio", { name: t(`scope.${mode}`) }));
  fireEvent.click(screen.getByRole("button", { name: t("schedule.done") }));
};

it("a series day edit reaches the following days by default and leaves the past alone", async () => {
  const { before, child, later } = await seriesDays();
  show(`/tasks/edit/${child}`);
  expect(await screen.findByRole("button", { name: new RegExp(`^${t("scope.label")}.*${t("scope.next")}`) })).toBeInTheDocument();
  await openPlan();
  fireEvent.click(await screen.findByRole("button", { name: t("tasks.joinNextLabel", { a: "A", b: "B" }) }));
  done();
  rename("Ballata 2");
  fireEvent.click(screen.getByRole("button", { name: t("common.save") }));
  const joined = [{ segmentId: segmentIds[0], with: [segmentIds[1]], layers: [], techniques: [] }];
  await waitFor(async () => expect((await db.tasks.get(later))?.plan).toEqual(joined));
  expect((await db.tasks.get(later))?.title).toBe("Ballata 2");
  expect((await db.tasks.get(before))?.title).toBe("Ballata");
  expect((await db.tasks.get(child))?.title).toBe("Ballata 2");
  expect((await db.tasks.get(child))?.customized).toBeUndefined();
});

it("removing every section of a series day proposes the whole piece for the following days too", async () => {
  const { child, later } = await seriesDays();
  show(`/tasks/edit/${child}`);
  fireEvent.click(await screen.findByRole("button", { name: new RegExp(`^${t("link.linkTo")}`) }));
  for (const label of ["A", "B"]) fireEvent.click(await screen.findByRole("button", { name: t("common.removeItem", { label }) }));
  done();
  fireEvent.click(screen.getByRole("button", { name: t("common.save") }));
  await waitFor(async () => expect((await db.tasks.get(later))?.plan.map(entry => entry.segmentId)).toEqual([undefined]));
  expect((await db.tasks.get(child))?.customized).toBeUndefined();
});

it("the current day only keeps the other days as they are", async () => {
  const { child, later } = await seriesDays();
  show(`/tasks/edit/${child}`);
  await screen.findByRole("textbox", { name: t("common.title") });
  rename("Solo oggi");
  await chooseScope("only");
  fireEvent.click(screen.getByRole("button", { name: t("common.save") }));
  await waitFor(async () => expect((await db.tasks.get(child))?.title).toBe("Solo oggi"));
  expect((await db.tasks.get(later))?.title).toBe("Ballata");
  expect((await db.tasks.get(child))?.customized).toBe(true);
});

it("a custom range stops at its last day", async () => {
  const { child, later } = await seriesDays();
  const second = await db.tasks.add({ ...(await db.tasks.get(later))!, id: undefined, date: "2999-10-24" });
  show(`/tasks/edit/${child}`);
  await screen.findByRole("textbox", { name: t("common.title") });
  rename("Fino al 23");
  fireEvent.click(await scopeRow());
  fireEvent.click(screen.getByRole("radio", { name: t("scope.custom") }));
  fireEvent.change(screen.getByLabelText(t("scope.from")), { target: { value: "2999-10-23" } });
  fireEvent.change(screen.getByLabelText(t("scope.to")), { target: { value: "2999-10-23" } });
  fireEvent.click(screen.getByRole("button", { name: t("schedule.done") }));
  fireEvent.click(screen.getByRole("button", { name: t("common.save") }));
  await waitFor(async () => expect((await db.tasks.get(later))?.title).toBe("Fino al 23"));
  expect((await db.tasks.get(second))?.title).toBe("Ballata");
  expect((await db.tasks.get(child))?.customized).toBe(true);
});

it("saves progression only on the recurrence root and blocks an invalid numeric draft", async () => {
  show("/tasks/new",{ prefill: { itemSubjectId: subjectId,itemId } });
  await waitFor(() => expect(screen.getByRole("textbox",{ name:t("common.title") })).toHaveValue("Ballata"));
  fireEvent.click(screen.getByRole("button",{ name:new RegExp(`^${t("recurrence.repeat")}`) }));
  fireEvent.click(screen.getByRole("radio",{ name:t("quick.repeat.daily") }));
  fireEvent.click(screen.getByRole("button",{ name:t("schedule.done") }));
  fireEvent.click(screen.getByRole("button",{ name:new RegExp(`^${t("schedule.advanced")}`) }));
  fireEvent.click(screen.getByRole("switch",{ name:t("tempo.title") }));
  fireEvent.change(screen.getByLabelText(t("tempo.window")),{ target:{ value:"1" } });
  expect(screen.getByRole("button",{ name:t("tasks.addTask"),hidden:true })).toBeDisabled();
  fireEvent.change(screen.getByLabelText(t("tempo.window")),{ target:{ value:"" } });
  fireEvent.click(screen.getByRole("button",{ name:t("schedule.done") }));
  fireEvent.click(screen.getByRole("button",{ name:t("tasks.addTask") }));
  await waitFor(async () => expect(await db.tasks.count()).toBeGreaterThan(1));
  const tasks=await db.tasks.toArray(),root=tasks.find(task=>task.recurrence)!;
  expect(root.tempoRule).toMatchObject({ enabled:true,successes:3,minConfidence:4 });
  expect(root.tempoRule?.window).toBeUndefined();
  expect(tasks.filter(task=>task.recurrenceTaskId).every(task=>task.tempoRule===undefined && task.tempoRuleRevision===undefined)).toBe(true);
});
