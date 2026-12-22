import { StyleSheet, View } from "react-native";
import { Link } from "@/ui/router";
import { entryKey, entryLabel, members, recentRuns, snapshotLabel, type EntryRef } from "@/domain/logic/plan";
import type { Segment } from "@/domain/entities/library";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { Button } from "@/components/ui/button";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { MarkResult } from "./MarkResult";
import { Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, sizes } from "@/ui/theme";

interface Props { open: boolean; onOpenChange: (open: boolean) => void; entry: EntryRef; itemId?: number; segments?: Segment[] }

/** The last three sessions that studied this subtask, one card each. A subtask merged since shows its sections' results one by one,
 *  a section later studied inside a group shows the group's. */
export function RecentRunsSheet({ open, onOpenChange, entry, itemId, segments }: Props) {
  const { t } = useI18n();
  const title = [t("methods.lastRuns"), entryLabel(entry, segments ?? [])].filter(Boolean).join(" · ");
  return (
    <ResponsiveSheet open={open} onOpenChange={onOpenChange} title={title} footer={<Button onPress={() => onOpenChange(false)}>{t("common.close")}</Button>}>
      {open && <Runs entry={entry} itemId={itemId} />}
    </ResponsiveSheet>
  );
}

function Runs({ entry, itemId }: { entry: EntryRef; itemId?: number }) {
  const { t, lang } = useI18n();
  const sessions = usePresentationRead("sessions.studying", [itemId, members(entry)]);
  if (!sessions) return <View style={styles.panel} />;
  const runs = recentRuns(sessions, entry);
  if (!runs.length) return <Text style={styles.smallMuted}>{t("methods.lastRunsEmpty")}</Text>;
  return (
    <View style={styles.stack} role="list">
      {runs.map(({ session, marks }) => (
        <View key={session.id} style={styles.cardStack} role="listitem">
          <Link to={`/sessions/${session.id}`} hitSlop={8} textStyle={styles.numericSmallMedium}>{formatDate(session.date, lang, "weekdayShort")}</Link>
          {marks.map((mark) => {
            const label = entryKey(mark) !== entryKey(entry) ? snapshotLabel(mark, session.snapshot?.segments) : undefined;
            return (
              <View key={entryKey(mark)} style={styles.ruledStack}>
                <MarkResult mark={mark}>{label && <Text style={styles.xsMedium}>{label}</Text>}</MarkResult>
              </View>
            );
          })}
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  stack: { gap: 12 },
  cardStack: { borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.card, paddingHorizontal: 16, paddingVertical: 12, gap: 12 },
  numericSmallMedium: { fontWeight: "500", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 12, gap: 2 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
});
