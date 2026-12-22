import { inline } from "@/ui/html";
import type { PieceEvidence } from "@/domain/logic/readiness";
import { formatDate } from "@/lib/date";
import { useI18n } from "@/lib/i18n";

/** How much of a piece has been rated and when it was last studied, as one line of text. */
export const EvidenceCoverage = inline(function EvidenceCoverage({ evidence }: { evidence: PieceEvidence }) {
  const { t, lang } = useI18n();
  return <>{[
    evidence.total ? t("evidence.rated", { rated: evidence.rated, total: evidence.total }) : t("evidence.whole"),
    evidence.lastStudied ? t("evidence.lastStudied", { date: formatDate(evidence.lastStudied, lang, "dayMonth") }) : t("evidence.never"),
  ].join(" · ")}</>;
});
