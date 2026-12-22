import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { tempoOwner } from "@/domain/logic/tempoProgression";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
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
import { Rows, Text } from "@/ui/elements";
import { colors, fonts, sizes, useWide, shared } from "@/ui/theme";
import { LabelRow } from "@/components/ui/label";

/** Opt-in carry of a session's musical results to the next matching task, previewed per section; nothing changes before "Apply". */
export function UpdateNextTaskPanel({ session }: { session: Session }) {
  const wide = useWide();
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

  const heading = <Text id="next-task" style={styles.xsMediumMutedCaps} role="heading" aria-level={2}>{t("nextTask.title")}</Text>;
  if (!next) {
    const segmentIds = planSegmentIds(session.marks);
    return (
      <View aria-labelledby="next-task" style={styles.stack}>
        {heading}
        <Text style={styles.smallMuted}>{t("nextTask.none")}</Text>
        <Button size="sm" variant="outline" onPress={() => navigate("/tasks/new", { state: { prefill: { subjectId: session.subjectId, itemId: session.itemId, collectionId: session.collectionId, title: session.snapshot?.taskTitle, segmentIds } } })} style={[shared.start, !wide && styles.sizedPhone]}>
          {t("nextTask.create")}
        </Button>
      </View>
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
    toast.success(t("nextTask.applied"), { action: { label: t("common.undo"), onPress: () => void tasksService.update(next.id!, before) } });
  };

  return (
    <View aria-labelledby="next-task" style={styles.stack2}>
      {heading}
      <Text style={styles.smallMedium}>{next.title} · {formatDate(next.date, lang, "medium")}</Text>
      <Rows style={styles.ruled} role="list">
        {rows.map(({ e, m }) => (
          <View key={e.segmentId ?? "whole"} style={styles.stack3} role="listitem">
            {e.segmentId !== undefined && <Text style={styles.smallMedium2}>{members(e).map((id) => labels.get(id) ?? "—").join(" + ")}</Text>}
            <Text style={styles.numericSmallMuted}>
              {t("nextTask.planned")}: {e.bpm ? tempoLabel(e.noteVal, e.bpm) : "—"} · {t("nextTask.reached")}: {m.bpm ? tempoLabel(m.noteVal, m.bpm) : "—"}
            </Text>
            {m.bpm && !managed ? (<LabelRow style={styles.row}><Checkbox checked={tempo.has(e.segmentId)} onCheckedChange={(on) => toggle(e.segmentId, on === true)} />{t("nextTask.useAsTarget")}</LabelRow>) : (<Text style={styles.xsMuted}>{t(managed ? "tempo.title" : "nextTask.noTempo")}</Text>)}
          </View>
        ))}
      </Rows>
      <LabelRow style={styles.row} textStyle={styles.small}><Checkbox checked={extras} onCheckedChange={(on) => setExtras(on === true)} />{t("nextTask.extras")}</LabelRow>
      <Button size="sm" disabled={!tempo.size && !extras} onPress={() => void apply()} style={[shared.start, !wide && styles.sizedPhone]}>{t("nextTask.apply")}</Button>
    </View>
  );
}

const styles = StyleSheet.create({
  xsMediumMutedCaps: { fontFamily: fonts.sans, fontWeight: "500", textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6 },
  stack: { gap: 8 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  sizedPhone: { minHeight: 44 },
  stack2: { gap: 12 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  stack3: { paddingVertical: 12, gap: 4 },
  smallMedium2: { ...sizes.sm, fontWeight: "500" },
  numericSmallMuted: { ...sizes.sm, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground },
  row: { minHeight: 44, alignItems: "center", flexDirection: "row", gap: 8 },
  xsMuted: { ...sizes.xs, color: colors.mutedForeground },
  small: { ...sizes.sm },
});
