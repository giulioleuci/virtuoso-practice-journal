package com.virtuoso.practicejournal.feature.practice.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.coroutineScope
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.EntryRef
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.SESSION_NOTES
import com.virtuoso.practicejournal.core.domain.SLIDER_BPM_MAX
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.clampBpm
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.formatClock
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.recentRuns
import com.virtuoso.practicejournal.core.domain.snapshotLabel
import com.virtuoso.practicejournal.core.domain.tap
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.ui.ActionBar
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalListening
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.MenuLabel
import com.virtuoso.practicejournal.core.ui.MenuRow
import com.virtuoso.practicejournal.core.ui.MenuRule
import com.virtuoso.practicejournal.core.ui.Overlay
import com.virtuoso.practicejournal.core.ui.PedalKeys
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.RatingFields
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Slider
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.drawerEnd
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.paperCard
import com.virtuoso.practicejournal.core.ui.paperRaised
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberLeave
import com.virtuoso.practicejournal.core.ui.rememberTouch
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.shortLandscape
import com.virtuoso.practicejournal.core.ui.soft
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.unfold
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.library.ui.MarkResult
import com.virtuoso.practicejournal.feature.maestro.ui.StoppedHint
import com.virtuoso.practicejournal.feature.metronome.ui.BeatDots
import com.virtuoso.practicejournal.feature.metronome.ui.ClickOptions
import com.virtuoso.practicejournal.feature.metronome.ui.KeepAwake
import com.virtuoso.practicejournal.feature.metronome.ui.Pendulum
import com.virtuoso.practicejournal.feature.metronome.ui.TunerSheet
import com.virtuoso.practicejournal.feature.metronome.ui.rememberMetronome
import com.virtuoso.practicejournal.feature.metronome.ui.rememberTap
import com.virtuoso.practicejournal.feature.planning.domain.TempoSuggestion
import com.virtuoso.practicejournal.feature.planning.ui.AssistedChoice
import com.virtuoso.practicejournal.feature.planning.ui.MethodLine
import com.virtuoso.practicejournal.feature.planning.ui.PieceHints
import com.virtuoso.practicejournal.feature.planning.ui.RepetitionsEditor
import com.virtuoso.practicejournal.feature.planning.ui.RepsMode
import com.virtuoso.practicejournal.feature.planning.ui.struck
import com.virtuoso.practicejournal.feature.planning.ui.words
import com.virtuoso.practicejournal.feature.practice.state.PracticeModel
import com.virtuoso.practicejournal.feature.practice.state.PracticeModels
import com.virtuoso.practicejournal.feature.questions.ui.AnswersButton
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import com.virtuoso.practicejournal.feature.questions.ui.QuestionsSheet
import com.virtuoso.practicejournal.feature.reminders.noticeBlockEnd
import com.virtuoso.practicejournal.feature.today.ui.SkipMark
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalPractice = staticCompositionLocalOf<PracticeModels> { error("No practice models") }

