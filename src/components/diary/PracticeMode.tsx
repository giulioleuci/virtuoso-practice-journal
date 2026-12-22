import { PieceHints } from "@/components/diary/WholePieceHint";
import { useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { Dialog, DialogScreen, DialogTitle } from "@/components/ui/dialog";
import { usePresentationRead } from "@/presentation/hooks/usePresentationQuery";
import { useWakeLock } from "@/hooks/useWakeLock";
import { BPM_MIN, SLIDER_BPM_MAX } from "@/domain/constants/noteValues";
import { tap } from "@/domain/logic/tapTempo";
import { barBeats } from "@/domain/logic/click";
import type { SegmentMark } from "@/domain/entities/common";
import type { Segment } from "@/domain/entities/library";
import { SUBTASK_ORDERS, type SubtaskOrder, type Task } from "@/domain/entities/task";
import type { AudioDraft } from "@/domain/entities/audio";
import { resolveTempoContext, tempoOffer, tempoOwner } from "@/domain/logic/tempoProgression";
import type { TempoContext, TempoOwner } from "@/domain/entities/tempoProgression";
import { SkipBadge, SkipMark } from "./SkipBadge";
import { worstSkip } from "@/domain/logic/skipAlert";
import { entryFor, entryKey, members, entryLabel, lastMarkFor, marksFromPlan, planSegmentIds, scheduledSubtaskOrder, withHintedMethods, withRepetitionMethods } from "@/domain/logic/plan";
import { arrangeMarks, blankMarks, DEFAULT_BPM, startingMark } from "@/domain/logic/practiceMarks";
import { studyRoutinesService, tasksService } from "@/lib/services";
import { subtaskOrderLabel } from "@/lib/constants";
import { toast } from "@/ui/toast";
import { confirm } from "@/ui/app";
import { useNoteSessions, useProfile, useTask, useTechniques } from "@/presentation/hooks/useEntities";
import { useSessionDraft } from "@/presentation/hooks/useSessionDraft";
import { taskDraftScope } from "@/lib/sessionDrafts";
import { useI18n } from "@/lib/i18n";
import { today } from "@/lib/date";
import { NOTE_GLYPH } from "@/domain/constants/noteValues";
import { Button } from "@/components/ui/button";
import { RatingFields } from "@/components/shared/RatingFields";
import { ClipDraftList, Recorder } from "./Recorder";
import { Slider } from "@/components/ui/slider";
import { X, MessageSquareQuote, MessageCircleQuestion, ChevronLeft, ChevronRight, TimerOff, ArrowUp, ArrowDown, MoreVertical, NotebookText, Pause, Play, Target, History, Star, Bookmark, type LucideIcon } from "@/ui/icons";
import { clampBpm } from "@/domain/logic/tempo";
import { cn } from "@/lib/utils";
import { ItemHelpSheet } from "@/components/library/ItemHelpSheet";
import { NotesHistory } from "./NotesHistory";
import { FloatingActions } from "@/components/shared/FloatingActions";
import { BeatDots, Pendulum } from "./Metronome";
import { ClickOptions } from "./ClickOptions";
import { RecentRunsSheet } from "./RecentRunsSheet";
import { AssistedChoice, MethodChips } from "./MethodsField";
import { RepetitionsEditor } from "./RepetitionsEditor";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { DropdownMenu, DropdownMenuCheckboxItem, DropdownMenuContent, DropdownMenuItem, DropdownMenuRadioGroup, DropdownMenuRadioItem, DropdownMenuSeparator, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { useMetronome } from "@/hooks/useMetronome";
import { usePracticeClock } from "@/hooks/usePracticeClock";
import { formatClock } from "@/lib/format";
import { usePracticeBlocks } from "@/hooks/usePracticeBlocks";
import { Div, P, Details, Summary, H2, Span, Ol, Li, Button as HtmlButton, Section, H3 } from "@/ui/html";

interface Props {
  task: Task;
  onClose: () => void;
  onFinish: (payload: { marks: SegmentMark[]; clips: AudioDraft[]; durationMs: number }) => void;
  onShowAnswers?: () => void;
}

export function PracticeMode({ task: opened, onClose: closeOverlay, onFinish, onShowAnswers }: Props) {
  // Live: merging sections or going whole from here changes the subtasks at once.
  const task = useTask(opened.id) ?? opened;
  const { t, lang } = useI18n();
  const subject = usePresentationRead("subjects.one", [task.subjectId]);
  const item = usePresentationRead("library.item", [task.itemId]);
  const segments = usePresentationRead("segments.ids", [planSegmentIds(task.plan)]);
  // Subtasks left out of earlier, otherwise practiced occurrences of this series or routine.
  const skips = usePresentationRead("tasks.skipAlerts", [task.date])?.[task.id!];
  const settingsSkipLevels = useProfile()?.skipLevels;
  const skipLevels = skips?.levels ?? settingsSkipLevels;
  const skipOf = (m: SegmentMark) => worstSkip(members(m).map((id) => skips?.subtasks?.[id]));
  const collection = usePresentationRead("collections.one", [task.collectionId]);
  const techniques = useTechniques();
  const lastMarks = usePresentationRead("sessions.lastMarks", [task.id, task.itemId, planSegmentIds(task.plan), today()]);

  // Screen wake lock so the device doesn't sleep mid-practice
  useWakeLock(true);


  // One mark per section: the metronome shows and edits the tempo of the current one.
  const { draft, update, storageFailed } = useSessionDraft(taskDraftScope(task), { marks: blankMarks(task.plan), notes: "", clips: [], needHelp: false, helpText: "" });
  const [order, setOrder] = useState(() => scheduledSubtaskOrder(task));
  const arrange = (by: SubtaskOrder, saved = draft.marks) => arrangeMarks(task.plan, saved, by, segments, lang, lastMarks);
  // eslint-disable-next-line react-hooks/exhaustive-deps
  const marks = useMemo(() => arrange(order), [draft.marks, task.plan, order, segments, lang, lastMarks]);
  const { clips } = draft;
  const setMarks = (value: SegmentMark[]) => update({ marks: value });
  const setClips = (value: AudioDraft[] | ((all: AudioDraft[]) => AudioDraft[])) => update({ clips: typeof value === "function" ? value(clips) : value });
  const [current, setCurrent] = useState(0);
  // The current section stays in view in the pager.
  const pager = useRef<any>(null);
  const tabX = useRef<number[]>([]);
  useEffect(() => { pager.current?.scrollTo?.({ x: Math.max(0, (tabX.current[current] ?? 0) - 96), animated: true }); }, [current]);
  const [aboutOpen, setAboutOpen] = useState(false);
  const [asking, setAsking] = useState(false);
  const [historyOpen, setHistoryOpen] = useState(false);
  const noteSessions = useNoteSessions(task.itemId);
  const [readingNotes, setReadingNotes] = useState(false);
  // Each section opens on its fragments when it has some; otherwise on the tab that closes it.
  const tabFor = (i: number) => (marks[i]?.repetitions?.length ? "reps" : "outcome");
  const [tab, setTab] = useState(() => tabFor(0));
  const show = (i: number) => { setCurrent(i); setTab(tabFor(i)); };
  // A section chosen by hand counts in again; automatic advances only show it.
  const go = (i: number) => { show(i); if (meterOn) restart(); blocks.jumpTo(i); };
  const [hasHint, setHasHint] = useState(false);
  const [recording, setRecording] = useState(false);
  const onClose = () => { void (async () => { if (!storageFailed || await confirm(t("draft.leaveWarning"), t("common.cancel"))) closeOverlay(); })(); };
  const mark = marks[current] ?? marks[0] ?? marksFromPlan(task.plan)[0];
  const bpm = mark.bpm ?? DEFAULT_BPM;
  const noteVal = mark.noteVal;
  const patchMark = (patch: Partial<SegmentMark>) => setMarks(marks.map((m, i) => (i === current ? { ...m, ...patch } : m)));
  const setBpm = (next: number | ((b: number) => number)) => patchMark({ bpm: typeof next === "function" ? next(bpm) : next });
  const setNoteVal = (nv: SegmentMark["noteVal"]) => patchMark({ noteVal: nv });
  const segmentOf = (m: SegmentMark) => entryLabel(m, segments);
  // A new order stays on the subtask being practiced and becomes the series' or routine's order.
  const chooseOrder = (next: SubtaskOrder) => {
    const at = arrange(next).findIndex((m) => entryKey(m) === entryKey(mark));
    setOrder(next); setCurrent(Math.max(0, at));
    const saved = task.studyRoutineId !== undefined ? studyRoutinesService.update(task.studyRoutineId, { subtaskOrder: next }) : tasksService.update(task.id!, { subtaskOrder: next });
    saved.catch(() => toast.error(t("errors.couldNotSave")));
  };
  const focusTechniques = mark.techniques.map((id) => techniques?.find((x) => x.id === id)?.name).filter(Boolean) as string[];

  // Seed the starting tempo once the history loads.
  // Seeds again when the subtasks change (merged or whole piece); a tempo already set stays.
  const planKey = task.plan.map(entryKey).join(",");
  const seededRef = useRef<string | undefined>(undefined);
  useEffect(() => {
    if (seededRef.current === planKey || lastMarks === undefined) return;
    seededRef.current = planKey;
    // From the latest draft, not this render's marks: the user may have edited between the render and this effect.
    update((latest) => ({ marks: arrange(order, latest.marks).map((m) => startingMark(m, lastMarks)) }));
    // Seeds once per plan and history: arrange/order are read as of this render and must not retrigger it.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [lastMarks, planKey, update]);

  // Metronome
  const meter = mark.meter ?? "simple";
  const beatsPerBar = barBeats(meter, mark.beatsPerBar ?? 1);
  const click = mark.click ?? "all";
  // Each section keeps its own subdivision choices; until it has one, the profile default applies.
  const profile = useProfile();
  const subdivisionPulse = mark.subdivisionPulse ?? profile?.metronomeSubdivisionPulse ?? false;
  const subdivisionClicks = mark.subdivisionClicks ?? profile?.metronomeSubdivisionClicks ?? false;
  const { on: meterOn, pulse, count, toggle, restart, cue } = useMetronome({ bpm, beatsPerBar, muted: false, click, meter, subdivisionClicks, accents: mark.accents, dropout: mark.dropout, polyBeats: mark.polyBeats, countIn: profile?.metronomeCountIn ?? 1 });
  const lastSession = usePresentationRead("sessions.lastForTask", [task.id, task.itemId, today()]);
  const taps = useRef<number[]>([]);
  const tapTempo = () => { const r = tap(taps.current, performance.now()); taps.current = r.taps; if (r.bpm) setBpm(r.bpm); };
  // Without a click nothing sounds, so a running metronome stops when the level goes silent.
  const pick = (patch: Partial<SegmentMark>) => { if (patch.click === "none" && meterOn) toggle(); patchMark(patch); };

  const blocks = usePracticeBlocks({
    minutes: marks.map((m) => m.minutes), metronome: { on: meterOn, pulse, beatsPerBar, toggle, cue },
    notice: { title: t("practice.blockEndTitle"), body: t("practice.blockEndBody", { section: segmentOf(marks[(current + 1) % marks.length]) ?? "" }) },
    onSection: show, onDone: () => toast(t("practice.blocksDone")),
  });
  // Practice clock: counts only while visible and not paused; saved with the draft every 15 s so a reload resumes it.
  const { read: elapsed, slot } = usePracticeClock(draft.durationMs ?? 0, blocks.paused);
  useEffect(() => { update({ durationMs: elapsed() }); }, [slot, elapsed, update]);

  // Read-through without the click: the ratings go on, the metronome tempo is left out of the log.
  const [skipTempo, setSkipTempo] = useState(false);
  const finish = () => {
    if (recording) return;
    const durationMs = elapsed();
    update({ marks, clips, durationMs });
    onFinish({ marks: skipTempo ? marks.map((m) => ({ ...m, bpm: undefined, noteVal: undefined })) : marks, clips, durationMs });
  };


  const last = lastMarks && lastMarkFor(lastMarks, mark);
  const targetGlyph = NOTE_GLYPH[mark.targetNoteVal ?? "quarter"];

  const tabClass = "tap-44 -mb-px min-h-11 max-[699px]:min-h-9 gap-1.5 rounded-none border-b-2 border-transparent px-0 text-sm font-medium text-muted-foreground hover:text-foreground data-[state=active]:border-primary data-[state=active]:bg-transparent data-[state=active]:text-primary data-[state=active]:shadow-none";
  const toggleSkipTempo = () => { if (!skipTempo && meterOn) toggle(); setSkipTempo((v) => !v); };
  const sectionName = segmentOf(mark);
  const reps = mark.repetitions?.reduce((total, row) => total + row.count, 0) ?? 0;

  return (
    <Dialog open onOpenChange={(open) => { if (!open) onClose(); }}>
    <DialogScreen label={t("practice.practiceMode")}>
      <Div className="mx-auto flex w-full max-w-[760px] flex-1 flex-col gap-3 px-3 pb-28 pt-2 max-[699px]:gap-1.5 max-[699px]:pb-24 min-[700px]:px-9 min-[700px]:pt-3 min-[900px]:max-w-[1100px] short-landscape:max-w-none short-landscape:pb-4 short-landscape:pt-2">
        <DialogTitle className="sr-only">{t("practice.practiceMode")}</DialogTitle>
        {storageFailed && <P role="alert" className="text-xs text-destructive">{t("draft.storageFailed")}</P>}

        {/* Piece context folds behind the title; secondary actions live in one menu. */}
        <Div className="flex items-start justify-between gap-2">
          <Details className="min-w-0 flex-1" onToggle={(e) => setAboutOpen(e.currentTarget.open)}>
            <Summary className="tap-44 flex min-h-11 list-none items-start gap-1.5 pt-1.5 max-[699px]:min-h-9 max-[699px]:items-center max-[699px]:pt-0">
              <H2 className={cn("min-w-0 shrink wrap-break-word font-serif text-lg font-semibold leading-tight", !aboutOpen && "line-clamp-1")}>{task.title}</H2>
              <ChevronRight aria-hidden="true" className={cn("mt-1 h-4 w-4 shrink-0 text-muted-foreground", aboutOpen && "rotate-90")} />
            </Summary>
            <Div className="space-y-1 pb-1">
              {item && <P className="text-sm text-muted-foreground">{item.title}{item.composer ? ` · ${item.composer}` : ""}</P>}
              {collection && <P className="text-sm italic text-muted-foreground">{t("practice.collectionLabel")}: {collection.name}</P>}
              {(!!mark.layers.length || !!focusTechniques.length) && (
                <P className="text-xs text-muted-foreground">{[...mark.layers, ...focusTechniques].join(", ")}</P>
              )}
              {task.executionNotes && <P className="whitespace-pre-wrap text-xs text-muted-foreground">{task.executionNotes}</P>}
            </Div>
          </Details>
          <Div className="flex shrink-0">
            <ClockChip read={elapsed} endAt={blocks.endAt} frozenMs={blocks.frozenMs} onBreak={blocks.onBreak} paused={blocks.paused} onToggle={blocks.togglePause} />
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button type="button" size="icon" variant="ghost" className="h-11 w-11 max-[699px]:h-[48px] max-[699px]:min-h-[48px] max-[699px]:w-[48px] max-[699px]:min-w-[48px]" aria-label={t("common.more")}><MoreVertical /></Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" className="w-[min(18rem,calc(100vw-2rem))]">
                <DropdownMenuItem onSelect={onClose}><Bookmark className="mr-2 h-4 w-4" />{t("draft.leave")}</DropdownMenuItem>
                <DropdownMenuSeparator />
                {onShowAnswers && <DropdownMenuItem onSelect={onShowAnswers}><MessageSquareQuote className="mr-2 h-4 w-4" />{t("teacherAnswers.openLabel")}</DropdownMenuItem>}
                {!!noteSessions.length && <DropdownMenuItem onSelect={() => setReadingNotes(true)}><NotebookText className="mr-2 h-4 w-4" />{t("practice.notesHistory")}</DropdownMenuItem>}
                {(!!onShowAnswers || !!noteSessions.length) && <DropdownMenuSeparator />}
                <DropdownMenuCheckboxItem checked={skipTempo} onCheckedChange={toggleSkipTempo}>{t("practice.skipTempo")}</DropdownMenuCheckboxItem>
                {blocks.on && <>
                  <DropdownMenuSeparator />
                  <P aria-hidden="true" className="px-2 pb-1 pt-1.5 text-xs font-medium text-muted-foreground">{t("practice.rounds")}</P>
                  <DropdownMenuRadioGroup aria-label={t("practice.rounds")} value={String(blocks.rounds)} onValueChange={(v) => blocks.setRounds(Number(v))}>
                    {[1, 2, 3, 4].map((n) => <DropdownMenuRadioItem key={n} value={String(n)} className="font-numeric tabular-nums">{n}</DropdownMenuRadioItem>)}
                  </DropdownMenuRadioGroup>
                  <P aria-hidden="true" className="px-2 pb-1 pt-1.5 text-xs font-medium text-muted-foreground">{t("practice.breaks")}</P>
                  <DropdownMenuRadioGroup aria-label={t("practice.breaks")} value={String(blocks.breakMinutes)} onValueChange={(v) => blocks.setBreakMinutes(Number(v))}>
                    {[0, 1, 2, 5].map((n) => <DropdownMenuRadioItem key={n} value={String(n)}>{n ? t("practice.breakMinutes", { count: n }) : t("practice.noBreak")}</DropdownMenuRadioItem>)}
                  </DropdownMenuRadioGroup>
                </>}
                {marks.length > 1 && <>
                  <DropdownMenuSeparator />
                  <P aria-hidden="true" className="px-2 pb-1 pt-1.5 text-xs font-medium text-muted-foreground">{t("tasks.subtaskOrder")}</P>
                  <DropdownMenuRadioGroup aria-label={t("tasks.subtaskOrder")} value={order} onValueChange={(v) => chooseOrder(SUBTASK_ORDERS.find((o) => o === v) ?? "library")}>
                    {SUBTASK_ORDERS.map((o) => <DropdownMenuRadioItem key={o} value={o}>{t(subtaskOrderLabel[o])}</DropdownMenuRadioItem>)}
                  </DropdownMenuRadioGroup>
                </>}
              </DropdownMenuContent>
            </DropdownMenu>
            <Button size="icon" variant="ghost" className="h-11 w-11 shrink-0 max-[699px]:h-[48px] max-[699px]:min-h-[48px] max-[699px]:w-[48px] max-[699px]:min-w-[48px]" onClick={onClose} aria-label={t("practice.close")}><X /></Button>
          </Div>
        </Div>

        <PieceHints taskId={task.id} className="" onApplied={() => go(0)} onMethods={(hints) => setMarks(withHintedMethods(marks, hints))} />
        {lastSession?.nextFocus && <P className="line-clamp-2 text-xs text-muted-foreground"><Span>{t("reflection.lastNextFocus")}: </Span>{lastSession.nextFocus}</P>}

        {/* Section tabs; with several sections the pager arrows flank them, so the card needs no row of its own. */}
        {(marks.length > 1 || !!sectionName) && (
          <Div className="flex items-center gap-1">
            {marks.length > 1 && <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0 max-[699px]:h-[44px] max-[699px]:min-h-[44px] max-[699px]:w-[44px] max-[699px]:min-w-[44px]" disabled={current === 0} onClick={() => go(current - 1)} aria-label={t("practice.prevSection")}><ChevronLeft /></Button>}
            <Ol ref={pager} className="flex min-w-0 flex-1 flex-nowrap gap-x-4 overflow-x-auto px-1 text-xs text-muted-foreground" aria-label={t("practice.segmentsLabel")}>
              {marks.map((m, i) => (
                <Li key={entryKey(m)} className="shrink-0" onLayout={(e) => { tabX.current[i] = e.nativeEvent.layout.x; }}>
                  <HtmlButton type="button" aria-current={i === current} onClick={() => go(i)} className={cn("inline-flex min-h-11 items-center gap-1 max-[699px]:min-h-[44px]", i === current ? "font-semibold text-primary" : "hover:text-foreground")}>
                    <Span className={cn("whitespace-nowrap", m.confidence !== undefined && "line-through")}>{segmentOf(m)}</Span>
                    {skipOf(m) && <Span className={cn("inline-flex", i === current && "min-[700px]:hidden")}><SkipMark alert={skipOf(m)!} levels={skipLevels} label={segmentOf(m)} /></Span>}
                  </HtmlButton>
                </Li>
              ))}
            </Ol>
            {marks.length > 1 && <>
              <P className="sr-only">{t("session.segmentIndicator", { current: String(current + 1), total: String(marks.length) })}</P>
              <Button type="button" size="icon" variant="ghost" className="h-11 w-11 shrink-0 max-[699px]:h-[44px] max-[699px]:min-h-[44px] max-[699px]:w-[44px] max-[699px]:min-w-[44px]" disabled={current === marks.length - 1} onClick={() => go(current + 1)} aria-label={t("practice.nextSection")}><ChevronRight /></Button>
            </>}
          </Div>
        )}

        {skipOf(mark) && <Div className={cn(marks.length > 1 && "max-[699px]:hidden")}><SkipBadge alert={skipOf(mark)!} levels={skipLevels} section label={segmentOf(mark)} /></Div>}
        <MethodChips compact key={entryKey(mark)} options={subject?.practiceModifiers} planned={entryFor(task.plan, mark)?.methods} methods={mark.methods} assisted={mark.assisted} onChange={patchMark} />

        <Div className="grid min-w-0 items-start gap-4 min-[900px]:grid-cols-2 min-[900px]:gap-8 short-landscape:grid-cols-2">
        <Section className="grid min-w-0 grid-cols-1 gap-2 rounded-lg bg-card p-3 shadow-soft max-[699px]:gap-1.5 min-[700px]:gap-2.5 min-[700px]:p-6 short-landscape:p-4" aria-label={t("practice.metronome")}>
          <Div className="flex flex-wrap items-center justify-between gap-2 max-[699px]:border-b max-[699px]:border-border max-[699px]:pb-1.5">
            <Div className="flex items-center gap-2">
              <Recorder sections={[]} segmentId={mark.segmentId} compact onClip={(clip) => setClips((c) => [...c, clip])} onRecordingChange={setRecording} />
              {task.itemId !== undefined && <Button type="button" size="icon" variant="outline" className="h-11 w-11 max-[699px]:h-[48px] max-[699px]:min-h-[48px] max-[699px]:w-[48px] max-[699px]:min-w-[48px]" onClick={() => setAsking(true)} aria-label={t("practice.askTeacher")}><MessageCircleQuestion /></Button>}
            </Div>
            {skipTempo ? (
              <Button type="button" variant="secondary" className="min-h-11 whitespace-normal max-[699px]:h-[48px] max-[699px]:min-h-[48px]" aria-pressed onClick={toggleSkipTempo}><TimerOff />{t("practice.skipTempo")}</Button>
            ) : click !== "none" && (
              <Div className="flex items-center gap-2">
                <ClickOptions beatsPerBar={beatsPerBar} meter={meter} noteVal={noteVal ?? "quarter"} click={click} dropout={mark.dropout} polyBeats={mark.polyBeats} subdivisionPulse={subdivisionPulse} subdivisionClicks={subdivisionClicks}
                  onBeats={(n) => patchMark({ beatsPerBar: n, accents: undefined })} onPattern={(accents) => patchMark({ beatsPerBar: accents.length, accents })} onPoly={(polyBeats) => patchMark({ polyBeats })}
                  onMeter={(m) => patchMark({ meter: m, accents: undefined })} onNote={setNoteVal} onClick={(level) => pick({ click: level })} onDropout={(dropout) => pick({ dropout })}
                  onPulse={(v) => patchMark({ subdivisionPulse: v })} onClicks={(v) => patchMark({ subdivisionClicks: v })} />
                <Button className="min-h-11 min-w-24 max-[699px]:h-[48px] max-[699px]:min-h-[48px]" onClick={() => { if (!meterOn && mark.bpm === undefined) patchMark({ bpm }); toggle(); }} aria-pressed={meterOn}>
                  {meterOn ? t("practice.stop") : t("practice.start")}
                </Button>
              </Div>
            )}
          </Div>

          {!skipTempo && <>
            <Div className="flex items-center justify-between gap-1.5">
              <Div className="flex gap-1">
                {[-5, -1].map((d) => (
                  <Button key={d} type="button" variant="outline" className="h-11 min-w-11 px-1 text-xs tabular-nums max-[699px]:h-[44px] max-[699px]:min-h-[44px] max-[699px]:min-w-[44px]" onClick={() => setBpm((b) => clampBpm(b + d))} aria-label={t("practice.bpmDecrease", { step: Math.abs(d) })}>{d}</Button>
                ))}
              </Div>
              <P aria-live="off" className={cn("flex min-w-0 items-center justify-center gap-1.5 font-numeric text-[3rem] leading-none tabular-nums min-[700px]:text-[4.5rem]", hasHint && "text-primary")}><Span aria-hidden="true">{NOTE_GLYPH[noteVal ?? "quarter"]}</Span>{count > 0 ? <Span aria-hidden="true" className="text-muted-foreground">{count}</Span> : bpm}</P>
              <Div className="flex gap-1">
                {[1, 5].map((d) => (
                  <Button key={d} type="button" variant="outline" className="h-11 min-w-11 px-1 text-xs tabular-nums max-[699px]:h-[44px] max-[699px]:min-h-[44px] max-[699px]:min-w-[44px]" onClick={() => setBpm((b) => clampBpm(b + d))} aria-label={t("practice.bpmIncrease", { step: d })}>+{d}</Button>
                ))}
              </Div>
            </Div>
            <Slider value={[Math.min(bpm, SLIDER_BPM_MAX)]} min={BPM_MIN} max={SLIDER_BPM_MAX} step={1} onValueChange={(v) => setBpm(v[0])} aria-label={t("practice.bpmUnit")} />
            <BeatDots dense on={meterOn} pulse={pulse} beatsPerBar={beatsPerBar} click={click} accents={mark.accents} onAccents={(accents) => patchMark({ accents })} polyBeats={mark.polyBeats} />
            <Div className="grid grid-cols-[auto_minmax(0,1fr)] items-center gap-2 max-[699px]:grid-cols-[auto_minmax(0,1fr)]">
              <HtmlButton type="button" onClick={tapTempo} aria-label={t("metronome.tapTempo")} className="flex min-h-11 items-center gap-1.5 rounded-sm hover:bg-secondary/40 max-[699px]:flex-row min-[700px]:flex-col min-[700px]:gap-0.5">
                <Pendulum on={meterOn && click === "all"} pulse={pulse} bpm={bpm} beatsPerBar={beatsPerBar} meter={meter} subdivisionPulse={subdivisionPulse} className="max-[699px]:h-9 max-[699px]:w-9" />
                <Span className="text-[0.6875rem] text-muted-foreground">{t("metronome.tap")}</Span>
              </HtmlButton>
              {/* Where the section stands: target, last tempo, last safety. Each reads in full for assistive technology. */}
              <P className="flex min-w-0 flex-wrap items-center justify-end gap-1.5 font-numeric tabular-nums">
                {!!mark.targetBpm && <TempoBadge icon={Target} full={t("diary.targetBpm", { note: targetGlyph, bpm: mark.targetBpm })}>{targetGlyph} {mark.targetBpm}</TempoBadge>}
                {last?.bpm !== undefined && <TempoBadge icon={History} onClick={() => setHistoryOpen(true)} full={`${t("practice.lastBpm", { note: NOTE_GLYPH[last.noteVal ?? "quarter"], bpm: last.bpm })}. ${t("methods.lastRuns")}`}>{NOTE_GLYPH[last.noteVal ?? "quarter"]} {last.bpm}</TempoBadge>}
                {last?.confidence !== undefined && <TempoBadge icon={Star} tone="success" full={t("practice.lastSafety", { stars: last.confidence })}>{last.confidence}</TempoBadge>}
              </P>
            </Div>
            <TempoHint task={task} mark={mark} segments={segments} onPick={pick} onPresence={setHasHint} />
          </>}
        </Section>

        {/* Study fragments and the section's outcome share one slot: counting while playing, rating after. */}
        <Tabs value={tab} onValueChange={setTab} className="min-w-0">
          <TabsList className="flex h-auto w-full justify-start gap-x-6 rounded-none border-b border-border bg-transparent p-0">
            <TabsTrigger value="reps" className={tabClass}>
              {t("reps.title")}{!!mark.repetitions?.length && <Span className="font-numeric tabular-nums text-muted-foreground">{reps}</Span>}
            </TabsTrigger>
            <TabsTrigger value="outcome" className={tabClass}>
              {t("practice.outcome")}{mark.confidence !== undefined && <Span className="font-numeric tabular-nums text-muted-foreground">{mark.confidence}★</Span>}
            </TabsTrigger>
          </TabsList>
          <TabsContent value="reps" className="mt-1">
            <RepetitionsEditor key={entryKey(mark)} mode="practice" rows={mark.repetitions} modifiers={subject?.practiceModifiers}
              noteVal={noteVal ?? mark.targetNoteVal} onChange={repetitions => patchMark({ repetitions, methods: withRepetitionMethods(mark.methods, repetitions, subject?.practiceModifiers) })} />
          </TabsContent>
          <TabsContent value="outcome" className="mt-3 max-[699px]:mt-1 space-y-4 max-[699px]:space-y-2">
            <AssistedChoice compact methods={mark.methods} assisted={mark.assisted} onChange={patchMark} />
            <RatingFields compact mark={mark} onChange={patchMark} />
            {clips.length > 0 && (
              <Div className="space-y-3 border-t border-border pt-3">
                <H3 className="font-sans text-sm font-medium">{t("audio.title")}</H3>
                <ClipDraftList clips={clips} onChange={setClips} sections={segments?.map((s) => ({ id: s.id, label: s.label })) ?? []} />
              </Div>
            )}
          </TabsContent>
        </Tabs>
        </Div>

        {/* On a short landscape screen the bar would cover the metronome: it joins the page flow instead. */}
        <FloatingActions fullScreen className="mx-auto max-w-[760px] min-[700px]:left-8 min-[1151px]:left-8 min-[1600px]:left-8">
          <Button disabled={recording} onClick={finish} className="max-[699px]:h-auto max-[699px]:min-h-11 max-[699px]:flex-1 max-[699px]:whitespace-normal">{t("practice.finishLog")}</Button>
        </FloatingActions>
      </Div>
      <RecentRunsSheet open={historyOpen} onOpenChange={setHistoryOpen} entry={mark} itemId={task.itemId} segments={segments} />
      {task.itemId !== undefined && <ItemHelpSheet open={asking} onOpenChange={setAsking} itemId={task.itemId} itemTitle={item?.title ?? task.title} segmentId={mark.segmentId} />}
      {!!noteSessions.length && <NotesHistory sessions={noteSessions} open={readingNotes} onOpenChange={setReadingNotes} />}
    </DialogScreen>
    </Dialog>
  );
}

/** The only part that redraws each second; counts up, or down to the end of a timed block or break. */
function ClockChip({ read, endAt, frozenMs, onBreak, paused, onToggle }: { read: () => number; endAt?: number; frozenMs?: number; onBreak: boolean; paused: boolean; onToggle: () => void }) {
  const { t } = useI18n();
  const [now, setNow] = useState(Date.now);
  useEffect(() => { const id = setInterval(() => setNow(Date.now()), 250); return () => clearInterval(id); }, []);
  const remaining = frozenMs ?? (endAt === undefined ? undefined : Math.max(0, endAt - now));
  const time = remaining === undefined ? formatClock(read()) : onBreak ? `${t("practice.break")} ${formatClock(remaining)}` : `−${formatClock(remaining)}`;
  return (
    <Button type="button" variant="ghost" className="h-11 min-w-11 gap-1 px-2 font-numeric text-sm tabular-nums max-[699px]:h-[48px] max-[699px]:min-h-[48px]" aria-pressed={paused}
      aria-label={t(paused ? "practice.resumeClock" : "practice.pauseClock", { time })} onClick={onToggle}>
      {paused ? <Play className="h-4 w-4" /> : <Pause className="h-4 w-4" />}{time}
    </Button>
  );
}

/** A small pill for one fact about the section; the short visible text is spoken in full. */
function TempoBadge({ icon: Icon, full, tone, onClick, children }: { icon: LucideIcon; full: string; tone?: "success"; onClick?: () => void; children: ReactNode }) {
  const Tag: any = onClick ? HtmlButton : Span;
  return (
    <Tag {...(onClick && { type: "button" as const, onClick })} className={cn("inline-flex h-7 flex-row items-center gap-1 rounded-full border px-2.5 text-xs font-medium", tone === "success" ? "border-transparent bg-success-subtle text-success" : "border-border bg-background", onClick && "tap-44")}>
      <Icon aria-hidden="true" className={cn("h-3.5 w-3.5", tone === "success" && "fill-current")} /><Span className="sr-only">{full}</Span><Span aria-hidden="true">{children}</Span>
    </Tag>
  );
}

/** The progression engine's next tempo for this section, offered, never applied: a tap moves the metronome there. */
function TempoHint({ task, mark, segments, onPick, onPresence }: { task: Task; mark: SegmentMark; segments?: Segment[]; onPick: (patch: Partial<SegmentMark>) => void; onPresence: (present: boolean) => void }) {
  const owner = tempoOwner(task);
  const context = owner && segments ? resolveTempoContext(task, mark, segments) : undefined;
  const absent = !(owner && context);
  useEffect(() => { if (absent) onPresence(false); }, [absent, onPresence]);
  return owner && context ? <TempoHintButton owner={owner} context={context} mark={mark} onPick={onPick} onPresence={onPresence} /> : null;
}

function TempoHintButton({ owner, context, mark, onPick, onPresence }: { owner: TempoOwner; context: TempoContext; mark: SegmentMark; onPick: (patch: Partial<SegmentMark>) => void; onPresence: (present: boolean) => void }) {
  const { t } = useI18n();
  const view = usePresentationRead("tempo.progression", [owner, context]);
  const suggestion = tempoOffer(view?.evaluation?.suggestion, mark);
  const present = !!suggestion;
  useEffect(() => { onPresence(present); return () => onPresence(false); }, [present, onPresence]);
  if (!suggestion) return null;
  const Arrow = suggestion.direction === "decrease" ? ArrowDown : ArrowUp;
  const level = suggestion.click && t(`click.${suggestion.click}`);
  const label = level ? t(!view.state?.click || view.state.click === "all" ? "practice.suggestRelease" : "practice.suggestClick", { level }) : t("practice.suggestBpm", { note: NOTE_GLYPH[suggestion.tempo.noteVal], bpm: suggestion.tempo.bpm });
  return (
    <HtmlButton type="button" aria-label={label} onClick={() => onPick(suggestion.click ? { ...suggestion.tempo, click: suggestion.click } : suggestion.tempo)}
      className="flex min-h-11 w-full items-center justify-between gap-2 rounded-lg bg-foreground px-3 text-left text-base font-semibold text-background shadow-soft hover:opacity-90 max-[699px]:min-h-[44px]">
      <Span className="inline-flex min-w-0 items-center gap-1.5"><Arrow aria-hidden="true" className="h-4 w-4 shrink-0" />{label}</Span>
      <Span aria-hidden="true" className="shrink-0 rounded-md bg-background px-2.5 py-1 text-xs font-semibold text-foreground">{t("practice.applySuggestion")}</Span>
    </HtmlButton>
  );
}
