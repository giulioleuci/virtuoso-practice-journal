import { useMemo } from "react";
import { EmptyState } from "@/components/shared/EmptyState";
import { useI18n } from "@/lib/i18n";
import { LESSON_QUOTES, pickQuote } from "@/lib/quotes";
import { useRecurrences } from "@/presentation/hooks/useEntities";
import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { Div } from "@/ui/html";

export function useTeacherSchedule(onAdd: () => void) {
  const { t, lang } = useI18n();
  const recurrences = useRecurrences();
  const { subjects, subjectMap } = useSubjectIndex();
  const quote = useMemo(() => pickQuote(LESSON_QUOTES, lang), [lang]);
  const empty = recurrences === undefined || subjects === undefined
    ? <Div className="paper-skeleton h-40 w-full" />
    : !recurrences.length && <EmptyState hint={t("lessons.empty")} quote={quote} cta={{ label: t("lessons.addRecurrence"), onClick: onAdd }} />;
  return { recurrences, subjectMap, empty };
}
