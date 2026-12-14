/* eslint-disable no-restricted-imports -- Integration test exercises the real local persistence. */
import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { db } from "@/infrastructure/dexie/db";
import { I18nContext, translate } from "@/lib/i18n";
import { applicationCommands } from "@/lib/applicationCommands";
import { audioDb } from "@/infrastructure/dexie/audioDb";
import { today } from "@/lib/date";
import { toast } from "sonner";
import SessionLogPage from "./SessionLogPage";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
let taskId: number;
beforeEach(async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  localStorage.clear();
  await db.delete(); await db.open();
  await audioDb.clips.clear();

  const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
  taskId = await db.tasks.add({ subjectId, title: "Sonata exposition", date: today(), plan: [], done: false, createdAt: 1 });
});
afterEach(() => { cleanup(); vi.restoreAllMocks(); vi.unstubAllGlobals(); });

function show(free = false, prefill?: object) {
  return render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter initialEntries={[free ? "/log" : { pathname: "/log", search: `?task=${taskId}`, state: prefill && { prefill } }]}><SessionLogPage /></MemoryRouter></I18nContext.Provider>);
}
const row = (key: string) => screen.getByRole("button", { name: new RegExp(`^${t(key).replace(/[()]/g, "\\$&")}`) });
const done = () => fireEvent.click(screen.getByRole("button", { name: t("schedule.done") }));
const writeNotes = (value: string) => { fireEvent.click(row("session.notes")); fireEvent.change(screen.getByRole("textbox", { name: t("session.notes") }), { target: { value } }); done(); };
const openMenu = () => fireEvent.keyDown(screen.getByRole("button", { name: t("common.more") }), { key: "Enter" });
async function rate() {
  fireEvent.click(within((await screen.findAllByRole("group", { name: t("session.confidenceLabel") })).at(-1)!).getAllByRole("button")[3]);
}

it("records a theory session with custom aspects and methods", async () => {
  const task = (await db.tasks.get(taskId))!;
  await db.subjects.update(task.subjectId, { type: "theory", layers: ["Historical context"] });
  const method = await db.techniques.add({ subjectId: task.subjectId, name: "Oral explanation", createdAt: 1 });
  show();
  await screen.findByText("Sonata exposition");
  fireEvent.click(row("log.other"));
  fireEvent.click(await screen.findByRole("button", { name: t("session.layers") }));
  fireEvent.click(await screen.findByRole("checkbox", { name: "Historical context" }));
  fireEvent.keyDown(document, { key: "Escape" });
  await waitFor(() => expect(screen.queryByRole("checkbox", { name: "Historical context" })).not.toBeInTheDocument());
  fireEvent.click(screen.getByRole("button", { name: t("session.techniquesPracticed") }));
  fireEvent.click(await screen.findByRole("checkbox", { name: "Oral explanation" }));
  fireEvent.keyDown(document, { key: "Escape" });
  await screen.findByRole("button", { name: t("common.removeItem", { label: "Oral explanation" }) });
  done();
  await rate();
  fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") }));
  await waitFor(async () => expect((await db.sessions.toArray())[0]?.marks[0]).toMatchObject({ layers: ["Historical context"], techniques: [method] }));
});

it("keeps task context and starts with neutral confidence guidance, with optional ratings behind the Other row", async () => {
  show();
  await screen.findByText("Sonata exposition");
  expect(screen.queryByText(/Missing:/)).not.toBeInTheDocument();
  expect(screen.queryByText(t("rating.mood"))).not.toBeInTheDocument();
  expect(screen.getAllByRole("group", { name: t("session.confidenceLabel") }).length).toBeGreaterThan(0);
  fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") }));
  expect(await screen.findByText(t("rating.missingSummary", { count: 1 }), { exact: false })).toBeInTheDocument();
  expect(await db.sessions.count()).toBe(0);
});

