import { BpmSuggestion } from "@/components/diary/BpmSuggestion";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { Link, TextLink, useParams } from "@/ui/router";
import { useGoBack } from "@/hooks/useGoBack";
import { ChevronLeft, Pencil, Trash2 } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { getSubjectLayerLabel } from "@/lib/domain/subjectLayers";
import { RATING_KEYS, type SegmentMark } from "@/domain/entities/common";
import type { Session } from "@/domain/entities/session";
import { loggedSections, notStudiedIds } from "@/domain/logic/loggedSession";
import { applicationCommands } from "@/lib/applicationCommands";
import { formatDate } from "@/lib/date";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { editedSessionErrors } from "@/lib/domain/formErrors";
import { sessionsService } from "@/lib/services";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useTechniques } from "@/presentation/hooks/useEntities";
import { useSubjectOptions } from "@/presentation/hooks/useSubjectOptions";
import { Button } from "@/components/ui/button";
import { DateField } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { EmptyState } from "@/components/shared/EmptyState";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { PageHeader } from "@/components/shared/PageHeader";
import { FormErrors } from "@/components/shared/StateNotice";
import { SectionHeader } from "@/components/shared/SectionHeader";
import { MarksEditor } from "@/components/diary/MarksEditor";
import { ClipList, Recorder } from "@/components/diary/Recorder";
import { UpdateNextTaskPanel } from "@/components/diary/UpdateNextTaskPanel";
import { Grid, Rows, Text } from "@/ui/elements";
import { alpha, colors, fonts, radius, shadows, sizes, useWide } from "@/ui/theme";

/** One logged session: read-only summary with its historical snapshot, plus edit and delete. */
export default function SessionPage() {
  const { id } = useParams();
  const found = usePresentationRead("sessions.one", [Number(id) || 0]);
  if (found === undefined) return <View style={styles.panel} />;
  if (!found) return <EmptyStateNotFound />;
  // Only the newest session of a material may push its results into the next task: older ones would roll targets back.
  return <SessionView key={found.session.id} {...found} />;
}

function EmptyStateNotFound() {
  const { t } = useI18n();
  return <EmptyState title={t("sessionPage.notFound")} />;
}

