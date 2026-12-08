import { describe, it, expect, beforeEach } from "vitest";
import "fake-indexeddb/auto";
import { db } from "@/infrastructure/dexie/db";
import { THEORY_LAYERS } from "@/domain/constants/theoryLayers";
import { subjectsService } from "@/lib/services";

beforeEach(async () => {
  await db.delete();
  await db.open();
});

// ---------------------------------------------------------------------------
// create
// ---------------------------------------------------------------------------

describe("subjectsService.create", () => {
  it("inserts a subject with empty layers and returns its id", async () => {
    const id = await subjectsService.create("Piano", "instrument");
    const subject = await db.subjects.get(id);
    expect(subject).toBeDefined();
    expect(subject!.name).toBe("Piano");
    expect(subject!.type).toBe("instrument");
    expect(subject!.layers).toEqual([]);
    expect(subject!.createdAt).toBeGreaterThan(0);
  });

  it("allows creating theory subjects", async () => {
    const id = await subjectsService.create("Harmony", "theory");
    const subject = await db.subjects.get(id);
    expect(subject!.type).toBe("theory");
    expect(subject!.layers).toEqual([...THEORY_LAYERS]);
  });

  it("returns distinct ids for different subjects", async () => {
    const id1 = await subjectsService.create("Piano", "instrument");
    const id2 = await subjectsService.create("Guitar", "instrument");
    expect(id1).not.toBe(id2);
  });
});

// ---------------------------------------------------------------------------
// remove
// ---------------------------------------------------------------------------

describe("subjectsService.remove", () => {
  it("archives the subject and all its techniques atomically", async () => {
    const subjectId = await subjectsService.create("Violin", "instrument");
    await subjectsService.addTechnique(subjectId, "Spiccato");
    await subjectsService.addTechnique(subjectId, "Legato");

    expect(await db.techniques.where("subjectId").equals(subjectId).count()).toBe(2);

    await subjectsService.remove(subjectId);

    expect((await db.subjects.get(subjectId))?.deletedAt).toBeDefined();
    expect((await db.techniques.where("subjectId").equals(subjectId).toArray()).every((row) => row.deletedAt)).toBe(true);
  });

  it("does not archive techniques from other subjects", async () => {
    const id1 = await subjectsService.create("Piano", "instrument");
    const id2 = await subjectsService.create("Guitar", "instrument");
    await subjectsService.addTechnique(id2, "Fingerpicking");

    await subjectsService.remove(id1);

    expect(await db.techniques.filter((row) => !row.deletedAt).count()).toBe(1);
  });
});

// ---------------------------------------------------------------------------
// addLayer / removeLayer
// ---------------------------------------------------------------------------

describe("subjectsService.addLayer", () => {
  it("preserves default theory aspects when editing an unconfigured subject", async () => {
    const id = await db.subjects.add({ name: "Harmony", type: "theory", createdAt: 1 });
    await subjectsService.addLayer(id, "Oral explanation");
    expect((await db.subjects.get(id))!.layers).toEqual([...THEORY_LAYERS, "Oral explanation"]);
    await subjectsService.renameLayer(id, "analytical", "Analysis");
    await subjectsService.removeLayer(id, "conceptual");
    expect((await db.subjects.get(id))!.layers).toEqual(["Analysis", "aural", "compositional", "reading", "Oral explanation"]);
  });

  it("appends a layer to an empty subject", async () => {
    const id = await subjectsService.create("Piano", "instrument");
    await subjectsService.addLayer(id, "slow");

    const subject = await db.subjects.get(id);
    expect(subject!.layers).toEqual(["slow"]);
  });

  it("appends multiple distinct layers in order", async () => {
    const id = await subjectsService.create("Piano", "instrument");
    await subjectsService.addLayer(id, "slow");
    await subjectsService.addLayer(id, "hands-separate");

    const subject = await db.subjects.get(id);
    expect(subject!.layers).toEqual(["slow", "hands-separate"]);
  });

  it("is a no-op when the layer already exists", async () => {
    const id = await subjectsService.create("Piano", "instrument");
    await subjectsService.addLayer(id, "slow");
    await subjectsService.addLayer(id, "slow");

    const subject = await db.subjects.get(id);
    expect(subject!.layers).toHaveLength(1);
  });
});

