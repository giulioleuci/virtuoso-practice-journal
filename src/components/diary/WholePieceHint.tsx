import { useState } from "react";
import { toast } from "sonner";
import type { Task } from "@/domain/entities/task";
import type { LibraryItem } from "@/domain/entities/library";
import { planSegmentIds } from "@/domain/logic/plan";
import { wholePieceReady } from "@/domain/logic/tempo";
import { libraryService, tasksService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { StateNotice } from "@/components/shared/StateNotice";
import { Button } from "@/components/ui/button";

/** Once every section of the piece holds its target tempo at the confidence threshold, offers to practice the whole piece
 *  from this task on; ignoring it is remembered on the piece. */
export function WholePieceHint({ task, item, onApplied }: { task: Task; item: LibraryItem; onApplied: (plan: Task["plan"]) => void }) {
  const { t } = useI18n();
  const sections = usePresentationRead("library.segments", [item.id]);
  const latest = usePresentationRead("sessions.lastMarks", [undefined, item.id, sections?.map(s => s.id), "9999-12-31"]);
  const [busy, setBusy] = useState(false);
  const minConfidence = task.plan.find(entry => entry.progression)?.progression?.minConfidence ?? 4;
  if (task.done || item.wholeHintDismissed || !planSegmentIds(task.plan).length || !sections || !latest || !wholePieceReady(sections, item, latest, minConfidence)) return null;
  const run = async (action: () => Promise<void>) => {
    setBusy(true);
    try { await action(); } catch { toast.error(t("errors.couldNotSave")); } finally { setBusy(false); }
  };
  return (
    <StateNotice tone="success" className="mb-5">
      <p>{t("wholeHint.text", { stars: minConfidence })}</p>
      <div className="mt-2 flex flex-wrap gap-2">
        <Button type="button" size="sm" className="min-h-11" disabled={busy} onClick={() => void run(async () => {
          const plan = await tasksService.studyWhole(task.id!);
          if (plan) onApplied(plan);
          toast.success(t("wholeHint.applied"));
        })}>{t("wholeHint.apply")}</Button>
        <Button type="button" size="sm" variant="ghost" className="min-h-11" disabled={busy} onClick={() => void run(() => libraryService.dismissWholeHint(item.id!))}>{t("wholeHint.ignore")}</Button>
      </div>
    </StateNotice>
  );
}
