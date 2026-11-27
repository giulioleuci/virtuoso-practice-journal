import { useEffect, useMemo, useRef, useState } from "react";
import * as DialogPrimitive from "@radix-ui/react-dialog";
import { Dialog, DialogPortal, DialogTitle } from "@/components/ui/dialog";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useWakeLock } from "@/hooks/useWakeLock";
import { BPM_MIN, BPM_MAX, COMPOUND_NOTES, SIMPLE_NOTES } from "@/domain/constants/noteValues";
import { CLICK_LEVELS } from "@/domain/constants/clickLevels";
import type { SegmentMark } from "@/domain/entities/common";
import type { Collection } from "@/domain/entities/collection";
import type { LibraryItem, Segment } from "@/domain/entities/library";
import type { Task } from "@/domain/entities/task";
import type { AudioDraft } from "@/domain/entities/audio";
import { resolveTempoContext, tempoOwner } from "@/domain/logic/tempoProgression";
import type { TempoContext, TempoOwner } from "@/domain/entities/tempoProgression";
import type { TempoProgressionView } from "@/application/useCases/tempoProgression";
import { entryFor, marksFromPlan, orderSubtasks, planSegmentIds, scheduledSubtaskOrder } from "@/domain/logic/plan";
import { useTechniques } from "@/presentation/hooks/useEntities";
import { useSessionDraft } from "@/presentation/hooks/useSessionDraft";
import { taskDraftScope } from "@/lib/sessionDrafts";
import { useI18n } from "@/lib/i18n";
import { today } from "@/lib/date";
import { NOTE_GLYPH } from "@/lib/constants";
import { Button } from "@/components/ui/button";
import { RatingFields } from "@/components/shared/RatingFields";
import { ClipDraftList, Recorder } from "./Recorder";
import { Slider } from "@/components/ui/slider";
import { X, Volume2, VolumeX, MessageSquareQuote, CircleHelp, ChevronLeft, ChevronRight, Dot, TimerOff, ArrowUp, ArrowDown } from "lucide-react";
import { cn } from "@/lib/utils";
import { ItemHelpSheet } from "@/components/library/ItemHelpSheet";
import { NotesHistory } from "./NotesHistory";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { BeatDots, Pendulum } from "./Metronome";
import { useMetronome } from "@/hooks/useMetronome";

interface Props {
  task: Task;
  onClose: () => void;
  onFinish: (payload: { marks: SegmentMark[]; clips: AudioDraft[] }) => void;
  onShowAnswers?: () => void;
}

const DEFAULT_BPM = 60;

const segmentTitle = ({ label, barStart, barEnd }: Segment) => (barStart === undefined || barEnd === undefined ? label : `${label} (${barStart}-${barEnd})`);

