import { toast } from "@/ui/toast";
import type { Task } from "@/domain/entities/task";
import type { LibraryItem } from "@/domain/entities/library";
import { entryKey, entryLabel, mergeCandidate, mergeKey, planSegmentIds, type MethodHint } from "@/domain/logic/plan";
import { wholePieceReady } from "@/domain/logic/tempo";
import { libraryService, studyRoutinesService, tasksService } from "@/lib/services";
import { poolEntryKey } from "@/lib/domain/studyRoutineGenerator";
import { addDays, dayKey, parseDayKey, today } from "@/lib/date";
import { useI18n } from "@/lib/i18n";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useBusyAction } from "@/hooks/useBusyAction";
import { MethodsHint } from "./MethodsHint";
import { StateNotice } from "@/components/shared/StateNotice";
import { Button } from "@/components/ui/button";
import { P, Div } from "@/ui/html";

type HintProps = { task: Task; item: LibraryItem; onApplied?: (plan: Task["plan"]) => void; className?: string };

/** Both offers for a task on a piece, read live so they follow the plan they change; shown wherever the task is studied or planned. */
export function PieceHints({ taskId, onApplied, onMethods, className = "mb-5" }: { taskId?: number; onApplied?: HintProps["onApplied"]; onMethods?: (hints: MethodHint[]) => void; className?: string }) {
  const task = usePresentationRead("tasks.one", [taskId]);
  const item = usePresentationRead("library.item", [task?.itemId]);
  const methodHints = usePresentationRead("tasks.methodHints", [task?.date]);
  if (!task || !item || item.kind === "theory") return null;
  return <><MethodsHint task={task} hints={methodHints?.[task.id!]} onApplied={onMethods} className={className} /><WholePieceHint task={task} item={item} onApplied={onApplied} className={className} /><MergeHint task={task} item={item} onApplied={onApplied} className={className} /></>;
}

/** Once every section of the piece holds its target tempo at the confidence threshold, offers to practice the whole piece
 *  from this task on; ignoring it is remembered on the piece. */
function WholePieceHint({ task, item, onApplied, className }: HintProps) {
  const { t } = useI18n();
  const sections = usePresentationRead("library.segments", [item.id]);
  const latest = usePresentationRead("sessions.lastMarks", [undefined, item.id, sections?.map(s => s.id), "9999-12-31"]);
  const [busy, run] = useBusyAction();
  const minConfidence = task.plan.find(entry => entry.progression)?.progression?.minConfidence ?? 4;
  if (task.done || item.wholeHintDismissed || !planSegmentIds(task.plan).length || !sections || !latest || !wholePieceReady(sections, item, latest, minConfidence)) return null;
  return (
    <StateNotice tone="success" className={className}>
      <P>{t("wholeHint.text", { stars: minConfidence })}</P>
      <Div className="mt-2 flex flex-wrap gap-2">
        <Button type="button" size="sm" className="min-h-11" disabled={busy} onClick={() => void run(async () => {
          const plan = await tasksService.studyWhole(task.id!);
          if (plan) onApplied?.(plan);
          toast.success(t("wholeHint.applied"));
        })}>{t("wholeHint.apply")}</Button>
        <Button type="button" size="sm" variant="ghost" className="min-h-11" disabled={busy} onClick={() => void run(() => libraryService.dismissWholeHint(item.id!))}>{t("wholeHint.ignore")}</Button>
      </Div>
    </StateNotice>
  );
}

/** Once two or more subtasks next to each other in the score all hold their target at the confidence threshold, offers to practice the
 *  longest such run as one from this task on (a routine: in its pool, from the next day on); turning an offer down is remembered on the
 *  piece. Gives way to the whole-piece offer. */
function MergeHint({ task, item, onApplied, className }: HintProps) {
  const { t, lang } = useI18n();
  const sections = usePresentationRead("library.segments", [item.id]);
  const latest = usePresentationRead("sessions.lastMarks", [undefined, item.id, sections?.map(s => s.id), "9999-12-31"]);
  const routine = usePresentationRead("routines.one", [task.studyRoutineId]);
  const [busy, act] = useBusyAction();
  const minConfidence = task.plan.find(entry => entry.progression)?.progression?.minConfidence ?? 4;
  if (task.done || !sections || !latest || (task.studyRoutineId !== undefined && !routine) || (!item.wholeHintDismissed && wholePieceReady(sections, item, latest, minConfidence))) return null;
  // A routine draws each section on its own: its pairs come from the pool groups holding this task's subtasks.
  const mine = new Set(task.plan.map(entry => `segment:${entryKey(entry)}`));
  const plans = routine ? routine.groups.filter(group => group.pool.some(entry => mine.has(poolEntryKey(entry))))
    .map(group => group.pool.flatMap(entry => entry.type === "segment" ? [{ segmentId: entry.id, with: entry.with, layers: [], techniques: [], methods: entry.methods }] : [])) : [task.plan];
  const run = plans.map(plan => mergeCandidate(plan, sections, latest, minConfidence, item.mergeHintsDismissed)).find(Boolean);
  if (!run) return null;
  const labels = run.map(entry => entryLabel(entry, sections) ?? "");
  const names = { names: new Intl.ListFormat(lang, { type: "conjunction" }).format(labels) };
  return (
    <StateNotice tone="success" className={className}>
      <P className="font-medium">{labels.join(" + ")}</P>
      <P className="mt-1">{t("mergeHint.text", { stars: minConfidence })}</P>
      <Div className="mt-2 flex flex-wrap gap-2">
        <Button type="button" size="sm" className="min-h-11" disabled={busy} onClick={() => void act(async () => {
          if (routine) {
            const pool = (e: Task["plan"][number]) => ({ type: "segment" as const, id: e.segmentId!, with: e.with, ...(e.methods?.length && { methods: e.methods }) });
            const from = dayKey(addDays(parseDayKey([today(), task.date].sort()[1]), 1));
            await studyRoutinesService.mergeSections(routine.id, run.map(pool), from);
            toast.success(t("mergeHint.appliedNext", names));
            return;
          }
          const plan = await tasksService.mergeSubtasks(task.id!, run.map(entryKey));
          if (plan) onApplied?.(plan);
          toast.success(t("mergeHint.applied", names));
        })}>{t("mergeHint.apply")}</Button>
        <Button type="button" size="sm" variant="ghost" className="min-h-11" disabled={busy} onClick={() => void act(() => libraryService.dismissMergeHint(item.id!, mergeKey(run)))}>{t("wholeHint.ignore")}</Button>
      </Div>
    </StateNotice>
  );
}
