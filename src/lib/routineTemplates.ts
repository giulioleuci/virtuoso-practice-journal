import type { RoutineFile } from "@/application/useCases/routineFile";

type T = (key: string) => string;
const week = (days: number[], groups: number) => Object.fromEntries(days.map((d) => [String(d), Object.fromEntries(Array.from({ length: groups }, (_, i) => [String(i), 1]))]));
const technique = (title: string) => ({ type: "item", kind: "technique", title }) as const;
const exercise = (title: string) => ({ type: "item", kind: "exercise", title }) as const;
const base = { subjectName: "", weeksAhead: 2, repetitionCap: 5 };

/** Ready-made starting points; weekday keys 0 = Sunday. */
export const ROUTINE_TEMPLATES: { id: "technique" | "reading"; file: (t: T) => RoutineFile }[] = [
  { id: "technique", file: (t) => ({ kind: "virtuoso-routine", version: 1, routine: { ...base, name: t("template.technique"),
    groups: [{ name: t("template.warmup"), pool: [technique(t("template.warmup"))] }, { name: t("library.kind.technique"), pool: [technique(t("template.scales")), technique(t("template.arpeggios"))] }],
    matrix: week([1, 2, 3, 4, 5], 2) } }) },
  { id: "reading", file: (t) => ({ kind: "virtuoso-routine", version: 1, routine: { ...base, name: t("template.reading"),
    groups: [{ name: t("template.reading"), pool: [exercise(t("template.sightReading")), exercise(t("template.rhythm"))] }],
    matrix: week([2, 4, 6], 1) } }) },
];
