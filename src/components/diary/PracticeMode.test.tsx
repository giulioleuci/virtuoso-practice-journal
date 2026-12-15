/* eslint-disable no-restricted-imports -- Uses real queries for the modal's context. */
import "fake-indexeddb/auto";
import { useState } from "react";
import { afterEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import { PracticeMode } from "./PracticeMode";
import { today } from "@/lib/date";
import { tempoContextKey } from "@/domain/logic/tempoProgression";
import type { Task } from "@/domain/entities/task";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";

afterEach(() => { cleanup(); vi.unstubAllGlobals(); localStorage.clear(); });
it("shows each subtask's last safety and its own BPM suggestion", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const rule = { enabled: true, successes: 1, minConfidence: 4, increase: { kind: "percent" as const, value: 10 }, decrease: { failures: 1, step: { kind: "percent" as const, value: 10 } } };
  await db.studyRoutines.add({ id: 1, subjectId: 1, groups: [], matrix: {}, startDate: today(), weeksAhead: 1, repetitionCap: 1, createdAt: 1, tempoRule: rule });
  await db.library.add({ id: 1, title: "Sonata", subjectId: 1, kind: "piece", createdAt: 1 });
  await db.segments.bulkAdd([1, 2].map(id => ({ id, itemId: 1, label: `Section ${id}`, position: id, layers: [], createdAt: 1 })));
  const plan = [1, 2].map(segmentId => ({ segmentId, bpm: segmentId === 1 ? 70 : 100, noteVal: "quarter" as const, layers: [], techniques: [], progression: { id: segmentId, cycle: 1, minConfidence: 4 } }));
  const task: Task = { id: 1, title: "Daily Practice", subjectId: 1, itemId: 1, studyRoutineId: 1, date: today(), plan, done: false, createdAt: 1 };
  await db.tasks.add(task);
  await db.tempoProgressions.bulkAdd(plan.map(entry => {
    const context = { itemId: 1, segmentId: entry.segmentId, layers: [], techniques: [] };
    return { id: entry.segmentId, owner: { kind: "routine" as const, id: 1 }, context, contextKey: tempoContextKey(context), tempo: { bpm: entry.bpm, noteVal: entry.noteVal }, cycle: 1, startedAt: 1, ruleRevision: 0 };
  }));
  await db.sessions.add({ taskId: 1, itemId: 1, date: "2000-01-01", marks: plan.map(entry => ({ ...entry, targetBpm: entry.bpm, targetNoteVal: entry.noteVal, confidence: entry.segmentId === 1 ? 5 : 2 })), createdAt: 1 });
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  const finish = vi.fn();
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={task} onClose={() => {}} onFinish={finish} /></I18nContext.Provider>);
  const first = t("practice.suggestBpm", { note: NOTE_GLYPH.quarter, bpm: 77 });
  const second = t("practice.suggestBpm", { note: NOTE_GLYPH.quarter, bpm: 90 });
  expect(await screen.findByRole("button", { name: first }, { timeout: 8000 })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: first }).querySelector(".lucide-arrow-up")).not.toBeNull();
  expect(await screen.findByText("Last Safety 5 ★")).toBeInTheDocument();
  expect(screen.queryByRole("button", { name: second })).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: first }));
  await waitFor(() => expect(screen.queryByRole("button", { name: first })).not.toBeInTheDocument());
  fireEvent.click(screen.getByRole("button", { name: t("practice.nextSection") }));
  expect(await screen.findByRole("button", { name: second })).toBeInTheDocument();
  expect(screen.getByRole("button", { name: second }).querySelector(".lucide-arrow-down")).not.toBeNull();
  expect(await screen.findByText("Last Safety 2 ★")).toBeInTheDocument();
  expect(screen.queryByRole("button", { name: first })).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: second }));
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks.map(({ bpm }: { bpm: number }) => bpm)).toEqual([77, 90]);
  expect((await db.tasks.get(1))!.plan.map(entry => entry.bpm)).toEqual([70, 100]);
}, 15000);

