import { z } from "zod";
import type { LibraryKind } from "@/domain/entities/common";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { StudyGroup, StudyPoolEntry } from "@/domain/entities/studyRoutine";
import { TASK_IMPORTANCE } from "@/domain/entities/task";
import { db } from "@/infrastructure/dexie/db";
import { backupFiles } from "@/infrastructure/gateways/backupFiles";
import { libraryRepository } from "@/infrastructure/repositories/dexie/libraryRepository";
import { collectionRepository } from "@/infrastructure/repositories/dexie/collectionRepository";
import { studyRoutineRepository } from "@/infrastructure/repositories/dexie/studyRoutineRepository";
import { libraryKindSchema, subtaskOrderSchema } from "@/lib/schemas";

const text = (max: number) => z.string().trim().min(1).max(max);
const material = { title: text(140), composer: text(120).optional(), kind: libraryKindSchema };
const entrySchema = z.discriminatedUnion("type", [
  z.object({ type: z.literal("item"), ...material }),
  z.object({ type: z.literal("segment"), ...material, label: text(140), with: z.array(text(140)).max(20).optional() }),
  z.object({ type: z.literal("collection"), name: text(120) }),
]);
export type RoutineFileEntry = z.infer<typeof entrySchema>;

export const routineFileSchema = z.object({
  kind: z.literal("virtuoso-routine"),
  version: z.literal(1),
  routine: z.object({
    name: text(80).optional(),
    subjectName: z.string().trim().max(80),
    groups: z.array(z.object({
      name: text(80), repetitionCap: z.number().int().min(1).optional(), combine: z.boolean().optional(),
      importance: z.enum(TASK_IMPORTANCE).optional(), pool: z.array(entrySchema).max(200),
    })).min(1).max(50),
    matrix: z.record(z.string(), z.record(z.string(), z.number().int().min(0).max(20))),
    weeksAhead: z.number().int().min(1).max(52),
    repetitionCap: z.number().int().min(1).max(50),
    subtaskOrder: subtaskOrderSchema.optional(),
    adaptivity: z.enum(["uniform", "balanced", "aggressive", "obsessive"]).optional(),
    avoidBackToBack: z.boolean().optional(),
  }),
});
export type RoutineFile = z.infer<typeof routineFileSchema>;

const norm = (value?: string) => (value ?? "").trim().toLowerCase();
const same = (item: Pick<LibraryItem, "title" | "composer">, entry: { title: string; composer?: string }) => norm(item.title) === norm(entry.title) && norm(item.composer) === norm(entry.composer);

/** The routine as a portable file: materials by name, not id. Tempo rule and per-section repetitions are the owner's own and stay out. */
export async function exportRoutine(routineId: number): Promise<RoutineFile> {
  const routine = await db.studyRoutines.get(routineId);
  if (!routine) throw new Error("routine.missing");
  const items = new Map((await db.library.toArray()).map(i => [i.id!, i]));
  const sections = new Map((await db.segments.toArray()).map(s => [s.id, s]));
  const collections = new Map((await db.collections.toArray()).map(c => [c.id!, c]));
  const entryOf = (pool: StudyPoolEntry): RoutineFileEntry | undefined => {
    if (pool.type === "collection") { const c = collections.get(pool.id); return c && { type: "collection", name: c.name }; }
    const section = pool.type === "segment" ? sections.get(pool.id) : undefined;
    const item = items.get(pool.type === "segment" ? section?.itemId ?? 0 : pool.id);
    if (!item) return undefined;
    const base = { title: item.title, composer: item.composer, kind: item.kind };
    if (!section) return { type: "item", ...base };
    const together = (pool.type === "segment" ? pool.with ?? [] : []).flatMap(id => sections.get(id)?.label ?? []);
    return { type: "segment", ...base, label: section.label, with: together.length ? together : undefined };
  };
  const groups = routine.groups.map(g => ({ name: g.name, repetitionCap: g.repetitionCap, combine: g.combine, importance: g.importance, pool: g.pool.flatMap(p => entryOf(p) ?? []) }));
  const index = new Map(routine.groups.map((g, i) => [g.id, String(i)]));
  const matrix = Object.fromEntries(Object.entries(routine.matrix).map(([day, counts]) => [day, Object.fromEntries(Object.entries(counts).flatMap(([id, n]) => index.has(id) ? [[index.get(id)!, n]] : []))]));
  const subject = await db.subjects.get(routine.subjectId);
  const { name, weeksAhead, repetitionCap, subtaskOrder, adaptivity, avoidBackToBack } = routine;
  return JSON.parse(JSON.stringify({ kind: "virtuoso-routine", version: 1, routine: { name, subjectName: subject?.name ?? "", groups, matrix, weeksAhead, repetitionCap, subtaskOrder, adaptivity, avoidBackToBack } }));
}

