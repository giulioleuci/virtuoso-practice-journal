import { afterEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, within } from "@testing-library/react";
import { MemoryRouter, Route, Routes, useNavigate } from "@/ui/router";
import { Button } from "@/components/ui/button";
import { colors } from "@/ui/theme";
import AppShell from "@/components/AppShell";
import { I18nContext, translate } from "@/lib/i18n";
import type { Profile } from "@/domain/entities/profile";
import { readLiveLesson, setLiveLesson } from "@/lib/liveLesson";

const state = vi.hoisted(() => ({ assignments: [] as { taskIds: number[]; ignored?: boolean }[], lessons: [] as { id: number }[] | undefined, recurrences: [{ id: 2 }] as { id: number }[] | undefined }));
vi.mock("@/presentation/hooks/useEntities", () => ({ useAssignments: () => state.assignments, useAssignedTasks: () => [{ id: 3 }], useLesson: (id?: number) => state.lessons && (state.lessons.find((lesson) => lesson.id === id) ?? null), useRecurrences: () => state.recurrences }));
vi.mock("@/hooks/useAlertSchedule", () => ({ useAlertSchedule: () => {} }));
vi.mock("@/hooks/useAndroidBackButton", () => ({ useAndroidBackButton: () => {} }));
vi.mock("@/hooks/useKeyboardInset", () => ({ useKeyboardInset: () => 0 }));

afterEach(() => { cleanup(); state.assignments = []; state.lessons = []; state.recurrences = [{ id: 2 }]; localStorage.clear(); window.innerWidth = 390; });
const t = (key: string, vars?: Record<string, string | number>) => translate("it", key, vars);

function show(path = "/") {
  render(
    <MemoryRouter initialEntries={[path]}>
      <I18nContext.Provider value={{ lang: "it", setLang: () => {}, t }}>
        <AppShell profile={{ name: "Giulio" } as Profile} />
      </I18nContext.Provider>
    </MemoryRouter>,
  );
  return within(navigation());
}
/** Found by its name: `getByRole` gives a hidden element no name. */
const navigation = () => screen.getByLabelText(t("nav.main"));
const on = { color: colors.primary };
/** Draws the sidebar instead of the bottom navigation. */
const wide = () => { window.innerWidth = 1200; };

it("shows five bottom navigation items with Today in the middle", () => {
  const nav = show();
  expect(nav.getAllByRole("link").map(link => link.textContent)).toEqual(["Piano", "Lezioni", "Oggi", "Libreria"]);
  expect(nav.getAllByRole("link").map(link => link.getAttribute("href"))).toEqual(["/tasks", "/lessons", "/", "/library"]);
  expect(nav.getByRole("link", { name: "Oggi" })).toHaveAttribute("aria-current", "page");
  expect(nav.getByRole("button", { name: "Altro" })).toBeInTheDocument();
  expect(nav.queryByRole("link", { name: "Progressi" })).not.toBeInTheDocument();
  fireEvent.click(nav.getByRole("button", { name: "Altro" }));
  const menu = within(screen.getByRole("dialog"));
  expect(menu.getAllByRole("link").map(link => link.getAttribute("href"))).toEqual(["/analytics", "/study-setup", "/print/weekly", "/profile"]);
  fireEvent.click(menu.getByRole("link", { name: "Progressi" }));
  expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  expect(within(nav.getByRole("button", { name: "Altro" })).getByText("Altro")).toHaveStyle(on);
});

it.each(["/analytics", "/history"])("highlights More and Progress for %s", path => {
  const nav = show(path);
  const more = nav.getByRole("button", { name: "Altro" });
  expect(within(more).getByText("Altro")).toHaveStyle(on);
  fireEvent.click(more);
  expect(within(screen.getByRole("dialog")).getByRole("link", { name: "Progressi" })).toHaveAttribute("aria-current", "page");
});

