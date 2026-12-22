/* eslint-disable no-restricted-imports -- Integration test exercises the real local persistence. */
import { resetPianoPage } from "@/test/journalFixture";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import History from "./History";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
beforeEach(async () => {
  const subjectId = await resetPianoPage();
  for (let i = 0; i < 8; i++) await db.sessions.add({ subjectId, date: "2026-10-19", marks: [{ confidence: 3, layers: [], techniques: [] }], snapshot: { taskTitle: `Take ${i + 1}`, subjectName: "Piano" }, createdAt: i + 1 } as never);
});
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

it("lists every session of a group as a link, expanding past the first six", async () => {
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter><History /></MemoryRouter></I18nContext.Provider>);
  fireEvent.click(await screen.findByRole("button", { name: /8 sessions/ }));
  const region = screen.getByRole("region");
  expect(within(region).getAllByRole("link")).toHaveLength(6);
  fireEvent.click(within(region).getByRole("button", { name: t("history.more", { count: 2 }) }));
  const links = within(region).getAllByRole("link");
  expect(links).toHaveLength(8);
  expect(links[0].getAttribute("href")).toMatch(/^\/sessions\/\d+$/);
});

it("counts a session under every section it marks and keeps a deleted material's name", async () => {
  await db.sessions.clear();
  const subjectId = (await db.subjects.toArray())[0].id!;
  const itemId = await db.library.add({ subjectId, kind: "piece", title: "Ballade", createdAt: 1, deletedAt: 9 } as never);
  await db.sessions.add({ subjectId, itemId, date: "2026-10-19", marks: [{ segmentId: 1, layers: [], techniques: [] }, { segmentId: 2, layers: [], techniques: [] }], snapshot: { taskTitle: "Ballade", subjectName: "Piano", itemTitle: "Ballade", segments: [{ id: "1", label: "Intro" }, { id: "2", label: "Coda" }] }, createdAt: 1 } as never);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter><History /></MemoryRouter></I18nContext.Provider>);
  fireEvent.mouseDown(await screen.findByRole("tab", { name: t("history.groupSegment") }), { button: 0 });
  expect(await screen.findByRole("button", { name: /Intro/ })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: /Coda/ })).toBeInTheDocument();
  fireEvent.mouseDown(screen.getByRole("tab", { name: t("history.groupItem") }), { button: 0 });
  expect(await screen.findByRole("button", { name: /Ballade/ })).toBeInTheDocument();
});

it("reads one page of days at a time and keeps the count of the whole history", async () => {
  await db.sessions.clear();
  const subjectId = (await db.subjects.toArray())[0].id!;
  for (let day = 1; day <= 20; day++) await db.sessions.add({ subjectId, date: `2026-10-${String(day).padStart(2, "0")}`, marks: [], snapshot: { taskTitle: `Day ${day}`, subjectName: "Piano" }, createdAt: day } as never);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter initialEntries={["/history"]}><History /></MemoryRouter></I18nContext.Provider>);
  expect(await screen.findAllByRole("button", { name: /1 session/ })).toHaveLength(15);
  fireEvent.click(screen.getByRole("button", { name: t("pager.next") }));
  await vi.waitFor(() => expect(screen.getAllByRole("button", { name: /1 session/ })).toHaveLength(5));
});

it("shows no session when the chosen days hold none", async () => {
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter initialEntries={["/history?from=2020-01-01&to=2020-01-02"]}><History /></MemoryRouter></I18nContext.Provider>);
  expect(await screen.findByText(t("history.noSessionsMatch"))).toBeInTheDocument();
  expect(screen.queryByRole("button", { name: /sessions/ })).not.toBeInTheDocument();
});
