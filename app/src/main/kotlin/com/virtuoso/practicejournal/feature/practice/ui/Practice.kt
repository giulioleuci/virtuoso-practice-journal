package com.virtuoso.practicejournal.feature.practice.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.coroutineScope
import com.virtuoso.practicejournal.ActionBar
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.BlockPhase
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.ClickSettings
import com.virtuoso.practicejournal.core.domain.DEFAULT_BPM
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.EntryRef
import com.virtuoso.practicejournal.core.domain.Meter
import com.virtuoso.practicejournal.core.domain.MetronomeConfig
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.SLIDER_BPM_MAX
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.arrangeMarks
import com.virtuoso.practicejournal.core.domain.barBeats
import com.virtuoso.practicejournal.core.domain.blankMarks
import com.virtuoso.practicejournal.core.domain.clampBpm
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.formatClock
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.lastMarkFor
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.nextPhase
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.recentRuns
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.snapshotLabel
import com.virtuoso.practicejournal.core.domain.startingMark
import com.virtuoso.practicejournal.core.domain.tap
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.withHintedMethods
import com.virtuoso.practicejournal.core.domain.withRepetitionMethods
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CenterDialog
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.MenuLabel
import com.virtuoso.practicejournal.core.ui.MenuRow
import com.virtuoso.practicejournal.core.ui.MenuRule
import com.virtuoso.practicejournal.core.ui.Overlay
import com.virtuoso.practicejournal.core.ui.Paged
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.RatingFields
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Slider
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.ask
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.paperRaised
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.shortLandscape
import com.virtuoso.practicejournal.core.ui.soft
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.Draft
import com.virtuoso.practicejournal.data.SessionDraft
import com.virtuoso.practicejournal.data.draftScope
import com.virtuoso.practicejournal.data.lastMarks
import com.virtuoso.practicejournal.data.lastSession
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.sessionsOf
import com.virtuoso.practicejournal.data.sessionsStudying
import com.virtuoso.practicejournal.data.setRoutineOrder
import com.virtuoso.practicejournal.data.skipAlerts
import com.virtuoso.practicejournal.data.tempoView
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.library.ui.MarkResult
import com.virtuoso.practicejournal.feature.metronome.ui.BeatDots
import com.virtuoso.practicejournal.feature.metronome.ui.ClickOptions
import com.virtuoso.practicejournal.feature.metronome.ui.KeepAwake
import com.virtuoso.practicejournal.feature.metronome.ui.Pendulum
import com.virtuoso.practicejournal.feature.metronome.ui.rememberMetronome
import com.virtuoso.practicejournal.feature.metronome.ui.rememberTap
import com.virtuoso.practicejournal.feature.planning.domain.TempoSuggestion
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.tempoOffer
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.domain.worstSkip
import com.virtuoso.practicejournal.feature.planning.ui.AssistedChoice
import com.virtuoso.practicejournal.feature.planning.ui.MethodLine
import com.virtuoso.practicejournal.feature.planning.ui.PieceHints
import com.virtuoso.practicejournal.feature.planning.ui.RepetitionsEditor
import com.virtuoso.practicejournal.feature.planning.ui.RepsMode
import com.virtuoso.practicejournal.feature.planning.ui.struck
import com.virtuoso.practicejournal.feature.planning.ui.words
import com.virtuoso.practicejournal.feature.questions.ui.QuestionsSheet
import com.virtuoso.practicejournal.feature.reminders.noticeBlockEnd
import com.virtuoso.practicejournal.feature.today.ui.SkipBadge
import com.virtuoso.practicejournal.feature.today.ui.SkipMark
import com.virtuoso.practicejournal.storage
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The time practiced, read from the clock: it runs only while the app is in view and practice is not paused. */
private class PracticeClock(private var banked: Long) {
    private var since: Long? = null
    fun read(at: Long = now()) = banked + (since?.let { maxOf(0, at - it) } ?: 0)
    fun run(on: Boolean) { banked = read(); since = if (on) now() else null }
}

