import { BpmSuggestion } from "@/components/diary/BpmSuggestion";
import { useMemo, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useGoBack } from "@/hooks/useGoBack";
import { ChevronLeft, Pencil, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { getSubjectLayers, getSubjectLayerLabel } from "@/lib/domain/subjectLayers";
import { RATING_KEYS, type SegmentMark } from "@/domain/entities/common";
import type { Session } from "@/domain/entities/session";
import { emptyEntry, members, methodsPending } from "@/domain/logic/plan";
import { applicationCommands } from "@/lib/applicationCommands";
import { formatDate } from "@/lib/date";
import { confidenceLabel, tempoLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { flattenErrors, sessionInputSchema } from "@/lib/schemas";
import { sessionsService } from "@/lib/services";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useSessions, useTechniques } from "@/presentation/hooks/useEntities";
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

/** One logged session: read-only summary with its historical snapshot, plus edit and delete. */
export default function SessionPage() {
  const { id } = useParams();
  const sessions = useSessions();
  const session = sessions?.find((s) => s.id === Number(id));
  if (sessions === undefined) return <div className="paper-skeleton h-40 w-full" />;
  if (!session) return <EmptyStateNotFound />;
  // Only the newest session of a material may push its results into the next task: older ones would roll targets back.
  const newer = sessions.some((o) => o.id !== session.id && (session.itemId !== undefined ? o.itemId === session.itemId : session.taskId !== undefined && o.taskId === session.taskId)
    && (o.date > session.date || (o.date === session.date && o.createdAt > session.createdAt)));
  return <SessionView key={session.id} session={session} latest={!newer} />;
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
  const isTheory = subject?.type === "theory";

  const [editing, setEditing] = useState(false);
  const [date, setDate] = useState(session.date);
  const [notes, setNotes] = useState(session.notes ?? "");
  const [marks, setMarks] = useState<SegmentMark[]>(session.marks);
  const [confirmDelete, setConfirmDelete] = useState(false);

  const snap = session.snapshot;
  const snapSections = (snap?.segments ?? []).map((s) => ({ id: Number(s.id), label: s.barStart === undefined ? s.label : `${s.label} · ${t("segments.bars", { start: s.barStart, end: s.barEnd! })}` }));
  // A group practiced as one keeps one row, under its first section, named after all of them.
  const grouped = new Set(session.marks.flatMap((m) => m.with ?? []));
  const sections = snapSections.filter((s) => !grouped.has(s.id)).map((s) => {
    const group = session.marks.find((m) => m.segmentId === s.id && m.with?.length);
    return group ? { ...s, label: members(group).map((id) => snapSections.find((x) => x.id === id)?.label ?? "—").join(" + ") } : s;
  });
  const layerOptions = getSubjectLayers(subject).map(l => ({ value: l, label: getSubjectLayerLabel(subject, l, t) }));
  const techniqueOptions = (techniques ?? []).filter((x) => x.subjectId === session.subjectId).map((x) => ({ value: x.id, label: x.name }));
  const techName = (tid: number) => techniques?.find((x) => x.id === tid)?.name;
  const layerLabel = (l: string) => getSubjectLayerLabel(subject, l, t);

  const errors = useMemo(() => {
    const e = date ? [] : [t("session.dateRequired")];
    if (!marks.length) e.push(t("rating.pickStudied"));
    const unanswered = methodsPending(marks);
    if (unanswered) e.push(t("methods.missingSummary", { count: unanswered }));
    return [...e, ...flattenErrors(sessionInputSchema.safeParse({ notes, marks }))];
  }, [date, notes, marks, t]);

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    if (errors.length) return;
    const studied = new Set(marks.map((m) => m.segmentId));
    const notStudied = session.taskId === undefined ? [] : sections.map((s) => s.id).filter((id) => !studied.has(id));
    await sessionsService.update(session.id, { date, notes: notes.trim() || undefined, marks, notStudied: notStudied.length ? notStudied : undefined });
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
    <div className="pb-24">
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

      <p className="-mt-4 mb-6 text-sm tabular-nums text-muted-foreground">{formatDate(session.date, lang, "long")}</p>

      {editing ? (
        <form onSubmit={save} className="max-w-[820px] rounded-lg bg-card p-4 shadow-soft sm:p-6">
          <div className="mb-6 grid gap-1.5 sm:max-w-xs">
            <Label className="text-xs font-medium text-foreground">{t("common.date")}</Label>
            <Input type="date" required aria-label={t("common.date")} value={date} onChange={(e) => setDate(e.target.value)} />
          </div>
          <MarksEditor marks={marks} onChange={setMarks} sections={sections} seed={(id) => emptyEntry(id)} layerOptions={layerOptions} techniqueOptions={techniqueOptions} modifiers={subject?.practiceModifiers} isTheory={isTheory} showTempo={item ? item.kind !== "theory" : !isTheory} requireRatings={false} />
          <div className="mt-6 space-y-2 border-t border-border pt-6">
            <Label className="text-xs font-medium text-foreground">{t("session.notes")}</Label>
            <Textarea rows={3} maxLength={2000} aria-label={t("session.notes")} value={notes} onChange={(e) => setNotes(e.target.value)} placeholder={t("session.notesPlaceholder")} />
          </div>
          <FormErrors errors={errors} className="mt-6" />
          <FloatingActions>
            <Button type="button" variant="ghost" onClick={() => { setEditing(false); setMarks(session.marks); setNotes(session.notes ?? ""); setDate(session.date); }}>{t("common.cancel")}</Button>
            <Button type="submit" disabled={errors.length > 0}>{t("common.save")}</Button>
          </FloatingActions>
        </form>
      ) : (
        <div className="grid gap-8 min-[901px]:grid-cols-[minmax(0,1fr)_260px] min-[1151px]:grid-cols-[minmax(0,1fr)_340px]">
          <div className="min-w-0 space-y-10">
            {task && <BpmSuggestion task={task} sourceSession={session} />}
            <section>
              <SectionHeader title={t("sessionPage.measures")} />
              <ul className="divide-y divide-border border-t border-border">
                {session.marks.map((m) => (
                  <li key={m.segmentId ?? "whole"} className="space-y-1 py-3">
                    {m.segmentId !== undefined && <div className="text-sm font-medium">{sections.find((s) => s.id === m.segmentId)?.label}</div>}
                    <div className="flex flex-wrap gap-x-4 text-sm tabular-nums">
                      {m.bpm ? <span>{tempoLabel(m.noteVal, m.bpm)}</span> : null}
                      {m.assisted && <span className="font-medium">{t("methods.assisted")}</span>}
                      {m.targetBpm !== undefined && <span className="text-muted-foreground">{t("library.targetTempo")}: {tempoLabel(m.targetNoteVal, m.targetBpm)}</span>}
                      {RATING_KEYS.map((key) => m[key] === undefined ? null : (
                        <span key={key}>{key === "confidence" ? `${t("session.confidenceLabel")} ${confidenceLabel(m[key]!)}` : `${t(`rating.${key}`)} ${m[key]}`}</span>
                      ))}
                    </div>
                    {!!m.methods?.length && <p className="text-xs text-muted-foreground">{t("methods.used", { names: m.methods.join(", ") })}</p>}
                    {!!m.repetitions?.length && <ul aria-label={t("reps.title")} className="divide-y divide-border">
                      {m.repetitions.map(row => <li key={row.id} className="flex items-start justify-between gap-3 py-2 text-sm">
                        <div className="min-w-0 [overflow-wrap:anywhere]">
                          <p>{row.fragment || t("reps.whole")}</p>
                          <p className="text-xs text-muted-foreground">
                            {[...row.modifiers, row.bpm === undefined ? undefined : tempoLabel(row.noteVal ?? m.noteVal, row.bpm)].filter(Boolean).join(" · ")}
                          </p>
                        </div>
                        <span className="shrink-0 font-numeric tabular-nums" aria-label={`${row.count} ${t("reps.count")}${row.targetCount === undefined ? "" : ` · ${t("reps.goal", { n: row.targetCount })}`}`}>
                          {row.count}{row.targetCount === undefined ? "" : ` / ${row.targetCount}`}
                        </span>
                      </li>)}
                    </ul>}
                    {(!!m.layers.length || !!m.techniques.length) && (
                      <div className="text-xs text-muted-foreground">
                        {[...m.layers.map(layerLabel), ...m.techniques.flatMap((tid) => techName(tid) ?? [])].join(" · ")}
                      </div>
                    )}
                  </li>
                ))}
              </ul>
              {!!session.notStudied?.length && (
                <p className="mt-3 text-sm text-muted-foreground">{t("rating.notStudied")}: {session.notStudied.map((id) => sections.find((s) => s.id === id)?.label ?? "—").join(", ")}</p>
              )}
            </section>

            {session.notes && (
              <section>
                <SectionHeader title={t("session.notes")} />
                <p className="whitespace-pre-wrap border-t border-border pt-4 text-sm">{session.notes}</p>
              </section>
            )}

            {(["improved", "nextFocus"] as const).map((key) => session[key] && (
              <section key={key}>
                <SectionHeader title={t(`reflection.${key}`)} />
                <p className="whitespace-pre-wrap border-t border-border pt-4 text-sm">{session[key]}</p>
              </section>
            ))}

            <section>
              <SectionHeader title={t("audio.title")} />
              <Recorder sections={sections} onClip={async (clip) => {
                try { await applicationCommands.recordings.add({ ...clip, sessionId: session.id, date: session.date, createdAt: Date.now() }); }
                catch { await applicationCommands.audio.discard([clip.uid]); toast.error(t("errors.couldNotSave")); }
              }} />
              {recordings.length > 0 && <div className="mt-4"><ClipList recordings={recordings} sections={sections} /></div>}
            </section>
            {others.length > 0 && (
              <section>
                <SectionHeader title={t("audio.other")} />
                <ClipList recordings={others} sections={sections} />
              </section>
            )}
          </div>

          <aside className="min-w-0">
            <h2 className="mb-2 font-sans text-xs font-medium uppercase tracking-wider text-muted-foreground">{t("sessionPage.context")}</h2>
            {itemTitle && <p className="text-sm text-muted-foreground">{session.itemId && item && !item.deletedAt ? <Link to={`/library/item/${session.itemId}`} className="hover:underline underline-offset-4">{itemTitle}</Link> : itemTitle}{itemComposer ? ` · ${itemComposer}` : ""}</p>}
            {!!segLabels.length && <p className="mt-2 text-sm italic text-muted-foreground">{segLabels.length > 1 ? t("session.segmentTitle_plural") : t("session.segmentTitle")}: {segLabels.join(", ")}</p>}
            {snap?.collectionName && <p className="text-sm italic text-muted-foreground">{t("session.collectionLabel")}: {snap.collectionName}</p>}
            {snap && <p className="mt-3 text-xs text-muted-foreground">{snap.subjectName}</p>}
            {latest && <div className="mt-8"><UpdateNextTaskPanel session={session} /></div>}
          </aside>
        </div>
      )}

      <ConfirmDialog open={confirmDelete} onOpenChange={setConfirmDelete} title={t("session.delete")}
        description={`${t("dialog.deleteSessionDesc")}${recordings.length ? ` ${t("audio.deleteSessionClips", { count: recordings.length })}` : ""}`} onConfirm={remove} />
    </div>
  );
}
