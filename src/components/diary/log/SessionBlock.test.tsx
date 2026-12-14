import "fake-indexeddb/auto";
import { useState } from "react";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { I18nContext, translate } from "@/lib/i18n";
import type { SessionDraft } from "@/lib/sessionDrafts";
import { SessionBlock } from "./SessionBlock";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
beforeEach(() => vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} }));
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

function Harness({ initial }: { initial?: Partial<SessionDraft> }) {
  const [draft, setDraft] = useState({ marks: [], notes: "", clips: [], needHelp: false, helpText: "", ...initial } as SessionDraft);
  return <I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><SessionBlock draft={draft} update={(p) => setDraft((d) => ({ ...d, ...p }))} /></I18nContext.Provider>;
}
const row = (label: string) => screen.getByRole("button", { name: new RegExp(`^${label.replace(/[()]/g, "\\$&")}`) });

it("summarises the duration in minutes", () => {
  render(<Harness initial={{ durationMs: 45 * 60000 }} />);
  expect(row(t("session.duration"))).toHaveTextContent("45");
});

it("notes typed in the sheet show up in the row", () => {
  render(<Harness />);
  expect(row(t("session.notes"))).toHaveTextContent("—");
  fireEvent.click(row(t("session.notes")));
  fireEvent.change(screen.getByRole("textbox", { name: t("session.notes") }), { target: { value: "Left hand late" } });
  fireEvent.click(screen.getByRole("button", { name: t("schedule.done") }));
  expect(row(t("session.notes"))).toHaveTextContent("Left hand late");
});

it("asking the teacher shows its question field in the sheet", () => {
  render(<Harness />);
  fireEvent.click(row(t("session.needHelp")));
  expect(screen.queryByRole("textbox", { name: t("help.questionPlaceholder") })).toBeNull();
  fireEvent.click(screen.getByRole("switch", { name: t("session.needHelp") }));
  expect(screen.getByRole("textbox", { name: t("help.questionPlaceholder") })).toBeInTheDocument();
});
