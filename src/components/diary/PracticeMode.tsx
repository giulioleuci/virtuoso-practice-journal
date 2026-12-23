import { PieceHints } from "@/components/diary/WholePieceHint";
import { useEffect, useMemo, useRef, useState, type ReactNode, type ComponentRef } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { Dialog, DialogScreen } from "@/components/ui/dialog";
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
import { X, MessageSquareQuote, MessageCircleQuestion, ChevronLeft, ChevronRight, TimerOff, ArrowUp, ArrowDown, MoreVertical, NotebookText, Pause, Play, Target, History, Star, Bookmark, type IconType } from "@/ui/icons";
import { clampBpm } from "@/domain/logic/tempo";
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
import { Details, Grid, Press, Slot, Summary, Text, OpenChevron, TextStyleCtx } from "@/ui/elements";
import { colors, fonts, radius, shadows, shared, sizes, useShortLandscape, useWide } from "@/ui/theme";

interface Props {
  task: Task;
  onClose: () => void;
  onFinish: (payload: { marks: SegmentMark[]; clips: AudioDraft[]; durationMs: number }) => void;
  onShowAnswers?: () => void;
}

export function PracticeMode({ task: opened, onClose: closeOverlay, onFinish, onShowAnswers }: Props) {
  const wide = useWide();
  const short = useShortLandscape();
  const big = useWide(900);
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
  const pager = useRef<ComponentRef<typeof ScrollView>>(null);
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

  const toggleSkipTempo = () => { if (!skipTempo && meterOn) toggle(); setSkipTempo((v) => !v); };
  const sectionName = segmentOf(mark);
  const reps = mark.repetitions?.reduce((total, row) => total + row.count, 0) ?? 0;

  return (
    <Dialog open onOpenChange={(open) => { if (!open) onClose(); }}>
    <DialogScreen label={t("practice.practiceMode")}>
      <View style={[styles.stack, wide && styles.stackWide, big && styles.columnBig, short && styles.boxShort]}>
        <Text role="heading" aria-level={1} style={shared.srOnly}>{t("practice.practiceMode")}</Text>
        {storageFailed && <Text role="alert" style={styles.xsDestructive}>{t("draft.storageFailed")}</Text>}

        {/* Piece context folds behind the title; secondary actions live in one menu. */}
        <View style={styles.rowBetween}>
          <Details style={styles.grow} onToggle={setAboutOpen}>
            <Summary style={[styles.row, wide && styles.boxWide]} marker={false} hitSlop={8}>
              <Text style={styles.serifLargeSemibold} numberOfLines={aboutOpen ? undefined : 1} role="heading" aria-level={2}>{task.title}</Text>
              <OpenChevron />
            </Summary>
            <View style={styles.stack2}>
              {item && <Text style={styles.smallMuted}>{item.title}{item.composer ? ` · ${item.composer}` : ""}</Text>}
              {collection && <Text style={styles.smallMuted2}>{t("practice.collectionLabel")}: {collection.name}</Text>}
              {(!!mark.layers.length || !!focusTechniques.length) && (<Text style={styles.xsMuted}>{[...mark.layers, ...focusTechniques].join(", ")}</Text>)}
              {task.executionNotes && <Text style={styles.xsMuted}>{task.executionNotes}</Text>}
            </View>
          </Details>
          <View style={styles.row2}>
            <ClockChip read={elapsed} endAt={blocks.endAt} frozenMs={blocks.frozenMs} onBreak={blocks.onBreak} paused={blocks.paused} onToggle={blocks.togglePause} />
            <DropdownMenu>
              <DropdownMenuTrigger>
                <Button size="icon" variant="ghost" aria-label={t("common.more")}><MoreVertical /></Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" width={288}>
                <DropdownMenuItem onPress={onClose}><Bookmark />{t("draft.leave")}</DropdownMenuItem>
                <DropdownMenuSeparator />
                {onShowAnswers && <DropdownMenuItem onPress={onShowAnswers}><MessageSquareQuote />{t("teacherAnswers.openLabel")}</DropdownMenuItem>}
                {!!noteSessions.length && <DropdownMenuItem onPress={() => setReadingNotes(true)}><NotebookText />{t("practice.notesHistory")}</DropdownMenuItem>}
                {(!!onShowAnswers || !!noteSessions.length) && <DropdownMenuSeparator />}
                <DropdownMenuCheckboxItem checked={skipTempo} onCheckedChange={toggleSkipTempo}>{t("practice.skipTempo")}</DropdownMenuCheckboxItem>
                {blocks.on && <>
                  <DropdownMenuSeparator />
                  <Text aria-hidden style={styles.xsMediumMuted}>{t("practice.rounds")}</Text>
                  <DropdownMenuRadioGroup aria-label={t("practice.rounds")} value={String(blocks.rounds)} onValueChange={(v) => blocks.setRounds(Number(v))}>
                    {[1, 2, 3, 4].map((n) => <DropdownMenuRadioItem key={n} value={String(n)} textStyle={styles.numeric}>{n}</DropdownMenuRadioItem>)}
                  </DropdownMenuRadioGroup>
                  <Text aria-hidden style={styles.xsMediumMuted}>{t("practice.breaks")}</Text>
                  <DropdownMenuRadioGroup aria-label={t("practice.breaks")} value={String(blocks.breakMinutes)} onValueChange={(v) => blocks.setBreakMinutes(Number(v))}>
                    {[0, 1, 2, 5].map((n) => <DropdownMenuRadioItem key={n} value={String(n)}>{n ? t("practice.breakMinutes", { count: n }) : t("practice.noBreak")}</DropdownMenuRadioItem>)}
                  </DropdownMenuRadioGroup>
                </>}
                {marks.length > 1 && <>
                  <DropdownMenuSeparator />
                  <Text aria-hidden style={styles.xsMediumMuted}>{t("tasks.subtaskOrder")}</Text>
                  <DropdownMenuRadioGroup aria-label={t("tasks.subtaskOrder")} value={order} onValueChange={(v) => chooseOrder(SUBTASK_ORDERS.find((o) => o === v) ?? "library")}>
                    {SUBTASK_ORDERS.map((o) => <DropdownMenuRadioItem key={o} value={o}>{t(subtaskOrderLabel[o])}</DropdownMenuRadioItem>)}
                  </DropdownMenuRadioGroup>
                </>}
              </DropdownMenuContent>
            </DropdownMenu>
            <Button size="icon" variant="ghost" onPress={onClose} aria-label={t("practice.close")}><X /></Button>
          </View>
        </View>

        <PieceHints taskId={task.id} style={null} onApplied={() => go(0)} onMethods={(hints) => setMarks(withHintedMethods(marks, hints))} />
        {lastSession?.nextFocus && <Text style={styles.xsMuted} numberOfLines={2}><Text>{t("reflection.lastNextFocus")}: </Text>{lastSession.nextFocus}</Text>}

        {/* Section tabs; with several sections the pager arrows flank them, so the card needs no row of its own. */}
        {(marks.length > 1 || !!sectionName) && (<View style={styles.row3}>
            {marks.length > 1 && <Button size="icon" variant="ghost" disabled={current === 0} onPress={() => go(current - 1)} aria-label={t("practice.prevSection")} style={!wide && styles.sizedPhone}><ChevronLeft /></Button>}
            <ScrollView ref={pager} horizontal showsHorizontalScrollIndicator={false} keyboardShouldPersistTaps="handled" style={styles.grow} contentContainerStyle={styles.row4} aria-label={t("practice.segmentsLabel")} role="list">
              {marks.map((m, i) => (
                <View key={entryKey(m)} onLayout={(e) => { tabX.current[i] = e.nativeEvent.layout.x; }} role="listitem">
                  <Press aria-current={i === current} onPress={() => go(i)} style={styles.row5} textStyle={[styles.xsMuted, i === current && styles.semiboldPrimary]}>
                    <Text style={[styles.box2, m.confidence !== undefined && styles.text]} numberOfLines={1}>{segmentOf(m)}</Text>
                    {skipOf(m) && !(wide && i === current) && <View style={styles.row6}><SkipMark alert={skipOf(m)!} levels={skipLevels} label={segmentOf(m)} /></View>}
                  </Press>
                </View>
              ))}
            </ScrollView>
            {marks.length > 1 && <>
              <Text style={shared.srOnly}>{t("session.segmentIndicator", { current: String(current + 1), total: String(marks.length) })}</Text>
              <Button size="icon" variant="ghost" disabled={current === marks.length - 1} onPress={() => go(current + 1)} aria-label={t("practice.nextSection")} style={!wide && styles.sizedPhone}><ChevronRight /></Button>
            </>}
          </View>)}

        {skipOf(mark) && (wide || marks.length === 1) && <View><SkipBadge alert={skipOf(mark)!} levels={skipLevels} section label={segmentOf(mark)} /></View>}
        <MethodChips compact key={entryKey(mark)} options={subject?.practiceModifiers} planned={entryFor(task.plan, mark)?.methods} methods={mark.methods} assisted={mark.assisted} onChange={patchMark} />

        <Grid style={[big && styles.stackBig, short && styles.stack3]} columns={short ? 2 : big ? 2 : 1} gap={16} align="flex-start">
        <View style={[styles.cardStack, wide && styles.stackWide2, short && styles.paddedShort]} aria-label={t("practice.metronome")} role="region">
          <View style={[styles.rowBetween2, !wide && styles.borderedPhone]}>
            <View style={styles.row7}>
              <Recorder sections={[]} segmentId={mark.segmentId} compact onClip={(clip) => setClips((c) => [...c, clip])} onRecordingChange={setRecording} />
              {task.itemId !== undefined && <Button size="icon" variant="outline" onPress={() => setAsking(true)} aria-label={t("practice.askTeacher")}><MessageCircleQuestion /></Button>}
            </View>
            {skipTempo ? (<Button variant="secondary" aria-pressed onPress={toggleSkipTempo}><TimerOff />{t("practice.skipTempo")}</Button>) : click !== "none" && (<View style={styles.row7}>
                <ClickOptions beatsPerBar={beatsPerBar} meter={meter} noteVal={noteVal ?? "quarter"} click={click} dropout={mark.dropout} polyBeats={mark.polyBeats} subdivisionPulse={subdivisionPulse} subdivisionClicks={subdivisionClicks}
                  onBeats={(n) => patchMark({ beatsPerBar: n, accents: undefined })} onPattern={(accents) => patchMark({ beatsPerBar: accents.length, accents })} onPoly={(polyBeats) => patchMark({ polyBeats })}
                  onMeter={(m) => patchMark({ meter: m, accents: undefined })} onNote={setNoteVal} onLevel={(level) => pick({ click: level })} onDropout={(dropout) => pick({ dropout })}
                  onPulse={(v) => patchMark({ subdivisionPulse: v })} onClicks={(v) => patchMark({ subdivisionClicks: v })} />
                <Button onPress={() => { if (!meterOn && mark.bpm === undefined) patchMark({ bpm }); toggle(); }} aria-pressed={meterOn} style={styles.sized}>
                  {meterOn ? t("practice.stop") : t("practice.start")}
                </Button>
              </View>)}
          </View>

          {!skipTempo && <>
            <View style={styles.rowBetween3}>
              <View style={styles.row8}>
                {[-5, -1].map((d) => (
                  <Button key={d} variant="outline" onPress={() => setBpm((b) => clampBpm(b + d))} aria-label={t("practice.bpmDecrease", { step: Math.abs(d) })} style={[styles.padded, !wide && styles.sizedPhone2]} textStyle={styles.numericXs}>{d}</Button>
                ))}
              </View>
              <View testID="tempo" aria-live="off" style={styles.row9}><Text aria-hidden style={[styles.numericDisplay, wide && styles.displayWide, hasHint && styles.primary]}>{NOTE_GLYPH[noteVal ?? "quarter"]}</Text>{count > 0 ? <Text aria-hidden style={[styles.numericDisplayMuted, wide && styles.displayWide, hasHint && styles.primary]}>{count}</Text> : <Text style={[styles.numericDisplay, wide && styles.displayWide, hasHint && styles.primary]}>{bpm}</Text>}</View>
              <View style={styles.row8}>
                {[1, 5].map((d) => (
                  <Button key={d} variant="outline" onPress={() => setBpm((b) => clampBpm(b + d))} aria-label={t("practice.bpmIncrease", { step: d })} style={[styles.padded, !wide && styles.sizedPhone2]} textStyle={styles.numericXs}>+{d}</Button>
                ))}
              </View>
            </View>
            <Slider value={[Math.min(bpm, SLIDER_BPM_MAX)]} min={BPM_MIN} max={SLIDER_BPM_MAX} step={1} onValueChange={(v) => setBpm(v[0])} aria-label={t("practice.bpmUnit")} />
            <BeatDots dense on={meterOn} pulse={pulse} beatsPerBar={beatsPerBar} click={click} accents={mark.accents} onAccents={(accents) => patchMark({ accents })} polyBeats={mark.polyBeats} />
            <Grid columns={["auto", { fr: 1 }]} gap={8} align="center">
              <Press onPress={tapTempo} aria-label={t("metronome.tapTempo")} style={[styles.stack4, !wide && styles.row2, wide && styles.stackWide3]}>
                <Pendulum on={meterOn && click === "all"} pulse={pulse} bpm={bpm} beatsPerBar={beatsPerBar} meter={meter} subdivisionPulse={subdivisionPulse} style={!wide && styles.sizedPhone3} />
                <Text style={styles.tinyMuted}>{t("metronome.tap")}</Text>
              </Press>
              {/* Where the section stands: target, last tempo, last safety. Each reads in full for assistive technology. */}
              <View style={styles.rowWrap}>
                {!!mark.targetBpm && <TempoBadge icon={Target} full={t("diary.targetBpm", { note: targetGlyph, bpm: mark.targetBpm })}>{targetGlyph} {mark.targetBpm}</TempoBadge>}
                {last?.bpm !== undefined && <TempoBadge icon={History} onPress={() => setHistoryOpen(true)} full={`${t("practice.lastBpm", { note: NOTE_GLYPH[last.noteVal ?? "quarter"], bpm: last.bpm })}. ${t("methods.lastRuns")}`}>{NOTE_GLYPH[last.noteVal ?? "quarter"]} {last.bpm}</TempoBadge>}
                {last?.confidence !== undefined && <TempoBadge icon={Star} tone="success" full={t("practice.lastSafety", { stars: last.confidence })}>{last.confidence}</TempoBadge>}
              </View>
            </Grid>
            <TempoHint task={task} mark={mark} segments={segments} onPick={pick} onPresence={setHasHint} />
          </>}
        </View>

        {/* Study fragments and the section's outcome share one slot: counting while playing, rating after. */}
        <Tabs value={tab} onValueChange={setTab}>
          <TabsList style={styles.tabs}>
            <TabsTrigger value="reps" style={[styles.tab, wide && styles.sizedWide]} textStyle={sizes.sm} hitSlop={8}>
              {t("reps.title")}{!!mark.repetitions?.length && <Text style={styles.numericMuted}>{reps}</Text>}
            </TabsTrigger>
            <TabsTrigger value="outcome" style={[styles.tab, wide && styles.sizedWide]} textStyle={sizes.sm} hitSlop={8}>
              {t("practice.outcome")}{mark.confidence !== undefined && <Text style={styles.numericMuted}>{mark.confidence}★</Text>}
            </TabsTrigger>
          </TabsList>
          <TabsContent value="reps" style={styles.spaced}>
            <RepetitionsEditor key={entryKey(mark)} mode="practice" rows={mark.repetitions} modifiers={subject?.practiceModifiers}
              noteVal={noteVal ?? mark.targetNoteVal} onChange={repetitions => patchMark({ repetitions, methods: withRepetitionMethods(mark.methods, repetitions, subject?.practiceModifiers) })} />
          </TabsContent>
          <TabsContent value="outcome" style={[styles.stack5, wide && styles.stackWide4]}>
            <AssistedChoice compact methods={mark.methods} assisted={mark.assisted} onChange={patchMark} />
            <RatingFields compact mark={mark} onChange={patchMark} />
            {clips.length > 0 && (
              <View style={styles.ruledStack}>
                <Text style={styles.smallMedium} role="heading" aria-level={3}>{t("audio.title")}</Text>
                <ClipDraftList clips={clips} onChange={setClips} sections={segments?.map((s) => ({ id: s.id, label: s.label })) ?? []} />
              </View>
            )}
          </TabsContent>
        </Tabs>
        </Grid>

        {/* On a short landscape screen the bar would cover the metronome: it joins the page flow instead. */}
        <FloatingActions fullScreen style={wide && styles.columnWide}>
          <Button disabled={recording} onPress={finish} style={!wide && styles.grow}>{t("practice.finishLog")}</Button>
        </FloatingActions>
      </View>
      <RecentRunsSheet open={historyOpen} onOpenChange={setHistoryOpen} entry={mark} itemId={task.itemId} segments={segments} />
      {task.itemId !== undefined && <ItemHelpSheet open={asking} onOpenChange={setAsking} itemId={task.itemId} itemTitle={item?.title ?? task.title} segmentId={mark.segmentId} />}
      {!!noteSessions.length && <NotesHistory sessions={noteSessions} open={readingNotes} onOpenChange={setReadingNotes} />}
    </DialogScreen>
    </Dialog>
  );
}

