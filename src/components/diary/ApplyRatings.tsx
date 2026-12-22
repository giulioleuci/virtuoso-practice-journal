import { toast } from "@/ui/toast";
import { RATING_KEYS, type SegmentMark } from "@/domain/entities/common";
import { missingRatings } from "@/domain/logic/sessionMetrics";
import { useI18n } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import type { MarkEditorProps } from "./markRows";
import { Div, P } from "@/ui/html";

export function ApplyRatings({ mark, marks, onChange }: Pick<MarkEditorProps, "marks" | "onChange"> & { mark: SegmentMark }) {
  const { t } = useI18n();
  if (marks.length < 2 || missingRatings(mark).length) return null;
  const replaces = marks.filter(m => RATING_KEYS.some(k => m[k] !== undefined && m[k] !== mark[k])).length;
  const apply = () => {
    const { mood, focus, relaxation, confidence } = mark;
    onChange(marks.map(m => m === mark ? m : { ...m, mood, focus, relaxation, confidence }));
    toast(t("rating.applied"), { action: { label: t("common.undo"), onClick: () => onChange(marks) } });
  };
  return (
    <Div className="space-y-1">
      <Button type="button" size="sm" variant="outline" onClick={apply}>{t("rating.applyToOthers")}</Button>
      {replaces > 0 && <P className="text-xs text-muted-foreground">{t("rating.applyReplaces", { count: replaces })}</P>}
    </Div>
  );
}
