import "fake-indexeddb/auto";
import { beforeEach, describe, expect, it } from "vitest";
import { db } from "@/infrastructure/dexie/db";
import { translate } from "@/lib/i18n";
import { ROUTINE_TEMPLATES } from "@/lib/routineTemplates";
import { exportRoutine, importRoutine } from "@/infrastructure/gateways/routineFiles";
import { routineFileSchema } from "./routineFile";
import { studyRoutineRepository } from "@/infrastructure/repositories/dexie/studyRoutineRepository";

beforeEach(async () => { await db.delete(); await db.open(); });

const subject = (name: string) => db.subjects.add({ name, type: "instrument", createdAt: 1 }) as Promise<number>;
async function seed() {
  const piano = await subject("Piano");
  const study = await db.library.add({ subjectId: piano, kind: "study", title: "Etude", composer: "Czerny", createdAt: 1 }) as number;
  const section = await db.segments.add({ itemId: study, label: "Bars 1-8", position: 0, layers: [], createdAt: 1 }) as number;
  const scales = await db.library.add({ subjectId: piano, kind: "technique", title: "Scales", createdAt: 1 }) as number;
  const collection = await db.collections.add({ kind: "collection", name: "Hanon", createdAt: 1, updatedAt: 1 }) as number;
  const routineId = await studyRoutineRepository.create({
    name: "Daily", subjectId: piano, weeksAhead: 1, repetitionCap: 3, startDate: "2026-12-14", avoidBackToBack: true,
    groups: [
      { id: "g1", name: "Technique", pool: [{ type: "item", id: scales }, { type: "collection", id: collection }] },
      { id: "g2", name: "Pieces", pool: [{ type: "segment", id: section }] },
    ],
    matrix: { "1": { g1: 1, g2: 1 }, "3": { g1: 1 } },
  });
  return { piano, study, section, scales, routineId };
}

describe("routine files", () => {
  it("round-trips into the same subject without creating anything", async () => {
    const { piano, study, section, scales, routineId } = await seed();
    const file = await exportRoutine(routineId);
    expect(routineFileSchema.safeParse(file).success).toBe(true);
    const items = await db.library.count();
    const imported = await importRoutine(file, piano, "2026-12-14");
    expect(imported).toMatchObject({ created: 0, skipped: 0 });
    expect(await db.library.count()).toBe(items);
    const routine = (await db.studyRoutines.get(imported.routineId))!;
    expect(routine.groups.flatMap(g => g.pool.map(p => `${p.type}${p.id}`))).toEqual([`item${scales}`, expect.stringMatching(/^collection/), `segment${section}`]);
    expect(study).toBeGreaterThan(0);
    expect(Object.keys(routine.matrix["1"])).toEqual(routine.groups.map(g => g.id));
  });

  it("leaves the tempo rule and per-section repetitions out of the file", async () => {
    const { routineId } = await seed();
    expect(JSON.stringify(await exportRoutine(routineId))).not.toMatch(/tempoRule|repetitions/);
  });

  it("creates missing items and sections in another subject", async () => {
    const { routineId } = await seed();
    const cello = await subject("Cello");
    await db.collections.add({ kind: "collection", name: "Hanon", createdAt: 1, updatedAt: 1 });
    const result = await importRoutine(await exportRoutine(routineId), cello, "2026-12-14");
    expect(result.created).toBe(3); // Scales, Etude, and its missing section
    expect((await db.library.where("subjectId").equals(cello).toArray()).map(i => i.title).sort()).toEqual(["Etude", "Scales"]);
    expect((await db.segments.toArray()).filter(s => s.label === "Bars 1-8")).toHaveLength(2);
  });

  it("skips unknown collections and drops empty groups", async () => {
    const { piano, routineId } = await seed();
    const file = await exportRoutine(routineId);
    file.routine.groups[0].pool = [{ type: "collection", name: "Nope" }];
    const result = await importRoutine(file, piano, "2026-12-14");
    expect(result.skipped).toBe(1);
    expect((await db.studyRoutines.get(result.routineId))!.groups).toHaveLength(1);
    file.routine.groups.pop();
    await expect(importRoutine(file, piano, "2026-12-14")).rejects.toThrow("routine.importEmpty");
  });

  it("rejects a malformed file", () => {
    expect(routineFileSchema.safeParse({ kind: "virtuoso-routine", version: 2 }).success).toBe(false);
  });

  it("builds valid template files", () => {
    for (const template of ROUTINE_TEMPLATES) expect(routineFileSchema.safeParse(template.file((key) => translate("en", key))).success).toBe(true);
  });
});