it("traps keyboard focus, closes with Escape and restores the launching control", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  function Harness() {
    const [open, setOpen] = useState(false);
    return <><button onClick={() => setOpen(true)}>Open practice</button>{open && <PracticeMode task={{ id: 1, title: "Scales", subjectId: 1, plan: [], date: "2026-10-18", done: false, createdAt: 1 }} onClose={() => setOpen(false)} onFinish={() => {}} />}</>;
  }
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><Harness /></I18nContext.Provider>);
  const launch = screen.getByRole("button", { name: "Open practice" });
  launch.focus(); fireEvent.click(launch);
  const dialog = await screen.findByRole("dialog", { name: t("practice.practiceMode") });
  await waitFor(() => expect(dialog.contains(document.activeElement)).toBe(true));
  const last = screen.getByRole("button", { name: t("practice.finishLog") });
  last.focus(); fireEvent.keyDown(last, { key: "Tab", code: "Tab" });
  expect(dialog.contains(document.activeElement)).toBe(true);
  expect(document.activeElement).not.toBe(last);
  fireEvent.keyDown(document.activeElement!, { key: "Escape", code: "Escape" });
  await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  await waitFor(() => expect(launch).toHaveFocus());
});

it.each([undefined, 99])("seeds missing practice tempo after visiting the log and retains an explicit draft tempo (%s)", async (bpm) => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  await db.sessions.add({ taskId: 1, date: "2026-10-17", marks: [{ layers: [], techniques: [], bpm: 76, noteVal: "eighth", confidence: 4 }], createdAt: 1 });
  localStorage.setItem("virtuoso-session-task-1-1", JSON.stringify({ marks: [{ layers: [], techniques: [], bpm }], clips: [], notes: "", needHelp: false, helpText: "" }));
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={{ id: 1, title: "Scales", subjectId: 1, plan: [], date: "2026-10-18", done: false, createdAt: 1 }} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  expect(await screen.findByText(String(bpm ?? 76))).toBeInTheDocument();
});

it("offers plain and dotted notes in one menu without discarding the selected tempo", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const finish = vi.fn(); renderBare(finish);
  // The history seeds the tempo and note into the draft; picking before that would be overwritten.
  await waitFor(() => expect(JSON.parse(localStorage.getItem("virtuoso-session-task-1-1")!).marks[0]).toMatchObject({ bpm: 60, noteVal: "quarter" }));
  await shows(t("practice.noteLabel"), "Quarter note");
  await choose(t("practice.noteLabel"), "Dotted eighth note");
  await shows(t("practice.noteLabel"), "Dotted eighth note");
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish).toHaveBeenCalledWith(expect.objectContaining({ marks: [expect.objectContaining({ noteVal: "dotted-eighth", bpm: 60 })] }));
});

it("keeps a steady beat on the audio clock while the tempo changes, without a burst of clicks", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  const starts: number[] = [];
  const clock = { now: 0 };
  vi.stubGlobal("AudioContext", class {
    state = "running"; destination = {};
    get currentTime() { return clock.now; }
    resume() { return Promise.resolve(); }
    close() { return Promise.resolve(); }
    createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect: (d: unknown) => d }; }
    createOscillator() { return { frequency: { value: 0 }, type: "", connect: (g: unknown) => g, start: (when = clock.now) => starts.push(when), stop() {} }; }
  });
  await db.delete(); await db.open();
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={{ id: 1, title: "Scales", subjectId: 1, plan: [], date: "2026-10-18", done: false, createdAt: 1 }} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  const start = await screen.findByRole("button", { name: t("practice.start") });
  // Fake only the scheduler's wake-ups, and only once the page is ready (Testing Library polls with real timers).
  vi.useFakeTimers({ toFake: ["setInterval", "clearInterval"] });
  try {
    fireEvent.click(start);
    vi.advanceTimersByTime(25);
    const before = starts.length;
    for (let i = 0; i < 10; i++) fireEvent.click(screen.getByRole("button", { name: t("practice.bpmIncrease", { step: 5 }) }));
    vi.advanceTimersByTime(25);
    expect(starts.length).toBe(before);
    for (let step = 1; step <= 40; step++) { clock.now = step * 0.05; vi.advanceTimersByTime(25); }
    const gaps = starts.slice(before).map((when, i, all) => (i ? when - all[i - 1] : 0)).slice(1);
    expect(gaps.length).toBeGreaterThan(0);
    for (const gap of gaps) expect(gap).toBeCloseTo(60 / 110, 3);
  } finally { vi.useRealTimers(); }
}, 10000);

