/* eslint-disable no-restricted-imports -- Integration test exercises persistence through the real UI. */
import "fake-indexeddb/auto";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { I18nContext, translate } from "@/lib/i18n";
import { db } from "@/infrastructure/dexie/db";
import { NewLibraryItemSheet } from "./NewLibraryItemSheet";

const t = (key: string, vars?: Record<string, string | number>) => translate("it", key, vars);
beforeEach(async () => { vi.restoreAllMocks(); await db.delete(); await db.open(); });

describe("NewLibraryItemSheet", () => {
  it("offers translated default and custom theory aspects without changing their stored values", async () => {
    const subjectId = await db.subjects.add({ name: "Armonia", type: "theory", layers: ["analytical", "Contesto storico"], createdAt: 1 });
    const id = await db.library.add({ subjectId, kind: "theory", title: "Cadenze", createdAt: 1 });
    const segmentId = await db.segments.add({ itemId: id, label: "A", position: 0, layers: ["analytical"], createdAt: 1 });
    const item = (await db.library.get(id))!;
    const onClose = vi.fn();
    render(<I18nContext.Provider value={{ lang: "it", setLang: () => {}, t }}><NewLibraryItemSheet open onOpenChange={onClose} item={item} kind="theory" /></I18nContext.Provider>);
    fireEvent.click(await screen.findByText("A", { selector: "summary" }));
    await screen.findByRole("button", { name: t("common.removeItem", { label: "Analitico" }) });
    fireEvent.click(screen.getByRole("button", { name: t("tasks.layers") }));
    fireEvent.click(await screen.findByRole("checkbox", { name: "Contesto storico" }));
    fireEvent.keyDown(document, { key: "Escape" });
    fireEvent.click(screen.getByRole("button", { name: t("collections.saveChanges") }));
    await waitFor(() => expect(onClose).toHaveBeenCalledWith(false));
    expect((await db.segments.get(segmentId))?.layers).toEqual(["analytical", "Contesto storico"]);
  });

  it("keeps unsaved segment edits when live data refreshes", async () => {
    const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
    const id = await db.library.add({ subjectId, kind: "piece", title: "Prelude", createdAt: 1 });
    const segmentId = await db.segments.add({ itemId: id, label: "A", position: 0, layers: [], barStart: 1, barEnd: 8, createdAt: 1 });
    const item = (await db.library.get(id))!;
    render(<I18nContext.Provider value={{ lang: "it", setLang: () => {}, t }}><NewLibraryItemSheet open onOpenChange={() => {}} item={item} kind="piece" /></I18nContext.Provider>);
    await screen.findByText("A", { selector: "summary" });
    fireEvent.click(screen.getByText("A", { selector: "summary" }));
    fireEvent.change(screen.getByLabelText(t("segments.barEnd")), { target: { value: "12" } });
    await act(async () => { await db.segments.update(segmentId, { notes: "Updated in another view" }); await new Promise(resolve => setTimeout(resolve, 100)); });
    expect(screen.getByLabelText(t("segments.barEnd"))).toHaveValue(12);
  });

  it("retains the filled form on failed save, then saves stable segments and repertoire fields", async () => {
    const subjectId = await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
    const id = await db.library.add({ subjectId, kind: "study", title: "Studio n. 1", inRepertoire: true, isFavorite: true, createdAt: 1 });
    const segmentId = await db.segments.add({ itemId: id, label: "A", position: 0, layers: [], barStart: 1, barEnd: 8, createdAt: 1 });
    const item = (await db.library.get(id))!;
    const onClose = vi.fn();
    render(<I18nContext.Provider value={{ lang: "it", setLang: () => {}, t }}><NewLibraryItemSheet open onOpenChange={onClose} item={item} kind="study" /></I18nContext.Provider>);
    await waitFor(() => expect(screen.getByText("A", { selector: "summary" })).toBeInTheDocument());
    fireEvent.click(screen.getByText("A", { selector: "summary" }));
    expect(screen.getByLabelText(t("segments.barStart"))).toHaveValue(1);
    fireEvent.change(screen.getByLabelText(t("common.title")), { target: { value: "Studio n. 1 rivisto" } });
    const write = vi.spyOn(db.library, "put").mockRejectedValueOnce(new Error("Disk unavailable"));
    fireEvent.click(screen.getByRole("button", { name: t("collections.saveChanges") }));
    await waitFor(() => expect(screen.getByRole("alert")).toBeInTheDocument());
    expect(screen.getByLabelText(t("common.title"))).toHaveValue("Studio n. 1 rivisto");
    expect(screen.getByLabelText(t("segments.barEnd"))).toHaveValue(8);
    expect(onClose).not.toHaveBeenCalled();
    write.mockRestore();
    fireEvent.click(screen.getByRole("button", { name: t("collections.saveChanges") }));
    await waitFor(() => expect(onClose).toHaveBeenCalledWith(false));
    expect(await db.library.get(id)).toMatchObject({ title: "Studio n. 1 rivisto", inRepertoire: true, isFavorite: true });
    expect(await db.segments.get(segmentId)).toMatchObject({ id: segmentId, barStart: 1, barEnd: 8 });
  });
});

describe("structured technique fields", () => {
  const en = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  const show = async (structuredTechnique: boolean) => {
    vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
    await db.profile.add({ id: "me", name: "Musician", lang: "en", reminderTime: "18:00", reminderFreq: "daily", reminderDays: [], lateRecoveryDays: 2, graceDay: true, groupByPhase: false, onboarded: true, structuredTechnique, createdAt: 1 });
    await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 });
    render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t: en }}><NewLibraryItemSheet open onOpenChange={() => {}} kind="technique" /></I18nContext.Provider>);
    await screen.findByLabelText(en("common.title"));
  };
  const pick = (name: string, option: string) => {
    fireEvent.keyDown(screen.getByRole("combobox", { name }), { key: "ArrowDown" });
    fireEvent.keyDown(screen.getByRole("option", { name: option }), { key: "Enter" });
  };

  it("hides the key fields while the setting is off", async () => {
    await show(false);
    await new Promise((resolve) => setTimeout(resolve, 100));
    expect(screen.queryByRole("button", { name: en("technique.family.scale") })).not.toBeInTheDocument();
  });

  it("fills the title from the chosen scale and saves its structure", async () => {
    await show(true);
    fireEvent.click(await screen.findByRole("button", { name: en("technique.family.scale") }));
    fireEvent.click(screen.getByRole("radio", { name: "D" }));
    pick(en("technique.type"), "major");
    expect(screen.getByLabelText(en("common.title"))).toHaveValue("D major scale");
    const save = screen.getByRole("button", { name: en("library.saveToLibrary") });
    await waitFor(() => expect(save).toBeEnabled());
    fireEvent.click(save);
    await waitFor(async () => expect((await db.library.toArray())[0]?.technique).toEqual({ family: "scale", tonic: "D", type: "major" }));
    expect((await db.library.toArray())[0].title).toBe("D major scale");
  });

  it("keeps a title the musician typed", async () => {
    await show(true);
    fireEvent.change(screen.getByLabelText(en("common.title")), { target: { value: "My warm-up" } });
    fireEvent.click(await screen.findByRole("button", { name: en("technique.family.scale") }));
    expect(screen.getByLabelText(en("common.title"))).toHaveValue("My warm-up");
  });
});
