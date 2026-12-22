import { describe, it, expect, beforeEach } from "vitest";
import "fake-indexeddb/auto";
import { db } from "@/infrastructure/dexie/db";
import { applicationCommands } from "@/lib/applicationCommands";
import { backupRepository } from "@/infrastructure/repositories/dexie/backupRepository";

beforeEach(async () => {
  await db.delete();
  await db.open();
});

describe("backup export / import", () => {
  it("round-trips every table", async () => {
    const subjectId = (await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 })) as number;
    await db.library.add({ subjectId, kind: "piece", title: "Sonata", createdAt: 2 });

    const json = await applicationCommands.backups.export.createContent();
    const parsed = JSON.parse(json);
    expect(parsed.version).toBe(6);
    expect(parsed.data.subjects).toHaveLength(1);
    expect(parsed.data.library).toHaveLength(1);

    localStorage.setItem("read:tasks.diaryDate", "{}");
    await backupRepository.wipeAll();
    expect(await db.subjects.count()).toBe(0);
    expect(localStorage.getItem("read:tasks.diaryDate")).toBeNull();

    await applicationCommands.backups.import.importContent(json);
    const subjects = await db.subjects.toArray();
    const items = await db.library.toArray();
    expect(subjects).toHaveLength(1);
    expect(subjects[0].name).toBe("Piano");
    expect(items).toHaveLength(1);
    expect(items[0].title).toBe("Sonata");
  });

  it("rejects payloads with the wrong shape", async () => {
    await expect(applicationCommands.backups.import.importContent("not json")).rejects.toThrow();
    await expect(applicationCommands.backups.import.importContent(JSON.stringify({ data: { subjects: "no" } }))).rejects.toThrow();
  });

  it("restores the default aspects from old theory backups", async () => {
    await applicationCommands.backups.import.importContent(JSON.stringify({ version: 4, data: { subjects: [
      { id: 1, name: "Harmony", type: "theory", layers: [], createdAt: 1 },
      { id: 2, name: "History", type: "theory", createdAt: 1 },
    ] } }));
    for (const subject of await db.subjects.toArray()) {
      expect(subject.layers).toEqual(["conceptual", "analytical", "aural", "compositional", "reading"]);
    }
  });

  it("round-trips customized and intentionally empty theory aspects", async () => {
    await db.subjects.bulkAdd([
      { name: "Harmony", type: "theory", layers: [], createdAt: 1 },
      { name: "History", type: "theory", layers: ["Historical context"], createdAt: 1 },
    ]);
    const backup = await applicationCommands.backups.export.createContent();
    await backupRepository.wipeAll();
    await applicationCommands.backups.import.importContent(backup);
    expect((await db.subjects.toArray()).map(subject => subject.layers)).toEqual([[], ["Historical context"]]);
  });

  it("replaces existing data entirely on import", async () => {
    await db.subjects.add({ name: "Old", type: "instrument", createdAt: 1 });
    const json = JSON.stringify({
      version: 4,
      data: { subjects: [{ id: 1, name: "New", type: "theory", createdAt: 9 }] },
    });
    await applicationCommands.backups.import.importContent(json);
    const subjects = await db.subjects.toArray();
    expect(subjects).toHaveLength(1);
    expect(subjects[0].name).toBe("New");
  });

  it("round-trips per-section marks on sessions", async () => {
    const subjectId = (await db.subjects.add({ name: "Piano", type: "instrument", createdAt: 1 })) as number;
    const itemId = (await db.library.add({ subjectId, kind: "piece", title: "Sonata", createdAt: 2 })) as number;
    const taskId = (await db.tasks.add({
      date: "2026-01-01", subjectId, itemId, title: "Sonata mvt 1", plan: [], done: true, createdAt: 3,
    })) as number;
    await db.segments.bulkAdd([{ id: 10, itemId, label: "Exposition", position: 0, layers: [], createdAt: 1 }, { id: 11, itemId, label: "Development", position: 1, layers: [], createdAt: 1 }]);
    await db.techniques.add({ id: 5, subjectId, name: "Legato", createdAt: 1 });
    await db.sessions.add({
      taskId, subjectId, itemId, linkType: "item", date: "2026-01-01",
      marks: [
        { segmentId: 10, bpm: 96, confidence: 4, layers: ["RH"], techniques: [] },
        { segmentId: 11, bpm: 72, confidence: 3, layers: [], techniques: [5] },
      ],
      snapshot: {
        taskTitle: "Sonata mvt 1", subjectName: "Piano",
        segments: [{ id: "10", label: "Exposition" }, { id: "11", label: "Development" }],
      },
      createdAt: 4,
    });

    const json = await applicationCommands.backups.export.createContent();
    await backupRepository.wipeAll();
    await applicationCommands.backups.import.importContent(json);

    const [restored] = await db.sessions.toArray();
    expect(restored?.marks.find((m) => m.segmentId === 10)?.bpm).toBe(96);
    expect(restored?.marks.find((m) => m.segmentId === 10)?.layers).toEqual(["RH"]);
    expect(restored?.marks.find((m) => m.segmentId === 11)?.techniques).toEqual([5]);
    expect(restored?.snapshot?.segments?.[0]?.label).toBe("Exposition");
  });

  it("rejects v3 and missing versions without touching existing data", async () => {
    await db.subjects.add({ name: "Existing", type: "instrument", createdAt: 1 });
    for (const version of [3, undefined]) {
      await expect(applicationCommands.backups.import.importContent(JSON.stringify({ version, data: {} }))).rejects.toThrow();
      expect((await db.subjects.toArray())[0]?.name).toBe("Existing");
    }
  });

  it("rejects unsupported future versions", async () => {
    const json = JSON.stringify({ version: 99, data: {} });
    await expect(applicationCommands.backups.import.importContent(json)).rejects.toThrow(/version/i);
  });
});