function SessionView({ session, latest }: { session: Session; latest: boolean }) {
  const wide = useWide();
  const huge = useWide(1151);
  const big = useWide(900);
  const { t, lang } = useI18n();
  const goBack = useGoBack("/history");
  const task = usePresentationRead("tasks.one", [session.taskId]);
  const item = usePresentationRead("library.item", [session.itemId]);
  const subject = usePresentationRead("subjects.one", [session.subjectId]);
  const techniques = useTechniques();
  const recordings = usePresentationRead("recordings.session", [session.id]) ?? [];
  const sameContent = usePresentationRead("recordings.item", [session.itemId]) ?? [];
  const others = sameContent.filter((r) => r.sessionId !== session.id);
  const { isTheory, layerOptions, techniqueOptions, showTempo } = useSubjectOptions(subject, item);

  const [editing, setEditing] = useState(false);
  const [date, setDate] = useState(session.date);
  const [notes, setNotes] = useState(session.notes ?? "");
  const [marks, setMarks] = useState<SegmentMark[]>(session.marks);
  const [confirmDelete, setConfirmDelete] = useState(false);

  const snap = session.snapshot;
  const sections = loggedSections(session, (s) => s.barStart === undefined ? s.label : `${s.label} · ${t("segments.bars", { start: s.barStart, end: s.barEnd! })}`);
  const techName = (tid: number) => techniques?.find((x) => x.id === tid)?.name;
  const layerLabel = (l: string) => getSubjectLayerLabel(subject, l, t);

  const errors = useMemo(() => editedSessionErrors(date, notes, marks, t), [date, notes, marks, t]);

  const save = async () => {
    if (errors.length) return;
    const planned = session.taskId === undefined ? [] : sections.map((s) => s.id);
    await sessionsService.update(session.id, { date, notes: notes.trim() || undefined, marks, notStudied: notStudiedIds(planned, marks) });
    toast.success(t("toast.sessionUpdated"));
    setEditing(false);
  };

  const remove = async () => {
    await sessionsService.deleteWithTaskReset(session.id, session.taskId);
    toast.success(t("toast.sessionDeleted"));
    goBack();
  };

  const itemTitle = snap?.itemTitle ?? item?.title;
  const itemComposer = snap?.itemComposer ?? item?.composer;
  const segLabels = sections.map((s) => s.label);

  return (
    <View style={styles.padded}>
      <Link to="/history" style={styles.row} textStyle={styles.smallMediumPrimary}>
        <ChevronLeft />{t("nav.history")}
      </Link>
      <PageHeader
        title={snap?.taskTitle ?? task?.title ?? t("session.sessionTitle")}

        actions={!editing && (
          <>
            <Button variant="outline" onPress={() => setEditing(true)}><Pencil />{t("common.edit")}</Button>
            <Button size="icon" variant="ghost" aria-label={t("session.delete")} onPress={() => setConfirmDelete(true)}><Trash2 /></Button>
          </>
        )} />

      <Text style={styles.numericSmallMuted}>{formatDate(session.date, lang, "long")}</Text>

      {editing ? (<View style={[styles.card, wide && styles.paddedWide]}>
          <View style={[styles.stack, wide && styles.columnWide]}>
            <Label textStyle={styles.xsMediumForeground}>{t("common.date")}</Label>
            <DateField aria-label={t("common.date")} value={date} onChange={setDate} />
          </View>
          <MarksEditor marks={marks} onChange={setMarks} sections={sections} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={showTempo} />
          <View style={styles.ruledStack}>
            <Label textStyle={styles.xsMediumForeground}>{t("session.notes")}</Label>
            <Textarea maxLength={2000} aria-label={t("session.notes")} value={notes} placeholder={t("session.notesPlaceholder")} onChangeText={setNotes} />
          </View>
          <FormErrors errors={errors} style={styles.spaced} />
          <FloatingActions>
            <Button variant="ghost" onPress={() => { setEditing(false); setMarks(session.marks); setNotes(session.notes ?? ""); setDate(session.date); }}>{t("common.cancel")}</Button>
            <Button disabled={errors.length > 0} onPress={() => void save()}>{t("common.save")}</Button>
          </FloatingActions>
        </View>) : (<Grid style={big && styles.stack2} columns={big ? [{ fr: 1 }, huge ? 340 : 260] : 1} gap={32}>
          <View style={styles.stack3}>
            {task && <BpmSuggestion task={task} sourceSession={session} />}
            <View>
              <SectionHeader title={t("sessionPage.measures")} />
              <Rows style={styles.ruled} role="list">
                {session.marks.map((m) => (
                  <View key={m.segmentId ?? "whole"} style={styles.stack4} role="listitem">
                    {m.segmentId !== undefined && <Text style={styles.smallMedium}>{sections.find((s) => s.id === m.segmentId)?.label}</Text>}
                    <View style={styles.rowWrap}>
                      {m.bpm ? <Text style={styles.numericSmall}>{tempoLabel(m.noteVal, m.bpm)}</Text> : null}
                      {m.assisted && <Text style={styles.numericSmallMedium}>{t("methods.assisted")}</Text>}
                      {m.targetBpm !== undefined && <Text style={styles.numericSmallMuted2}>{t("library.targetTempo")}: {tempoLabel(m.targetNoteVal, m.targetBpm)}</Text>}
                      {RATING_KEYS.map((key) => m[key] === undefined ? null : (
                        <Text key={key} style={styles.numericSmall}>{key === "confidence" ? `${t("session.confidenceLabel")} ${confidenceLabel(m[key]!)}` : `${t(`rating.${key}`)} ${m[key]}`}</Text>
                      ))}
                    </View>
                    {!!m.methods?.length && <Text style={styles.xsMuted}>{t("methods.used", { names: m.methods.join(", ") })}</Text>}
                    {!!m.repetitions?.length && <Rows aria-label={t("reps.title")} role="list">
                      {m.repetitions.map(row => <View key={row.id} style={styles.rowBetween} role="listitem">
                        <View style={styles.box}>
                          <Text style={styles.small}>{row.fragment || t("reps.whole")}</Text>
                          <Text style={styles.xsMuted2}>
                            {[...row.modifiers, row.bpm === undefined ? undefined : tempoLabel(row.noteVal ?? m.noteVal, row.bpm)].filter(Boolean).join(" · ")}
                          </Text>
                        </View>
                        <Text style={styles.numericSmall2} aria-label={`${row.count} ${t("reps.count")}${row.targetCount === undefined ? "" : ` · ${t("reps.goal", { n: row.targetCount })}`}`}>
                          {row.count}{row.targetCount === undefined ? "" : ` / ${row.targetCount}`}
                        </Text>
                      </View>)}
                    </Rows>}
                    {(!!m.layers.length || !!m.techniques.length) && (<Text style={styles.xsMuted}>
                        {[...m.layers.map(layerLabel), ...m.techniques.flatMap((tid) => techName(tid) ?? [])].join(" · ")}
                      </Text>)}
                  </View>
                ))}
              </Rows>
              {!!session.notStudied?.length && (<Text style={styles.smallMuted}>{t("rating.notStudied")}: {session.notStudied.map((id) => sections.find((s) => s.id === id)?.label ?? "—").join(", ")}</Text>)}
            </View>

            {session.notes && (<View>
                <SectionHeader title={t("session.notes")} />
                <Text style={styles.small2}>{session.notes}</Text>
              </View>)}

            {(["improved", "nextFocus"] as const).map((key) => session[key] && (
              <View key={key}>
                <SectionHeader title={t(`reflection.${key}`)} />
                <Text style={styles.small2}>{session[key]}</Text>
              </View>
            ))}

            <View>
              <SectionHeader title={t("audio.title")} />
              <Recorder sections={sections} onClip={async (clip) => {
                try { await applicationCommands.recordings.add({ ...clip, sessionId: session.id, date: session.date, createdAt: Date.now() }); }
                catch { await applicationCommands.audio.discard([clip.uid]); toast.error(t("errors.couldNotSave")); }
              }} />
              {recordings.length > 0 && <View style={styles.spaced2}><ClipList recordings={recordings} sections={sections} /></View>}
            </View>
            {others.length > 0 && (<View>
                <SectionHeader title={t("audio.other")} />
                <ClipList recordings={others} sections={sections} />
              </View>)}
          </View>

          <View>
            <Text style={styles.xsMediumMutedCaps} role="heading" aria-level={2}>{t("sessionPage.context")}</Text>
            {itemTitle && <Text style={styles.smallMuted2}>{session.itemId && item && !item.deletedAt ? <TextLink to={`/library/item/${session.itemId}`}>{itemTitle}</TextLink> : itemTitle}{itemComposer ? ` · ${itemComposer}` : ""}</Text>}
            {!!segLabels.length && <Text style={styles.smallMuted3}>{segLabels.length > 1 ? t("session.segmentTitle_plural") : t("session.segmentTitle")}: {segLabels.join(", ")}</Text>}
            {snap?.collectionName && <Text style={styles.smallMuted4}>{t("session.collectionLabel")}: {snap.collectionName}</Text>}
            {snap && <Text style={styles.xsMuted3}>{snap.subjectName}</Text>}
            {latest && <View style={styles.spaced3}><UpdateNextTaskPanel session={session} /></View>}
          </View>
        </Grid>)}

      <ConfirmDialog open={confirmDelete} onOpenChange={setConfirmDelete} title={t("session.delete")}
        description={`${t("dialog.deleteSessionDesc")}${recordings.length ? ` ${t("audio.deleteSessionClips", { count: recordings.length })}` : ""}`} onConfirm={remove} />
    </View>
  );
}

