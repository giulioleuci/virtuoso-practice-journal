import { ChoiceGroup } from "@/components/shared/ChoiceGroup";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { APPLY_MODES, scopeProblem, scopeRange, type ApplyMode, type ApplyScope } from "@/lib/domain/applyScope";
import { formatDate, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { EditSection } from "./EditSection";
import { P, Div } from "@/ui/html";

/** "From when does this edit apply": a row and its sheet, shared by the routine editor and the recurring-task editor. `day` is the current day of the edit. */
export function ApplyScopeSection({ scope, onChange, day, id }: { scope: ApplyScope; onChange: (scope: ApplyScope) => void; day: string; id?: string }) {
  const { t, lang } = useI18n();
  const range = scopeRange(scope, day);
  const show = (date: string) => formatDate(date, lang, "medium");
  const reach = range.to
    ? range.to === range.from ? t("scope.rangeOnly", { day: show(range.from) }) : t("scope.rangeBetween", { from: show(range.from), to: show(range.to) })
    : t("scope.rangeFrom", { from: show(range.from) });
  const problem = scopeProblem(scope);
  const choose = (mode: ApplyMode) => onChange({ ...scope, mode, from: mode === "custom" ? scope.from ?? scopeRange(scope, day).from : scope.from });
  return (
    <EditSection id={id} label={t("scope.label")} summary={`${t(`scope.${scope.mode}`)} · ${reach}`} hint={problem && t(`scope.${problem}`)} description={t("scope.day", { day: show(day) })}>
      <ChoiceGroup label={t("scope.label")} columns={2} value={scope.mode} onChange={choose} options={APPLY_MODES.map((mode) => ({ value: mode, label: t(`scope.${mode}`) }))} />
      <P className="text-sm font-medium">{reach}</P>
      {scope.mode === "custom" && (
        <Div className="grid gap-3">
          <Div className="grid gap-1.5">
            <Label htmlFor="scope-from" className="text-xs font-medium">{t("scope.from")}</Label>
            <Input id="scope-from" type="date" min={today()} value={scope.from ?? ""} onChange={(e) => onChange({ ...scope, from: e.target.value })} />
          </Div>
          <Div className="grid gap-1.5">
            <Label htmlFor="scope-to" className="text-xs font-medium">{t("scope.to")}</Label>
            <Input id="scope-to" type="date" min={scope.from || today()} value={scope.to ?? ""} onChange={(e) => onChange({ ...scope, to: e.target.value || undefined })} />
          </Div>
        </Div>
      )}
      <P className="text-xs text-muted-foreground">{t("scope.kept")}</P>
    </EditSection>
  );
}
