import type { LibraryKind } from "@/domain/entities/common";
import type { SubtaskOrder } from "@/domain/entities/task";


export const LIBRARY_KINDS: { key: LibraryKind; tKey: string }[] = [
  { key: "piece", tKey: "library.kind.piece" },
  { key: "study", tKey: "library.kind.study" },
  { key: "technique", tKey: "library.kind.technique" },
  { key: "exercise", tKey: "library.kind.exercise" },
  { key: "theory", tKey: "library.kind.theory" },
];

/** i18n key naming each order subtasks can be studied in. */
export const subtaskOrderLabel = {
  library: "tasks.subtaskOrderLibrary", furthest: "tasks.subtaskOrderFurthest", alphabetical: "tasks.subtaskOrderAlphabetical", custom: "tasks.subtaskOrderCustom",
} as const satisfies Record<SubtaskOrder, string>;
