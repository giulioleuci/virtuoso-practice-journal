/* eslint-disable no-restricted-imports -- Presets live in the stored profile. */
import "fake-indexeddb/auto";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { toast } from "sonner";
import { db } from "@/infrastructure/dexie/db";
import { backupFiles } from "@/infrastructure/gateways/backupFiles";
import { I18nContext, translate } from "@/lib/i18n";
import { profileService } from "@/lib/services";
import type { MetronomePreset } from "@/domain/entities/profile";
import { PresetsSheet } from "./MetronomePresets";

const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
const current = { bpm: 92, beatsPerBar: 4, meter: "simple" as const, click: "all" as const };
const profile = { id: "me" as const, name: "Musician", lang: "en" as const, reminderTime: "18:00", reminderFreq: "daily" as const, reminderDays: [], lateRecoveryDays: 2, graceDay: true, groupByPhase: false, onboarded: true, createdAt: 1 };
beforeEach(async () => {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await db.delete(); await db.open();
});
afterEach(() => { cleanup(); vi.restoreAllMocks(); vi.unstubAllGlobals(); });
const show = (onLoad = vi.fn()) => render(<I18nContext.Provider value={{ lang: "en", setLang: () => {}, t }}><PresetsSheet open onOpenChange={() => {}} current={current} onLoad={onLoad} /></I18nContext.Provider>);

it("saves the current setup with a suggested name", async () => {
  await db.profile.add(profile);
  const update = vi.spyOn(profileService, "update");
  show();
  fireEvent.click(await screen.findByRole("button", { name: t("presets.save") }));
  await waitFor(() => expect(update).toHaveBeenCalled());
  const [{ metronomePresets }] = update.mock.calls[0] as [{ metronomePresets: MetronomePreset[] }];
  expect(metronomePresets).toHaveLength(1);
  expect(metronomePresets[0]).toMatchObject({ name: "4 beats · Simple · 92 BPM", bpm: 92, beatsPerBar: 4, meter: "simple", click: "all" });
});

it("loads a preset", async () => {
  const preset: MetronomePreset = { id: "p1", name: "Etude", bpm: 70, beatsPerBar: 3, meter: "compound", click: "first" };
  await db.profile.add({ ...profile, metronomePresets: [preset] });
  const onLoad = vi.fn();
  show(onLoad);
  fireEvent.click(await screen.findByRole("button", { name: /^Etude/ }));
  expect(onLoad).toHaveBeenCalledWith(preset);
});

it("rejects a malformed preset file", async () => {
  await db.profile.add(profile);
  const update = vi.spyOn(profileService, "update");
  const error = vi.spyOn(toast, "error");
  vi.spyOn(backupFiles, "pick").mockResolvedValue('{"kind":"x"}');
  show();
  fireEvent.click(await screen.findByRole("button", { name: t("presets.import") }));
  await waitFor(() => expect(error).toHaveBeenCalledWith(t("presets.importInvalid")));
  expect(update).not.toHaveBeenCalled();
});