it.each([false, true])("restores notes and confidence after leaving and reopening (free=%s)", async (free) => {
  const view = show(free);
  await rate();
  writeNotes("Keep the left hand soft");
  view.unmount();
  show(free);
  await waitFor(() => expect(row("session.notes")).toHaveTextContent("Keep the left hand soft"));
  const confidence = within(screen.getAllByRole("group", { name: t("session.confidenceLabel") }).at(-1)!);
  expect(confidence.getAllByRole("button")[3]).toHaveAttribute("aria-pressed", "true");
});

it("retains a draft after a failed save and clears it only after a successful save", async () => {
  const save = vi.spyOn(applicationCommands.sessions.log, "execute").mockRejectedValueOnce(new Error("disk full"));
  show(); await rate();
  writeNotes("Try again");
  fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") }));
  await waitFor(() => expect(screen.getByRole("button", { name: t("session.saveSession") })).toBeEnabled());
  cleanup(); show();
  await waitFor(() => expect(row("session.notes")).toHaveTextContent("Try again"));
  save.mockRestore();
  fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") }));
  await waitFor(async () => expect(await db.sessions.count()).toBe(1));
  cleanup(); show();
  await waitFor(() => expect(row("session.notes")).toHaveTextContent("—"));
});

it("restores section ratings after the selected material loads asynchronously", async () => {
  const subjectId = (await db.subjects.toArray())[0].id!;
  const itemId = await db.library.add({ subjectId, kind: "piece", title: "Sonata", createdAt: 1 });
  const segmentId = await db.segments.add({ itemId, label: "Exposition", position: 0, layers: [], createdAt: 1 });
  localStorage.setItem("virtuoso-session-free", JSON.stringify({ subjectId, itemId, notes: "Recovered", clips: [], needHelp: false, helpText: "", marks: [{ segmentId, layers: [], techniques: [], confidence: 4, bpm: 72, noteVal: "quarter" }] }));
  show(true);
  await screen.findByRole("heading", { name: "Exposition" });
  await waitFor(() => expect(row("session.bpmReached")).toHaveTextContent("= 72"));
  expect(within(screen.getAllByRole("group", { name: t("session.confidenceLabel") }).at(-1)!).getAllByRole("button")[3]).toHaveAttribute("aria-pressed", "true");
  expect(row("session.notes")).toHaveTextContent("Recovered");
});

it("confirms discarding a recovered draft before deleting its local recording", async () => {
  vi.spyOn(applicationCommands.audio, "url").mockResolvedValue(null);
  await audioDb.clips.put({ uid: "take-1", mimeType: "audio/webm", data: new Uint8Array([1, 2]).buffer });
  localStorage.setItem(`virtuoso-session-task-${taskId}-1`, JSON.stringify({ marks: [{ layers: [], techniques: [], confidence: 3 }], notes: "Keep until confirmed", clips: [{ uid: "take-1", mimeType: "audio/webm", durationMs: 1000, title: "First take" }], needHelp: true, helpText: "Which fingering?" }));
  show();
  await screen.findByDisplayValue("First take");
  expect(row("session.needHelp")).toHaveTextContent("Which fingering?");
  openMenu();
  fireEvent.click(await screen.findByRole("menuitem", { name: t("draft.discard") }));
  fireEvent.click(within(await screen.findByRole("alertdialog")).getByRole("button", { name: t("common.cancel") }));
  expect(await audioDb.clips.count()).toBe(1);
  expect(row("session.notes")).toHaveTextContent("Keep until confirmed");
  openMenu();
  fireEvent.click(await screen.findByRole("menuitem", { name: t("draft.discard") }));
  fireEvent.click(within(await screen.findByRole("alertdialog")).getByRole("button", { name: t("draft.discard") }));
  await waitFor(async () => expect(await audioDb.clips.count()).toBe(0));
  expect(localStorage.getItem(`virtuoso-session-task-${taskId}-1`)).toBeNull();
});

it("offers to discard a draft only once there is something to discard", async () => {
  show();
  await screen.findByText("Sonata exposition");
  openMenu();
  expect(await screen.findByRole("menuitem", { name: t("draft.leave") })).toBeInTheDocument();
  expect(screen.queryByRole("menuitem", { name: t("draft.discard") })).not.toBeInTheDocument();
  fireEvent.keyDown(document, { key: "Escape" });
  await rate();
  openMenu();
  expect(await screen.findByRole("menuitem", { name: t("draft.discard") })).toBeInTheDocument();
});

