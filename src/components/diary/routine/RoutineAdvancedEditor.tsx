import { StyleSheet, View } from "react-native";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { DateField, Input } from "@/components/ui/input";
import { Switch } from "@/components/ui/switch";
import type { StudyAdaptivity } from "@/domain/entities/studyRoutine";
import { TempoProgressionFields } from "../TempoProgressionFields";
import { SkipLevelsFields } from "../SkipLevelsFields";
import type { RoutineDraft } from "./useRoutineDraft";
import { Rows, Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

const name = (l: string) => `${l[0].toUpperCase()}${l.slice(1)}`;

/** Sheet content: when and how long the routine generates, how it picks, the tempo rule and the skip alert. */
export function RoutineAdvancedEditor({ d }: { d: RoutineDraft }) {
  const { t } = d;
  return (
    <>
      <Rows style={styles.ruled}>
        <LabelRow style={styles.rowBetween} textStyle={styles.smallMedium}>{t("studyRoutine.startDate")}<DateField value={d.startDate} onChange={d.setStartDate} style={styles.sized} /></LabelRow>
        <LabelRow style={styles.rowBetween} textStyle={styles.smallMedium}>{t("routine.weeks")}<Input value={d.weeks} number onChangeText={(value) => d.setWeeks(Math.min(48, Math.max(1, Number(value) || 1)))} style={styles.numeric} /></LabelRow>
        <LabelRow style={styles.rowBetween} textStyle={styles.smallMedium}>{t("studyRoutine.repetitionCap")}<Input value={d.cap} number onChangeText={(value) => d.setCap(Math.min(20, Math.max(1, Number(value) || 1)))} style={styles.numeric} /></LabelRow>
        <LabelRow style={styles.rowBetween} textStyle={styles.smallMedium}>
          {t("studyRoutine.adaptivity")}
          <Select value={d.adaptivity} onValueChange={(value) => d.setAdaptivity(value as StudyAdaptivity)}><SelectTrigger style={styles.sized}><SelectValue>{t(`studyRoutine.adaptivity${name(d.adaptivity)}`)}</SelectValue></SelectTrigger><SelectContent>
            {(["uniform", "balanced", "aggressive", "obsessive"] as const).map((l) => (
              <SelectItem key={l} value={l}>
                <View style={styles.stack}><Text style={styles.medium}>{t(`studyRoutine.adaptivity${name(l)}`)}</Text><Text style={styles.xsMuted}>{t(`studyRoutine.adaptivity${name(l)}Desc`)}</Text></View>
              </SelectItem>
            ))}
          </SelectContent></Select>
        </LabelRow>
        <View style={styles.rowBetween}>
          <View style={styles.box}>
            <Text style={styles.smallMedium}>{t("studyRoutine.avoidBackToBack")}</Text>
            <Text style={styles.xsMuted2}>{t("studyRoutine.avoidBackToBackDesc")}</Text>
          </View>
          <Switch checked={d.avoidBackToBack} onCheckedChange={d.setAvoidBackToBack} aria-label={t("studyRoutine.avoidBackToBack")} />
        </View>
      </Rows>
      <TempoProgressionFields value={d.tempoRule} onChange={d.setTempoRule} onValidityChange={d.setTempoValid} disabled={d.submitting} />
      <SkipLevelsFields inherit value={d.skip} onChange={d.setSkip} fallback={d.skipFallback} />
    </>
  );
}

const styles = StyleSheet.create({
  ruled: { borderTopWidth: 1, borderBottomWidth: 1, borderColor: colors.border },
  rowBetween: { minHeight: 60, alignItems: "center", justifyContent: "space-between", paddingVertical: 8, flexDirection: "row", gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  sized: { width: 160 },
  numeric: { textAlign: "right", fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], width: 160 },
  stack: { gap: 2, flexShrink: 1 },
  medium: { fontWeight: "500" },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  box: { flexShrink: 1 },
  xsMuted2: { fontWeight: "400", ...sizes.xs, color: colors.mutedForeground },
});
