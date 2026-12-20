import "fake-indexeddb/auto";
import { describe, expect, it } from "vitest";
import { db } from "@/infrastructure/dexie/db";
import { applicationCommands } from "@/lib/applicationCommands";
import fixture from "../../../docs/readme-screenshots/fixture.json";
import { anchorOf, shiftBackup } from "../../../docs/readme-screenshots/load.mjs";

const backup = fixture as { exportedAt: number; data: Record<string, Record<string, unknown>[]> };
const day = (offset: number) => { const d = new Date(backup.exportedAt); d.setDate(d.getDate() + offset); return d.toLocaleDateString("sv"); };

describe("README screenshot fixture", () => {
  it("is a valid backup, and the app loads it", async () => {
    await db.delete(); await db.open();
    await applicationCommands.backups.import.importContent(JSON.stringify(fixture));
    expect(await db.tasks.count()).toBe(backup.data.tasks.length);
    expect(await db.tasks.where("date").equals(anchorOf(backup)).count()).toBeGreaterThan(0);
  });

  it("moves every date and weekday rule together, so the fixture's day lands on any real day", () => {
    const moved = shiftBackup(backup, 3);
    const anchorTasks = backup.data.tasks.filter((t) => t.date === anchorOf(backup)).length;
    expect(moved.data.tasks.filter((t: { date: string }) => t.date === day(3)).length).toBe(anchorTasks);
    const lessons = (b: typeof backup) => b.data.recurrences.flatMap((r) => (r.schedules as { dayOfWeek: number }[]).map((s) => s.dayOfWeek));
    expect(lessons(moved)).toEqual(lessons(backup).map((d) => (d + 3) % 7));
  });

  it("keeps lessons off the fixture's day, so Today opens on the tasks", () => {
    const weekday = new Date(backup.exportedAt).getDay();
    expect(backup.data.recurrences.flatMap((r) => r.schedules as { dayOfWeek: number }[]).some((s) => s.dayOfWeek === weekday)).toBe(false);
  });
});