const styles = StyleSheet.create({
  panel: { backgroundColor: alpha(colors.muted, 0.6), borderRadius: radius.md, height: 160, width: "100%" },
  padded: { paddingBottom: 96 },
  row: { marginBottom: 16, minHeight: 44, alignItems: "center", flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  smallMediumPrimary: { fontWeight: "500", color: colors.primary, fontSize: 13, lineHeight: 19.5 },
  numericSmallMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, ...sizes.sm, marginTop: -16, marginBottom: 24 },
  card: { maxWidth: 820, borderRadius: radius.lg, backgroundColor: colors.card, padding: 16, boxShadow: shadows.soft },
  paddedWide: { padding: 24 },
  stack: { marginBottom: 24, gap: 6 },
  columnWide: { maxWidth: 320 },
  xsMediumForeground: { fontWeight: "500", color: colors.foreground, ...sizes.xs },
  ruledStack: { marginTop: 24, borderTopWidth: 1, borderColor: colors.border, paddingTop: 24, gap: 8 },
  spaced: { marginTop: 24 },
  stack2: { gap: 32 },
  stack3: { gap: 40 },
  ruled: { borderTopWidth: 1, borderColor: colors.border },
  stack4: { paddingVertical: 12, gap: 4 },
  smallMedium: { fontWeight: "500", ...sizes.sm },
  rowWrap: { flexWrap: "wrap", flexDirection: "row", columnGap: 16 },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, flexShrink: 1 },
  numericSmallMedium: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, fontWeight: "500", flexShrink: 1 },
  numericSmallMuted2: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm, color: colors.mutedForeground, flexShrink: 1 },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  rowBetween: { alignItems: "flex-start", justifyContent: "space-between", paddingVertical: 8, flexDirection: "row", gap: 12 },
  box: { flexShrink: 1 },
  small: { ...sizes.sm },
  xsMuted2: { ...sizes.xs, color: colors.mutedForeground },
  numericSmall2: { ...sizes.sm, fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm, marginTop: 12 },
  small2: { ...sizes.sm, borderTopWidth: 1, borderColor: colors.border, paddingTop: 16 },
  spaced2: { marginTop: 16 },
  xsMediumMutedCaps: { fontFamily: fonts.sans, fontWeight: "500", textTransform: "uppercase", color: colors.mutedForeground, ...sizes.xs, letterSpacing: 0.6, marginBottom: 8 },
  smallMuted2: { color: colors.mutedForeground, ...sizes.sm },
  smallMuted3: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.sm, marginTop: 8 },
  smallMuted4: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.sm },
  xsMuted3: { color: colors.mutedForeground, ...sizes.xs, marginTop: 12 },
  spaced3: { marginTop: 32 },
});
