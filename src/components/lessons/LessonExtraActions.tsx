import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useNavigate } from "@/ui/router";
import { MessageCircleQuestion, FileText } from "@/ui/icons";
import { useLibrary, useHelpRequests } from "@/presentation/hooks/useEntities";
import { TeacherRecapSheet } from "@/components/lessons/TeacherRecapSheet";
import { useI18n } from "@/lib/i18n";
import { Press, Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

interface Props {
  subjectId: number;
}

/** Secondary row of lesson-card actions: open questions for the subject + weekly summary. */
export function LessonExtraActions({ subjectId }: Props) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [recapOpen, setRecapOpen] = useState(false);
  const helpRequests = useHelpRequests();
  const items = useLibrary();

  const openCount = useMemo(() => {
    const bySubject = new Map((items ?? []).map((i) => [i.id, i.subjectId]));
    return (helpRequests ?? []).filter((h) => !h.resolved && h.itemId !== undefined && bySubject.get(h.itemId) === subjectId).length;
  }, [helpRequests, items, subjectId]);


  return (
    <>
      <View style={styles.rowWrap}>
        <Press onPress={() => setRecapOpen(true)} style={styles.row} textStyle={styles.smallMediumPrimary}>
          <MessageCircleQuestion /> {t("lessons.questionsShort")}
          {openCount > 0 && (
            <Text style={styles.numericXsPrimaryForeground}>{openCount}</Text>
          )}
        </Press>
        <Press onPress={() => navigate(`/print/weekly?subject=${subjectId}`)} style={styles.row} textStyle={styles.smallMediumPrimary}>
          <FileText /> {t("lessons.summaryShort")}
        </Press>
      </View>
      {recapOpen && <TeacherRecapSheet open onOpenChange={setRecapOpen} subjectId={subjectId} />}
    </>
  );
}

const styles = StyleSheet.create({
  rowWrap: { flexWrap: "wrap", alignItems: "center", flexDirection: "row", columnGap: 20 },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 6, flexShrink: 1 },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  numericXsPrimaryForeground: { fontFamily: fonts.numeric, color: colors.primaryForeground, ...sizes.xs, borderRadius: radius.full, backgroundColor: colors.primary, paddingHorizontal: 6, paddingVertical: 2, flexShrink: 1 },
});
