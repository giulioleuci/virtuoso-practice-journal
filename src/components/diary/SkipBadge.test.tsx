import { afterEach, expect, it } from "vitest";
import { cleanup, render, screen } from "@testing-library/react";
import { I18nContext, translate } from "@/lib/i18n";
import { SkipBadge } from "./SkipBadge";
import type { SkipAlert } from "@/domain/logic/skipAlert";

afterEach(cleanup);
const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
const show = (alert: SkipAlert) => render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><SkipBadge alert={alert} /></I18nContext.Provider>);

it("shows one phrase for the task's own skips when the subtasks left out are planned today", () => {
  show({ count: 3, partial: 3, unplanned: false });
  expect(screen.getByText(t("diary.skipPartial", { count: 3 }))).toBeInTheDocument();
});
it("says so, quietly, when every subtask left out is no longer planned today", () => {
  const { container } = show({ count: 3, partial: 3, unplanned: true });
  expect(screen.getByText(t("diary.skipOff", { count: 3 }))).toBeInTheDocument();
  expect(container.querySelector("[data-skip-level]")).toBeNull();
});
it("falls back to the look-back count for subtasks not planned today", () => {
  show({ count: 0, partial: 0, recent: { count: 2, partial: 0 }, days: 7, unplanned: true });
  expect(screen.getByText(t("diary.skipOffRecent", { count: 2 }))).toBeInTheDocument();
});