export function PracticeMode({ task, onClose: closeOverlay, onFinish, onShowAnswers }: Props) {
  const { t, lang } = useI18n();
  const item = usePresentationRead<LibraryItem | undefined>("library.item", [task.itemId]);
  const segments = usePresentationRead<Segment[]>("segments.ids", [planSegmentIds(task.plan)]);
  const collection = usePresentationRead<Collection | undefined>("collections.one", [task.collectionId]);
  const techniques = useTechniques();
  const lastMarks = usePresentationRead<SegmentMark[]>("sessions.lastMarks", [task.id, task.itemId, planSegmentIds(task.plan), today()]);

  // Screen wake lock so the device doesn't sleep mid-practice
  useWakeLock(true);


  // One mark per section: the metronome shows and edits the tempo of the current one.
  const { draft, update, storageFailed, restored } = useSessionDraft(taskDraftScope(task), { marks: marksFromPlan(task.plan).map((m) => ({ ...m, bpm: undefined, noteVal: undefined })), notes: "", clips: [], needHelp: false, helpText: "" });
  const order = scheduledSubtaskOrder(task);
  const marks = useMemo(() => {
    const entries = draft.marks.length ? draft.marks : marksFromPlan(task.plan);
    if (order === "custom") {
      const rank = new Map(task.plan.map((entry, index) => [entry.segmentId, index]));
      return [...entries].sort((a, b) => (rank.get(a.segmentId) ?? rank.size) - (rank.get(b.segmentId) ?? rank.size));
    }
    return orderSubtasks(entries, order, segments, lang);
  }, [draft.marks, task.plan, order, segments, lang]);
  const { clips } = draft;
  const setMarks = (value: SegmentMark[]) => update({ marks: value });
  const setClips = (value: AudioDraft[] | ((all: AudioDraft[]) => AudioDraft[])) => update({ clips: typeof value === "function" ? value(clips) : value });
  const [current, setCurrent] = useState(0);
  useEffect(() => { document.querySelector("[data-seg-current]")?.scrollIntoView?.({ inline: "center", block: "nearest" }); }, [current]);
  const [asking, setAsking] = useState(false);
  const [hasHint, setHasHint] = useState(false);
  const [recording, setRecording] = useState(false);
  const returnFocus = useRef(document.activeElement as HTMLElement | null);
  const onClose = () => { if (!storageFailed || window.confirm(t("draft.leaveWarning"))) closeOverlay(); };
  const mark = marks[current] ?? marks[0] ?? marksFromPlan(task.plan)[0];
  const bpm = mark.bpm ?? DEFAULT_BPM;
  const noteVal = mark.noteVal;
  const patchMark = (patch: Partial<SegmentMark>) => setMarks(marks.map((m, i) => (i === current ? { ...m, ...patch } : m)));
  const setBpm = (next: number | ((b: number) => number)) => patchMark({ bpm: typeof next === "function" ? next(bpm) : next });
  const setNoteVal = (nv: SegmentMark["noteVal"]) => patchMark({ noteVal: nv });
  const segmentOf = (id: number | undefined) => { const sg = segments?.find((x) => x.id === id); return sg && segmentTitle(sg); };
  const focusTechniques = mark.techniques.map((id) => techniques?.find((x) => x.id === id)?.name).filter(Boolean) as string[];

  // Seed the starting tempo once the history loads: each section's last reached tempo and note
  // value win; otherwise half the target in the target's note value; otherwise 60 ♩.
  const seededRef = useRef(false);
  useEffect(() => {
    if (seededRef.current || lastMarks === undefined) return;
    seededRef.current = true;
    update({ marks: marks.map((m) => {
      if (restored && m.bpm !== undefined) return m;
      const prev = entryFor(lastMarks, m.segmentId);
      // Only the planned click level applies (a session without click is a per-session choice); the section resumes with its last meter.
      const m2 = { ...m, beatsPerBar: m.beatsPerBar ?? prev?.beatsPerBar };
      if (prev?.bpm !== undefined) return { ...m2, bpm: prev.bpm, noteVal: prev.noteVal ?? m.targetNoteVal ?? "quarter" };
      if (m.targetBpm) return { ...m2, bpm: Math.max(30, Math.round(m.targetBpm / 2)), noteVal: m.targetNoteVal ?? "quarter" };
      return { ...m2, bpm: DEFAULT_BPM, noteVal: m.targetNoteVal ?? "quarter" };
    }) });
  }, [lastMarks, marks, restored, update]);

  // Metronome
  const [muted, setMuted] = useState(false);
  const beatsPerBar = mark.beatsPerBar ?? 1;
  const click = mark.click ?? "all";
  const [showDottedNotes, setShowDottedNotes] = useState(false);
  const { on: meterOn, pulse, toggle } = useMetronome({ bpm, beatsPerBar, muted, click });
  // Without a click nothing sounds, so a running metronome stops when the level goes silent.
  const pick = (patch: Partial<SegmentMark>) => { if (patch.click === "none" && meterOn) toggle(); patchMark(patch); };

  // Read-through without the click: the ratings go on, the metronome tempo is left out of the log.
  const [skipTempo, setSkipTempo] = useState(false);
  const finish = () => {
    if (recording) return;
    update({ marks, clips });
    onFinish({ marks: skipTempo ? marks.map((m) => ({ ...m, bpm: undefined, noteVal: undefined })) : marks, clips });
  };


  const last = lastMarks && entryFor(lastMarks, mark.segmentId);
  const targetGlyph = NOTE_GLYPH[mark.targetNoteVal ?? "quarter"];

  return (
    <Dialog open onOpenChange={(open) => { if (!open) onClose(); }}>
    <DialogPortal>
    <DialogPrimitive.Overlay className="fixed inset-0 z-[80] bg-background" />
    <DialogPrimitive.Content aria-describedby={undefined} onInteractOutside={(event) => event.preventDefault()} onCloseAutoFocus={(event) => { event.preventDefault(); returnFocus.current?.focus(); }} className="fixed inset-0 z-[80] flex flex-col overflow-y-auto bg-background animate-fade-in motion-reduce:animate-none pb-[env(safe-area-inset-bottom)] pt-[env(safe-area-inset-top)]">
      <div className="mx-auto flex w-full max-w-[760px] flex-1 flex-col gap-3 px-4 pb-28 pt-3 min-[700px]:px-9 min-[900px]:max-w-[1100px] short-landscape:max-w-none short-landscape:pb-4 short-landscape:pt-2">
        <DialogTitle className="sr-only">{t("practice.practiceMode")}</DialogTitle>
        {storageFailed && <p role="alert" className="text-xs text-destructive">{t("draft.storageFailed")}</p>}

        {/* Piece context folds behind the title; the target tempo stays in the metronome. */}
        <div className="flex items-start justify-between gap-3">
          <details className="group min-w-0 flex-1">
            <summary className="flex min-h-11 cursor-pointer list-none items-start gap-1.5 pt-1.5 [&::-webkit-details-marker]:hidden">
              <h2 className="min-w-0 break-words font-serif text-lg font-semibold leading-tight">{task.title}</h2>
              <ChevronRight aria-hidden="true" className="mt-1 h-4 w-4 shrink-0 text-muted-foreground transition-transform group-open:rotate-90 motion-reduce:transition-none" />
            </summary>
            <div className="space-y-1 pb-1">
              {item && <p className="text-sm text-muted-foreground">{item.title}{item.composer ? ` · ${item.composer}` : ""}</p>}
              {collection && <p className="text-sm italic text-muted-foreground">{t("practice.collectionLabel")}: {collection.name}</p>}
              {(!!mark.layers.length || !!focusTechniques.length) && (
                <p className="text-xs text-muted-foreground">{[...mark.layers, ...focusTechniques].join(", ")}</p>
              )}
              {task.executionNotes && <p className="whitespace-pre-wrap text-xs text-muted-foreground">{task.executionNotes}</p>}
              {onShowAnswers && (
                <button onClick={onShowAnswers} className="inline-flex min-h-11 items-center gap-1.5 text-[0.8125rem] font-medium text-primary hover:underline underline-offset-4">
                  <MessageSquareQuote className="h-4 w-4" />
                  {t("teacherAnswers.openLabel")}
                </button>
              )}
            </div>
          </details>
          <div className="flex shrink-0">
            {task.itemId !== undefined && <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0" onClick={() => setAsking(true)} aria-label={t("practice.askTeacher")}><CircleHelp /></Button>}
            <NotesHistory itemId={task.itemId} />
            <Button size="icon" variant="ghost" className="h-11 w-11 shrink-0" onClick={onClose} aria-label={t("practice.close")}><X /></Button>
          </div>
        </div>
        {(marks.length > 1 || !!segmentOf(mark.segmentId)) && (
          <ol className="-mx-4 flex flex-nowrap gap-x-4 overflow-x-auto px-4 text-xs min-[700px]:mx-0 min-[700px]:px-0 text-muted-foreground" aria-label={t("practice.segmentsLabel")}>
            {marks.map((m, i) => (
              <li key={m.segmentId ?? i} className="shrink-0">
                <button type="button" aria-current={i === current} data-seg-current={i === current || undefined} onClick={() => setCurrent(i)} className={cn("inline-flex min-h-11 items-center gap-1", i === current ? "font-semibold text-primary" : "hover:text-foreground")}>
                  <span className={cn("whitespace-nowrap", m.confidence !== undefined && "line-through")}>{segmentOf(m.segmentId)}</span>
                </button>
              </li>
            ))}
          </ol>
        )}

        <section className="grid min-w-0 gap-x-8 gap-y-2.5 rounded-lg bg-card p-3.5 shadow-soft min-[700px]:p-7 min-[900px]:grid-cols-2 short-landscape:grid-cols-2 short-landscape:p-4" aria-label={t("practice.metronome")}>
          <div className="col-span-full flex flex-wrap items-center justify-between gap-2">
            <Recorder sections={[]} segmentId={mark.segmentId} compact onClip={(clip) => setClips((c) => [...c, clip])} onRecordingChange={setRecording} />
            <div className="flex items-center gap-2">
              <Button type="button" size="icon" variant={skipTempo ? "secondary" : "outline"} className="h-11 w-11" aria-pressed={skipTempo} title={t("practice.skipTempo")} aria-label={t("practice.skipTempo")} onClick={() => { if (!skipTempo && meterOn) toggle(); setSkipTempo((v) => !v); }}><TimerOff /></Button>
              {!skipTempo && click !== "none" && <>
                <Button type="button" size="icon" variant="outline" className="h-11 w-11" onClick={() => setMuted((m) => !m)} aria-label={muted ? t("practice.unmute") : t("practice.mute")}>
                  {muted ? <VolumeX /> : <Volume2 />}
                </Button>
                <Button className="min-h-11" onClick={() => { if (!meterOn && mark.bpm === undefined) patchMark({ bpm }); toggle(); }} aria-pressed={meterOn}>
                  {meterOn ? t("practice.stop") : t("practice.start")}
                </Button>
              </>}
            </div>
          </div>

          {marks.length > 1 && (
            <div className="col-span-full flex items-center justify-between gap-2 border-t border-border pt-1">
              <Button type="button" size="icon" variant="ghost" className="h-11 w-11" disabled={current === 0} onClick={() => setCurrent(current - 1)} aria-label={t("practice.prevSection")}><ChevronLeft /></Button>
              <p className="min-w-0 flex-1 text-center text-sm tabular-nums text-muted-foreground">{t("session.segmentIndicator", { current: String(current + 1), total: String(marks.length) })}</p>
              <Button type="button" size="icon" variant="ghost" className="h-11 w-11" disabled={current === marks.length - 1} onClick={() => setCurrent(current + 1)} aria-label={t("practice.nextSection")}><ChevronRight /></Button>
            </div>
          )}

          {!skipTempo && <>
          <div className="grid min-w-0 gap-2">
            <div className="flex flex-wrap items-center justify-between gap-1.5">
              <div className="flex gap-1">
                {[-5, -1].map((d) => (
                  <Button key={d} type="button" variant="outline" className="h-10 min-w-10 px-1 text-xs tabular-nums" onClick={() => setBpm((b) => Math.min(BPM_MAX, Math.max(BPM_MIN, b + d)))} aria-label={t("practice.bpmDecrease", { step: Math.abs(d) })}>{d}</Button>
                ))}
              </div>
              <div className="min-w-0 text-center" aria-live="off">
                <p className={cn("flex items-center justify-center gap-1.5 font-numeric text-[2.75rem] leading-none min-[700px]:text-[4.5rem] tabular-nums", hasHint && "text-primary")}><span aria-hidden="true">{NOTE_GLYPH[noteVal ?? "quarter"]}</span>{bpm}</p>
              </div>
              <div className="flex gap-1">
                {[1, 5].map((d) => (
                  <Button key={d} type="button" variant="outline" className="h-10 min-w-10 px-1 text-xs tabular-nums" onClick={() => setBpm((b) => Math.min(BPM_MAX, Math.max(BPM_MIN, b + d)))} aria-label={t("practice.bpmIncrease", { step: d })}>+{d}</Button>
                ))}
              </div>
            </div>
            <Slider value={[bpm]} min={BPM_MIN} max={BPM_MAX} step={1} onValueChange={(v) => setBpm(v[0])} aria-label={t("practice.bpmUnit")} />
            <div className="grid grid-cols-[auto_6rem_minmax(0,1fr)] items-end gap-2 border-b border-border">
              <BeatDots on={meterOn} pulse={pulse} beatsPerBar={beatsPerBar} click={click} />
              <Pendulum on={meterOn && click === "all"} pulse={pulse} bpm={bpm} beatsPerBar={beatsPerBar} />
              <p className="flex min-w-0 flex-col items-end self-center font-numeric text-xs tabular-nums text-muted-foreground">
                {!!mark.targetBpm && <span>{t("diary.targetBpm", { note: targetGlyph, bpm: mark.targetBpm })}</span>}
                <span className="flex flex-wrap justify-end gap-x-3">
                  {last?.bpm !== undefined && <span>{t("practice.lastBpm", { note: NOTE_GLYPH[last.noteVal ?? "quarter"], bpm: last.bpm })}</span>}
                  {last?.confidence !== undefined && <span>{t("practice.lastSafety", { stars: last.confidence })}</span>}
                </span>
                <TempoHint task={task} mark={mark} segments={segments} onPick={pick} onPresence={setHasHint} />
              </p>
            </div>
          </div>

          <details className="group min-w-0 self-start border-b border-border min-[900px]:border-b-0">
            <summary className="flex min-h-11 cursor-pointer list-none items-center justify-between gap-3 text-xs text-muted-foreground [&::-webkit-details-marker]:hidden">
              <span className="flex flex-wrap gap-x-4">
                <span>{t("practice.beatsPerBar")} <span className="font-medium tabular-nums text-foreground">{beatsPerBar}</span></span>
                <span>{t("practice.noteLabel")} <span className="text-base leading-none text-foreground">{NOTE_GLYPH[noteVal ?? "quarter"]}</span></span>
                <span>{t("practice.clickLevel")} <span className="font-medium text-foreground">{t(`click.${click}`)}</span></span>
              </span>
              <ChevronRight aria-hidden="true" className="h-4 w-4 shrink-0 transition-transform group-open:rotate-90 motion-reduce:transition-none" />
            </summary>
            <div className="grid gap-1 pb-2">
              <div role="group" aria-label={t("practice.beatsPerBar")} className="flex flex-wrap items-center justify-between gap-x-2">
                <span className="text-xs text-muted-foreground">{t("practice.beatsPerBar")}</span>
                <div className="flex gap-0.5">
                  {[1, 2, 3, 4, 6].map((n) => (
                    <button key={n} type="button" aria-pressed={beatsPerBar === n} onClick={() => patchMark({ beatsPerBar: n })}
                      className={cn("h-11 w-11 rounded-lg text-sm tabular-nums", beatsPerBar === n ? "bg-secondary text-foreground" : "text-muted-foreground hover:bg-secondary/40")}>
                      {n}
                    </button>
                  ))}
                </div>
              </div>
              <div role="group" aria-label={t("practice.clickLevel")} className="grid gap-1">
                <span className="text-xs text-muted-foreground">{t("practice.clickLevel")}</span>
                <div className="flex flex-wrap gap-0.5">
                  {CLICK_LEVELS.filter((l) => l !== "1-3" || beatsPerBar === 4 || click === "1-3").map((l) => (
                    <button key={l} type="button" aria-pressed={click === l} onClick={() => pick({ click: l })}
                      className={cn("min-h-11 rounded-lg px-3 text-xs", click === l ? "bg-secondary font-medium text-foreground" : "text-muted-foreground hover:bg-secondary/40")}>
                      {t(`click.${l}`)}
                    </button>
                  ))}
                </div>
              </div>
              <div role="group" aria-label={t("practice.noteLabel")} className="flex flex-wrap items-center justify-between gap-x-2">
                <span className="text-xs text-muted-foreground">{t("practice.noteLabel")}</span>
                <div className="flex gap-0.5">
                  {(showDottedNotes ? COMPOUND_NOTES : SIMPLE_NOTES).map((nv) => (
                    <button key={nv} type="button" aria-pressed={noteVal === nv} onClick={() => setNoteVal(nv)} title={t(`note.${nv}`)} aria-label={t(`note.${nv}`)}
                      className={cn("h-11 min-w-11 rounded-lg px-1 text-base leading-none", noteVal === nv ? "bg-secondary text-foreground" : "text-muted-foreground hover:bg-secondary/40")}>
                      {NOTE_GLYPH[nv]}
                    </button>
                  ))}
                  <button type="button" aria-pressed={showDottedNotes} onClick={() => setShowDottedNotes((value) => !value)} title={t("note.dotted")} aria-label={t("note.dotted")}
                    className={cn("ml-1 inline-flex h-11 w-11 items-center justify-center rounded-lg", showDottedNotes ? "bg-secondary text-foreground" : "text-muted-foreground hover:bg-secondary/40")}>
                    <Dot aria-hidden="true" className="h-6 w-6" />
                  </button>
                </div>
              </div>
            </div>
          </details>
          </>}

          <div className="col-span-full pt-2.5">
            <RatingFields compact mark={mark} onChange={patchMark} />
          </div>

          {clips.length > 0 && (
            <div className="col-span-full space-y-3 border-t border-border pt-3">
              <h3 className="font-sans text-sm font-medium">{t("audio.title")}</h3>
              <ClipDraftList clips={clips} onChange={setClips} sections={segments?.map((s) => ({ id: s.id, label: s.label })) ?? []} />
            </div>
          )}
        </section>

        {/* On a short landscape screen the bar would cover the metronome: it joins the page flow instead. */}
        <FloatingActions className="mx-auto max-w-[760px] bottom-[calc(12px+env(safe-area-inset-bottom))] min-[700px]:left-8 min-[1151px]:left-8 min-[1600px]:left-8 max-[699px]:[&>button]:h-auto max-[699px]:[&>button]:min-h-11 max-[699px]:[&>button]:flex-1 max-[699px]:[&>button]:whitespace-normal short-landscape:static short-landscape:mt-4">
          <Button variant="ghost" onClick={onClose}>{t("draft.leave")}</Button>
          <Button disabled={recording} onClick={finish}>{t("practice.finishLog")}</Button>
        </FloatingActions>
      </div>
      {task.itemId !== undefined && <ItemHelpSheet open={asking} onOpenChange={setAsking} itemId={task.itemId} itemTitle={item?.title ?? task.title} prefix={segmentOf(mark.segmentId) ? `${segmentOf(mark.segmentId)}: ` : ""} />}
    </DialogPrimitive.Content>
    </DialogPortal>
    </Dialog>
  );
}

/** The progression engine's next tempo for this section, offered, never applied: a tap moves the metronome there. */
function TempoHint({ task, mark, segments, onPick, onPresence }: { task: Task; mark: SegmentMark; segments?: Segment[]; onPick: (patch: Partial<SegmentMark>) => void; onPresence: (present: boolean) => void }) {
  const owner = tempoOwner(task);
  const context = owner && segments ? resolveTempoContext(task, mark, segments) : undefined;
  const absent = !(owner && context);
  useEffect(() => { if (absent) onPresence(false); }, [absent, onPresence]);
  return owner && context ? <TempoHintButton owner={owner} context={context} onPick={onPick} onPresence={onPresence} /> : null;
}

function TempoHintButton({ owner, context, onPick, onPresence }: { owner: TempoOwner; context: TempoContext; onPick: (patch: Partial<SegmentMark>) => void; onPresence: (present: boolean) => void }) {
  const { t } = useI18n();
  const view = usePresentationRead<TempoProgressionView>("tempo.progression", [owner, context]);
  const suggestion = view?.evaluation?.suggestion;
  useEffect(() => { onPresence(!!suggestion); return () => onPresence(false); }, [suggestion, onPresence]);
  if (!suggestion) return null;
  const Arrow = suggestion.direction === "decrease" ? ArrowDown : ArrowUp;
  const level = suggestion.click && t(`click.${suggestion.click}`);
  const label = level ? t(!view.state?.click || view.state.click === "all" ? "practice.suggestRelease" : "practice.suggestClick", { level }) : t("practice.suggestBpm", { note: NOTE_GLYPH[suggestion.tempo.noteVal], bpm: suggestion.tempo.bpm });
  return (
    <button type="button" onClick={() => onPick(suggestion.click ? { ...suggestion.tempo, click: suggestion.click } : suggestion.tempo)} className="inline-flex min-h-11 items-center gap-1 text-base font-semibold text-primary hover:underline underline-offset-4">
      <Arrow aria-hidden="true" className="h-4 w-4" />{label}
    </button>
  );
}
