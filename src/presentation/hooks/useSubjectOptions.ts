import { useMemo } from "react";
import type { Subject } from "@/domain/entities/common";
import type { LibraryItem } from "@/domain/entities/library";
import { getSubjectLayerLabel, getSubjectLayers } from "@/lib/domain/subjectLayers";
import { useI18n } from "@/lib/i18n";
import { useTechniques } from "./useEntities";

/** What can be picked for a subject: its work aspects and techniques, and whether a tempo makes sense (the material decides, else the subject). */
export function useSubjectOptions(subject: Subject | null | undefined, item?: LibraryItem | null) {
  const { t } = useI18n();
  const techniques = useTechniques();
  const layerOptions = useMemo(() => getSubjectLayers(subject).map((l) => ({ value: l, label: getSubjectLayerLabel(subject ?? undefined, l, t) })), [subject, t]);
  const techniqueOptions = useMemo(() => (techniques ?? []).filter((x) => x.subjectId === subject?.id).map((x) => ({ value: x.id, label: x.name })), [techniques, subject?.id]);
  const isTheory = subject?.type === "theory";
  return { isTheory, layerOptions, techniqueOptions, showTempo: item ? item.kind !== "theory" : !isTheory };
}
