import { useState } from "react";
import { cleanup, fireEvent, render, screen, within } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import type { SegmentMark } from "@/domain/entities/common";
import { I18nContext, translate } from "@/lib/i18n";
import { SubtaskCards } from "./SubtaskCards";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
const sections = [{ id: 1, label: "Bars 1-8" }, { id: 2, label: "Bars 9-16 + 17-24" }, { id: 3, label: "Coda" }];
const entry = (segmentId: number, extra: Partial<SegmentMark> = {}): SegmentMark => ({ segmentId, layers: [], techniques: [], ...extra });
beforeEach(() => vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} }));
afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

function Harness({ initial, secs = sections, theory = false }: { initial: SegmentMark[]; secs?: typeof sections; theory?: boolean }) {
  const [marks, setMarks] = useState(initial);
  return <I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}>
    <SubtaskCards marks={marks} onChange={setMarks} sections={secs} seed={(id) => entry(id, { targetBpm: 80, targetNoteVal: "quarter" })} layerOptions={[]} techniqueOptions={[]} isTheory={theory} />
    <output data-testid="marks">{JSON.stringify(marks)}</output>
  </I18nContext.Provider>;
}
const state = () => JSON.parse(screen.getByTestId("marks").textContent!) as SegmentMark[];
const studied = (label: string) => screen.getByRole("switch", { name: `${label}: ${t("rating.studied")}` });

it("counts studied subtasks and seeds a newly studied one from the plan", () => {
  render(<Harness initial={[entry(1)]} />);
  expect(screen.getByText(t("log.partsStudied", { done: 1, total: 3 }))).toBeInTheDocument();
  fireEvent.click(studied("Coda"));
  expect(screen.getByText(t("log.partsStudied", { done: 2, total: 3 }))).toBeInTheDocument();
  expect(state().find((m) => m.segmentId === 3)).toMatchObject({ targetBpm: 80 });
  fireEvent.click(studied("Coda"));
  expect(state().map((m) => m.segmentId)).toEqual([1]);
});

it("keeps merged labels and an unstudied subtask is a single line", () => {
  render(<Harness initial={[entry(1)]} />);
  expect(screen.getByRole("heading", { name: "Bars 9-16 + 17-24" })).toBeInTheDocument();
  const unstudied = screen.getByRole("region", { name: "Coda" });
  expect(within(unstudied).queryByRole("group")).toBeNull();
});

it("rates with one row of stars, and the More summary follows edits made in its sheet", () => {
  render(<Harness initial={[entry(1)]} />);
  const card = screen.getByRole("region", { name: "Bars 1-8" });
  fireEvent.click(within(within(card).getByRole("group", { name: t("session.confidenceLabel") })).getByRole("button", { name: /^4/ }));
  expect(state()[0].confidence).toBe(4);
  fireEvent.click(within(card).getByRole("button", { name: new RegExp(t("log.other")) }));
  fireEvent.change(screen.getByRole("textbox", { name: t("rating.sectionNote") }), { target: { value: "slow hands" } });
  fireEvent.click(screen.getByRole("button", { name: t("schedule.done") }));
  expect(state()[0].notes).toBe("slow hands");
  expect(within(card).getByText(t("log.noteShort"))).toBeInTheDocument();
});

it("applies a rated subtask's ratings to the others", () => {
  render(<Harness initial={[entry(1, { confidence: 5, mood: 4, focus: 3 }), entry(2, { confidence: 1 })]} />);
  fireEvent.click(within(screen.getByRole("region", { name: "Bars 1-8" })).getByRole("button", { name: new RegExp(t("log.other")) }));
  fireEvent.click(screen.getByRole("button", { name: t("rating.applyToOthers") }));
  expect(state()[1]).toMatchObject({ confidence: 5, mood: 4, focus: 3 });
});

it("a whole-scope entry has no studied switch", () => {
  render(<Harness initial={[entry(undefined as never)]} secs={[]} />);
  expect(screen.queryByRole("switch")).toBeNull();
  expect(screen.getByRole("group", { name: t("session.confidenceLabel") })).toBeInTheDocument();
});

it("tempo is set from a sheet; theory subjects have no tempo row", () => {
  const { unmount } = render(<Harness initial={[entry(1)]} />);
  fireEvent.click(screen.getByRole("button", { name: new RegExp(t("session.addTempo")) }));
  fireEvent.change(screen.getByRole("spinbutton", { name: t("session.bpmReached") }), { target: { value: "72" } });
  expect(state()[0].bpm).toBe(72);
  unmount();
  render(<Harness initial={[entry(1)]} theory />);
  expect(screen.queryByText(t("session.addTempo"))).toBeNull();
});

it("asks with or without methods only once methods are selected, with no default", () => {
  render(<Harness initial={[entry(1), entry(3, { methods: ["Dotted"] })]} />);
  const none = within(screen.getByRole("region", { name: "Bars 1-8" }));
  expect(none.queryByRole("group", { name: t("methods.playedAs") })).toBeNull();
  const choice = within(within(screen.getByRole("region", { name: "Coda" })).getByRole("group", { name: t("methods.playedAs") }));
  expect(choice.getByRole("button", { name: t("methods.without") })).toHaveAttribute("aria-pressed", "false");
  expect(choice.getByRole("button", { name: t("methods.with") })).toHaveAttribute("aria-pressed", "false");
  fireEvent.click(choice.getByRole("button", { name: t("methods.with") }));
  expect(state().find((m) => m.segmentId === 3)).toMatchObject({ methods: ["Dotted"], assisted: true });
});

it("lists the methods as checkboxes in an accordion headed by their count, several at once", () => {
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><Harness2 /></I18nContext.Provider>);
  const card = within(screen.getByRole("region", { name: "Bars 1-8" }));
  fireEvent.click(card.getByRole("button", { name: new RegExp(`^${t("methods.title")}`) }));
  fireEvent.click(card.getByRole("checkbox", { name: "Dotted" }));
  fireEvent.click(card.getByRole("checkbox", { name: "Hands apart" }));
  expect(state()[0].methods).toEqual(["Dotted", "Hands apart"]);
  expect(card.getByText("2")).toBeInTheDocument();
  fireEvent.click(card.getByRole("checkbox", { name: "Dotted" }));
  fireEvent.click(card.getByRole("checkbox", { name: "Hands apart" }));
  expect(state()[0]).not.toHaveProperty("methods");
  expect(card.queryByRole("group", { name: t("methods.playedAs") })).toBeNull();
});

function Harness2() {
  const [marks, setMarks] = useState([entry(1)]);
  return <>
    <SubtaskCards marks={marks} onChange={setMarks} sections={sections} layerOptions={[]} techniqueOptions={[]} modifiers={["Dotted", "Hands apart"]} isTheory={false} />
    <output data-testid="marks">{JSON.stringify(marks)}</output>
  </>;
}
