import { expect, it, vi } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { I18nContext, translate } from "@/lib/i18n";
import { CircleOfFifths } from "./CircleOfFifths";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
const show = (props: Partial<React.ComponentProps<typeof CircleOfFifths>> = {}) => {
  const onChange = vi.fn();
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><CircleOfFifths minor={false} onChange={onChange} {...props} /></I18nContext.Provider>);
  return onChange;
};

it("has twelve keys and reports the one clicked", () => {
  const onChange = show({ value: "G" });
  expect(screen.getAllByRole("radio")).toHaveLength(12);
  expect(screen.getByRole("radio", { name: "G" })).toBeChecked();
  fireEvent.click(screen.getByRole("radio", { name: "D" }));
  expect(onChange).toHaveBeenCalledWith("D");
});
it("shows the minor keys in minor mode", () => {
  const onChange = show({ minor: true });
  fireEvent.click(screen.getByRole("radio", { name: "Bm" }));
  expect(onChange).toHaveBeenCalledWith("B");
});
it("shows the signature of the chosen key in the middle", () => {
  show({ value: "D" });
  expect(screen.getByText("2 ♯")).toBeInTheDocument();
});
