import { StyleSheet, View } from "react-native";
import type { Session } from "@/domain/entities/session";
import { snapshotLabel } from "@/domain/logic/plan";
import { usePagination } from "@/hooks/usePagination";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Pager } from "@/components/shared/Pager";
import { Rows, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";

/** Paged history of session and section notes, opened from the practice menu. */
export function NotesHistory({ sessions, open, onOpenChange }: { sessions: Session[]; open: boolean; onOpenChange: (open: boolean) => void }) {
  const { t, lang } = useI18n();
  const pager = usePagination(sessions, 5);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent aria-describedby={undefined}>
        <DialogHeader><DialogTitle>{t("practice.notesHistory")}</DialogTitle></DialogHeader>
        <Rows pad={12} role="list">
          {pager.pageItems.map((s) => (
            <View key={s.id} style={styles.stack} role="listitem">
              <Text style={styles.numericSmallMedium}>{formatDate(s.date, lang, "weekdayShort")}</Text>
              {s.notes && <Text style={styles.small}>{s.notes}</Text>}
              {s.marks.filter((m) => m.notes).map((m, i) => {
                const label = snapshotLabel(m, s.snapshot?.segments);
                return (
                  <Text key={m.segmentId ?? i} style={styles.xsMuted}>
                    {label && <Text style={styles.mediumForeground}>{label}: </Text>}{m.notes}
                  </Text>
                );
              })}
            </View>
          ))}
        </Rows>
        <Pager page={pager.page} totalPages={pager.totalPages} onChange={pager.setPage} />
      </DialogContent>
    </Dialog>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 4 },
  numericSmallMedium: { fontWeight: "500", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
  small: { ...sizes.sm },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  mediumForeground: { fontWeight: "500", color: colors.foreground },
});
