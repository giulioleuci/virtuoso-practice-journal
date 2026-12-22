import { StyleSheet, View } from "react-native";
import { useI18n } from "@/lib/i18n";
import type { SessionDraft } from "@/lib/sessionDrafts";
import { EditSection } from "@/components/schedule/EditSection";
import { DurationField } from "@/components/diary/DurationField";
import { QuestionSectionSelect } from "@/components/library/ItemHelpSheet";
import { Label } from "@/components/ui/label";
import { Switch } from "@/components/ui/switch";
import { Textarea } from "@/components/ui/textarea";
import { Text } from "@/ui/elements";
import { colors, fonts, sizes } from "@/ui/theme";

/** Session-wide details as summary rows: each shows what is set and opens a sheet that edits the page's draft live. */
export function SessionBlock({ draft, update, itemTitle, itemId }: { draft: SessionDraft; update: (patch: Partial<SessionDraft>) => void; itemTitle?: string; itemId?: number }) {
  const { t } = useI18n();
  const notesSummary = [draft.notes, draft.improved, draft.nextFocus].find((text) => text?.trim());
  return (
    <View style={styles.spaced}>
      <EditSection label={t("session.duration")} summary={draft.durationMs === undefined ? "—" : <Text style={styles.numeric}>{Math.round(draft.durationMs / 60000)}</Text>}>
        <DurationField value={draft.durationMs} onChange={(durationMs) => update({ durationMs })} />
      </EditSection>
      <EditSection label={t("session.notes")} summary={notesSummary ? <Text style={styles.text} numberOfLines={2}>{notesSummary}</Text> : "—"}>
        <View style={styles.stack}>
          <Label htmlFor="session-notes" textStyle={styles.xsMediumForeground}>{t("session.notes")}</Label>
          <Textarea id="session-notes" maxLength={2000} value={draft.notes} placeholder={t("session.notesPlaceholder")} onChangeText={(value) => update({ notes: value })} />
          {(["improved", "nextFocus"] as const).map((key) => (
            <View key={key} style={styles.stack2}>
              <Label htmlFor={`reflection-${key}`} textStyle={styles.xsMediumForeground}>{t(`reflection.${key}`)}</Label>
              <Textarea id={`reflection-${key}`} maxLength={2000} value={draft[key] ?? ""} onChangeText={(value) => update({ [key]: value })} />
            </View>
          ))}
        </View>
      </EditSection>
      <EditSection label={t("session.needHelp")} summary={draft.needHelp ? <Text style={styles.text} numberOfLines={2}>{draft.helpText.trim() || t("session.flagLesson")}</Text> : "—"}>
        <View style={styles.rowBetween}>
          <View style={styles.box}>
            <Text style={styles.smallMedium}>{t("session.needHelp")}</Text>
            <Text style={styles.xsMuted}>{t("session.flagLesson")}</Text>
          </View>
          <Switch checked={draft.needHelp} onCheckedChange={(needHelp) => update({ needHelp })} aria-label={t("session.needHelp")} />
        </View>
        {draft.needHelp && (
          <View style={styles.stack}>
            <Textarea value={draft.helpText} maxLength={1000} placeholder={t("help.questionPlaceholder")} aria-label={t("help.questionPlaceholder")} onChangeText={(value) => update({ helpText: value })} />
            <QuestionSectionSelect itemId={itemId} value={draft.helpSegmentId} onChange={(helpSegmentId) => update({ helpSegmentId })} />
            <Text style={styles.xsMuted}>{itemTitle ? t("logPage.helpLinked", { title: itemTitle }) : t("logPage.helpNoItem")}</Text>
          </View>
        )}
      </EditSection>
    </View>
  );
}

const styles = StyleSheet.create({
  spaced: { marginTop: 24 },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  text: { fontWeight: "400" },
  stack: { gap: 8 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  stack2: { gap: 6 },
  rowBetween: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 12 },
  box: { flexShrink: 1 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
});