/** Practicing a task over the whole screen: the metronome of each section, its repetitions and its outcome, all kept in the draft until the session is logged. */
@Composable
fun PracticeMode(opened: Task, onClose: () -> Unit, onFinish: () -> Unit, answers: Int, onShowAnswers: () -> Unit) {
    val models = LocalPractice.current; val context = LocalContext.current; val model = remember { models.practice(opened) }; val metronome = rememberMetronome(model.player)
    val task = model.task; val item = model.item; val draft = model.draft; val sections = model.sections; val marks = model.marks; val at = model.at; val mark = model.mark; val name = model.name; val setup = model.setup; val bpm = model.bpm
    var about by remember { mutableStateOf(false) }; var asking by remember { mutableStateOf(false) }; var runs by remember { mutableStateOf(false) }; var reading by remember { mutableStateOf(false) }; var writing by remember { mutableStateOf(false) }; var tuning by remember { mutableStateOf(false) }
    val recorder = rememberRecorder(draft::addClip)
    KeepAwake(true)

    LaunchedEffect(Unit) { model.run() }
    LaunchedEffect(draft.gone) { if (draft.gone) onClose() } // logged from the widget meanwhile
    val nextName = model.nextName; val blockEnd = t("practice.blockEndTitle"); val blockNext = t("practice.blockEndBody", "section" to nextName)
    LifecycleStartEffect(nextName) {
        context.noticeBlockEnd(null); val ticking = lifecycle.coroutineScope.launch { while (true) { model.blocks.tick(); delay(250) } }
        onStopOrDispose { ticking.cancel(); model.blocks.endAt?.let { context.noticeBlockEnd(it, blockEnd, blockNext) } }
    }
    DisposableEffect(Unit) { onDispose { context.noticeBlockEnd(null) } }
    val lose = rememberLeave(true, t("draft.leaveWarning")); val leave = { if (model.leave()) onClose() else lose(onClose) }; val finish = { model.finish(); onFinish() }

    val title = t("practice.practiceMode"); val roomy = wide; val low = shortLandscape; val big = LocalWindow.current.width >= 900.dp

        // Start ends the row of controls; in a short landscape it stays by the metronome.
        val start = @Composable { modifier: Modifier ->
            if (model.skipTempo) Btn(t("practice.skipTempo"), Icons.TimerOff, modifier, Look.secondary, Size.icon, onClick = model::toggleSkipTempo)
            else if (setup.click != ClickLevel.none) Btn(t(if (metronome.on) "practice.stop" else "practice.start"), if (metronome.on) Icons.Square else Icons.Play, modifier, size = Size.icon, onClick = model::toggleMetronome)
        }

    CompositionLocalProvider(LocalListening provides recorder.on) { Overlay(leave, solid = true) {
        Column(Modifier.align(Alignment.TopCenter).imePadding().verticalScroll(rememberScrollState()).safeDrawingPadding().widthIn(max = if (low) Dp.Unspecified else if (big) 1100.dp else 760.dp).fillMaxWidth().semantics { paneTitle = title }
            .padding(if (roomy) 36.dp else 12.dp, if (roomy) 12.dp else 8.dp, if (roomy) 36.dp else 12.dp, if (low) 16.dp else if (roomy) 112.dp else 96.dp), Arrangement.spacedBy(if (roomy) 12.dp else 6.dp)) {
            if (draft.failed) Txt(t("draft.storageFailed"), T.xs.destructive)
            val asked = @Composable { if (answers > 0) AnswersButton(answers, onShowAnswers) }
            val sectioned = marks.size > 1 || name != null
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
                IconBtn(Icons.Close, t("practice.close"), onClick = leave)
                Column(Modifier.weight(1f)) {
                    Row(Modifier.unfold(about) { about = !about }.heightIn(min = 48.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                        Heading(task.title, T.of(18, 22.5).serif.semibold, Modifier.weight(1f, false), if (about) Int.MAX_VALUE else 1); Ic(if (about) Icons.ChevronDown else Icons.ChevronRight, color = C.mutedForeground)
                    }
                    if (about) Column(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(4.dp)) {
                        item?.let { Txt(listOfNotNull(it.title, it.composer).joinToString(" · "), T.sm.muted) }
                        model.collection?.let { Txt("${t("practice.collectionLabel")}: ${it.name}", T.sm.muted.italic) }
                        if (model.focus.isNotEmpty()) Txt(model.focus.joinToString(), T.xs.muted)
                        task.executionNotes?.let { Txt(it, T.xs.muted) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!sectioned) asked()
                    ClockChip(model)
                    PracticeMenu(model, leave, if (recorder.on) null else ({ tuning = true }), if (model.noted.isEmpty()) null else ({ reading = true }))
                }
            }
            PieceHints(task.id, onMethods = model::adopt) { model.go(0) }
            StoppedHint(task)
            model.lastFocus?.let { Txt("${t("reflection.lastNextFocus")}: $it", T.xs.muted, lines = 2) }
            val skipped = @Composable { model.skipOf(mark)?.let { SkipMark(it) }; Unit }
            if (sectioned) SectionPager(marks, at, sections, model::go) { skipped(); asked() } else skipped()
            key(mark.key) { MethodLine(model.methods, task.plan.entryFor(mark)?.methods.orEmpty(), mark, model::change) }

            val player = @Composable { modifier: Modifier ->
                Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                    if (!model.skipTempo || low) Column(Modifier.fillMaxWidth().paperRaised().padding(if (low) 16.dp else if (roomy) 24.dp else 12.dp), Arrangement.spacedBy(if (roomy) 10.dp else 6.dp)) {
                        if (!model.skipTempo) {
                            TempoRow(bpm, mark.noteVal ?: NoteVal.quarter, metronome.count, model.offer != null) { model.change(mark.copy(bpm = it)) }
                            Slider(minOf(bpm, SLIDER_BPM_MAX), { model.change(mark.copy(bpm = it)) }, BPM_MIN..SLIDER_BPM_MAX, t("practice.bpmUnit"), valueText = "$bpm")
                            BeatDots(metronome, setup.beatsPerBar, setup.click, setup.accents, setup.polyBeats, dense = true) { model.change(mark.copy(accents = it)) }
                            val tapTempo = rememberTap { model.change(mark.copy(bpm = it)) }
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                                val tap = @Composable { Pendulum(metronome, bpm, setup.beatsPerBar, setup.meter, model.flash, Modifier.size(if (roomy) 64.dp else 36.dp)); Txt(t("metronome.tap"), T.of(11, 16.5).muted) }
                                val press = Modifier.clip(R4.sm).press(t("metronome.tapTempo")) { tapTempo() }.heightIn(min = 44.dp)
                                if (roomy) Column(press, Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) { tap() } else Row(press, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { tap() }
                                // Where the section stands: target, last tempo, last quality.
                                FlowRow(Modifier.weight(1f), Arrangement.spacedBy(6.dp, Alignment.End), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                                    mark.targetBpm?.let { target -> val note = (mark.targetNoteVal ?: NoteVal.quarter).glyph; TempoBadge(Icons.Target, "$note $target", t("diary.targetBpm", "note" to note, "bpm" to target)) }
                                    model.last?.bpm?.let { was -> val note = (model.last?.noteVal ?: NoteVal.quarter).glyph; TempoBadge(Icons.History, "$note $was", "${t("practice.lastBpm", "note" to note, "bpm" to was)}. ${t("methods.lastRuns")}") { runs = true } }
                                    model.last?.confidence?.let { TempoBadge(Icons.Star, "$it", t("practice.lastQuality", "stars" to it), true) }
                                }
                            }
                            model.offer?.let { TempoOffer(it, model.offerWords.orEmpty()) { model.accept(it) } }
                        }
                        if (low) start(Modifier.fillMaxWidth())
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        RecordButton(recorder, mark.segmentId)
                        if (task.itemId != null && LocalQuestions.current.shown) IconBtn(Icons.MessageCircleQuestion, t("practice.askTeacher"), tint = C.foreground, glyph = 20.dp) { asking = true }
                        NoteButton(model.note) { writing = true }
                        if (!model.skipTempo) ClickOptions(setup, { c -> model.changeClick(mark.copy(beatsPerBar = c.beatsPerBar, meter = c.meter, click = c.click, accents = c.accents, dropout = c.dropout, polyBeats = c.polyBeats)) }, mark.noteVal ?: NoteVal.quarter, { model.change(mark.copy(noteVal = it)) },
                            model.flash, { model.change(mark.copy(subdivisionPulse = it)) }, model.clicks, bare = true) { model.change(mark.copy(subdivisionClicks = it)) }
                        if (!low) start(Modifier.weight(1f).padding(start = 4.dp))
                    }
                }
            }
            // Fragments and outcome share one place: counting while playing, rating after.
            val results = @Composable { modifier: Modifier ->
                Column(modifier.fillMaxWidth()) {
                    Halves(model.onOutcome, { model.onOutcome = it }) { rating ->
                        Txt(t(if (rating) "practice.outcome" else "reps.title"), LocalTextStyle.current)
                        val count = if (rating) mark.confidence else mark.repetitions?.takeIf { it.isNotEmpty() }?.sumOf { r -> r.count }
                        if (count != null) { Txt("· $count", LocalTextStyle.current); if (rating) Ic(Icons.Star, 12.dp, LocalContentColor.current, true) }
                    }
                    key(mark.key) {
                        if (!model.onOutcome) RepetitionsEditor(mark.repetitions.orEmpty(), model.methods, mark.noteVal ?: mark.targetNoteVal, RepsMode.practice, model::changeRepetitions)
                        else Column(verticalArrangement = Arrangement.spacedBy(if (roomy) 16.dp else 8.dp)) {
                            AssistedChoice(mark, compact = true, onChange = model::change)
                            RatingFields(mark, model::change, model.recall.of(mark), compact = true)
                            if (draft.value.clips.isNotEmpty()) Column(Modifier.ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) { Heading(t("audio.title"), T.sm.medium); ClipDrafts(draft, sections.map { it.id to it.label }) }
                        }
                    }
                }
            }
            if (big || low) Row(horizontalArrangement = Arrangement.spacedBy(if (big) 32.dp else 16.dp)) { player(Modifier.weight(1f)); results(Modifier.weight(1f)) } else { player(Modifier); results(Modifier.padding(top = 10.dp)) }
            if (low) ActionBar { FinishButton(recorder.on, finish) }
        }
        // On a short landscape screen the bar would cover the metronome: there it ends the page instead.
        if (!low) ActionBar(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = if (roomy) 16.dp else 8.dp).widthIn(max = 760.dp)) { FinishButton(recorder.on, finish) }

        PedalKeys(model::pedalStep, model::pedalToggle)
        if (runs) RecentRuns(mark, task.itemId, name) { runs = false }
        if (asking && item != null) QuestionsSheet(item.id, item.title, mark.segmentId) { asking = false }
        if (tuning) TunerSheet { tuning = false }
        if (writing) NoteSheet(model, { writing = false }) { writing = false; reading = true }
        if (reading) Sheet(t("practice.notesHistory"), { reading = false }, scrolls = false) { NotesHistory(model.noted) }
    } }
}
@Composable
private fun RowScope.FinishButton(recording: Boolean, onFinish: () -> Unit) = Btn(t("practice.finishLog"), null, if (wide) Modifier else Modifier.weight(1f), enabled = !recording, onClick = onFinish)

