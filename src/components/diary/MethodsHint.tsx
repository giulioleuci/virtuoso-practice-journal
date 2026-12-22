import { useState } from "react";
import { toast } from "@/ui/toast";
import { Layers } from "@/ui/icons";
import type { Task } from "@/domain/entities/task";
import { emptyEntry, entryKey, entryLabel, withHintedMethods, type MethodHint } from "@/domain/logic/plan";
import { studyRoutinesService, tasksService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useBusyAction } from "@/hooks/useBusyAction";
import { Button } from "@/components/ui/button";
import { Div, P, Span } from "@/ui/html";

/** The last time this series or routine was studied, methods were added on the fly: offers them as the default from now on
 *  (a routine: in its pool, from tomorrow on; a recurrence: in the following occurrences). Gone once the plan holds them or a later run skips them. */
export function MethodsHint({ task, hints, className, onApplied }: { task: Task; hints?: MethodHint[]; className?: string; onApplied?: (hints: MethodHint[]) => void }) {
  const { t } = useI18n();
  const sections = usePresentationRead("library.segments", [task.itemId]);
  const [busy, run] = useBusyAction();
  const [hidden, setHidden] = useState(false);
  if (task.done || hidden || !hints?.length) return null;
  const lines = hints.map((hint) => ({ key: entryKey(hint), where: task.plan.length > 1 ? entryLabel(hint, sections ?? []) : undefined, names: hint.methods.join(", ") }));
  const apply = () => run(async () => {
    const plan = withHintedMethods(task.plan.length ? task.plan : [emptyEntry()], hints);
    await tasksService.update(task.id!, { plan, subjectId: task.subjectId, itemId: task.itemId, collectionId: task.collectionId }, undefined, task.studyRoutineId === undefined);
    if (task.studyRoutineId !== undefined) await studyRoutinesService.addMethods(task.studyRoutineId, hints, task.itemId);
    onApplied?.(hints);
    toast.success(t(task.studyRoutineId !== undefined ? "methods.hintAppliedRoutine" : "methods.hintApplied"));
  });
  return (
    <Div role="status" className={cn("flex items-start gap-2 rounded-paper border border-primary/30 bg-primary/5 px-3 py-2 text-xs", className)}>
      <Layers aria-hidden="true" className="mt-0.5 h-3.5 w-3.5 shrink-0 text-primary" />
      <Div className="min-w-0 flex-1 space-y-1">
        <P className="font-medium">{t("methods.hintAdded")}</P>
        {lines.map((line) => <P key={line.key} className="wrap-break-word">{line.where && <Span className="text-muted-foreground">{line.where}: </Span>}{line.names}</P>)}
        <Div className="flex flex-wrap gap-2 pt-1">
          <Button type="button" size="sm" className="min-h-11" disabled={busy} onClick={() => void apply()}>{t("methods.hintApply")}</Button>
          <Button type="button" size="sm" variant="ghost" className="min-h-11" disabled={busy} onClick={() => setHidden(true)}>{t("wholeHint.ignore")}</Button>
        </Div>
      </Div>
    </Div>
  );
}
