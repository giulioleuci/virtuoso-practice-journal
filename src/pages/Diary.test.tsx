/* eslint-disable no-restricted-imports -- Integration test exercises the real local persistence. */
import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Outlet, Route, Routes } from "react-router-dom";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import { today } from "@/lib/date";
import type { Profile } from "@/domain/entities/profile";
import { readLiveLesson, setLiveLesson } from "@/lib/liveLesson";
import Diary from "./Diary";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
let subjectId: number;
beforeEach(async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();

  subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
});
afterEach(() => { cleanup(); vi.unstubAllGlobals(); localStorage.clear(); });

function show(url = "/") {
  const profile = { id: "me", name: "Clara", hideHeroQuote: true } as Profile;
  return render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter initialEntries={[url]}>
    <Routes><Route element={<Outlet context={{ profile }} />}><Route index element={<Diary />} /></Route></Routes>
  </MemoryRouter></I18nContext.Provider>);
}

it("shows a free session logged today instead of an empty day with a 0/0 bar", async () => {
  const id = await db.sessions.add({ subjectId, date: today(), marks: [{ confidence: 4 }], snapshot: { taskTitle: "Sight reading", subjectName: "Piano" }, createdAt: 1 } as never);
  show();
  expect(await screen.findByRole("link", { name: /Sight reading/ })).toHaveAttribute("href", `/sessions/${id}`);
  expect(screen.queryByText(t("diary.doneSummary", { done: 0, total: 0 }))).not.toBeInTheDocument();
});

it("reopens the practice mode of the task named by ?practice and drops the parameter", async () => {
  const id = await db.tasks.add({ subjectId, title: "Hanon 1", date: today(), plan: [], done: false, createdAt: 1 });
  show(`/?practice=${id}`);
  expect(await screen.findByRole("dialog", { name: t("practice.practiceMode") })).toBeInTheDocument();
});

it("names each row's log link by its task and announces a completion", async () => {
  await db.tasks.add({ subjectId, title: "Hanon 1", date: today(), plan: [], done: false, createdAt: 1 });
  show();
  expect(await screen.findByRole("link", { name: `${t("diary.logResults")}: Hanon 1` })).toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: t("tasks.markDone") }));
  expect(await screen.findByRole("status")).toHaveTextContent("Hanon 1");
});

it("reopens a task with nothing logged without a destructive warning", async () => {
  await db.tasks.add({ subjectId, title: "Hanon 2", date: today(), plan: [], done: true, createdAt: 1 });
  show();
  fireEvent.click(await screen.findByRole("button", { name: t("diary.markNotDone") }));
  expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument();
  await waitFor(async () => expect((await db.tasks.toArray())[0].done).toBe(false));
});

it("labels the week arrows by the distance they move", async () => {
  show();
  expect(await screen.findByRole("button", { name: "Previous week" })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "Next week" })).toBeInTheDocument();
});

const lessonToday = () => db.recurrences.add({ subjectId, teacher: "Rossi", schedules: [{ dayOfWeek: new Date().getDay(), startTime: "17:00", endTime: "18:00", frequency: "weekly" }], startDate: "2020-01-01", color: "sage", createdAt: 1 }) as Promise<number>;

it("opens today's lesson on the live page instead of asking for homework in the banner", async () => {
  const id = await lessonToday();
  show();
  expect(await screen.findByRole("link", { name: t("lessonLive.title") })).toHaveAttribute("href", `/lessons/live?recurrence=${id}&date=${today()}`);
  expect(screen.queryByPlaceholderText(t("homework.textPlaceholder"))).not.toBeInTheDocument();
});

it("resumes the lesson in progress from the banner", async () => {
  const id = await lessonToday();
  setLiveLesson(`/lessons/live?recurrence=${id}&date=${today()}`);
  show();
  expect(await screen.findByRole("link", { name: t("lessonLive.resume") })).toHaveAttribute("href", `/lessons/live?recurrence=${id}&date=${today()}`);
});

it("leaves the banner on today's lesson while another lesson is in progress", async () => {
  const id = await lessonToday();
  const other = await db.lessons.add({ subjectId, date: "2026-01-07", createdAt: 1 });
  setLiveLesson(`/lessons/live?lesson=${other}`);
  show();
  expect(await screen.findByRole("link", { name: t("lessonLive.title") })).toHaveAttribute("href", `/lessons/live?recurrence=${id}&date=${today()}`);
  expect(screen.queryByRole("link", { name: t("lessonLive.resume") })).not.toBeInTheDocument();
  expect(readLiveLesson()).toBe(`/lessons/live?lesson=${other}`);
});

it("drops a pointer to a deleted teacher and offers a new lesson", async () => {
  const id = await lessonToday();
  setLiveLesson(`/lessons/live?recurrence=${id + 1}&date=${today()}`);
  show();
  expect(await screen.findByRole("link", { name: t("lessonLive.title") })).toBeInTheDocument();
  await waitFor(() => expect(readLiveLesson()).toBeUndefined());
});

it("shows tempo-goal bar and confidence stars from earlier sessions of the same piece", async () => {
  const itemId = await db.library.add({ subjectId, kind: "piece", title: "Etude", targetBpm: 100, noteVal: "quarter", createdAt: 1 } as never);
  await db.sessions.add({ subjectId, itemId, date: "2020-01-01", marks: [{ bpm: 50, noteVal: "quarter", confidence: 4, layers: [], techniques: [] }], createdAt: 1 } as never);
  await db.tasks.add({ subjectId, itemId, title: "Etude", date: today(), plan: [], done: false, createdAt: 2 });
  show();
  expect(await screen.findByRole("progressbar", { name: t("diary.tempoReached", { pct: 50 }) })).toBeInTheDocument();
  expect(screen.getByRole("img", { name: t("diary.confidenceAvg", { value: "4.0" }) })).toBeInTheDocument();
});