/** These tests count clicks from the first beat, so they run without the default one-bar count-in. */
const withoutCountIn = async () => {
  await db.profile.add({ id: "me", name: "Musician", lang: "en", reminderTime: "18:00", reminderFreq: "daily", reminderDays: [], lateRecoveryDays: 2, graceDay: true, groupByPhase: false, onboarded: true, metronomeCountIn: 0, createdAt: 1 });
};
const profileLoaded = () => new Promise((resolve) => setTimeout(resolve, 100));

it("restarts the hand turn on the scheduled beat and marks every beat, even with one beat per bar", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  const clock = { now: 0 };
  vi.stubGlobal("AudioContext", class {
    state = "running"; destination = {};
    get currentTime() { return clock.now; }
    resume() { return Promise.resolve(); }
    close() { return Promise.resolve(); }
    createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect: (d: unknown) => d }; }
    createOscillator() { return { frequency: { value: 0 }, type: "", connect: (g: unknown) => g, start() {}, stop() {} }; }
  });
  await db.delete(); await db.open(); await withoutCountIn();
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={{ id: 1, title: "Scales", subjectId: 1, plan: [], date: "2026-10-18", done: false, createdAt: 1 }} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  const start = await screen.findByRole("button", { name: t("practice.start") });
  await profileLoaded();
  fireEvent.click(start);
  const hand = () => document.querySelector<SVGGElement>("[data-pendulum]")!;
  const beat = () => document.querySelector<HTMLElement>("[data-beat-mark]")!;
  await waitFor(() => expect(beat().dataset.beatMark).toBe("1"));
  const first = { hand: hand(), mark: beat() };
  expect(first.hand.getAttribute("data-pendulum")).toBe("1");
  expect(first.hand.style.animationDuration).toBe("1000ms");
  expect(document.querySelectorAll("[data-tick]")).toHaveLength(2);
  clock.now = 1.02;
  await waitFor(() => expect(beat().dataset.beatMark).toBe("2"), { timeout: 2000 });
  expect(hand()).not.toBe(first.hand);
  expect(beat()).not.toBe(first.mark);
});

