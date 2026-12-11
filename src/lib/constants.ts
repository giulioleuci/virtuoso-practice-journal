import { BookOpen, Music2, Activity, Brain } from "lucide-react";
import type { LibraryKind } from "@/domain/entities/common";
import type { SubtaskOrder } from "@/domain/entities/task";


export const LIBRARY_KINDS: { key: LibraryKind; icon: typeof BookOpen; tKey: string; tint: string }[] = [
  { key: "piece", icon: Music2, tKey: "library.kind.piece", tint: "hsl(var(--key-terracotta))" },
  { key: "study",     icon: BookOpen, tKey: "library.kind.study",   tint: "hsl(var(--key-gold))" },
  { key: "technique",  icon: Activity, tKey: "library.kind.technique", tint: "hsl(var(--key-sage))" },
  { key: "exercise", icon: BookOpen, tKey: "library.kind.exercise", tint: "hsl(var(--key-gold))" },
  { key: "theory",     icon: Brain, tKey: "library.kind.theory",      tint: "hsl(var(--key-blue))" },
];

/** i18n key naming each order subtasks can be studied in. */
export const subtaskOrderLabel = {
  library: "tasks.subtaskOrderLibrary", furthest: "tasks.subtaskOrderFurthest", alphabetical: "tasks.subtaskOrderAlphabetical", custom: "tasks.subtaskOrderCustom",
} as const satisfies Record<SubtaskOrder, string>;
