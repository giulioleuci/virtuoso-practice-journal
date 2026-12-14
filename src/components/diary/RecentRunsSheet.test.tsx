/* eslint-disable no-restricted-imports -- Uses real queries to check what the user sees. */
import "fake-indexeddb/auto";
import { MemoryRouter } from "react-router-dom";
import { afterEach, expect, it, vi } from "vitest";
import { cleanup, render, screen } from "@testing-library/react";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import { RecentRunsSheet } from "./RecentRunsSheet";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

const mark = (segmentId: number, bpm: number, extra = {}) => ({ segmentId, bpm, noteVal: "quarter" as const, confidence: 4, layers: [], techniques: [], ...extra });

async function show(entry: { segmentId?: number; with?: number[] }) {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  await db.sessions.bulkAdd([
    { itemId: 1, date: "2026-10-01", createdAt: 1, tempoSegmentIds: [5], marks: [mark(5, 50)] },
    { itemId: 1, date: "2026-10-02", createdAt: 2, tempoSegmentIds: [5], marks: [mark(5, 60, { methods: ["Dotted"], assisted: true })] },
    { itemId: 1, date: "2026-10-03", createdAt: 3, tempoSegmentIds: [5, 6], marks: [mark(5, 70), mark(6, 72)] },
    { itemId: 1, date: "2026-10-04", createdAt: 4, tempoSegmentIds: [5, 6], marks: [mark(5, 80, { with: [6] })] },
  ] as never);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter><RecentRunsSheet open onOpenChange={() => {}} entry={entry} itemId={1} /></MemoryRouter></I18nContext.Provider>);
  await screen.findByText(t("methods.lastRuns"));
}

it("lists the last three sessions of a section, newest first, flagging results played with methods", async () => {
  await show({ segmentId: 5 });
  expect(await screen.findAllByText(/♩ = (80|70|60)|= (80|70|60)/)).toHaveLength(3);
  expect(screen.queryByText(/= 50/)).not.toBeInTheDocument();
  expect(screen.getByText(t("methods.assisted"))).toBeInTheDocument();
  expect(screen.getByText(t("methods.used", { names: "Dotted" }))).toBeInTheDocument();
});

it("shows the sections of a merged subtask one by one where they were studied apart", async () => {
  await show({ segmentId: 5, with: [6] });
  expect(await screen.findAllByText(/= 72|= 80/)).toHaveLength(2);
});