/** The only part that redraws each second; counts up, or down to the end of a timed block or break. */
function ClockChip({ read, endAt, frozenMs, onBreak, paused, onToggle }: { read: (now: number) => number; endAt?: number; frozenMs?: number; onBreak: boolean; paused: boolean; onToggle: () => void }) {
  const { t } = useI18n();
  const [now, setNow] = useState(Date.now);
  useEffect(() => { const id = setInterval(() => setNow(Date.now()), 250); return () => clearInterval(id); }, []);
  const remaining = frozenMs ?? (endAt === undefined ? undefined : Math.max(0, endAt - now));
  const time = remaining === undefined ? formatClock(read(now)) : onBreak ? `${t("practice.break")} ${formatClock(remaining)}` : `−${formatClock(remaining)}`;
  return (
    <Button variant="ghost" aria-pressed={paused}
      aria-label={t(paused ? "practice.resumeClock" : "practice.pauseClock", { time })} onPress={onToggle} style={styles.stack6} textStyle={styles.numericSmall}>
      {paused ? <Play /> : <Pause />}{time}
    </Button>
  );
}

/** A small pill for one fact about the section; the short visible text is spoken in full. */
function TempoBadge({ icon: Icon, full, tone, onPress, children }: { icon: IconType; full: string; tone?: "success"; onPress?: () => void; children: ReactNode }) {
  const look = { style: [styles.borderedRow2, tone === "success" ? styles.panel : styles.panel2], textStyle: [styles.xsMedium, tone === "success" && styles.success] };
  const body = <>
      <Icon size={14} filled={tone === "success"} /><Text style={shared.srOnly}>{full}</Text><View aria-hidden><Slot>{children}</Slot></View>
  </>;
  return onPress ? <Press onPress={onPress} hitSlop={8} iconSize={14} {...look}>{body}</Press> : <View style={look.style}><TextStyleCtx.Provider value={{ style: look.textStyle, iconSize: 14 }}>{body}</TextStyleCtx.Provider></View>;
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
    <Press aria-label={label} onPress={() => onPick(suggestion.click ? { ...suggestion.tempo, click: suggestion.click } : suggestion.tempo)}
      style={styles.panelRowBetween} textStyle={styles.baseSemiboldBackground}>
      <View style={styles.row10}><Arrow size={16} /><Text style={styles.box2}>{label}</Text></View>
      <Text aria-hidden style={styles.xsSemiboldForeground}>{t("practice.applySuggestion")}</Text>
    </Press>
  );
}

