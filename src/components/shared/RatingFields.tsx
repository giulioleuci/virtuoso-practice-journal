import type { SegmentMark } from "@/domain/entities/common";
import type { ReactNode } from "react";
import { Heart } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { Textarea } from "@/components/ui/textarea";
import { RatingScale } from "./RatingScale";
import { Div, Details, Summary } from "@/ui/html";

/** Mood, focus, relaxation (hearts) and confidence of one section. Confidence is required for a new session, relaxation only when the section's progression rule counts it, mood and focus never.
 *  `compact` is practice mode: "How did it go?" and "How relaxed were you?" each on a single row, the optional extras folded below. */
export function RatingFields({ mark, onChange, requireRatings = true, showErrors = false, compact = false, part, children }: { mark: SegmentMark; onChange: (patch: Partial<SegmentMark>) => void; requireRatings?: boolean; showErrors?: boolean; compact?: boolean; part?: "confidence" | "extras"; children?: ReactNode }) {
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
  const note = <Textarea rows={2} maxLength={2000} aria-label={t("rating.sectionNote")} value={mark.notes ?? ""} onChange={(e) => onChange({ notes: e.target.value || undefined })} placeholder={t("rating.sectionNote")} />;
  if (compact && part === "confidence") return <Div>{scale("confidence")}{scale("relaxation")}</Div>;
  if (compact && part === "extras") return <Div className="space-y-1">{scale("mood")}{scale("focus")}{note}</Div>;
  // In practice the question stays on one line; mood, focus and a note share one optional fold below it.
  if (compact) return (
    <Div>
      {scale("confidence")}
      {scale("relaxation")}
      <Details open={!!(mark.mood || mark.focus || mark.notes)} className="border-t border-border">
        <Summary className="tap-44 min-h-11 cursor-pointer py-3 text-sm font-medium text-muted-foreground hover:text-foreground max-[699px]:min-h-8 max-[699px]:py-1.5">{t("rating.moreDetails")}</Summary>
        <Div className="space-y-1 pb-2">
          {scale("mood")}{scale("focus")}
          {note}
        </Div>
      </Details>
    </Div>
  );
  return (
    <Div className="space-y-4">
      {scale("confidence")}
      {scale("relaxation")}
      {children}
      <Details className="border-t border-border pt-3">
        <Summary className="min-h-11 cursor-pointer py-3 text-sm font-medium text-muted-foreground hover:text-foreground">{t("rating.optionalContext")}</Summary>
        <Div className="mt-3 grid gap-4 sm:grid-cols-2">{scale("mood")}{scale("focus")}</Div>
      </Details>
      <Details open={!!mark.notes} className="border-t border-border pt-3">
        <Summary className="min-h-11 cursor-pointer py-3 text-sm font-medium text-muted-foreground hover:text-foreground">{t("rating.sectionNote")}</Summary>
        <Textarea rows={2} maxLength={2000} aria-label={t("rating.sectionNote")} value={mark.notes ?? ""} onChange={(e) => onChange({ notes: e.target.value || undefined })} placeholder={t("session.notesPlaceholder")} />
      </Details>
    </Div>
  );
}