/** Timed blocks: sections run one after another for their planned `minutes`. Rounds, breaks and the cue at the end belong to this practice alone; a pause freezes the block. */
@Stable
class PracticeBlocks(private val metronome: Metronome, private val onSection: (Int) -> Unit, private val onDone: () -> Unit) {
    var minutes = emptyList<Int?>()
    var beatsPerBar = 1
    var rounds by mutableIntStateOf(1)
    var breakMinutes by mutableIntStateOf(0)
    var paused by mutableStateOf(false); private set
    var phase by mutableStateOf<BlockPhase?>(BlockPhase(false, 0, 0)); private set
    var endAt by mutableStateOf<Long?>(null); private set
    private var frozen by mutableStateOf<Long?>(null)
    /** The next section waits for the downbeat, so that the click is never cut within a bar. */
    private var waiting by mutableStateOf<BlockPhase?>(null)
    val on get() = minutes.any { it != null && it > 0 }
    fun left(at: Long) = frozen ?: endAt?.let { maxOf(0, it - at) }

    fun begin(p: BlockPhase) {
        phase = p; waiting = null
        val length = (if (p.isBreak) breakMinutes else minutes.getOrNull(p.index))?.takeIf { it > 0 }?.let { it * 60000L }
        endAt = length?.takeIf { !paused }?.let { now() + it }; frozen = length?.takeIf { paused }
    }
    private fun advance(p: BlockPhase) { onSection(p.index); begin(p) }
    /** Ends the phase whose time is over. */
    fun tick() {
        if (now() < (endAt ?: return)) return
        metronome.cue(); endAt = null
        val next = phase?.let { nextPhase(it, minutes.size, rounds, breakMinutes) }
        if (next == null) { phase = null; onDone() }
        else if (next.isBreak) { metronome.stop(); begin(next) }
        else if (metronome.on) waiting = next else advance(next)
    }
    /** Follows the metronome: `pulse` is the beat it plays. */
    fun follow(pulse: Int) { waiting?.let { if (!metronome.on || pulse > 0 && (pulse - 1) % beatsPerBar == 0) advance(it) } }
    fun togglePause() {
        if (paused) { frozen?.let { endAt = now() + it }; frozen = null } else endAt?.let { frozen = maxOf(0, it - now()); endAt = null }
        paused = !paused
    }
    /** A section chosen by hand starts its own block, in the round being played. */
    fun jumpTo(index: Int) { if (on) begin(BlockPhase(false, index, phase?.round ?: 0)) }
}

