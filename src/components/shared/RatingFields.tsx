import type { SegmentMark } from "@/domain/entities/common";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { Heart } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { Textarea } from "@/components/ui/textarea";
import { RatingScale } from "./RatingScale";
import { Details, Grid, Slot, Summary } from "@/ui/elements";
import { colors, sizes, useWide } from "@/ui/theme";

/** Mood, focus, relaxation (hearts) and confidence of one section. Confidence is required for a new session, relaxation only when the section's progression rule counts it, mood and focus never.
 *  `compact` is practice mode: "How did it go?" and "How relaxed were you?" each on a single row, the optional extras folded below. */
export function RatingFields({ mark, onChange, requireRatings = true, showErrors = false, compact = false, part, children }: { mark: SegmentMark; onChange: (patch: Partial<SegmentMark>) => void; requireRatings?: boolean; showErrors?: boolean; compact?: boolean; part?: "confidence" | "extras"; children?: ReactNode }) {
  const wide = useWide();
  const relaxationRequired = requireRatings && mark.progression?.minRelaxation !== undefined;
  const { t } = useI18n();
  const scale = (key: "confidence" | "mood" | "focus" | "relaxation") => {
    const labels = [1, 2, 3, 4, 5].map((n) => t(`rating.${key}.${n}`));
    const name = key === "confidence" ? t("session.confidenceLabel") : t(`rating.${key}`);
    return <RatingScale key={key} label={compact && key === "confidence" ? t("practice.howDidItGo") : compact && key === "relaxation" ? t("practice.howRelaxed") : name} name={name} labels={labels} value={mark[key]}
      onChange={(value) => onChange({ [key]: value })} unanswered={t("rating.unanswered")}
      scaleHint={t("rating.scaleHint", { low: labels[0], high: labels[4] })} clearLabel={t("rating.clear")} required={key === "relaxation" ? relaxationRequired : requireRatings && key === "confidence"} showError={showErrors} compact={compact}
      {...(key === "relaxation" && { icon: Heart, tone: "text-key-sage" })} />;
  };
  // The log page splits the compact form: the stars stay on the card, the optional rest opens from its "Other" row.
  const note = <Textarea maxLength={2000} aria-label={t("rating.sectionNote")} value={mark.notes ?? ""} placeholder={t("rating.sectionNote")} onChangeText={(value) => onChange({ notes: value || undefined })} />;
  if (compact && part === "confidence") return <View>{scale("confidence")}{scale("relaxation")}</View>;
  if (compact && part === "extras") return <View style={styles.stack}>{scale("mood")}{scale("focus")}{note}</View>;
  // In practice the question stays on one line; mood, focus and a note share one optional fold below it.
  if (compact) return (
    <View>
      {scale("confidence")}
      {scale("relaxation")}
      <Details open={!!(mark.mood || mark.focus || mark.notes)} style={styles.ruled}>
        <Summary style={[styles.box, wide && styles.boxWide]} hitSlop={8} textStyle={styles.smallMediumMuted}>{t("rating.moreDetails")}</Summary>
        <View style={styles.stack2}>
          {scale("mood")}{scale("focus")}
          {note}
        </View>
      </Details>
    </View>
  );
  return (
    <View style={styles.stack3}>
      {scale("confidence")}
      {scale("relaxation")}
      <Slot>{children}</Slot>
      <Details style={styles.ruled2}>
        <Summary style={styles.boxWide} textStyle={styles.smallMediumMuted}>{t("rating.optionalContext")}</Summary>
        <Grid style={styles.spaced} columns={wide ? 2 : 1} gap={16}>{scale("mood")}{scale("focus")}</Grid>
      </Details>
      <Details open={!!mark.notes} style={styles.ruled2}>
        <Summary style={styles.boxWide} textStyle={styles.smallMediumMuted}>{t("rating.sectionNote")}</Summary>
        <Textarea maxLength={2000} aria-label={t("rating.sectionNote")} value={mark.notes ?? ""} placeholder={t("session.notesPlaceholder")} onChangeText={(value) => onChange({ notes: value || undefined })} />
      </Details>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: 4 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  box: { minHeight: 32, paddingVertical: 6 },
  boxWide: { minHeight: 44, paddingVertical: 12 },
  smallMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.sm },
  stack2: { paddingBottom: 8, gap: 4 },
  stack3: { gap: 16 },
  ruled2: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 12 },
  spaced: { marginTop: 12 },
});