it("schedules 1 BPM sixty seconds apart, applies 1→120 promptly and skips suspended beats", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  const starts: number[] = [];
  const clock = { now: 0 };
  vi.stubGlobal("AudioContext", class {
    state = "running"; destination = {};
    get currentTime() { return clock.now; }
    resume() { return Promise.resolve(); }
    close() { return Promise.resolve(); }
    createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect: (d: unknown) => d }; }
    createOscillator() { return { frequency: { value: 0 }, type: "", connect: (g: unknown) => g, start: (when: number) => starts.push(when), stop() {} }; }
  });
  await db.delete(); await db.open();
  localStorage.setItem("virtuoso-session-task-1-1", JSON.stringify({ marks: [{ layers: [], techniques: [], bpm: 1, noteVal: "quarter" }], clips: [], notes: "", needHelp: false, helpText: "" }));
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={{ id: 1, title: "Scales", subjectId: 1, plan: [], date: "2026-10-22", done: false, createdAt: 1 }} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  const start = await screen.findByRole("button", { name: t("practice.start") });
  vi.useFakeTimers({ toFake: ["setInterval", "clearInterval"] });
  try {
    fireEvent.click(start);
    clock.now = 60; vi.advanceTimersByTime(25);
    expect(starts[1] - starts[0]).toBeCloseTo(60);
    const five = screen.getByRole("button",{ name: t("practice.bpmIncrease",{ step: 5 }) });
    const one = screen.getByRole("button",{ name: t("practice.bpmIncrease",{ step: 1 }) });
    for (let i = 0; i < 23; i++) fireEvent.click(five);
    for (let i = 0; i < 4; i++) fireEvent.click(one);
    clock.now = 60.5; vi.advanceTimersByTime(25);
    expect(starts.at(-1)).toBeCloseTo(60.55);
    const before = starts.length;
    clock.now = 3600; vi.advanceTimersByTime(25);
    expect(starts.length - before).toBeLessThanOrEqual(1);
    expect(starts.at(-1)).toBeGreaterThanOrEqual(clock.now);
  } finally { vi.useRealTimers(); }
}, 20000);

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
const bareTask: Task = { id: 1, title: "Scales", subjectId: 1, plan: [], date: "2026-10-18", done: false, createdAt: 1 };
const renderBare = (onFinish = vi.fn()) => render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={bareTask} onClose={() => {}} onFinish={onFinish} /></I18nContext.Provider>);
/** The click setup lives in a sheet behind one row: open it, look or pick inside, close it again. */
async function inSheet<T>(act: () => T): Promise<T> {
  fireEvent.click(screen.getByRole("button", { name: new RegExp(`^${t("practice.clickOptions")}: `) }));
  const result = act();
  fireEvent.keyDown(document.activeElement ?? document.body, { key: "Escape", code: "Escape" });
  await waitFor(() => expect(screen.queryByRole("radiogroup", { name: t("practice.clickLevel") })).not.toBeInTheDocument());
  return result;
}
const radio = (group: string, option: string) => within(screen.getByRole("radiogroup", { name: group })).getByRole("radio", { name: option });
/** Picks one option of a click-sheet group. */
const choose = (group: string, option: string) => inSheet(() => fireEvent.click(radio(group, option)));
const shows = (group: string, option: string) => inSheet(() => expect(radio(group, option)).toBeChecked());

it("schedules only downbeats at level first and saves level and beats per bar", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  const starts: number[] = [], clock = { now: 0 };
  vi.stubGlobal("AudioContext", class {
    state = "running"; destination = {};
    get currentTime() { return clock.now; }
    resume() { return Promise.resolve(); }
    close() { return Promise.resolve(); }
    createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect: (d: unknown) => d }; }
    createOscillator() { return { frequency: { value: 0 }, type: "", connect: (g: unknown) => g, start: (when: number) => starts.push(when), stop() {} }; }
  });
  await db.delete(); await db.open(); await withoutCountIn();
  const finish = vi.fn(); renderBare(finish);
  const start = await screen.findByRole("button", { name: t("practice.start") });
  await profileLoaded();
  await choose(t("practice.beatsPerBar"), "4");
  await choose(t("practice.clickLevel"), t("click.first"));
  vi.useFakeTimers({ toFake: ["setInterval", "clearInterval"] });
  try {
    fireEvent.click(start);
    for (let step = 0; step < 16; step++) { clock.now = step * 0.5; vi.advanceTimersByTime(25); }
    expect(starts.length).toBe(2);
  } finally { vi.useRealTimers(); }
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks[0]).toMatchObject({ click: "first", beatsPerBar: 4 });
}, 10000);

it("keeps level first with one beat per bar", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const finish = vi.fn(); renderBare(finish);
  await screen.findByRole("button", { name: t("practice.start") });
  await choose(t("practice.clickLevel"), t("click.first"));
  await shows(t("practice.clickLevel"), t("click.first"));
  await shows(t("practice.beatsPerBar"), "1");
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks[0].click).toBe("first");
  expect(finish.mock.calls[0][0].marks[0].beatsPerBar).toBeUndefined();
});