/** Practicing a task over the whole screen: the metronome of each section, its repetitions and its outcome, all kept in the draft until the session is logged. */
@Composable
fun PracticeMode(opened: Task, onClose: () -> Unit, onFinish: () -> Unit, onShowAnswers: (() -> Unit)?) {
    // Live: merging sections or going whole from here changes the subtasks at once.
    val task = live(opened.id) { tasks[opened.id] } ?: opened; val context = LocalContext.current; val today = today(); val locale = i18n.lang.code
    val subject = live(task.subjectId) { subjects[task.subjectId] }; val item = live(task.itemId) { library[task.itemId] }; val collection = live(task.collectionId) { collections[task.collectionId] }; val profile = live { profile }
    val sections = live(task.plan) { segments[task.plan.sectionIds()] }; val latest = live(task, today) { lastMarks(task.id, task.itemId, task.plan.sectionIds(), today) }; val lastFocus = live(task, today) { lastSession(task.id, task.itemId, today) }?.nextFocus
    // Subtasks left out of earlier, otherwise practiced occurrences of this series or routine.
    val skips = live(task.date, task.id) { skipAlerts(task.date)[task.id] }; val levels = skips?.levels ?: profile?.skipLevels
    val noted = live(task.itemId) { task.itemId?.let { sessionsOf(it) }.orEmpty() }.filter { s -> !s.notes.isNullOrEmpty() || s.marks.any { !it.notes.isNullOrEmpty() } }.sortedWith(compareByDescending<Session> { it.date }.thenByDescending { it.createdAt })
    val options = subject?.practiceModifiers.orEmpty()

    val draft = remember { Draft(storage, opened.draftScope) { SessionDraft(blankMarks(opened.plan)) } }; val clips = draft.value.clips
    var order by remember { mutableStateOf(task.scheduledOrder) }
    fun arrange(by: SubtaskOrder, saved: List<SegmentMark>) = arrangeMarks(task.plan, saved, by, sections, locale, latest)
    val marks = remember(draft.value.marks, task.plan, order, sections, latest) { arrange(order, draft.value.marks) }
    var current by remember { mutableIntStateOf(0) }; val at = current.coerceIn(0, marks.lastIndex); val mark = marks[at]; val bpm = mark.bpm ?: DEFAULT_BPM
    val patch = { next: SegmentMark -> draft.update { it.copy(marks = marks.mapIndexed { i, m -> if (i == at) next else m }) } }
    // Each section opens on its fragments when it has some, else on the tab that closes it.
    var outcome by remember { mutableStateOf(marks[0].repetitions.isNullOrEmpty()) }
    val show = { i: Int -> current = i; outcome = marks.getOrNull(i)?.repetitions.isNullOrEmpty() }
    var about by remember { mutableStateOf(false) }; var asking by remember { mutableStateOf(false) }; var runs by remember { mutableStateOf(false) }; var reading by remember { mutableStateOf(false) }
    // Read-through without the click: the ratings go on, the tempo is left out of the log.
    var skipTempo by remember { mutableStateOf(false) }

    val setup = MetronomeConfig(barBeats(mark.meter, mark.beatsPerBar ?: 1), mark.meter ?: Meter.simple, mark.click ?: ClickLevel.all, mark.accents, mark.dropout, mark.polyBeats)
    // Each section keeps its own choices for the subdivision; until it has one, those of the settings apply.
    val flash = mark.subdivisionPulse ?: profile?.metronomeSubdivisionPulse ?: false; val clicks = mark.subdivisionClicks ?: profile?.metronomeSubdivisionClicks ?: false
    val metronome = rememberMetronome(ClickSettings(bpm, setup.beatsPerBar, false, setup.click, setup.meter, clicks, setup.accents, setup.dropout, setup.polyBeats, profile?.metronomeCountIn ?: 1))
    val showSection by rememberUpdatedState(show)
    val blocks = remember { PracticeBlocks(metronome, { showSection(it) }) { toast(t("practice.blocksDone")) } }
    SideEffect { blocks.minutes = marks.map { it.minutes }; blocks.beatsPerBar = setup.beatsPerBar }
    val clock = remember { PracticeClock(draft.value.durationMs ?: 0) }
    val recorder = rememberRecorder { clip -> draft.update { it.copy(clips = it.clips + clip) } }
    KeepAwake(true)

    // The starting tempo, once per plan: seeded again when the subtasks change; a tempo already set stays.
    LaunchedEffect(task.plan.map { it.key }) { draft.update { d -> d.copy(marks = arrange(order, d.marks).map { startingMark(it, latest) }) } }
    LaunchedEffect(Unit) { if (blocks.on) blocks.begin(BlockPhase(false, 0, 0)); while (true) { delay(15000); draft.update { it.copy(durationMs = clock.read()) } } }
    LaunchedEffect(Unit) { snapshotFlow { metronome.pulse to metronome.on }.collect { blocks.follow(it.first) } }
    val nextName = entryLabel(marks[(at + 1) % marks.size], sections).orEmpty()
    LifecycleStartEffect(blocks.paused) { clock.run(!blocks.paused); onStopOrDispose { clock.run(false) } }
    LifecycleStartEffect(nextName) {
        context.noticeBlockEnd(null); val ticking = lifecycle.coroutineScope.launch { while (true) { blocks.tick(); delay(250) } }
        onStopOrDispose { ticking.cancel(); blocks.endAt?.let { context.noticeBlockEnd(it, t("practice.blockEndTitle"), t("practice.blockEndBody", "section" to nextName)) } }
    }
    DisposableEffect(Unit) { onDispose { context.noticeBlockEnd(null) } }

    val go = { i: Int -> show(i); metronome.restart(); blocks.jumpTo(i) }
    // Without a click nothing sounds: a running metronome stops when its level goes silent.
    val pick = { next: SegmentMark -> if (next.click == ClickLevel.none && mark.click != ClickLevel.none) metronome.stop(); patch(next) }
    val leave = { draft.update { it.copy(durationMs = clock.read()) }; if (draft.failed) context.ask(t("draft.leaveWarning"), onClose) else onClose() }
    val toggleSkip = { if (!skipTempo) metronome.stop(); skipTempo = !skipTempo }
    val chooseOrder = { next: SubtaskOrder ->
        order = next; current = maxOf(0, arrange(next, marks).indexOfFirst { it.key == mark.key })
        attempt { val routine = task.studyRoutineId; if (routine != null) db.setRoutineOrder(routine, next) else db.tasks.update(task.id) { it.copy(subtaskOrder = next) } }; Unit
    }
    val finish = { draft.update { it.copy(marks = if (skipTempo) marks.map { m -> m.copy(bpm = null, noteVal = null) } else marks, durationMs = clock.read()) }; onFinish() }

    // The next tempo of the progression, offered and never applied: a tap moves the metronome there.
    val owner = task.tempoOwner; val place = remember(task, mark, sections) { resolveTempoContext(task.itemId, mark, sections) }
    val progress = live(owner, place) { if (owner != null && place != null) tempoView(owner, place) else null }; val offer = tempoOffer(progress?.evaluation?.suggestion, mark.tempo)
    val last = lastMarkFor(latest, mark); val name = entryLabel(mark, sections); val skipOf = { m: SegmentMark -> worstSkip(m.members.map { skips?.subtasks?.get(it) }) }
    val roomy = wide; val low = shortLandscape; val big = LocalWindow.current.width >= 900.dp

    Overlay(leave, solid = true) {
        Column(Modifier.align(Alignment.TopCenter).safeDrawingPadding().verticalScroll(rememberScrollState()).widthIn(max = if (low) Dp.Unspecified else if (big) 1100.dp else 760.dp).fillMaxWidth().semantics { paneTitle = t("practice.practiceMode") }
            .padding(if (roomy) 36.dp else 12.dp, if (roomy) 12.dp else 8.dp, if (roomy) 36.dp else 12.dp, if (low) 16.dp else if (roomy) 112.dp else 96.dp), Arrangement.spacedBy(if (roomy) 12.dp else 6.dp)) {
            if (draft.failed) Txt(t("draft.storageFailed"), T.xs.destructive)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Row(Modifier.press { about = !about }.expandable(about) { about = !about }.heightIn(min = if (roomy) 44.dp else 36.dp).padding(top = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                        Heading(task.title, T.of(18, 22.5).serif.semibold, Modifier.weight(1f, false), if (about) Int.MAX_VALUE else 1); Ic(if (about) Icons.ChevronDown else Icons.ChevronRight, color = C.mutedForeground)
                    }
                    if (about) Column(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(4.dp)) {
                        item?.let { Txt(listOfNotNull(it.title, it.composer).joinToString(" · "), T.sm.muted) }
                        collection?.let { Txt("${t("practice.collectionLabel")}: ${it.name}", T.sm.muted.italic) }
                        val focus = mark.layers + live(mark.techniques) { mark.techniques.mapNotNull { techniques[it]?.takeIf { x -> x.deletedAt == null }?.name } }
                        if (focus.isNotEmpty()) Txt(focus.joinToString(), T.xs.muted)
                        task.executionNotes?.let { Txt(it, T.xs.muted) }
                    }
                }
                Row {
                    ClockChip(clock, blocks)
                    PracticeMenu(leave, onShowAnswers, if (noted.isEmpty()) null else ({ reading = true }), skipTempo, toggleSkip, blocks, if (marks.size > 1) order else null, chooseOrder)
                    IconBtn(Icons.Close, t("practice.close"), onClick = leave)
                }
            }
            PieceHints(task.id, onMethods = { hints -> draft.update { it.copy(marks = withHintedMethods(marks, hints)) } }) { go(0) }
            lastFocus?.let { Txt("${t("reflection.lastNextFocus")}: $it", T.xs.muted, lines = 2) }
            if (marks.size > 1 || name != null) SectionPager(marks, at, sections, go) { m, here -> if (!(roomy && here) && marks.size > 1) skipOf(m)?.let { SkipMark(it, levels, entryLabel(m, sections).orEmpty()) } }
            if (roomy || marks.size == 1) skipOf(mark)?.let { SkipBadge(it, levels, name.orEmpty()) }
            key(mark.key) { MethodLine(options, task.plan.entryFor(mark)?.methods.orEmpty(), mark, patch) }

            val sound = @Composable { modifier: Modifier ->
                Column(modifier.fillMaxWidth().paperRaised().padding(if (low) 16.dp else if (roomy) 24.dp else 12.dp), Arrangement.spacedBy(if (roomy) 10.dp else 6.dp)) {
                    Row(Modifier.fillMaxWidth().then(if (roomy) Modifier else Modifier.ruleBottom().padding(bottom = 6.dp)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RecordButton(recorder, mark.segmentId)
                            if (task.itemId != null) IconBtn(Icons.MessageCircleQuestion, t("practice.askTeacher"), look = Look.outline) { asking = true }
                        }
                        if (skipTempo) Btn(t("practice.skipTempo"), Icons.TimerOff, look = Look.secondary, onClick = toggleSkip)
                        else if (setup.click != ClickLevel.none) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClickOptions(setup, { c -> pick(mark.copy(beatsPerBar = c.beatsPerBar, meter = c.meter, click = c.click, accents = c.accents, dropout = c.dropout, polyBeats = c.polyBeats)) }, mark.noteVal ?: NoteVal.quarter, { patch(mark.copy(noteVal = it)) },
                                flash, { patch(mark.copy(subdivisionPulse = it)) }, clicks) { patch(mark.copy(subdivisionClicks = it)) }
                            Btn(t(if (metronome.on) "practice.stop" else "practice.start"), null, Modifier.widthIn(min = 96.dp)) { if (mark.bpm == null) patch(mark.copy(bpm = bpm)); metronome.toggle() }
                        }
                    }
                    if (!skipTempo) {
                        TempoRow(bpm, mark.noteVal ?: NoteVal.quarter, metronome.count, offer != null) { patch(mark.copy(bpm = it)) }
                        Slider(minOf(bpm, SLIDER_BPM_MAX), { patch(mark.copy(bpm = it)) }, BPM_MIN..SLIDER_BPM_MAX, t("practice.bpmUnit"))
                        BeatDots(metronome, setup.beatsPerBar, setup.click, setup.accents, setup.polyBeats, dense = true) { patch(mark.copy(accents = it)) }
                        val tapTempo = rememberTap { patch(mark.copy(bpm = it)) }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            val tap = @Composable { Pendulum(metronome, bpm, setup.beatsPerBar, setup.meter, flash, Modifier.size(if (roomy) 64.dp else 36.dp)); Txt(t("metronome.tap"), T.of(11, 16.5).muted) }
                            val press = Modifier.clip(R4.sm).press(t("metronome.tapTempo")) { tapTempo() }.heightIn(min = 44.dp)
                            if (roomy) Column(press, Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) { tap() } else Row(press, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { tap() }
                            // Where the section stands: target, last tempo, last safety.
                            FlowRow(Modifier.weight(1f), Arrangement.spacedBy(6.dp, Alignment.End), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                                mark.targetBpm?.let { target -> val note = (mark.targetNoteVal ?: NoteVal.quarter).glyph; TempoBadge(Icons.Target, "$note $target", t("diary.targetBpm", "note" to note, "bpm" to target)) }
                                last?.bpm?.let { was -> val note = (last.noteVal ?: NoteVal.quarter).glyph; TempoBadge(Icons.History, "$note $was", "${t("practice.lastBpm", "note" to note, "bpm" to was)}. ${t("methods.lastRuns")}") { runs = true } }
                                last?.confidence?.let { TempoBadge(Icons.Star, "$it", t("practice.lastSafety", "stars" to it), true) }
                            }
                        }
                        offer?.let { TempoOffer(it, progress?.state?.click) { pick(mark.copy(bpm = it.tempo.bpm, noteVal = it.tempo.noteVal, click = it.click ?: mark.click)) } }
                    }
                }
            }
            // Fragments and outcome share one place: counting while playing, rating after.
            val results = @Composable { modifier: Modifier ->
                Column(modifier.fillMaxWidth()) {
                    val count = @Composable { words: String -> Txt(words, T.sm.num.muted) }
                    Tabs(outcome, listOf(false to t("reps.title"), true to t("practice.outcome")), { outcome = it }, lined = true, mark = { rating ->
                        if (rating) mark.confidence?.let { { count("$it★") } } else mark.repetitions?.takeIf { it.isNotEmpty() }?.let { { count("${it.sumOf { r -> r.count }}") } }
                    })
                    key(mark.key) {
                        if (!outcome) RepetitionsEditor(mark.repetitions.orEmpty(), options, mark.noteVal ?: mark.targetNoteVal, RepsMode.practice) { rows -> patch(mark.copy(repetitions = rows.ifEmpty { null }, methods = withRepetitionMethods(mark.methods, rows, options))) }
                        else Column(verticalArrangement = Arrangement.spacedBy(if (roomy) 16.dp else 8.dp)) {
                            AssistedChoice(mark, compact = true, onChange = patch)
                            RatingFields(mark, patch, compact = true)
                            if (clips.isNotEmpty()) Column(Modifier.ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) { Heading(t("audio.title"), T.sm.medium); ClipDrafts(clips, sections.map { it.id to it.label }) { next -> draft.update { it.copy(clips = next) } } }
                        }
                    }
                }
            }
            if (big || low) Row(horizontalArrangement = Arrangement.spacedBy(if (big) 32.dp else 16.dp)) { sound(Modifier.weight(1f)); results(Modifier.weight(1f)) } else { sound(Modifier); results(Modifier.padding(top = 10.dp)) }
            if (low) ActionBar { FinishButton(recorder.on, finish) }
        }
        // On a short landscape screen the bar would cover the metronome: there it ends the page instead.
        if (!low) ActionBar(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = if (roomy) 16.dp else 8.dp).widthIn(max = 760.dp)) { FinishButton(recorder.on, finish) }

        if (runs) RecentRuns(mark, task.itemId, name) { runs = false }
        if (asking && item != null) QuestionsSheet(item.id, item.title, mark.segmentId) { asking = false }
        if (reading) CenterDialog(t("practice.notesHistory"), { reading = false }) { NotesHistory(noted) }
    }
}
@Composable
private fun RowScope.FinishButton(recording: Boolean, onFinish: () -> Unit) = Btn(t("practice.finishLog"), null, if (wide) Modifier else Modifier.weight(1f), enabled = !recording, onClick = onFinish)