describe("subjectsService.removeLayer", () => {
  it("removes the specified layer", async () => {
    const id = await subjectsService.create("Piano", "instrument");
    await subjectsService.addLayer(id, "slow");
    await subjectsService.addLayer(id, "fast");
    await subjectsService.removeLayer(id, "slow");

    const subject = await db.subjects.get(id);
    expect(subject!.layers).toEqual(["fast"]);
  });

  it("is a no-op when the layer does not exist", async () => {
    const id = await subjectsService.create("Piano", "instrument");
    await subjectsService.addLayer(id, "slow");
    await subjectsService.removeLayer(id, "nonexistent");

    const subject = await db.subjects.get(id);
    expect(subject!.layers).toEqual(["slow"]);
  });
});

// ---------------------------------------------------------------------------
// addTechnique / removeTechnique
// ---------------------------------------------------------------------------

describe("subjectsService.addTechnique", () => {
  it("creates a technique linked to the subject", async () => {
    const subjectId = await subjectsService.create("Piano", "instrument");
    const techId = await subjectsService.addTechnique(subjectId, "Staccato");

    const tech = await db.techniques.get(techId);
    expect(tech).toBeDefined();
    expect(tech!.name).toBe("Staccato");
    expect(tech!.subjectId).toBe(subjectId);
    expect(tech!.createdAt).toBeGreaterThan(0);
  });
});

describe("subjectsService.removeTechnique", () => {
  it("archives the technique and unlinks it from materials and sections", async () => {
    const subjectId = await subjectsService.create("Piano", "instrument");
    const techId = await subjectsService.addTechnique(subjectId, "Staccato");
    const itemId = await db.library.add({ subjectId, kind: "piece", title: "X", techniqueIds: [techId], createdAt: 1 } as never);
    const segmentId = await db.segments.add({ itemId, label: "A", position: 0, layers: [], techniqueIds: [techId], createdAt: 1 } as never);

    await subjectsService.removeTechnique(techId);
    expect((await db.techniques.get(techId))?.deletedAt).toBeDefined();
    expect((await db.library.get(itemId))?.techniqueIds).toEqual([]);
    expect((await db.segments.get(segmentId))?.techniqueIds).toEqual([]);
  });

  it("does not affect other techniques", async () => {
    const subjectId = await subjectsService.create("Piano", "instrument");
    const id1 = await subjectsService.addTechnique(subjectId, "Staccato");
    const id2 = await subjectsService.addTechnique(subjectId, "Legato");

    await subjectsService.removeTechnique(id1);
    expect(await db.techniques.get(id2)).toBeDefined();
  });
});

it("changes each subject’s modifier list without rewriting recorded practice", async () => {
  const piano = await subjectsService.create("Piano", "instrument");
  const guitar = await subjectsService.create("Guitar", "instrument");
  await subjectsService.setPracticeModifiers(piano, ["Dotted", "Slow"]);
  const sessionId = await db.sessions.add({
    subjectId: piano, date: "2026-03-08", createdAt: 1,
    marks: [{ layers: [], techniques: [], repetitions: [{ id: "opening", fragment: "Bars 1–2", count: 4, modifiers: ["Dotted"] }] }],
  });
  await expect(subjectsService.setPracticeModifiers(piano, ["Slow", " slow "])).rejects.toThrow();
  expect((await db.subjects.get(piano))?.practiceModifiers).toEqual(["Dotted", "Slow"]);
  await subjectsService.setPracticeModifiers(piano, ["Triplets"]);
  expect((await db.subjects.get(piano))?.practiceModifiers).toEqual(["Triplets"]);
  expect((await db.subjects.get(guitar))?.practiceModifiers).toBeUndefined();
  expect((await db.sessions.get(sessionId))?.marks[0].repetitions?.[0].modifiers).toEqual(["Dotted"]);
});