it("asks to start weaning off at target and applies the level on tap", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const rule = { enabled: true, releaseClick: true, successes: 1, minConfidence: 4, increase: { kind: "percent" as const, value: 10 } };
  await db.studyRoutines.add({ id: 1, subjectId: 1, groups: [], matrix: {}, startDate: today(), weeksAhead: 1, repetitionCap: 1, createdAt: 1, tempoRule: rule });
  await db.library.add({ id: 1, title: "Sonata", subjectId: 1, kind: "piece", createdAt: 1, targetBpm: 70, noteVal: "quarter" });
  const entry = { bpm: 70, noteVal: "quarter" as const, layers: [], techniques: [], progression: { id: 1, cycle: 1, minConfidence: 4 } };
  const task: Task = { id: 1, title: "Daily Practice", subjectId: 1, itemId: 1, studyRoutineId: 1, date: today(), plan: [entry], done: false, createdAt: 1 };
  await db.tasks.add(task);
  const context = { itemId: 1, layers: [], techniques: [] };
  await db.tempoProgressions.add({ id: 1, owner: { kind: "routine", id: 1 }, context, contextKey: tempoContextKey(context), tempo: { bpm: 70, noteVal: "quarter" }, cycle: 1, startedAt: 1, ruleRevision: 0 });
  await db.sessions.add({ taskId: 1, itemId: 1, date: "2000-01-01", marks: [{ ...entry, targetBpm: 70, targetNoteVal: "quarter", confidence: 5 }], createdAt: 1 });
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={task} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  fireEvent.click(await screen.findByRole("button", { name: t("practice.suggestRelease", { level: t("click.first") }) }));
  await shows(t("practice.clickLevel"), t("click.first"));
}, 15000);

it("hides Start at no click but logs the tempo", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const finish = vi.fn(); renderBare(finish);
  await screen.findByRole("button", { name: t("practice.start") });
  await screen.findByText("60"); // seeded tempo, once the history has loaded
  await choose(t("practice.clickLevel"), t("click.none"));
  expect(screen.queryByRole("button", { name: t("practice.start") })).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks[0]).toMatchObject({ click: "none", bpm: 60 });
});

it("starts every session with the metronome: a past session without click does not carry over", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  await db.sessions.add({ taskId: 1, date: "2026-10-17", marks: [{ layers: [], techniques: [], bpm: 76, noteVal: "quarter", confidence: 4, click: "none", beatsPerBar: 3 }], createdAt: 1 });
  renderBare();
  await screen.findByText("76");
  expect(screen.getByRole("button", { name: t("practice.start") })).toBeInTheDocument();
  await shows(t("practice.clickLevel"), t("click.all"));
  await shows(t("practice.beatsPerBar"), "3");
});

it("starts planned fragments at zero and keeps independent counts and modifiers in the session draft", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  await db.subjects.add({ id: 1, name: "Piano", type: "instrument", createdAt: 1, practiceModifiers: ["Dotted", "Slow"] });
  const task: Task = {
    id: 1, title: "Etude", subjectId: 1, date: today(), createdAt: 1, done: false,
    plan: [{ layers: [], techniques: [], repetitions: [
      { id: "opening", fragment: "Bars 1–2", count: 5, bpm: 50, modifiers: ["Dotted"] },
      { id: "ending", fragment: "Bars 3–4", count: 8, modifiers: [] },
    ] }],
  };
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  const finish = vi.fn();
  const practice = <I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={task} onClose={() => {}} onFinish={finish} /></I18nContext.Provider>;
  const view = render(practice);
  expect(screen.getByRole("spinbutton", { name: "Repetitions · Bars 1–2" })).toHaveValue(0);
  const increment = screen.getByRole("button", { name: "Count one repetition · Bars 1–2" });
  fireEvent.click(increment);
  fireEvent.click(increment);
  fireEvent.change(screen.getByRole("spinbutton", { name: "Repetitions · Bars 3–4" }), { target: { value: "7" } });
  fireEvent.click(screen.getByRole("button", { name: "Add a passage" }));
  fireEvent.change(screen.getByLabelText("Fragment (e.g. bars 12–14)"), { target: { value: "Final leap" } });
  fireEvent.change(screen.getByLabelText("Fragment BPM"), { target: { value: "62" } });
  fireEvent.click(await screen.findByRole("checkbox", { name: "Slow" }));
  fireEvent.click(screen.getByRole("button", { name: "Count one repetition · Final leap" }));
  view.unmount();
  render(practice);
  expect(screen.getByRole("spinbutton", { name: "Repetitions · Final leap" })).toHaveValue(1);
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks[0].repetitions).toEqual([
    expect.objectContaining({ fragment: "Bars 1–2", count: 2, targetCount: 5, bpm: 50, modifiers: ["Dotted"] }),
    expect.objectContaining({ fragment: "Bars 3–4", count: 7, targetCount: 8 }),
    expect.objectContaining({ fragment: "Final leap", count: 1, bpm: 62, modifiers: ["Slow"] }),
  ]);
});

