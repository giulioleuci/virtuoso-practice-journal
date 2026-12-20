import { useMemo } from "react";
import { useSubjects } from "./useEntities";

export function useSubjectIndex() {
  const subjects = useSubjects();
  const subjectMap = useMemo(() => new Map((subjects ?? []).map(s => [s.id, s])), [subjects]);
  return { subjects, subjectMap };
}
