import { useState } from "react";
import type { TempoProgressionRef, SegmentMark } from "@/domain/entities/common";
import type { Task } from "@/domain/entities/task";
import type { TempoProgression } from "@/domain/entities/tempoProgression";
import { tempoOwner } from "@/domain/logic/tempoProgression";
import { topMark } from "@/domain/logic/sessionMetrics";
import { useI18n } from "@/lib/i18n";
import { today } from "@/lib/date";
import { daysAgoLabel, tempoLabel } from "@/lib/format";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { ResponsiveSheet } from "@/components/ui/responsive-sheet";
import { Button } from "@/components/ui/button";
import { BpmSuggestion } from "@/components/diary/BpmSuggestion";
import { LastSessionStrip } from "@/components/diary/LastSessionStrip";
import { Div, P, Span, Button as HtmlButton } from "@/ui/html";

const chip = "inline-flex min-h-11 max-w-full items-center rounded-full border border-input bg-background px-4 text-sm font-medium focus-visible:outline-none focus-visible:ring-[3px] focus-visible:ring-ring";

/** What came before, kept out of the way: the last session and the tempo progression open as sheets from two chips. */
export function ContextChips({ task, onRestart, onInitialized, showTempo }: {
  task: Task;
  onRestart: (marks: SegmentMark[]) => void;
  onInitialized: (state: TempoProgression, reference: TempoProgressionRef) => void;
  showTempo: boolean;
}) {
  const { t } = useI18n();
  const [sheet, setSheet] = useState<"last" | "tempo">();
  const last = usePresentationRead("sessions.lastForTask", [task.id, task.itemId, today()]);
  const top = last ? topMark(last.marks) : undefined;
  const hasTempo = showTempo && !!tempoOwner(task);
  if (!last && !hasTempo) return null;
  return (
    <Div className="mb-5 space-y-2">
    {last?.nextFocus && <P className="text-sm"><Span className="text-muted-foreground">{t("reflection.lastNextFocus")}: </Span>{last.nextFocus}</P>}
    <Div className="flex flex-wrap gap-2">
      {last && <HtmlButton type="button" className={chip} onClick={() => setSheet("last")}>
        <Span className="truncate">{t("session.lastSession")}{top?.bpm ? ` · ${tempoLabel(top.noteVal, top.bpm)}` : ""} · {daysAgoLabel(last.date, t)}</Span>
      </HtmlButton>}
      {hasTempo && <HtmlButton type="button" className={chip} onClick={() => setSheet("tempo")}>{t("tempo.title")}</HtmlButton>}
      <ResponsiveSheet open={sheet === "last"} onOpenChange={(open) => !open && setSheet(undefined)} title={t("session.lastSession")}
        footer={<Button type="button" className="min-h-11 w-full" onClick={() => setSheet(undefined)}>{t("schedule.done")}</Button>}>
        <LastSessionStrip task={task} onRestart={(marks) => { onRestart(marks); setSheet(undefined); }} />
      </ResponsiveSheet>
      <ResponsiveSheet open={sheet === "tempo"} onOpenChange={(open) => !open && setSheet(undefined)} title={t("tempo.title")}
        footer={<Button type="button" className="min-h-11 w-full" onClick={() => setSheet(undefined)}>{t("schedule.done")}</Button>}>
        <BpmSuggestion task={task} bare onInitialized={onInitialized} />
      </ResponsiveSheet>
    </Div>
    </Div>
  );
}