it("stores an untitled free session as a free session, not as the button label", async () => {
  show(true);
  await rate();
  const tempo = screen.getByText(t("session.addTempo"));
  const confidence = screen.getAllByRole("group", { name: t("session.confidenceLabel") })[0];
  expect(confidence.compareDocumentPosition(tempo) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  await waitFor(async () => {
    const save = screen.queryByRole("button", { name: t("session.saveSession") });
    if (save) fireEvent.click(save);
    expect(await db.sessions.count()).toBe(1);
  }, { timeout: 5000 });
  expect((await db.sessions.toArray())[0].snapshot?.taskTitle).toBe(t("logPage.free"));
}, 10000);

it("takes a failed save to the first section still missing its confidence", async () => {
  show();
  await screen.findByText("Sonata exposition");
  fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") }));
  const group = (await screen.findAllByRole("group", { name: t("session.confidenceLabel") })).find((g) => g.getAttribute("aria-invalid") === "true")!;
  await waitFor(() => expect(group).toContainElement(document.activeElement as HTMLElement));
});

it("offers to open the saved session rather than a next task that may not exist", async () => {
  const success = vi.spyOn(toast, "success");
  show(true);
  await rate();
  await waitFor(async () => {
    const save = screen.queryByRole("button", { name: t("session.saveSession") });
    if (save) fireEvent.click(save);
    expect(success).toHaveBeenCalled();
  }, { timeout: 5000 });
  expect(success.mock.calls[0][1]).toMatchObject({ action: { label: t("toast.openSession") } });
}, 10000);

it("updates only expected tempo on initialization and preserves the captured cycle when the draft is saved later", async () => {
  const subjectId=(await db.subjects.toArray())[0].id!;
  const itemId=await db.library.add({ subjectId,kind:"piece",title:"Sonata",createdAt:1 });
  await db.studyRoutines.add({ id:1,subjectId,groups:[],matrix:{},weeksAhead:1,repetitionCap:1,startDate:today(),createdAt:1,tempoRule:{enabled:true,successes:3,minConfidence:5,increase:{kind:"percent",value:3}},tempoRuleRevision:1 });
  await db.tasks.update(taskId,{ itemId,studyRoutineId:1,plan:[{bpm:70,noteVal:"quarter",layers:[],techniques:[]}] });
  localStorage.setItem(`virtuoso-session-task-${taskId}-1`,JSON.stringify({marks:[{bpm:68,noteVal:"quarter",confidence:3,layers:[],techniques:[]}],notes:"Keep this draft",clips:[],needHelp:false,helpText:""}));
  show();
  fireEvent.click(await screen.findByRole("button", { name: t("tempo.title") }));
  fireEvent.change(await screen.findByRole("spinbutton",{name:t("tempo.initial")}),{target:{value:"70"}});
  fireEvent.click(screen.getByRole("button",{name:t("tempo.review")}));
  fireEvent.click(await screen.findByRole("button",{name:t("tempo.apply",{count:1})},{timeout:5000}));
  await waitFor(async()=>expect(await db.tempoProgressions.count()).toBe(1));
  await waitFor(()=>expect(JSON.parse(localStorage.getItem(`virtuoso-session-task-${taskId}-1`)!).marks[0].progression?.minConfidence).toBe(5));
  await applicationCommands.tempoProgression.configure({kind:"routine",id:1},{enabled:true,successes:4,minConfidence:4,increase:{kind:"percent",value:3}});
  done();
  fireEvent.click(screen.getByRole("button",{name:t("session.saveSession")}));
  await waitFor(async()=>expect(await db.sessions.count()).toBe(1));
  const saved=(await db.sessions.toArray())[0];
  expect(saved.marks[0]).toMatchObject({bpm:68,confidence:3,targetBpm:70,progression:{cycle:1,minConfidence:5}});
  expect(saved.notes).toBe("Keep this draft");
  expect((await db.tempoProgressions.toArray())[0].cycle).toBe(2);
});

it("merges initialization into the latest marks when editing continues during acceptance",async()=>{
  const subjectId=(await db.subjects.toArray())[0].id!;
  const itemId=await db.library.add({subjectId,kind:"piece",title:"Sonata",createdAt:1});
  await db.studyRoutines.add({id:1,subjectId,groups:[],matrix:{},weeksAhead:1,repetitionCap:1,startDate:today(),createdAt:1,tempoRule:{enabled:true,successes:3,minConfidence:5,increase:{kind:"percent",value:3}},tempoRuleRevision:1});
  await db.tasks.update(taskId,{itemId,studyRoutineId:1,plan:[{bpm:70,noteVal:"quarter",layers:[],techniques:[]}]});
  let release=()=>{};const pending=new Promise<void>(resolve=>{release=resolve;});
  const accept=applicationCommands.tempoProgression.accept.bind(applicationCommands.tempoProgression);
  const delayed=vi.spyOn(applicationCommands.tempoProgression,"accept").mockImplementation(async preview=>{await pending;return accept(preview);});
  show();fireEvent.click(await screen.findByRole("button", { name: t("tempo.title") }));
  fireEvent.change(await screen.findByRole("spinbutton",{name:t("tempo.initial")}),{target:{value:"70"}});
  fireEvent.click(screen.getByRole("button",{name:t("tempo.review")}));
  fireEvent.click(await screen.findByRole("button",{name:t("tempo.apply",{count:1})},{timeout:5000}));
  await waitFor(()=>expect(delayed).toHaveBeenCalledOnce());
  done();
  fireEvent.click(await screen.findByRole("button",{name:new RegExp(`^${t("session.bpmReached")}`)}));
  fireEvent.change(await screen.findByRole("spinbutton",{name:t("session.bpmReached")}),{target:{value:"69"}});
  done();
  await rate();release();
  await waitFor(()=>expect(JSON.parse(localStorage.getItem(`virtuoso-session-task-${taskId}-1`)!).marks[0].progression?.minConfidence).toBe(5));
  const mark=JSON.parse(localStorage.getItem(`virtuoso-session-task-${taskId}-1`)!).marks[0];
  expect(mark).toMatchObject({bpm:69,confidence:4,targetBpm:70,progression:{cycle:1,minConfidence:5}});
});

it("sends the back link to the practice mode of the task when the log came from it", async () => {
  render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><MemoryRouter initialEntries={[`/log?task=${taskId}&from=practice`]}><SessionLogPage /></MemoryRouter></I18nContext.Provider>);
  const back = await screen.findByRole("link", { name: t("practice.practiceMode") });
  expect(back).toHaveAttribute("href", `/?practice=${taskId}`);
  expect(screen.queryByRole("link", { name: t("nav.today") })).not.toBeInTheDocument();
});