it("hides the bottom navigation while scrolling down, also from screen readers", () => {
  show();
  const nav = screen.getByRole("navigation", { name: t("nav.main") });
  const page = screen.getByRole("main").closest("[data-scroll]")!;
  const scrollTo = (scrollTop: number) => fireEvent.scroll(page, { target: { scrollTop } });
  scrollTo(400);
  expect(nav).toHaveAttribute("aria-hidden", "true");
  scrollTo(300);
  expect(nav).toHaveAttribute("aria-hidden", "false");
});

it("shows pending homework on the phone Lessons tab and names the count", () => {
  state.assignments = [{ taskIds: [] }, { taskIds: [] }, { taskIds: [3] }];
  const nav = show();
  const label = translate("it", "diary.homework_plural").replace("{{count}}", "2");
  expect(nav.getByRole("link", { name: new RegExp(label) })).toHaveAttribute("href", "/lessons");
  cleanup();
  wide();
  expect(show().getByRole("link", { name: new RegExp(label) })).toHaveAttribute("href", "/lessons");
});

it("keeps Today active while logging a session", () => {
  const nav = show("/log");
  expect(nav.getByText("Oggi").closest("a, button")).toHaveAttribute("aria-current", "page");
});

it("marks the current secondary destination in the sidebar", () => {
  wide();
  show("/print/weekly");
  const sidebar = within(screen.getByRole("navigation", { name: t("nav.main") }).parentElement!);
  expect(sidebar.getByRole("link", { name: t("nav.weeklySummary") })).toHaveAttribute("aria-current", "page");
  expect(sidebar.getAllByRole("link", { name: /Giulio|Impostazioni/ })).toHaveLength(1);
});

it("keeps the bottom navigation out of the way while logging, so the save bar stays put", () => {
  show("/log");
  expect(navigation()).toHaveAttribute("aria-hidden", "true");
});

it("offers the way back to the lesson in progress on every page but the lesson itself", () => {
  const live = "/lessons/live?recurrence=2&date=2026-10-21";
  setLiveLesson(live);
  show("/print/weekly");
  expect(screen.getByRole("link", { name: t("lessonLive.backToLesson") })).toHaveAttribute("href", live);
  cleanup();
  wide();
  show("/print/weekly");
  expect(screen.getByRole("link", { name: t("lessonLive.backToLesson") })).toHaveAttribute("href", live);
  cleanup();
  show(live);
  expect(screen.queryByRole("link", { name: t("lessonLive.backToLesson") })).not.toBeInTheDocument();
});

it("keeps the lesson in progress while teachers and lessons are still loading", () => {
  state.lessons = undefined;
  state.recurrences = undefined;
  setLiveLesson("/lessons/live?lesson=5");
  show("/print/weekly");
  expect(readLiveLesson()).toBe("/lessons/live?lesson=5");
});

it.each(["/lessons/live?lesson=5", "/lessons/live?recurrence=9&date=2026-10-21"])("drops %s once it no longer exists", live => {
  setLiveLesson(live);
  show("/print/weekly");
  expect(readLiveLesson()).toBeUndefined();
  expect(screen.queryByRole("link", { name: t("lessonLive.backToLesson") })).not.toBeInTheDocument();
});

it("opens a new screen at its top and returns to where the last one was left", async () => {
  const Go = () => { const navigate = useNavigate(); return <><Button onPress={() => navigate("/history")}>forward</Button><Button onPress={() => navigate(-1)}>back</Button></>; };
  render(
    <MemoryRouter initialEntries={["/library"]}>
      <I18nContext.Provider value={{ lang: "it", setLang: () => {}, t }}>
        <Go /><Routes><Route path="*" element={<AppShell profile={{ name: "Clara" } as Profile} />} /></Routes>
      </I18nContext.Provider>
    </MemoryRouter>,
  );
  const page = screen.getByRole("main").closest("[data-scroll]")!;
  fireEvent.scroll(page, { target: { scrollTop: 420 } });
  fireEvent.click(screen.getByText("forward"));
  expect(page.scrollTop).toBe(0);
  fireEvent.scroll(page);
  fireEvent.click(screen.getByText("back"));
  expect(page.scrollTop).toBe(420);
});