it("offers the whole piece before practicing once every section holds its target, and practices it whole", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  await db.library.add({ id: 1, title: "Melancolia", subjectId: 1, kind: "piece", targetBpm: 70, noteVal: "eighth", createdAt: 1 });
  await db.segments.bulkAdd([1, 2].map(id => ({ id, itemId: 1, label: `Section ${id}`, position: id, layers: [], createdAt: 1 })));
  const plan = [1, 2].map(segmentId => ({ segmentId, bpm: 70, noteVal: "eighth" as const, layers: [], techniques: [] }));
  const task: Task = { id: 1, title: "Melancolia", subjectId: 1, itemId: 1, date: today(), plan, done: false, createdAt: 1 };
  await db.tasks.add(task);
  await db.sessions.add({ itemId: 1, date: "2000-01-01", marks: plan.map(entry => ({ ...entry, targetBpm: 70, targetNoteVal: "eighth" as const, confidence: 4 })), createdAt: 1 });
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={task} onClose={() => {}} onFinish={() => {}} /></I18nContext.Provider>);
  fireEvent.click(await screen.findByRole("button", { name: t("wholeHint.apply") }, { timeout: 8000 }));
  await waitFor(async () => expect((await db.tasks.get(1))!.plan.map(entry => entry.segmentId)).toEqual([undefined]));
  await waitFor(() => expect(screen.queryByRole("button", { name: t("wholeHint.apply") })).not.toBeInTheDocument());
  expect(screen.queryByRole("list", { name: t("practice.segmentsLabel") })).not.toBeInTheDocument();
}, 15000);

const emptyTask: Task = { id: 1, title: "Scales", subjectId: 1, plan: [], date: "2026-10-18", done: false, createdAt: 1 };
async function openEmpty() {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  const finish = vi.fn();
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={emptyTask} onClose={() => {}} onFinish={finish} /></I18nContext.Provider>);
  await screen.findByRole("button", { name: "Beat 1: Strong" });
  return finish;
}

it("keeps a section's accents and silent bars in the finished marks", async () => {
  const finish = await openEmpty();
  fireEvent.click(screen.getByRole("button", { name: "Beat 1: Strong" }));
  await choose(t("dropout.title"), "2 on, 2 off");
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks[0]).toMatchObject({ accents: ["medium"], dropout: { kind: "bars", on: 2, off: 2 } });
});

it("clears accents when beats per bar change", async () => {
  const finish = await openEmpty();
  fireEvent.click(screen.getByRole("button", { name: "Beat 1: Strong" }));
  await choose(t("practice.beatsPerBar"), "3");
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  const mark = finish.mock.calls[0][0].marks[0];
  expect(mark.accents).toBeUndefined();
  expect(mark.beatsPerBar).toBe(3);
});

it("sets the tempo from taps on the dial", async () => {
  await openEmpty();
  const now = vi.spyOn(performance, "now");
  for (const at of [0, 500, 1000, 1500]) { now.mockReturnValue(at); fireEvent.click(screen.getByRole("button", { name: t("metronome.tapTempo") })); }
  expect(screen.getByText("120", { selector: "p" })).toBeInTheDocument();
  now.mockRestore();
});

