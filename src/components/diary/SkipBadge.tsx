import { StyleSheet, View } from "react-native";
import { CalendarOff, CircleDashed, CircleDotDashed, CircleSlash, History } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { skipLevel, type SkipAlert, type SkipLevels, type SkipRun } from "@/domain/logic/skipAlert";
import { Text } from "@/ui/elements";
import { colors, fonts, radius, sizes } from "@/ui/theme";

const TONE = [undefined, colors.info, colors.warning, colors.destructive];
const kindOf = (run: SkipRun) => run.partial === 0 ? "Full" : run.partial === run.count ? "Partial" : "Mixed";

/**
 * Margin note on today's card: earlier occurrences went unexecuted (whole, or only some subtasks).
 * A run right before today gets the loud badge (icon = kind, pips = severity); otherwise skips within the look-back window
 * get a quiet grey italic line, so a past slip never reads like a current one.
 */
export function SkipBadge({ alert, levels, section, label }: { alert: SkipAlert; levels?: SkipLevels; section?: boolean; label?: string }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  const name = label ?? t("diary.skipSectionFallback");
  if (alert.unplanned) {
    // Only subtasks today's task no longer plans were left out: say so, in the quiet style, never as a current slip.
    const run = alert.count > 0, count = run ? alert.count : alert.recent?.count;
    if (!count) return null;
    return (
      <View data-skip-unplanned style={styles.row}>
        <CalendarOff size={12} color={colors.mutedForeground} />
        <Text style={styles.xsMuted}>{t(run ? "diary.skipOff" : "diary.skipOffRecent", { count })}</Text>
      </View>
    );
  }
  if (level) {
    const kind = section ? "Full" : kindOf(alert);
    const Icon = kind === "Full" ? CircleSlash : kind === "Partial" ? CircleDashed : CircleDotDashed;
    return (
      <View data-skip-level={level} style={styles.row2}>
        <Icon size={14} color={TONE[level]} />
        <View aria-hidden style={styles.row3}>
          {[1, 2, 3].map((n) => <View key={n} style={[styles.pip, { backgroundColor: TONE[level] }, n > level && styles.pipOff]} />)}
        </View>
        {section ? <Text style={[styles.numericXsMedium, { color: TONE[level] }]}>{t("diary.skipSection", { count: alert.count, label: name })}</Text> : <Text style={[styles.numericXsMedium, { color: TONE[level] }]}>{t(`diary.skip${kind}`, { count: alert.count, partial: alert.partial })}</Text>}
      </View>
    );
  }
  const { recent } = alert;
  if (!recent) return null;
  return (
    <View data-skip-recent style={styles.row}>
      <History size={12} color={colors.mutedForeground} />
      {section ? <Text style={styles.xsMuted}>{t("diary.skipSectionRecent", { count: recent.count, label: name })}</Text> : <Text style={styles.xsMuted}>{t(`diary.skipRecent${kindOf(recent)}`, { count: recent.count, partial: recent.partial })}</Text>}
    </View>
  );
}

/** Icon-only cue for a subtask chip: loud and level-coloured for a run, quiet grey for skips further back. */
export function SkipMark({ alert, levels, label }: { alert: SkipAlert; levels?: SkipLevels; label?: string }) {
  const { t } = useI18n();
  const level = skipLevel(alert.count, levels);
  const name = label ?? t("diary.skipSectionFallback");
  if (level) return <CircleSlash aria-label={t("diary.skipSection", { count: alert.count, label: name })} size={12} color={TONE[level]} />;
  if (!alert.recent) return null;
  return <History aria-label={t("diary.skipSectionRecent", { count: alert.recent.count, label: name })} size={12} color={colors.mutedForeground} />;
}

const styles = StyleSheet.create({
  row: { alignSelf: "flex-start", alignItems: "center", flexDirection: "row", gap: 4 },
  xsMuted: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.xs, flexShrink: 1 },
  row2: { alignSelf: "flex-start", alignItems: "center", paddingVertical: 2, flexDirection: "row", gap: 6 },
  row3: { flexDirection: "row", gap: 2, flexShrink: 1 },
  pip: { height: 6, width: 6, borderRadius: radius.full },
  pipOff: { opacity: 0.25 },
  numericXsMedium: { fontWeight: "500", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs, flexShrink: 1 },
});