const styles = StyleSheet.create({
  stack: { width: "100%", maxWidth: 760, flex: 1, paddingHorizontal: 12, paddingTop: 8, paddingBottom: 96, gap: 6, alignSelf: "center" },
  stackWide: { paddingBottom: 112, paddingLeft: 36, paddingRight: 36, paddingTop: 12, gap: 12 },
  columnBig: { maxWidth: 1100 },
  boxShort: { paddingBottom: 16, maxWidth: undefined },
  xsDestructive: { color: colors.destructive, ...sizes.xs },
  rowBetween: { alignItems: "flex-start", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  grow: { flex: 1 },
  row: { minHeight: 36, alignItems: "center", paddingTop: 0, flexDirection: "row", gap: 6 },
  boxWide: { minHeight: 44, alignItems: "flex-start", paddingTop: 6 },
  serifLargeSemibold: { fontFamily: fonts.serif, fontWeight: "600", fontSize: 18, lineHeight: 22.5, flexShrink: 1 },
  spaced: { marginTop: 4 },
  box: { transform: [{ rotate: "90deg" }] },
  stack2: { paddingBottom: 4, gap: 4 },
  smallMuted: { color: colors.mutedForeground, ...sizes.sm },
  smallMuted2: { fontStyle: "italic", color: colors.mutedForeground, ...sizes.sm },
  xsMuted: { color: colors.mutedForeground, ...sizes.xs },
  row2: { flexDirection: "row" },
  xsMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.xs, paddingHorizontal: 8, paddingBottom: 4, paddingTop: 6 },
  numeric: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"] },
  row3: { alignItems: "center", flexDirection: "row", gap: 4 },
  sizedPhone: { height: 44, minHeight: 44, width: 44, minWidth: 44 },
  row4: { paddingHorizontal: 4, flexDirection: "row", columnGap: 16 },
  row5: { alignItems: "center", minHeight: 44, flexDirection: "row", gap: 4, alignSelf: "flex-start" },
  semiboldPrimary: { fontWeight: "600", color: colors.primary },
  box2: { flexShrink: 1 },
  text: { textDecorationLine: "line-through" },
  row6: { flexDirection: "row", flexShrink: 1 },
  stackBig: { alignItems: "flex-start", gap: 32 },
  stack3: { alignItems: "flex-start", gap: 16 },
  cardStack: { borderRadius: radius.lg, backgroundColor: colors.card, padding: 12, boxShadow: shadows.soft, gap: 6 },
  stackWide2: { padding: 24, gap: 10 },
  paddedShort: { padding: 16 },
  rowBetween2: { flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 8 },
  borderedPhone: { borderBottomWidth: 1, borderColor: colors.border, paddingBottom: 6 },
  row7: { alignItems: "center", flexDirection: "row", gap: 8, flexShrink: 1 },
  sized: { minWidth: 96 },
  rowBetween3: { alignItems: "center", justifyContent: "space-between", flexDirection: "row", gap: 6 },
  row8: { flexDirection: "row", gap: 4, flexShrink: 1 },
  padded: { minWidth: 44, paddingHorizontal: 4 },
  sizedPhone2: { height: 44, minHeight: 44, minWidth: 44 },
  numericXs: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xs },
  row9: { alignItems: "center", justifyContent: "center", flexDirection: "row", gap: 6, flexShrink: 1 },
  numericDisplay: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xl5, flexShrink: 1 },
  displayWide: { fontSize: 72, lineHeight: 72 },
  primary: { color: colors.primary },
  numericDisplayMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.xl5, color: colors.mutedForeground, flexShrink: 1 },
  stack4: { minHeight: 44, alignItems: "center", borderRadius: radius.sm, gap: 6 },
  stackWide3: { gap: 2 },
  sizedPhone3: { height: 36, width: 36 },
  tinyMuted: { color: colors.mutedForeground, fontSize: 11, lineHeight: 16.5, flexShrink: 1 },
  rowWrap: { flexWrap: "wrap", alignItems: "center", justifyContent: "flex-end", flexDirection: "row", gap: 6 },
  tabs: { columnGap: 24, marginBottom: 0 },
  tab: { minHeight: 36, flexGrow: 0, paddingBottom: 0 },
  sizedWide: { minHeight: 44 },
  smallMediumMuted: { fontWeight: "500", color: colors.mutedForeground, ...sizes.sm },
  numericMuted: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], color: colors.mutedForeground, flexShrink: 1 },
  stack5: { marginTop: 4, gap: 8 },
  stackWide4: { marginTop: 12, gap: 16 },
  ruledStack: { borderTopWidth: 1, borderColor: colors.border, paddingTop: 12, gap: 12 },
  smallMedium: { fontFamily: fonts.sans, fontWeight: "500", ...sizes.sm },
  columnWide: { left: "auto", right: "auto", width: "92%", maxWidth: 760, alignSelf: "center" },
  stack6: { paddingHorizontal: 8, gap: 4 },
  numericSmall: { fontFamily: fonts.numeric, fontVariant: ["tabular-nums"], ...sizes.sm },
  borderedRow2: { height: 28, alignItems: "center", borderRadius: radius.full, borderWidth: 1, paddingHorizontal: 10, flexDirection: "row", gap: 4, borderColor: colors.border },
  panel: { borderColor: colors.transparent, backgroundColor: colors.successSubtle },
  panel2: { borderColor: colors.border, backgroundColor: colors.background },
  xsMedium: { fontWeight: "500", ...sizes.xs },
  success: { color: colors.success },
  panelRowBetween: { width: "100%", alignItems: "center", justifyContent: "space-between", borderRadius: radius.lg, backgroundColor: colors.foreground, paddingHorizontal: 12, boxShadow: shadows.soft, minHeight: 44, flexDirection: "row", gap: 8 },
  baseSemiboldBackground: { textAlign: "left", fontWeight: "600", color: colors.background, ...sizes.base },
  row10: { alignItems: "center", flexDirection: "row", gap: 6, flexShrink: 1 },
  xsSemiboldForeground: { fontWeight: "600", color: colors.foreground, ...sizes.xs, borderRadius: radius.md, backgroundColor: colors.background, paddingHorizontal: 10, paddingVertical: 4 },
});
