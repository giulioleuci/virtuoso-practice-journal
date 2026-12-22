import "fake-indexeddb/auto";
import { afterEach, beforeAll, beforeEach, expect, it, vi } from "vitest";
import { act, cleanup, render, screen, waitFor } from "@testing-library/react";
import fixture from "../../docs/readme-screenshots/fixture.json";
import { shiftBackup } from "../../docs/readme-screenshots/load.mjs";
import { db } from "@/infrastructure/dexie/db";
import { applicationCommands } from "@/lib/applicationCommands";
import { dayKey } from "@/lib/date";
import { MemoryRouter } from "@/ui/router";
import Index from "@/pages/Index";

const DAY = 86_400_000;
/** The README's fictitious journal, moved to today: every screen draws it without a loose word, a missing component or an error. */
beforeAll(async () => {
  const today = Date.parse(dayKey(new Date()));
  const backup = shiftBackup(fixture, Math.round((today - Date.parse(dayKey(new Date(fixture.exportedAt)))) / DAY));
  await applicationCommands.backups.import.importContent(JSON.stringify(backup));
});
const errors = vi.fn();
beforeEach(() => { errors.mockClear(); vi.spyOn(console, "error").mockImplementation((...args) => { errors(args.map(String).join(" ").slice(0, 400)); }); });
afterEach(() => { cleanup(); vi.restoreAllMocks(); window.innerWidth = 390; });

const first = async (table: string) => (await db.table(table).toCollection().primaryKeys())[0];
const ROUTES: [string, () => Promise<string> | string][] = [
  ["today", () => "/"], ["practice mode", async () => `/?practice=${await first("tasks")}`], ["library", () => "/library"], ["collections", () => "/library/collections"], ["repertoire", () => "/library/repertoire"],
  ["performances", () => "/library/repertoire?tab=performances"],
  ["item", async () => `/library/item/${await first("library")}`], ["item analysis", async () => `/library/item/${await first("library")}?tab=analysis`],
  ["section", async () => { const [segment] = await db.segments.toArray(); return `/library/item/${segment.itemId}/segment/${segment.id}`; }],
  ["collection", async () => `/library/collections/${await first("collections")}`], ["performance", async () => `/library/events/${await first("performances")}`],
  ["lessons", () => "/lessons"], ["live lesson", async () => `/lessons/live?lesson=${await first("lessons")}`], ["homework", () => "/lessons/assignments"],
  ["metronome", () => "/metronome"], ["rhythms", () => "/rhythms"], ["history", () => "/history"], ["progress", () => "/analytics"],
  ["free session", () => "/log"], ["task session", async () => `/log?task=${await first("tasks")}`], ["session", async () => `/sessions/${await first("sessions")}`],
  ["plan", () => "/tasks"], ["routines", () => "/tasks?tab=routines"], ["new task", () => "/tasks/new"], ["bulk tasks", () => "/tasks/bulk"], ["edit task", async () => `/tasks/edit/${await first("tasks")}`],
  ["new routine", () => "/tasks/routines/new"], ["edit routine", async () => `/tasks/routines/edit/${await first("studyRoutines")}`],
  ["weekly summary", () => "/print/weekly"], ["settings", () => "/profile"], ["study setup", () => "/study-setup"], ["subject", async () => `/study-setup/${await first("subjects")}`],
];

it.each(ROUTES.flatMap(([name, path]) => [[name, 390, path], [name, 1200, path]] as const))("draws %s at %ipx", async (_, width, path) => {
  window.innerWidth = width;
  render(<MemoryRouter initialEntries={[await path()]}><Index /></MemoryRouter>);
  const main = await screen.findByRole("main", {}, { timeout: 5000 });
  await waitFor(() => expect(main.textContent!.trim().length).toBeGreaterThan(20), { timeout: 5000 });
  await act(async () => { await new Promise((done) => setTimeout(done, 50)); });
  expect(errors.mock.calls).toEqual([]);
  expect(main.querySelector("[role=alert]")).toBeNull();
});
