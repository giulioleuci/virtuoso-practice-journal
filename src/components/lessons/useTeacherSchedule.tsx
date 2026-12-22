import { useMemo } from "react";
import { StyleSheet, View } from "react-native";
import { EmptyState } from "@/components/shared/EmptyState";
import { useI18n } from "@/lib/i18n";
import { LESSON_QUOTES, pickQuote } from "@/lib/quotes";
import { useRecurrences } from "@/presentation/hooks/useEntities";
import { useSubjectIndex } from "@/presentation/hooks/useSubjectIndex";
import { alpha, colors, radius } from "@/ui/theme";

export function useTeacherSchedule(onAdd: () => void) {
  const { t, lang } = useI18n();
  const recurrences = useRecurrences();
  const { subjects, subjectMap } = useSubjectIndex();
  const quote = useMemo(() => pickQuote(LESSON_QUOTES, lang), [lang]);
  const empty = recurrences === undefined || subjects === undefined
    ? <View style={styles.panel} />
    : !recurrences.length && <EmptyState hint={t("lessons.empty")} quote={quote} cta={{ label: t("lessons.addRecurrence"), onPress: onAdd }} />;
  return { recurrences, subjectMap, empty };
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
});
