import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, expect, it, vi } from "vitest";
import { I18nProvider } from "@/lib/I18nProvider";
import { MultiChipPicker } from "./MultiChipPicker";
import { Sheet, SheetContent, SheetTitle } from "@/components/ui/sheet";

afterEach(cleanup);
const options = [{ value: "legato", label: "Legato" }, { value: "pedal", label: "Pedal" }];

it("opens its options over the library sheet and closes before it", async () => {
  render(<I18nProvider><Sheet open><SheetContent>
    <SheetTitle>Library item</SheetTitle>
    <MultiChipPicker label="Techniques" options={options} value={["legato", "pedal"]} onChange={() => {}} selectionSummary />
  </SheetContent></Sheet></I18nProvider>);
  fireEvent.click(screen.getByRole("button", { name: "Techniques" }));
  expect(screen.getAllByRole("checkbox")).toHaveLength(2);
  fireEvent.keyDown(document.body, { key: "Escape" });
  await waitFor(() => expect(screen.queryByRole("checkbox")).toBeNull());
  expect(screen.getByText("Library item")).toBeInTheDocument();
});

it("keeps every control a 44px target and removes a chip with one tap", () => {
  const change = vi.fn();
  render(<I18nProvider><MultiChipPicker label="Layers" options={options} value={["legato"]} onChange={change} /></I18nProvider>);
  const trigger = screen.getByRole("button", { name: "Layers" });
  expect(trigger).toHaveStyle({ minHeight: "44px" });
  const chip = screen.getByRole("button", { name: /Legato/ });
  expect(parseFloat(chip.style.minHeight)).toBeGreaterThanOrEqual(44);
  fireEvent.click(chip);
  expect(change).toHaveBeenCalledWith([]);
  fireEvent.click(trigger);
  for (const option of screen.getAllByRole("checkbox")) expect(option).toHaveStyle({ minHeight: "44px" });
});
