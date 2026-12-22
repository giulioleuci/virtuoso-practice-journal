import { StyleSheet, View } from "react-native";
import { ChoiceGroup } from "@/components/shared/ChoiceGroup";
import { DateField } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { APPLY_MODES, scopeProblem, scopeRange, type ApplyMode, type ApplyScope } from "@/lib/domain/applyScope";
import { formatDate, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { EditSection } from "./EditSection";
import { Text } from "@/ui/elements";
import { colors, sizes } from "@/ui/theme";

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
      <Text style={styles.smallMedium}>{reach}</Text>
      {scope.mode === "custom" && (
        <View style={styles.stack}>
          <View style={styles.stack2}>
            <Label htmlFor="scope-from" textStyle={styles.xsMedium}>{t("scope.from")}</Label>
            <DateField id="scope-from" min={today()} value={scope.from ?? ""} onChange={(value) => onChange({ ...scope, from: value })} />
          </View>
          <View style={styles.stack2}>
            <Label htmlFor="scope-to" textStyle={styles.xsMedium}>{t("scope.to")}</Label>
            <DateField id="scope-to" min={scope.from || today()} value={scope.to ?? ""} onChange={(value) => onChange({ ...scope, to: value || undefined })} />
          </View>
        </View>
      )}
      <Text style={styles.xsMuted}>{t("scope.kept")}</Text>
    </EditSection>
  );
}

const styles = StyleSheet.create({
  smallMedium: { fontWeight: "500", ...sizes.sm },
  stack: { gap: 12 },
  stack2: { gap: 6 },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
});
