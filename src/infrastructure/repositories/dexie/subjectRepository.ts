import { db } from "@/infrastructure/dexie/db";
import type { ColorKey, Subject } from "@/domain/entities/common";
import { now } from "@/lib/date";
import { practiceModifiersSchema } from "@/lib/schemas";
import { getSubjectLayers } from "@/lib/domain/subjectLayers";

export const subjectRepository = {
  create: (name: string, type: Subject["type"]) => db.subjects.add({ name, type, layers: getSubjectLayers({ type }), createdAt: now() }) as Promise<number>,
  // Soft deletes: materials, plans and history keep pointing at these rows, and backups validate those references.
  async remove(subjectId: number) { await db.transaction("rw", db.subjects, db.techniques, async () => { const ts = now(); await db.techniques.where("subjectId").equals(subjectId).modify({ deletedAt: ts }); await db.subjects.update(subjectId, { deletedAt: ts }); }); },
  async addLayer(subjectId: number, layer: string) { const subject = await db.subjects.get(subjectId); if (subject && !getSubjectLayers(subject).includes(layer)) await db.subjects.update(subjectId, { layers: [...getSubjectLayers(subject), layer] }); },
  async removeLayer(subjectId: number, layer: string) { const subject = await db.subjects.get(subjectId); if (subject) await db.subjects.update(subjectId, { layers: getSubjectLayers(subject).filter((value) => value !== layer) }); },
  addTechnique: (subjectId: number, name: string) => db.techniques.add({ subjectId, name, createdAt: now() }) as Promise<number>,
  /** Materials and sections drop the technique so they stay editable; plans and history keep it. */
  async removeTechnique(id: number) {
    await db.transaction("rw", db.techniques, db.library, db.segments, async () => {
      const drop = (row: { techniqueIds?: number[] }) => { if (row.techniqueIds?.includes(id)) row.techniqueIds = row.techniqueIds.filter((value) => value !== id); };
      await db.library.toCollection().modify(drop);
      await db.segments.toCollection().modify(drop);
      await db.techniques.update(id, { deletedAt: now() });
    });
  },
  rename: async (subjectId: number, name: string) => { await db.subjects.update(subjectId, { name }); },
  async setPracticeModifiers(subjectId: number, names: string[]) {
    const practiceModifiers = practiceModifiersSchema.parse(names);
    if (!await db.subjects.update(subjectId, { practiceModifiers })) throw new Error("Missing subject");
  },
  setColor: async (subjectId: number, color: ColorKey) => { await db.subjects.update(subjectId, { color, customColor: undefined }); },
  setCustomColor: async (subjectId: number, customColor: string | undefined) => { await db.subjects.update(subjectId, { customColor }); },
  async renameLayer(subjectId: number, oldName: string, newName: string) { const subject = await db.subjects.get(subjectId); if (subject) await db.subjects.update(subjectId, { layers: getSubjectLayers(subject).map((value) => value === oldName ? newName : value) }); },
  renameTechnique: async (id: number, name: string) => { await db.techniques.update(id, { name }); },
};