/** The only part redrawn as time passes: it counts up, or down to the end of a timed block or break. */
@Composable
private fun ClockChip(model: PracticeModel) {
    val blocks = model.blocks; var now by remember { mutableStateOf(model.time()) }; LaunchedEffect(Unit) { while (true) { now = model.time(); delay(250) } }
    val left = now.left; val time = if (left == null) formatClock(now.practiced) else if (now.isBreak) "${t("practice.break")} ${formatClock(left)}" else "−${formatClock(left)}"
    // A pill, filled while the clock is paused.
    val paused = blocks.paused; val ink = if (paused) C.background else C.mutedForeground
    Btn(model::toggleClock, look = Look.ghost, size = Size.icon, label = t(if (paused) "practice.resumeClock" else "practice.pauseClock", "time" to time)) {
        Row(Modifier.heightIn(min = 36.dp).background(if (paused) C.info else Color.Transparent, R4.full).border(1.dp, if (paused) C.info else C.border, R4.full).padding(horizontal = 12.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Ic(if (paused) Icons.Play else Icons.Pause, color = ink); Txt(time, T.sm.num.copy(color = ink)) }
    }
}
@Composable
private fun PracticeMenu(model: PracticeModel, onLeave: () -> Unit, onTuner: (() -> Unit)?, onNotes: (() -> Unit)?) = MenuButton(t("common.more")) { close ->
    val blocks = model.blocks; val words = T.of(14, 20, Fonts.control)
    MenuItem(t("draft.leave"), Icons.Bookmark) { close(); onLeave() }
    MenuRule()
    if (onTuner != null) MenuItem(t("tuner.title"), Icons.AudioLines) { close(); onTuner() }
    if (onNotes != null) MenuItem(t("practice.notesHistory"), Icons.NotebookText) { close(); onNotes() }
    if (onTuner != null || onNotes != null) MenuRule()
    MenuRow({ model.toggleSkipTempo(); close() }, chosen = model.skipTempo, tick = true, role = Role.Checkbox) { Txt(t("practice.skipTempo"), words) }
    if (blocks.on) {
        MenuRule(); MenuLabel(t("practice.rounds"))
        (1..4).forEach { n -> MenuRow({ blocks.rounds = n; close() }, chosen = blocks.rounds == n, tick = true, role = Role.RadioButton) { Txt("$n", words.num) } }
        MenuLabel(t("practice.breaks"))
        listOf(0, 1, 2, 5).forEach { n -> MenuRow({ blocks.breakMinutes = n; close() }, chosen = blocks.breakMinutes == n, tick = true, role = Role.RadioButton) { Txt(if (n == 0) t("practice.noBreak") else t("practice.breakMinutes", "count" to n), words) } }
    }
    if (model.marks.size > 1) {
        MenuRule(); MenuLabel(t("tasks.subtaskOrder"))
        SubtaskOrder.entries.forEach { o -> MenuRow({ model.arrangeBy(o); close() }, chosen = model.order == o, tick = true, role = Role.RadioButton) { Txt(t(o.words), words) } }
    }
}

/** A bar for each section, the rated ones green and the one in hand inked, over its name between the arrows that turn to the one before and after. */
@Composable
private fun SectionPager(marks: List<SegmentMark>, at: Int, sections: List<Segment>, onGo: (Int) -> Unit, beside: @Composable () -> Unit) = Column(Modifier.fillMaxWidth()) {
    val many = marks.size > 1; val mark = marks[at]
    if (many) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).label(t("practice.segmentsLabel")), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) {
        marks.forEachIndexed { i, m ->
            Box(Modifier.weight(1f).height(24.dp).press(entryLabel(m, sections).orEmpty(), role = Role.Tab) { onGo(i) }.semantics { selected = i == at }, Alignment.Center) {
                Box(Modifier.fillMaxWidth().height(6.dp).background(if (i == at) C.primary else if (m.confidence != null) C.success else C.secondary, R4.full))
            }
        }
        Txt("${at + 1}/${marks.size}", T.xs.num.muted, Modifier.padding(start = 4.dp))
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        if (many) IconBtn(Icons.ChevronLeft, t("practice.prevSection"), enabled = at > 0) { onGo(at - 1) }
        Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Txt(entryLabel(mark, sections).orEmpty(), T.sm.semibold.primary.center.struck(mark.confidence != null), Modifier.weight(1f, false), lines = 2)
            beside()
        }
        if (many) IconBtn(Icons.ChevronRight, t("practice.nextSection"), enabled = at < marks.lastIndex) { onGo(at + 1) }
    }
}
/** Repetitions and outcome: two halves of one capsule, the one shown filled. */
@Composable
private fun Halves(rating: Boolean, onChange: (Boolean) -> Unit, words: @Composable (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(bottom = 4.dp).border(1.dp, C.border, R4.full).padding(3.dp)) {
    listOf(false, true).forEach { half ->
        val on = half == rating; val ink = if (on) C.onPrimary else C.mutedForeground
        Row(Modifier.weight(1f).heightIn(min = 40.dp).clip(R4.full).background(if (on) C.primary else Color.Transparent).selectable(on, role = Role.Tab) { onChange(half) }.padding(horizontal = 8.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            CompositionLocalProvider(LocalContentColor provides ink, LocalTextStyle provides T.of(14, 17.5, Fonts.control).medium.copy(color = ink)) { words(half) }
        }
    }
}
@Composable
private fun TempoRow(bpm: Int, note: NoteVal, count: Int, hinted: Boolean, onChange: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    val touch = rememberTouch()
    val steps = @Composable { by: List<Int> -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { by.forEach { d ->
        Btn({ touch(HapticFeedbackType.VirtualKey); onChange(clampBpm(bpm + d)) }, Modifier.width(44.dp).semantics { stateDescription = "$bpm" }, Look.outline, Size.icon, label = t(if (d < 0) "practice.bpmDecrease" else "practice.bpmIncrease", "step" to abs(d))) { Txt(if (d > 0) "+$d" else "$d", T.xs.num) }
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
    Modifier.then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier).heightIn(min = 28.dp).clip(R4.full).background(if (good) C.successSubtle else C.background).border(1.dp, if (good) Color.Transparent else C.border, R4.full).then(if (onClick != null) Modifier.press(full, onClick = onClick) else Modifier.clearAndSetSemantics { contentDescription = full }).padding(horizontal = 10.dp),
    Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
) { val ink = if (good) C.success else C.foreground; Ic(icon, 14.dp, ink, good); Txt(text, T.xs.medium.copy(color = ink)) }
@Composable
private fun TempoOffer(offer: TempoSuggestion, words: String, onApply: () -> Unit) {
    Row(Modifier.fillMaxWidth().soft().clip(R4.lg).background(C.foreground).press(words, onClick = onApply).heightIn(min = 44.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Ic(if (offer.increase) Icons.ArrowUp else Icons.ArrowDown, color = C.background); Txt(words, T.base.semibold.copy(color = C.background), Modifier.weight(1f))
        Txt(t("practice.applySuggestion"), T.xs.semibold, Modifier.background(C.background, R4.md).padding(10.dp, 4.dp))
    }
}

/** The last three sessions that studied a subtask, a card each. */
@Composable
private fun RecentRuns(entry: EntryRef, itemId: Int?, name: String?, onClose: () -> Unit) = Sheet(listOfNotNull(t("methods.lastRuns"), name).joinToString(" · "), onClose, footer = { Btn(t("common.close"), null, Modifier.fillMaxWidth(), onClick = onClose) }) {
    val nav = LocalNav.current; val models = LocalPractice.current; val runs by remember(itemId, entry.key) { models.recentRuns(itemId, entry) }
    if (runs.isEmpty()) Txt(t("methods.lastRunsEmpty"), T.sm.muted)
    runs.forEach { (session, marks) ->
        Column(Modifier.fillMaxWidth().paperCard().padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
            Txt(formatDate(session.date, i18n.lang, DateStyle.weekdayShort), T.sm.num.medium, Modifier.press(role = null) { nav.go(Screen.OneSession(session.id)) })
            marks.forEach { m -> Column(Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp)) { MarkResult(m, { if (m.key != entry.key) snapshotLabel(m, session.snapshot?.segments)?.let { Txt(it, T.xs.medium) } }) } }
        }
    }
}
/** Opens the note on what is being played; a dot tells that there is one. */
@Composable
private fun NoteButton(note: String, onClick: () -> Unit) = Box {
    IconBtn(Icons.Pencil, listOf(t("log.noteShort"), note).filter { it.isNotBlank() }.joinToString(": "), tint = C.foreground, glyph = 20.dp, onClick = onClick)
    if (note.isNotBlank()) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(10.dp).background(C.primary, R4.full))
}
/** A note on the section in hand, or on the session when the whole is played, under the last one written; kept as it is typed, while the practice goes on. */
@Composable
private fun NoteSheet(model: PracticeModel, onClose: () -> Unit, onAll: () -> Unit) {
    val about = if (model.mark.segmentId != null) t("log.noteShort") else t("session.notes")
    Sheet(listOfNotNull(about, model.name.takeIf { model.mark.segmentId != null }).joinToString(" · "), onClose, footer = {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) { if (model.noted.isNotEmpty()) Btn(t("practice.allNotes"), look = Look.ghost, onClick = onAll); Btn(t("schedule.done"), onClick = onClose) }
    }) {
        model.lastNote?.let { (day, words) -> Txt("${formatDate(day, i18n.lang, DateStyle.dayMonth)}: $words", T.sm.muted, lines = 3) }
        Input(model.note, model::writeNote, about, placeholder = t("session.notesPlaceholder"), multiline = true, max = if (model.mark.segmentId != null) 2000 else SESSION_NOTES, autoFocus = true)
    }
}
/** The notes of past sessions and of their sections, newest first. */
@Composable
private fun NotesHistory(sessions: List<Session>) = LazyColumn(contentPadding = drawerEnd()) {
    rows(sessions, "notes", { it.id }) { s ->
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
            Txt(formatDate(s.date, i18n.lang, DateStyle.weekdayShort), T.sm.num.medium); s.notes?.let { Txt(it, T.sm) }
            s.marks.filter { !it.notes.isNullOrEmpty() }.forEach { m -> Txt(listOfNotNull(snapshotLabel(m, s.snapshot?.segments), m.notes).joinToString(": "), T.xs.muted) }
        }
    }
}
