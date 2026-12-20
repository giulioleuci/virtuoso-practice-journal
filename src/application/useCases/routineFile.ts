import { z } from "zod";
import { TASK_IMPORTANCE } from "@/domain/entities/task";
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