/** The only part redrawn as time passes: it counts up, or down to the end of a timed block or break. */
@Composable
private fun ClockChip(clock: PracticeClock, blocks: PracticeBlocks) {
    var at by remember { mutableLongStateOf(now()) }; LaunchedEffect(Unit) { while (true) { at = now(); delay(250) } }
    val left = blocks.left(at); val time = if (left == null) formatClock(clock.read(at)) else if (blocks.phase?.isBreak == true) "${t("practice.break")} ${formatClock(left)}" else "−${formatClock(left)}"
    Btn(blocks::togglePause, look = Look.ghost, size = Size.icon, label = t(if (blocks.paused) "practice.resumeClock" else "practice.pauseClock", "time" to time)) {
        Row(Modifier.padding(horizontal = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Ic(if (blocks.paused) Icons.Play else Icons.Pause); Txt(time, T.sm.num.muted) }
    }
}
@Composable
private fun PracticeMenu(onLeave: () -> Unit, onAnswers: (() -> Unit)?, onNotes: (() -> Unit)?, skipTempo: Boolean, onSkip: () -> Unit, blocks: PracticeBlocks, order: SubtaskOrder?, onOrder: (SubtaskOrder) -> Unit) = MenuButton(t("common.more")) { close ->
    val words = T.of(14, 20, Fonts.control)
    MenuItem(t("draft.leave"), Icons.Bookmark) { close(); onLeave() }
    MenuRule()
    if (onAnswers != null) MenuItem(t("teacherAnswers.openLabel"), Icons.MessageSquareQuote) { close(); onAnswers() }
    if (onNotes != null) MenuItem(t("practice.notesHistory"), Icons.NotebookText) { close(); onNotes() }
    if (onAnswers != null || onNotes != null) MenuRule()
    MenuRow({ onSkip(); close() }, chosen = skipTempo, tick = true, role = Role.Checkbox) { Txt(t("practice.skipTempo"), words) }
    if (blocks.on) {
        MenuRule(); MenuLabel(t("practice.rounds"))
        (1..4).forEach { n -> MenuRow({ blocks.rounds = n; close() }, chosen = blocks.rounds == n, tick = true, role = Role.RadioButton) { Txt("$n", words.num) } }
        MenuLabel(t("practice.breaks"))
        listOf(0, 1, 2, 5).forEach { n -> MenuRow({ blocks.breakMinutes = n; close() }, chosen = blocks.breakMinutes == n, tick = true, role = Role.RadioButton) { Txt(if (n == 0) t("practice.noBreak") else t("practice.breakMinutes", "count" to n), words) } }
    }
    if (order != null) {
        MenuRule(); MenuLabel(t("tasks.subtaskOrder"))
        SubtaskOrder.entries.forEach { o -> MenuRow({ onOrder(o); close() }, chosen = order == o, tick = true, role = Role.RadioButton) { Txt(t(o.words), words) } }
    }
}

/** The sections by name, the rated ones struck through, between the arrows that turn to the one before and after. */
@Composable
private fun SectionPager(marks: List<SegmentMark>, at: Int, sections: List<Segment>, onGo: (Int) -> Unit, badge: @Composable (SegmentMark, Boolean) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
    val scroll = rememberScrollState(); val places = remember { mutableStateMapOf<Int, Int>() }; val margin = with(LocalDensity.current) { 96.dp.roundToPx() }
    LaunchedEffect(at) { scroll.animateScrollTo(maxOf(0, (places[at] ?: 0) - margin)) }
    if (marks.size > 1) IconBtn(Icons.ChevronLeft, t("practice.prevSection"), enabled = at > 0) { onGo(at - 1) }
    Row(Modifier.weight(1f).horizontalScroll(scroll).padding(horizontal = 4.dp).label(t("practice.segmentsLabel")), Arrangement.spacedBy(16.dp)) {
        marks.forEachIndexed { i, m ->
            Row(Modifier.onPlaced { places[i] = it.positionInParent().x.roundToInt() }.press(role = Role.Tab) { onGo(i) }.semantics { selected = i == at }.heightIn(min = 44.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                Txt(entryLabel(m, sections).orEmpty(), (if (i == at) T.xs.semibold.primary else T.xs.muted).struck(m.confidence != null), lines = 1); badge(m, i == at)
            }
        }
    }
    if (marks.size > 1) IconBtn(Icons.ChevronRight, t("practice.nextSection"), enabled = at < marks.lastIndex) { onGo(at + 1) }
}
@Composable
private fun TempoRow(bpm: Int, note: NoteVal, count: Int, hinted: Boolean, onChange: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    val steps = @Composable { by: List<Int> -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { by.forEach { d ->
        Btn({ onChange(clampBpm(bpm + d)) }, Modifier.width(44.dp), Look.outline, Size.icon, label = t(if (d < 0) "practice.bpmDecrease" else "practice.bpmIncrease", "step" to abs(d))) { Txt(if (d > 0) "+$d" else "$d", T.xs.num) }
    } } }
    steps(listOf(-5, -1))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        val big = (if (wide) T.of(72, 72) else T.xl5).num.copy(color = if (hinted) C.primary else C.foreground)
        Txt(note.glyph, big, Modifier.clearAndSetSemantics { }); if (count > 0) Txt("$count", if (hinted) big else big.muted, Modifier.clearAndSetSemantics { }) else Txt("$bpm", big)
    }
    steps(listOf(1, 5))
}
/** One fact about the section in a small pill; `full` is what it says to a screen reader. */
@Composable
private fun TempoBadge(icon: Char, text: String, full: String, good: Boolean = false, onClick: (() -> Unit)? = null) = Row(
    Modifier.then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier).height(28.dp).clip(R4.full).background(if (good) C.successSubtle else C.background).border(1.dp, if (good) Color.Transparent else C.border, R4.full).then(if (onClick != null) Modifier.press(full, onClick = onClick) else Modifier.clearAndSetSemantics { contentDescription = full }).padding(horizontal = 10.dp),
    Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
) { val ink = if (good) C.success else C.foreground; Ic(icon, 14.dp, ink, good); Txt(text, T.xs.medium.copy(color = ink)) }
@Composable
private fun TempoOffer(offer: TempoSuggestion, click: ClickLevel?, onApply: () -> Unit) {
    val level = offer.click?.let { t("click.${it.key}") }; val words = if (level != null) t(if (click == null || click == ClickLevel.all) "practice.suggestRelease" else "practice.suggestClick", "level" to level) else t("practice.suggestBpm", "note" to offer.tempo.noteVal.glyph, "bpm" to offer.tempo.bpm)
    Row(Modifier.fillMaxWidth().soft().clip(R4.lg).background(C.foreground).press(words, onClick = onApply).heightIn(min = 44.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Ic(if (offer.increase) Icons.ArrowUp else Icons.ArrowDown, color = C.background); Txt(words, T.base.semibold.copy(color = C.background), Modifier.weight(1f))
        Txt(t("practice.applySuggestion"), T.xs.semibold, Modifier.background(C.background, R4.md).padding(10.dp, 4.dp))
    }
}

/** The last three sessions that studied a subtask, a card each. One merged since shows the results of its sections, a section later studied in a group those of the group. */
@Composable
fun RecentRuns(entry: EntryRef, itemId: Int?, name: String?, onClose: () -> Unit) = Sheet(listOfNotNull(t("methods.lastRuns"), name).joinToString(" · "), onClose, footer = { Btn(t("common.close"), null, Modifier.fillMaxWidth(), onClick = onClose) }) {
    val nav = LocalNav.current; val runs = recentRuns(live(itemId, entry.members) { sessionsStudying(itemId, entry.members) }, entry)
    if (runs.isEmpty()) Txt(t("methods.lastRunsEmpty"), T.sm.muted)
    runs.forEach { (session, marks) ->
        Column(Modifier.fillMaxWidth().clip(R4.md).background(C.card).border(1.dp, C.border, R4.md).padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
            Txt(formatDate(session.date, i18n.lang, DateStyle.weekdayShort), T.sm.num.medium, Modifier.press(role = null) { nav.go(Screen.OneSession(session.id)) })
            marks.forEach { m -> Column(Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp)) { MarkResult(m, { if (m.key != entry.key) snapshotLabel(m, session.snapshot?.segments)?.let { Txt(it, T.xs.medium) } }) } }
        }
    }
}
/** The notes of past sessions and of their sections, newest first. */
@Composable
fun NotesHistory(sessions: List<Session>) = Paged(sessions, 5) { page ->
    Ruled(page) { s ->
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
            Txt(formatDate(s.date, i18n.lang, DateStyle.weekdayShort), T.sm.num.medium); s.notes?.let { Txt(it, T.sm) }
            s.marks.filter { !it.notes.isNullOrEmpty() }.forEach { m -> Txt(listOfNotNull(snapshotLabel(m, s.snapshot?.segments), m.notes).joinToString(": "), T.xs.muted) }
        }
    }
}
