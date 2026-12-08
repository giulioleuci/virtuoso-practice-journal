import { useState } from "react";
import { toast } from "sonner";
import type { Task } from "@/domain/entities/task";
import type { LibraryItem } from "@/domain/entities/library";
import { entryKey, entryLabel, mergeCandidate, mergePairKey, planSegmentIds } from "@/domain/logic/plan";
import { wholePieceReady } from "@/domain/logic/tempo";
import { libraryService, studyRoutinesService, tasksService } from "@/lib/services";
import { poolEntryKey } from "@/lib/domain/studyRoutineGenerator";
import { addDays, dayKey, parseDayKey, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { StateNotice } from "@/components/shared/StateNotice";
import { Button } from "@/components/ui/button";

type HintProps = { task: Task; item: LibraryItem; onApplied?: (plan: Task["plan"]) => void; className?: string };

/** Both offers for a task on a piece, read live so they follow the plan they change; shown wherever the task is studied or planned. */
export function PieceHints({ taskId, onApplied, className = "mb-5" }: { taskId?: number; onApplied?: HintProps["onApplied"]; className?: string }) {
  const task = usePresentationRead("tasks.one", [taskId]);
  const item = usePresentationRead("library.item", [task?.itemId]);
  if (!task || !item || item.kind === "theory") return null;
  return <><WholePieceHint task={task} item={item} onApplied={onApplied} className={className} /><MergeHint task={task} item={item} onApplied={onApplied} className={className} /></>;
}

/** Once every section of the piece holds its target tempo at the confidence threshold, offers to practice the whole piece
 *  from this task on; ignoring it is remembered on the piece. */
export function WholePieceHint({ task, item, onApplied, className }: HintProps) {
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
    <StateNotice tone="success" className={className}>
      <p>{t("wholeHint.text", { stars: minConfidence })}</p>
      <div className="mt-2 flex flex-wrap gap-2">
        <Button type="button" size="sm" className="min-h-11" disabled={busy} onClick={() => void run(async () => {
          const plan = await tasksService.studyWhole(task.id!);
          if (plan) onApplied?.(plan);
          toast.success(t("wholeHint.applied"));
        })}>{t("wholeHint.apply")}</Button>
        <Button type="button" size="sm" variant="ghost" className="min-h-11" disabled={busy} onClick={() => void run(() => libraryService.dismissWholeHint(item.id!))}>{t("wholeHint.ignore")}</Button>
      </div>
    </StateNotice>
  );
}

/** Once two subtasks next to each other in the score both hold their target at the confidence threshold, offers to practice them as one
 *  from this task on (a routine: in its pool, from the next day on); turning a pair down is remembered on the piece. Gives way to the
 *  whole-piece offer. */
export function MergeHint({ task, item, onApplied, className }: HintProps) {
  const { t } = useI18n();
  const sections = usePresentationRead("library.segments", [item.id]);
  const latest = usePresentationRead("sessions.lastMarks", [undefined, item.id, sections?.map(s => s.id), "9999-12-31"]);
  const routine = usePresentationRead("routines.one", [task.studyRoutineId]);
  const [busy, setBusy] = useState(false);
  const minConfidence = task.plan.find(entry => entry.progression)?.progression?.minConfidence ?? 4;
  if (task.done || !sections || !latest || (task.studyRoutineId !== undefined && !routine) || (!item.wholeHintDismissed && wholePieceReady(sections, item, latest, minConfidence))) return null;
  // A routine draws each section on its own: its pairs come from the pool groups holding this task's subtasks.
  const mine = new Set(task.plan.map(entry => `segment:${entryKey(entry)}`));
  const plans = routine ? routine.groups.filter(group => group.pool.some(entry => mine.has(poolEntryKey(entry))))
    .map(group => group.pool.flatMap(entry => entry.type === "segment" ? [{ segmentId: entry.id, with: entry.with, layers: [], techniques: [] }] : [])) : [task.plan];
  const pair = plans.map(plan => mergeCandidate(plan, sections, latest, minConfidence, item.mergeHintsDismissed)).find(Boolean);
  if (!pair) return null;
  const [first, second] = pair;
  const names = { a: entryLabel(first, sections) ?? "", b: entryLabel(second, sections) ?? "" };
  const run = async (action: () => Promise<void>) => {
    setBusy(true);
    try { await action(); } catch { toast.error(t("errors.couldNotSave")); } finally { setBusy(false); }
  };
  return (
    <StateNotice tone="success" className={className}>
      <p className="font-medium">{names.a} + {names.b}</p>
      <p className="mt-1">{t("mergeHint.text", { stars: minConfidence })}</p>
      <div className="mt-2 flex flex-wrap gap-2">
        <Button type="button" size="sm" className="min-h-11" disabled={busy} onClick={() => void run(async () => {
          if (routine) {
            const pool = (e: Task["plan"][number]) => ({ type: "segment" as const, id: e.segmentId!, with: e.with });
            const from = dayKey(addDays(parseDayKey([today(), task.date].sort()[1]), 1));
            await studyRoutinesService.mergeSections(routine.id, pool(first), pool(second), from);
            toast.success(t("mergeHint.appliedNext", names));
            return;
          }
          const plan = await tasksService.mergeSubtasks(task.id!, entryKey(first), entryKey(second));
          if (plan) onApplied?.(plan);
          toast.success(t("mergeHint.applied", names));
        })}>{t("mergeHint.apply")}</Button>
        <Button type="button" size="sm" variant="ghost" className="min-h-11" disabled={busy} onClick={() => void run(() => libraryService.dismissMergeHint(item.id!, mergePairKey(first, second)))}>{t("wholeHint.ignore")}</Button>
      </div>
    </StateNotice>
  );
}