/** Builds a routine in `subjectId` from a file, matching materials by title and composer and creating what is missing. */
export async function importRoutine(file: RoutineFile, subjectId: number, startDate: string): Promise<{ routineId: number; created: number; skipped: number }> {
  const { routine } = file;
  const items = (await libraryRepository.list()).filter(i => i.subjectId === subjectId);
  const collections = await collectionRepository.list();
  const sectionsOf = async (itemId: number): Promise<Segment[]> => (await db.segments.where("itemId").equals(itemId).toArray()).filter(s => !s.deletedAt).sort((a, b) => a.position - b.position);
  let created = 0, skipped = 0;
  // ponytail: items are created before the routine; a failed create leaves them in the library, harmless and reusable
  const itemId = async (entry: { title: string; composer?: string; kind: LibraryKind }) => {
    const found = items.find(i => same(i, entry));
    if (found) return found.id!;
    const id = await libraryRepository.upsert({ subjectId, kind: entry.kind, title: entry.title, composer: entry.composer, createdAt: Date.now() });
    items.push({ id, subjectId, kind: entry.kind, title: entry.title, composer: entry.composer, createdAt: 0 });
    created++;
    return id;
  };
  const sectionId = async (id: number, label: string) => {
    const existing = await sectionsOf(id);
    const found = existing.find(s => norm(s.label) === norm(label));
    if (found) return found.id;
    const item = (await db.library.get(id))!;
    await libraryRepository.upsert(item, [...existing.map(({ id: sid, position, barStart, barEnd, notes, label: l, targetBpm, noteVal, layers, techniqueIds }) => ({ id: sid, position, barStart, barEnd, notes, label: l, targetBpm, noteVal, layers, techniqueIds })), { label, position: existing.length, layers: [] }]);
    created++;
    return (await sectionsOf(id)).find(s => norm(s.label) === norm(label))!.id;
  };
  const resolve = async (entry: RoutineFileEntry): Promise<StudyPoolEntry | undefined> => {
    if (entry.type === "collection") {
      const found = collections.find(c => norm(c.name) === norm(entry.name));
      if (!found) { skipped++; return undefined; }
      return { type: "collection", id: found.id! };
    }
    const id = await itemId(entry);
    if (entry.type === "item") return { type: "item", id };
    const together = [];
    for (const label of entry.with ?? []) together.push(await sectionId(id, label));
    return { type: "segment", id: await sectionId(id, entry.label), with: together.length ? together : undefined };
  };
  const groups: StudyGroup[] = [], column = new Map<string, string>();
  for (const [i, g] of routine.groups.entries()) {
    const pool: StudyPoolEntry[] = [];
    for (const entry of g.pool) { const resolved = await resolve(entry); if (resolved) pool.push(resolved); }
    if (!pool.length) continue;
    const id = crypto.randomUUID();
    column.set(String(i), id);
    groups.push({ id, name: g.name, pool, repetitionCap: g.repetitionCap, combine: g.combine, importance: g.importance });
  }
  if (!groups.length) throw new Error("routine.importEmpty");
  const matrix = Object.fromEntries(Object.entries(routine.matrix).map(([day, counts]) => [day, Object.fromEntries(Object.entries(counts).flatMap(([i, n]) => column.has(i) ? [[column.get(i)!, n]] : []))]));
  const routineId = await studyRoutineRepository.create({ name: routine.name, subjectId, groups, matrix, weeksAhead: routine.weeksAhead, repetitionCap: routine.repetitionCap, subtaskOrder: routine.subtaskOrder, adaptivity: routine.adaptivity, avoidBackToBack: routine.avoidBackToBack, startDate });
  return { routineId, created, skipped };
}

const slug = (name: string) => name.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "") || "routine";
export const routineFiles = {
  export: async (routineId: number) => { const file = await exportRoutine(routineId); await backupFiles.save(`${slug(file.routine.name ?? file.routine.subjectName)}.routine.json`, JSON.stringify(file, null, 2)); },
  /** A routine file picked from the device; null when cancelled; throws when it is not a routine file. */
  async pick(): Promise<RoutineFile | null> { const raw = await backupFiles.pick(); return raw === null ? null : routineFileSchema.parse(JSON.parse(raw)); },
  import: importRoutine,
};
