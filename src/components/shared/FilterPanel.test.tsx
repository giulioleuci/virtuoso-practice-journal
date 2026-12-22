import { LabelRow } from "@/components/ui/label";
import { NativeSelect, Option } from "@/components/ui/select";
import { pick } from "@/test/controls";
import { useState } from "react";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, expect, it } from "vitest";
import { I18nContext, translate } from "@/lib/i18n";
import { FilterPanel } from "./FilterPanel";

afterEach(cleanup);

it("keeps search and removable criteria available while filters are collapsed", () => {
  function Controls() {
    const [search, setSearch] = useState("Bach");
    const [subject, setSubject] = useState(true);
    return <FilterPanel
      search={{ value: search, onChange: setSearch, placeholder: "Cerca materiali" }}
      filters={subject ? [{ key: "subject", label: "Materia: Piano", onRemove: () => setSubject(false) }] : []}
      onReset={() => { setSearch(""); setSubject(false); }}
      resultCount={subject ? 2 : 5}
    ><input aria-label="Autore" /></FilterPanel>;
  }
  render(<I18nContext.Provider value={{ lang: "it", setLang: () => {}, t: (key, vars) => translate("it", key, vars) }}><Controls /></I18nContext.Provider>);
  expect(screen.getByRole("searchbox")).toHaveValue("Bach");
  expect(screen.queryByRole("textbox", { name: "Autore" })).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: /Materia: Piano/ }));
  expect(screen.getByRole("searchbox")).toHaveValue("Bach");
  fireEvent.click(screen.getByRole("button", { name: translate("it", "filters.clearSearch") }));
  expect(screen.getByRole("searchbox")).toHaveValue("");
  fireEvent.change(screen.getByRole("searchbox"), { target: { value: "Mozart" } });
  fireEvent.click(screen.getByRole("button", { name: translate("it", "states.clearFilters") }));
  expect(screen.getByRole("searchbox")).toHaveValue("");
  expect(screen.queryByRole("button", { name: /Materia: Piano/ })).not.toBeInTheDocument();
});

it("keeps Filters after removing criteria from a toolbar without search", () => {
  function Controls() {
    const [active, setActive] = useState(true);
    return <FilterPanel filters={active ? [{ key: "subject", label: "Piano", onRemove: () => setActive(false) }] : []}><input aria-label="Subject" /></FilterPanel>;
  }
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t: (key, vars) => translate("en", key, vars) }}><Controls /></I18nContext.Provider>);
  const chip = screen.getByRole("button", { name: /Piano/ }); fireEvent.click(chip);
  expect(screen.getByRole("button", { name: translate("en", "common.filters") })).toBeInTheDocument();
});

it("opens filtering and sorting separately", () => {
  function Controls() {
    const [order, setOrder] = useState("recent");
    return <>
      <FilterPanel sorting={<LabelRow>Ordine<NativeSelect value={order} onValueChange={setOrder}><Option value="recent">Recenti</Option><Option value="title">Titolo</Option></NativeSelect></LabelRow>}>
        <input aria-label="Autore" />
      </FilterPanel>
    </>;
  }
  render(<I18nContext.Provider value={{ lang: "it", setLang: () => {}, t: (key, vars) => translate("it", key, vars) }}><Controls /></I18nContext.Provider>);
  fireEvent.click(screen.getByRole("button", { name: translate("it", "common.filters") }));
  expect(screen.getByRole("textbox", { name: "Autore" })).toBeInTheDocument();
  fireEvent.keyDown(document.body, { key: "Escape" });
  fireEvent.click(screen.getByRole("button", { name: translate("it", "link.sortBy") }));
  expect(screen.queryByRole("textbox", { name: "Autore" })).not.toBeInTheDocument();
  pick(screen.getByRole("combobox", { name: "Ordine" }), "title");
  fireEvent.keyDown(document.body, { key: "Escape" });
  expect(screen.queryByRole("combobox")).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: translate("it", "link.sortBy") }));
  expect(screen.getByRole("combobox", { name: "Ordine" })).toHaveTextContent("Titolo");
});

it("counts results only once the list is narrowed", () => {
  const panel = (value: string) => <I18nContext.Provider value={{ lang: "en", setLang: () => {}, t: (key, vars) => translate("en", key, vars) }}>
    <FilterPanel search={{ value, onChange: () => {} }} resultCount={7} />
  </I18nContext.Provider>;
  const { rerender } = render(panel(""));
  expect(screen.queryByRole("status")).not.toBeInTheDocument();
  rerender(panel("Bach"));
  expect(screen.getByRole("status")).toHaveTextContent("7");
});