it("keeps the Today back link when the log did not come from practice mode", async () => {
  show();
  expect(await screen.findByRole("link", { name: t("nav.today") })).toHaveAttribute("href", "/");
});

const savedDuration = async () => { fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") })); await waitFor(async () => expect(await db.sessions.count()).toBe(1)); return (await db.sessions.toArray())[0].durationMs; };
const minutes = async () => { fireEvent.click(await screen.findByRole("button", { name: new RegExp(`^${t("session.duration").replace(/[()]/g, "\\$&")}`) })); return screen.findByRole("spinbutton", { name: t("session.duration") }); };

it("keeps the exact practice time when the minutes are left alone", async () => {
  show(false, { durationMs: 125000 });
  expect(await minutes()).toHaveValue(2);
  done();
  await rate();
  expect(await savedDuration()).toBe(125000);
});
it("stores typed minutes as milliseconds", async () => {
  show(false, { durationMs: 125000 });
  fireEvent.change(await minutes(), { target: { value: "30" } });
  done();
  await rate();
  expect(await savedDuration()).toBe(1800000);
});
it("stores no duration when the minutes are cleared", async () => {
  show(false, { durationMs: 125000 });
  fireEvent.change(await minutes(), { target: { value: "" } });
  done();
  await rate();
  expect(await savedDuration()).toBeUndefined();
});

it("keeps the typed reflections on the saved session", async () => {
  show();
  await screen.findByText("Sonata exposition");
  fireEvent.click(row("session.notes"));
  fireEvent.change(await screen.findByRole("textbox", { name: t("reflection.improved") }), { target: { value: "  runs  " } });
  fireEvent.change(screen.getByRole("textbox", { name: t("reflection.nextFocus") }), { target: { value: "bar 12" } });
  done();
  await rate();
  fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") }));
  await waitFor(async () => expect((await db.sessions.toArray())[0]).toMatchObject({ improved: "runs", nextFocus: "bar 12" }));
});

const tempoMark = { layers: [], techniques: [], bpm: 92, noteVal: "quarter" as const, confidence: 4 };
it("shows a summary after saving a tempo and goes back on Continue", async () => {
  show(false, { marks: [tempoMark] });
  fireEvent.click(await screen.findByRole("button", { name: t("session.saveSession") }));
  const dialog = await screen.findByRole("dialog", { name: t("summary.title") });
  expect(within(dialog).getByText(/92/)).toBeInTheDocument();
  fireEvent.click(within(dialog).getByRole("button", { name: t("summary.continue") }));
  await waitFor(() => expect(screen.queryByRole("dialog", { name: t("summary.title") })).not.toBeInTheDocument());
});
it("skips the summary when the profile hides it", async () => {
  await db.profile.add({ id: "me", name: "Musician", lang: "en", reminderTime: "18:00", reminderFreq: "daily", reminderDays: [], lateRecoveryDays: 2, graceDay: true, groupByPhase: false, onboarded: true, hideSessionSummary: true, createdAt: 1 });
  const success = vi.spyOn(toast, "success");
  show(false, { marks: [tempoMark] });
  await new Promise((resolve) => setTimeout(resolve, 100));
  fireEvent.click(await screen.findByRole("button", { name: t("session.saveSession") }));
  await waitFor(() => expect(success).toHaveBeenCalled());
  expect(screen.queryByRole("dialog", { name: t("summary.title") })).not.toBeInTheDocument();
});

it("has a single save button in the footer; finishing later lives in the menu", async () => {
  show();
  await screen.findByText("Sonata exposition");
  expect(screen.queryByRole("button", { name: t("draft.leave") })).not.toBeInTheDocument();
  expect(screen.getAllByRole("button", { name: t("session.saveSession") })).toHaveLength(1);
});

it("logs only the subtasks switched on and counts them", async () => {
  const subjectId = (await db.subjects.toArray())[0].id!;
  const itemId = await db.library.add({ subjectId, kind: "piece", title: "Sonata", createdAt: 1 });
  const first = await db.segments.add({ itemId, label: "Exposition", position: 0, layers: [], createdAt: 1 });
  const second = await db.segments.add({ itemId, label: "Coda", position: 1, layers: [], createdAt: 1 });
  await db.tasks.update(taskId, { itemId, plan: [{ segmentId: first, layers: [], techniques: [] }, { segmentId: second, layers: [], techniques: [] }] });
  show();
  await screen.findByRole("heading", { name: "Coda" });
  expect(screen.getByText(t("log.partsStudied", { done: 2, total: 2 }))).toBeInTheDocument();
  fireEvent.click(screen.getByRole("switch", { name: `Coda: ${t("rating.studied")}` }));
  expect(screen.getByText(t("log.partsStudied", { done: 1, total: 2 }))).toBeInTheDocument();
  fireEvent.click(within(await screen.findByRole("region", { name: "Exposition" })).getAllByRole("button", { name: /^4/ })[0]);
  fireEvent.click(screen.getByRole("button", { name: t("session.saveSession") }));
  await waitFor(async () => expect((await db.sessions.toArray())[0]?.marks.map((m) => m.segmentId)).toEqual([first]));
});
