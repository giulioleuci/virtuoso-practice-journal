import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { tempoOwner } from "@/domain/logic/tempoProgression";
import { useMemo, useState } from "react";
import { useNavigate } from "@/ui/router";
import { toast } from "@/ui/toast";
import type { Session } from "@/domain/entities/session";
import { carryMarksToPlan, entryFor, fasterThanPlan, followUpTasks, members, planSegmentIds } from "@/domain/logic/plan";
import { formatDate, shiftDay, today } from "@/lib/date";
import { tempoLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { tasksService } from "@/lib/services";
import { useTask, useTasksInRange } from "@/presentation/hooks/useEntities";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { H2, Section, P, Ul, Li, Div, Label } from "@/ui/html";

/** Opt-in carry of a session's musical results to the next matching task, previewed per section; nothing changes before "Apply". */
export function UpdateNextTaskPanel({ session }: { session: Session }) {
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const tasks = useTasksInRange(shiftDay(today(), 1), "9999-12-31"); // updates never reach today
  const routines = usePresentationRead("routines.active");
  const [picked, setPicked] = useState<(number | undefined)[] | null>(null);
  const [extras, setExtras] = useState(false);
  const next = useMemo(() => followUpTasks(
    { id: session.taskId, date: session.date, subjectId: session.subjectId ?? -1, title: session.snapshot?.taskTitle ?? "", itemId: session.itemId, collectionId: session.collectionId },
    session.marks,
    tasks ?? [],
  )[0], [session, tasks]);
  const owner = next && tempoOwner(next);
  const root = useTask(owner?.kind === "recurrence" ? owner.id : undefined);
  if (tasks === undefined) return null;

  const heading = <H2 id="next-task" className="font-sans text-xs font-medium uppercase tracking-wider text-muted-foreground">{t("nextTask.title")}</H2>;
  if (!next) {
    const segmentIds = planSegmentIds(session.marks);
    return (
      <Section aria-labelledby="next-task" className="space-y-2">
        {heading}
        <P className="text-sm text-muted-foreground">{t("nextTask.none")}</P>
        <Button size="sm" variant="outline" className="max-sm:min-h-11" onClick={() => navigate("/tasks/new", { state: { prefill: { subjectId: session.subjectId, itemId: session.itemId, collectionId: session.collectionId, title: session.snapshot?.taskTitle, segmentIds } } })}>
          {t("nextTask.create")}
        </Button>
      </Section>
    );
  }

  const rule = owner?.kind === "routine" ? routines?.find(r => r.id === owner.id)?.tempoRule : root?.deletedAt ? undefined : root?.tempoRule;
  // Under a tempo progression the targets are the engine's to move.
  const managed = !!rule?.enabled;
  const tempo = new Set(managed ? [] : picked ?? fasterThanPlan(next.plan, session.marks));
  const labels = new Map((session.snapshot?.segments ?? []).map((s) => [Number(s.id), s.label]));
  const rows = next.plan.flatMap((e) => { const m = entryFor(session.marks, e); return m ? [{ e, m }] : []; });
  const toggle = (segmentId: number | undefined, on: boolean) => setPicked([...tempo].filter((id) => id !== segmentId).concat(on ? [segmentId] : []));
  const apply = async () => {
    const before = { plan: next.plan, customized: next.customized };
    await tasksService.update(next.id!, { plan: carryMarksToPlan(next.plan, session.marks, { tempo, extras }), ...(next.studyRoutineId !== undefined ? { customized: true } : {}) });
    toast.success(t("nextTask.applied"), { action: { label: t("common.undo"), onClick: () => void tasksService.update(next.id!, before) } });
  };

  return (
    <Section aria-labelledby="next-task" className="space-y-3">
      {heading}
      <P className="text-sm font-medium">{next.title} · {formatDate(next.date, lang, "medium")}</P>
      <Ul className="divide-y divide-border border-t border-border">
        {rows.map(({ e, m }) => (
          <Li key={e.segmentId ?? "whole"} className="space-y-1 py-3 text-sm">
            {e.segmentId !== undefined && <Div className="font-medium">{members(e).map((id) => labels.get(id) ?? "—").join(" + ")}</Div>}
            <Div className="tabular-nums text-muted-foreground">
              {t("nextTask.planned")}: {e.bpm ? tempoLabel(e.noteVal, e.bpm) : "—"} · {t("nextTask.reached")}: {m.bpm ? tempoLabel(m.noteVal, m.bpm) : "—"}
            </Div>
            {m.bpm && !managed ? (
              <Label className="flex min-h-11 items-center gap-2"><Checkbox checked={tempo.has(e.segmentId)} onCheckedChange={(on) => toggle(e.segmentId, on === true)} />{t("nextTask.useAsTarget")}</Label>
            ) : (
              <P className="text-xs text-muted-foreground">{t(managed ? "tempo.title" : "nextTask.noTempo")}</P>
            )}
          </Li>
        ))}
      </Ul>
      <Label className="flex min-h-11 items-center gap-2 text-sm"><Checkbox checked={extras} onCheckedChange={(on) => setExtras(on === true)} />{t("nextTask.extras")}</Label>
      <Button size="sm" className="max-sm:min-h-11" disabled={!tempo.size && !extras} onClick={() => void apply()}>{t("nextTask.apply")}</Button>
    </Section>
  );
}