describe("deletes keep the backup restorable", () => {
  const roundTrip = async () => applicationCommands.backups.import.importContent(await applicationCommands.backups.export.createContent());

  it("after deleting a subject, a technique and an unstudied item used by a routine", async () => {
    const { subjectsService, libraryService } = await import("@/lib/services");
    const piano = await subjectsService.create("Piano", "instrument");
    const legato = await subjectsService.addTechnique(piano, "Legato");
    const kept = await libraryService.upsert({ subjectId: piano, kind: "piece", title: "Kept", techniqueIds: [legato], createdAt: 1 });
    const gone = await libraryService.upsert({ subjectId: piano, kind: "piece", title: "Gone", createdAt: 1 }, [{ label: "A", position: 0, layers: [], techniqueIds: [] }]);
    const [section] = await db.segments.where("itemId").equals(gone).primaryKeys();
    const routine = await db.studyRoutines.add({ subjectId: piano, startDate: "2026-01-05", matrix: {}, groups: [{ id: "g", name: "G", pool: [{ type: "item", id: gone }, { type: "segment", id: section as number }, { type: "item", id: kept }] }], createdAt: 1 } as never);

    await subjectsService.removeTechnique(legato);
    const removed = await libraryService.hardDelete(gone);
    expect((await db.studyRoutines.get(routine))!.groups[0].pool).toEqual([{ type: "item", id: kept }]);
    await expect(roundTrip()).resolves.toBeTruthy();

    await libraryService.restore({ id: gone, subjectId: piano, kind: "piece", title: "Gone", createdAt: 1 }, removed);
    expect((await db.studyRoutines.get(routine))!.groups[0].pool).toHaveLength(3);
    expect(await db.segments.get(section)).toBeDefined();

    const harmony = await subjectsService.create("Harmony", "theory");
    await libraryService.upsert({ subjectId: harmony, kind: "theory", title: "Chorales", createdAt: 1 });
    await subjectsService.remove(harmony);
    await expect(roundTrip()).resolves.toBeTruthy();
  });
});
