import { Text } from "@/ui/elements";
import { afterEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { I18nContext, translate } from "@/lib/i18n";
import { EditSection } from "./EditSection";
import { MonthPreview } from "./MonthPreview";
import { NumberStepper } from "./NumberStepper";
import { WeekdayPicker } from "./WeekdayPicker";

const t = (key: string, vars?: Record<string, string | number>) => translate("it", key, vars);
const show = (node: React.ReactNode) => render(<I18nContext.Provider value={{ lang: "it", setLang: () => {}, t }}>{node}</I18nContext.Provider>);
afterEach(cleanup);

it("toggles the weekday asked for, Monday first", () => {
  const onToggle = vi.fn();
  show(<WeekdayPicker label="Giorni" days={[1]} onToggle={onToggle} />);
  const buttons = screen.getAllByRole("button");
  expect(buttons[0]).toHaveAttribute("aria-pressed", "true");
  fireEvent.click(buttons[6]);
  expect(onToggle).toHaveBeenCalledWith(0, true);
});

it("stops the stepper at its bounds", () => {
  const onChange = vi.fn();
  show(<NumberStepper value={1} min={1} max={2} label="n" lessLabel="meno" moreLabel="più" onChange={onChange} />);
  expect(screen.getByRole("button", { name: "meno" })).toBeDisabled();
  fireEvent.click(screen.getByRole("button", { name: "più" }));
  expect(onChange).toHaveBeenCalledWith(2);
});

it("marks the given days of the anchor's month and pages to the next", () => {
  show(<MonthPreview dates={new Set(["2026-12-14", "2027-01-04"])} anchor="2026-12-01" />);
  expect(screen.getByLabelText(/14 dicembre/)).toBeInTheDocument();
  expect(screen.queryByLabelText(/4 gennaio/)).toBeNull();
  fireEvent.click(screen.getByRole("button", { name: t("schedule.nextMonth") }));
  expect(screen.getByLabelText(/4 gennaio/)).toBeInTheDocument();
});

it("shows the summary and a pencil, and opens its sheet", () => {
  show(<EditSection label="Quando" summary="lun, gio" hint="manca"><Text>contenuto</Text></EditSection>);
  expect(screen.queryByText("contenuto")).toBeNull();
  fireEvent.click(screen.getByRole("button", { name: /Quando/ }));
  expect(screen.getByText("contenuto")).toBeInTheDocument();
});
