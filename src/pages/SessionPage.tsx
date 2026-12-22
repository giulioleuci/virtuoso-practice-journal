import { BpmSuggestion } from "@/components/diary/BpmSuggestion";
import { useMemo, useState } from "react";
import { Link, useParams } from "@/ui/router";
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
import { Input } from "@/components/ui/input";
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
import { Div, P, Form, Section, Ul, Li, Span, Aside, H2 } from "@/ui/html";

/** One logged session: read-only summary with its historical snapshot, plus edit and delete. */
export default function SessionPage() {
  const { id } = useParams();
  const found = usePresentationRead("sessions.one", [Number(id) || 0]);
  if (found === undefined) return <Div className="paper-skeleton h-40 w-full" />;
  if (!found) return <EmptyStateNotFound />;
  // Only the newest session of a material may push its results into the next task: older ones would roll targets back.
  return <SessionView key={found.session.id} {...found} />;
}

function EmptyStateNotFound() {
  const { t } = useI18n();
  return <EmptyState title={t("sessionPage.notFound")} />;
}

function SessionView({ session, latest }: { session: Session; latest: boolean }) {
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

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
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
    <Div className="pb-24">
      <Link to="/history" className="mb-4 inline-flex min-h-11 items-center gap-1 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
        <ChevronLeft className="h-4 w-4" />{t("nav.history")}
      </Link>
      <PageHeader
        title={snap?.taskTitle ?? task?.title ?? t("session.sessionTitle")}

        actions={!editing && (
          <>
            <Button variant="outline" onClick={() => setEditing(true)}><Pencil />{t("common.edit")}</Button>
            <Button size="icon" variant="ghost" className="h-11 w-11 hover:text-destructive" aria-label={t("session.delete")} onClick={() => setConfirmDelete(true)}><Trash2 /></Button>
          </>
        )}
      />

      <P className="-mt-4 mb-6 text-sm tabular-nums text-muted-foreground">{formatDate(session.date, lang, "long")}</P>

      {editing ? (
        <Form onSubmit={save} className="max-w-[820px] rounded-lg bg-card p-4 shadow-soft sm:p-6">
          <Div className="mb-6 grid gap-1.5 sm:max-w-xs">
            <Label className="text-xs font-medium text-foreground">{t("common.date")}</Label>
            <Input type="date" required aria-label={t("common.date")} value={date} onChange={(e) => setDate(e.target.value)} />
          </Div>
          <MarksEditor marks={marks} onChange={setMarks} sections={sections} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={showTempo} />
          <Div className="mt-6 space-y-2 border-t border-border pt-6">
            <Label className="text-xs font-medium text-foreground">{t("session.notes")}</Label>
            <Textarea rows={3} maxLength={2000} aria-label={t("session.notes")} value={notes} onChange={(e) => setNotes(e.target.value)} placeholder={t("session.notesPlaceholder")} />
          </Div>
          <FormErrors errors={errors} className="mt-6" />
          <FloatingActions>
            <Button type="button" variant="ghost" onClick={() => { setEditing(false); setMarks(session.marks); setNotes(session.notes ?? ""); setDate(session.date); }}>{t("common.cancel")}</Button>
            <Button type="submit" disabled={errors.length > 0}>{t("common.save")}</Button>
          </FloatingActions>
        </Form>
      ) : (
        <Div className="grid gap-8 min-[901px]:grid-cols-[minmax(0,1fr)_260px] min-[1151px]:grid-cols-[minmax(0,1fr)_340px]">
          <Div className="min-w-0 space-y-10">
            {task && <BpmSuggestion task={task} sourceSession={session} />}
            <Section>
              <SectionHeader title={t("sessionPage.measures")} />
              <Ul className="divide-y divide-border border-t border-border">
                {session.marks.map((m) => (
                  <Li key={m.segmentId ?? "whole"} className="space-y-1 py-3">
                    {m.segmentId !== undefined && <Div className="text-sm font-medium">{sections.find((s) => s.id === m.segmentId)?.label}</Div>}
                    <Div className="flex flex-wrap gap-x-4 text-sm tabular-nums">
                      {m.bpm ? <Span>{tempoLabel(m.noteVal, m.bpm)}</Span> : null}
                      {m.assisted && <Span className="font-medium">{t("methods.assisted")}</Span>}
                      {m.targetBpm !== undefined && <Span className="text-muted-foreground">{t("library.targetTempo")}: {tempoLabel(m.targetNoteVal, m.targetBpm)}</Span>}
                      {RATING_KEYS.map((key) => m[key] === undefined ? null : (
                        <Span key={key}>{key === "confidence" ? `${t("session.confidenceLabel")} ${confidenceLabel(m[key]!)}` : `${t(`rating.${key}`)} ${m[key]}`}</Span>
                      ))}
                    </Div>
                    {!!m.methods?.length && <P className="text-xs text-muted-foreground">{t("methods.used", { names: m.methods.join(", ") })}</P>}
                    {!!m.repetitions?.length && <Ul aria-label={t("reps.title")} className="divide-y divide-border">
                      {m.repetitions.map(row => <Li key={row.id} className="flex items-start justify-between gap-3 py-2 text-sm">
                        <Div className="min-w-0 wrap-anywhere">
                          <P>{row.fragment || t("reps.whole")}</P>
                          <P className="text-xs text-muted-foreground">
                            {[...row.modifiers, row.bpm === undefined ? undefined : tempoLabel(row.noteVal ?? m.noteVal, row.bpm)].filter(Boolean).join(" · ")}
                          </P>
                        </Div>
                        <Span className="shrink-0 font-numeric tabular-nums" aria-label={`${row.count} ${t("reps.count")}${row.targetCount === undefined ? "" : ` · ${t("reps.goal", { n: row.targetCount })}`}`}>
                          {row.count}{row.targetCount === undefined ? "" : ` / ${row.targetCount}`}
                        </Span>
                      </Li>)}
                    </Ul>}
                    {(!!m.layers.length || !!m.techniques.length) && (
                      <Div className="text-xs text-muted-foreground">
                        {[...m.layers.map(layerLabel), ...m.techniques.flatMap((tid) => techName(tid) ?? [])].join(" · ")}
                      </Div>
                    )}
                  </Li>
                ))}
              </Ul>
              {!!session.notStudied?.length && (
                <P className="mt-3 text-sm text-muted-foreground">{t("rating.notStudied")}: {session.notStudied.map((id) => sections.find((s) => s.id === id)?.label ?? "—").join(", ")}</P>
              )}
            </Section>

            {session.notes && (
              <Section>
                <SectionHeader title={t("session.notes")} />
                <P className="whitespace-pre-wrap border-t border-border pt-4 text-sm">{session.notes}</P>
              </Section>
            )}

            {(["improved", "nextFocus"] as const).map((key) => session[key] && (
              <Section key={key}>
                <SectionHeader title={t(`reflection.${key}`)} />
                <P className="whitespace-pre-wrap border-t border-border pt-4 text-sm">{session[key]}</P>
              </Section>
            ))}

            <Section>
              <SectionHeader title={t("audio.title")} />
              <Recorder sections={sections} onClip={async (clip) => {
                try { await applicationCommands.recordings.add({ ...clip, sessionId: session.id, date: session.date, createdAt: Date.now() }); }
                catch { await applicationCommands.audio.discard([clip.uid]); toast.error(t("errors.couldNotSave")); }
              }} />
              {recordings.length > 0 && <Div className="mt-4"><ClipList recordings={recordings} sections={sections} /></Div>}
            </Section>
            {others.length > 0 && (
              <Section>
                <SectionHeader title={t("audio.other")} />
                <ClipList recordings={others} sections={sections} />
              </Section>
            )}
          </Div>

          <Aside className="min-w-0">
            <H2 className="mb-2 font-sans text-xs font-medium uppercase tracking-wider text-muted-foreground">{t("sessionPage.context")}</H2>
            {itemTitle && <P className="text-sm text-muted-foreground">{session.itemId && item && !item.deletedAt ? <Link to={`/library/item/${session.itemId}`} className="hover:underline underline-offset-4">{itemTitle}</Link> : itemTitle}{itemComposer ? ` · ${itemComposer}` : ""}</P>}
            {!!segLabels.length && <P className="mt-2 text-sm italic text-muted-foreground">{segLabels.length > 1 ? t("session.segmentTitle_plural") : t("session.segmentTitle")}: {segLabels.join(", ")}</P>}
            {snap?.collectionName && <P className="text-sm italic text-muted-foreground">{t("session.collectionLabel")}: {snap.collectionName}</P>}
            {snap && <P className="mt-3 text-xs text-muted-foreground">{snap.subjectName}</P>}
            {latest && <Div className="mt-8"><UpdateNextTaskPanel session={session} /></Div>}
          </Aside>
        </Div>
      )}

      <ConfirmDialog open={confirmDelete} onOpenChange={setConfirmDelete} title={t("session.delete")}
        description={`${t("dialog.deleteSessionDesc")}${recordings.length ? ` ${t("audio.deleteSessionClips", { count: recordings.length })}` : ""}`} onConfirm={remove} />
    </Div>
  );
}
