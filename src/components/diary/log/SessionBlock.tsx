import { useI18n } from "@/lib/i18n";
import type { SessionDraft } from "@/lib/sessionDrafts";
import { EditSection } from "@/components/schedule/EditSection";
import { DurationField } from "@/components/diary/DurationField";
import { QuestionSectionSelect } from "@/components/library/ItemHelpSheet";
import { Label } from "@/components/ui/label";
import { Switch } from "@/components/ui/switch";
import { Textarea } from "@/components/ui/textarea";
import { Div, Span, P } from "@/ui/html";

const clamp = "line-clamp-2 whitespace-pre-wrap font-normal";

/** Session-wide details as summary rows: each shows what is set and opens a sheet that edits the page's draft live. */
export function SessionBlock({ draft, update, itemTitle, itemId }: { draft: SessionDraft; update: (patch: Partial<SessionDraft>) => void; itemTitle?: string; itemId?: number }) {
  const { t } = useI18n();
  const notesSummary = [draft.notes, draft.improved, draft.nextFocus].find((text) => text?.trim());
  return (
    <Div className="mt-6">
      <EditSection label={t("session.duration")} summary={draft.durationMs === undefined ? "—" : <Span className="font-numeric tabular-nums">{Math.round(draft.durationMs / 60000)}</Span>}>
        <DurationField value={draft.durationMs} onChange={(durationMs) => update({ durationMs })} />
      </EditSection>
      <EditSection label={t("session.notes")} summary={notesSummary ? <Span className={clamp}>{notesSummary}</Span> : "—"}>
        <Div className="space-y-2">
          <Label htmlFor="session-notes" className="text-xs font-medium text-foreground">{t("session.notes")}</Label>
          <Textarea id="session-notes" rows={3} maxLength={2000} value={draft.notes} onChange={(e) => update({ notes: e.target.value })} placeholder={t("session.notesPlaceholder")} />
          {(["improved", "nextFocus"] as const).map((key) => (
            <Div key={key} className="space-y-1.5">
              <Label htmlFor={`reflection-${key}`} className="text-xs font-medium text-foreground">{t(`reflection.${key}`)}</Label>
              <Textarea id={`reflection-${key}`} rows={2} maxLength={2000} value={draft[key] ?? ""} onChange={(e) => update({ [key]: e.target.value })} />
            </Div>
          ))}
        </Div>
      </EditSection>
      <EditSection label={t("session.needHelp")} summary={draft.needHelp ? <Span className={clamp}>{draft.helpText.trim() || t("session.flagLesson")}</Span> : "—"}>
        <Div className="flex items-center justify-between gap-3">
          <Div className="min-w-0">
            <Div className="text-sm font-medium">{t("session.needHelp")}</Div>
            <Div className="text-xs text-muted-foreground">{t("session.flagLesson")}</Div>
          </Div>
          <Switch checked={draft.needHelp} onCheckedChange={(needHelp) => update({ needHelp })} aria-label={t("session.needHelp")} />
        </Div>
        {draft.needHelp && (
          <Div className="space-y-2">
            <Textarea value={draft.helpText} maxLength={1000} onChange={(e) => update({ helpText: e.target.value })} placeholder={t("help.questionPlaceholder")} rows={3} aria-label={t("help.questionPlaceholder")} />
            <QuestionSectionSelect itemId={itemId} value={draft.helpSegmentId} onChange={(helpSegmentId) => update({ helpSegmentId })} />
            <P className="text-xs text-muted-foreground">{itemTitle ? t("logPage.helpLinked", { title: itemTitle }) : t("logPage.helpNoItem")}</P>
          </Div>
        )}
      </EditSection>
    </Div>
  );
}