it("hands the practice time to the log", async () => {
  const finish = await openEmpty();
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].durationMs).toBeGreaterThanOrEqual(0);
});

it("stops the slider at 200 BPM while the step buttons keep going", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  localStorage.setItem("virtuoso-session-task-1-1", JSON.stringify({ marks: [{ layers: [], techniques: [], bpm: 380, noteVal: "quarter" }], clips: [], notes: "", needHelp: false, helpText: "" }));
  const finish = vi.fn(); renderBare(finish);
  const slider = await screen.findByRole("slider", { name: t("practice.bpmUnit") });
  expect(slider).toHaveAttribute("aria-valuemax", "200");
  expect(slider).toHaveAttribute("aria-valuenow", "200");
  fireEvent.click(screen.getByRole("button", { name: t("practice.bpmIncrease", { step: 5 }) }));
  expect(await screen.findByText("385")).toBeInTheDocument();
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks[0].bpm).toBe(385);
});

it("keeps one finish button and moves finishing later into the menu", async () => {
  const onClose = vi.fn();
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={bareTask} onClose={onClose} onFinish={() => {}} /></I18nContext.Provider>);
  await screen.findByRole("button", { name: t("practice.start") });
  expect(screen.queryByRole("button", { name: t("draft.leave") })).not.toBeInTheDocument();
  fireEvent.keyDown(screen.getByRole("button", { name: t("common.more") }), { key: "Enter" });
  fireEvent.click(await screen.findByRole("menuitem", { name: t("draft.leave") }));
  expect(onClose).toHaveBeenCalled();
});

it("asks how it went in one row and keeps mood, focus and the section note optional", async () => {
  const finish = await openEmpty();
  const outcome = within(screen.getByRole("group", { name: t("session.confidenceLabel") }));
  expect(screen.getByText(t("practice.howDidItGo"))).toBeInTheDocument();
  fireEvent.click(outcome.getByRole("button", { name: /^4 — / }));
  fireEvent.click(screen.getByText(t("rating.moreDetails")));
  fireEvent.click(within(screen.getByRole("group", { name: t("rating.mood") })).getByRole("button", { name: /^3 — / }));
  fireEvent.click(within(screen.getByRole("group", { name: t("rating.focus") })).getByRole("button", { name: /^5 — / }));
  fireEvent.change(screen.getByLabelText(t("rating.sectionNote")), { target: { value: "Left hand uneven" } });
  fireEvent.click(screen.getByRole("button", { name: t("practice.finishLog") }));
  expect(finish.mock.calls[0][0].marks[0]).toMatchObject({ confidence: 4, mood: 3, focus: 5, notes: "Left hand uneven" });
});

it("lists only the planned methods, none ticked, and adds others from the end button", async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
  await db.subjects.add({ id: 1, name: "Piano", type: "instrument", createdAt: 1, practiceModifiers: ["Dotted", "Slow", "Staccato"] });
  const task: Task = { ...bareTask, plan: [{ layers: [], techniques: [], methods: ["Dotted"] }] };
  const finish = vi.fn();
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PracticeMode task={task} onClose={() => {}} onFinish={finish} /></I18nContext.Provider>);
  const row = await screen.findByRole("group", { name: t("methods.title") });
  expect(within(row).getByRole("button", { name: "Dotted" })).toHaveAttribute("aria-pressed", "false");
  expect(within(row).queryByRole("button", { name: "Slow" })).toBeNull();
  fireEvent.click(await within(row).findByRole("button", { name: t("methods.add") }));
  expect(screen.queryByRole("checkbox", { name: "Dotted" })).toBeNull();
  fireEvent.click(await screen.findByRole("checkbox", { name: "Slow" }));
  expect(within(row).getByRole("button", { name: "Slow", hidden: true })).toHaveAttribute("aria-pressed", "true");
});
