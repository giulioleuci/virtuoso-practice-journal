package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.BlockPhase
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.ClickSettings
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.DEFAULT_BPM
import com.virtuoso.practicejournal.core.domain.Meter
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.MetronomeConfig
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.PracticeRepetition
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.arrangeMarks
import com.virtuoso.practicejournal.core.domain.barBeats
import com.virtuoso.practicejournal.core.domain.clampBpm
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.lastMarkFor
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.nextPhase
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.startingMark
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.withHintedMethods
import com.virtuoso.practicejournal.core.domain.withRepetitionMethods
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.MetronomeDesk
import com.virtuoso.practicejournal.core.state.Player
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.planning.domain.TempoSuggestion
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.tempoOffer
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Timed blocks: sections run one after another for their planned `minutes`. Rounds, breaks and the cue at the end belong to this practice alone; a pause freezes the block. */
@Stable
class PracticeBlocks(private val clock: Clock, private val metronome: Metronome, private val minutes: () -> List<Int?>, private val beatsPerBar: () -> Int, private val onSection: (Int) -> Unit, private val onDone: () -> Unit) {
    var rounds by mutableIntStateOf(1)
    var breakMinutes by mutableIntStateOf(0)
    var paused by mutableStateOf(false); private set
    var phase by mutableStateOf<BlockPhase?>(BlockPhase(false, 0, 0)); private set
    var endAt by mutableStateOf<Long?>(null); private set
    private var frozen by mutableStateOf<Long?>(null)
    /** The next section waits for the downbeat, so that the click is never cut within a bar. */
    private var waiting by mutableStateOf<BlockPhase?>(null)
    val on get() = minutes().any { it != null && it > 0 }
    /** Milliseconds to the end of the phase, null when it has none. */
    fun left() = frozen ?: endAt?.let { maxOf(0, it - clock.now()) }

    fun begin(p: BlockPhase) {
        phase = p; waiting = null
        val length = (if (p.isBreak) breakMinutes else minutes().getOrNull(p.index))?.takeIf { it > 0 }?.let { it * 60000L }
        endAt = length?.takeIf { !paused }?.let { clock.now() + it }; frozen = length?.takeIf { paused }
    }
    private fun advance(p: BlockPhase) { onSection(p.index); begin(p) }
    /** Ends the phase whose time is over. */
    fun tick() {
        if (clock.now() < (endAt ?: return)) return
        metronome.cue(); endAt = null
        val next = phase?.let { nextPhase(it, minutes().size, rounds, breakMinutes) }
        if (next == null) { phase = null; onDone() }
        else if (next.isBreak) { metronome.stop(); begin(next) }
        else if (metronome.on) waiting = next else advance(next)
    }
    /** Follows the metronome: `pulse` is the beat it plays. */
    fun follow(pulse: Int) { waiting?.let { if (!metronome.on || pulse > 0 && (pulse - 1) % beatsPerBar() == 0) advance(it) } }
    fun togglePause() {
        if (paused) { frozen?.let { endAt = clock.now() + it }; frozen = null } else endAt?.let { frozen = maxOf(0, it - clock.now()); endAt = null }
        paused = !paused
    }
    /** A section chosen by hand starts its own block, in the round being played. */
    fun jumpTo(index: Int) { if (on) begin(BlockPhase(false, index, phase?.round ?: 0)) }
}

/** What the clock of the practice shows: the time practiced, or what is `left` of a timed block or break. */
data class PracticeTime(val practiced: Long, val left: Long?, val isBreak: Boolean)

/** A task being practiced: the section in hand with its click, its repetitions and its outcome, all kept in the draft until the session is logged. */
@Stable
class PracticeModel(
    private val opened: Task, private val desk: MetronomeDesk, val draft: Draft, private val tasks: TaskRepository, private val routines: RoutineRepository, private val sessions: SessionRepository, private val library: LibraryRepository,
    private val subjects: SubjectRepository, private val tempo: TempoRepository, private val profiles: ProfileRepository, private val clock: Clock, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** Live: merging sections or going whole from here changes the subtasks at once. */
    val task by live { tasks[opened.id] ?: opened }
    val item by live { library[task.itemId] }
    val collection by live { library.collection(task.collectionId) }
    /** The study methods of the subject. */
    val methods by live { subjects[task.subjectId]?.practiceModifiers.orEmpty() }
    val sections by live { library.sections(task.plan.sectionIds()) }
    private val latest by live { sessions.lastMarks(task.id, task.itemId, task.plan.sectionIds(), calendar.today) }
    val lastFocus by live { sessions.last(task.id, task.itemId, calendar.today)?.nextFocus }
    /** The past sessions on the piece with something written about them, newest first. */
    val noted by live { task.itemId?.let { sessions.ofItem(it) }.orEmpty().filter { s -> !s.notes.isNullOrEmpty() || s.marks.any { !it.notes.isNullOrEmpty() } } }
    /** What a note taken now is about: the section in hand, or the session when the whole is played. */
    val note get() = if (mark.segmentId != null) mark.notes.orEmpty() else draft.value.notes
    fun writeNote(text: String) = if (mark.segmentId != null) change(mark.copy(notes = text.ifEmpty { null })) else draft.update { it.copy(notes = text) }
    /** The last one written on it, with its day. */
    val lastNote by live { noted.firstNotNullOfOrNull { s -> (if (mark.segmentId == null) s.notes else s.marks.find { m -> m.members.any { it in mark.members } && !m.notes.isNullOrEmpty() }?.notes).orNull()?.let { s.date to it } } }
    private val skips by live { tasks.skips(task.date)[task.id] }
    /** What earlier days of this series or routine left out of a subtask. */
    fun skipOf(mark: SegmentMark) = skips?.of(tasks.partsOf(task, mark))

    var order by mutableStateOf(task.scheduledOrder); private set
    private fun arrange(saved: List<SegmentMark>) = arrangeMarks(task.plan, saved, order, sections, t.lang.code, latest)
    val marks by live { arrange(draft.value.marks) }
    val recall = Recall(library, sessions, profiles, { task.itemId }) { marks }
    val at by live { maxOf(0, marks.indexOfFirst { it.key == draft.value.section }) }
    /** The section in hand. */
    val mark by live { marks[at] }
    val name by live { entryLabel(mark, sections) }
    val nextName by live { entryLabel(marks[(at + 1) % marks.size], sections).orEmpty() }
    /** The aspects and techniques to work on. */
    val focus by live { mark.layers + subjects.techniqueNames(mark.techniques) }
    val last by live { lastMarkFor(latest, mark) }
    /** Each section opens on its fragments when it has some, else on the tab that closes it. */
    var onOutcome by mutableStateOf(mark.repetitions.isNullOrEmpty())
    private fun show(index: Int) { draft.update { it.copy(section = marks.getOrNull(index)?.key) }; onOutcome = mark.repetitions.isNullOrEmpty() }

    val bpm get() = mark.bpm ?: DEFAULT_BPM
    val setup by live { mark.let { MetronomeConfig(barBeats(it.meter, it.beatsPerBar ?: 1), it.meter ?: Meter.simple, it.click ?: ClickLevel.all, it.accents, it.dropout, it.polyBeats) } }
    // Each section keeps its own choices for the subdivision; until it has one, those of the settings apply.
    val flash by live { mark.subdivisionPulse ?: profiles.profile?.metronomeSubdivisionPulse ?: false }
    val clicks by live { mark.subdivisionClicks ?: profiles.profile?.metronomeSubdivisionClicks ?: false }
    val sound by live { ClickSettings(bpm, setup.beatsPerBar, false, setup.click, setup.meter, clicks, setup.accents, setup.dropout, setup.polyBeats, profiles.profile?.metronomeCountIn ?: 1) }
    /** Read-through without the click: the ratings go on, the tempo is left out of the log. */
    val skipTempo by live { draft.value.skipTempo }

    private val place by live { resolveTempoContext(task.itemId, mark, sections) }
    private val progress by live { task.tempoOwner?.let { owner -> place?.let { tempo.tempoView(owner, it) } } }
    /** The next tempo of the progression, offered and never applied by itself. */
    val offer by live { tempoOffer(progress?.evaluation?.suggestion, mark.tempo) }
    /** The offer in words; the click of the progression tells a first step without it from the next ones. */
    val offerWords by live { offer?.let { o ->
        val level = o.click?.let { t("click.${it.key}") }; val from = progress?.state?.click
        if (level != null) t(if (from == null || from == ClickLevel.all) "practice.suggestRelease" else "practice.suggestClick", "level" to level) else t("practice.suggestBpm", "note" to o.tempo.noteVal.glyph, "bpm" to o.tempo.bpm)
    } }

    private val metronome get() = desk.metronome
    /** This practice, for whatever moves the metronome from outside its page. */
    val player = Player(draft.scope, { sound }, { mark.noteVal ?: NoteVal.quarter }, { name ?: task.title }, { change(mark.copy(bpm = it)) }, ::toggleMetronome, ::count)

    val blocks = PracticeBlocks(clock, desk.metronome, { marks.map { it.minutes } }, { setup.beatsPerBar }, ::show) { feedback.toast(t("practice.blocksDone")) }
    /** Read again and again by whoever shows it. */
    fun time() = PracticeTime(draft.value.practiced(clock.now()), blocks.left(), blocks.phase?.isBreak == true)
    /** Whether the time counts now. */
    val running get() = draft.value.since != null
    /** `on`: the practice is in view, and its time counts unless it is paused. */
    fun count(on: Boolean) { val runs = on && !blocks.paused; if (runs || running) draft.update { it.clocked(clock.now(), runs) } }
    /** Pauses the practice or resumes it, a timed block with it. */
    fun toggleClock() { val on = !running; if (blocks.paused == on) blocks.togglePause(); count(on) }
    /** The starting tempo of each section; one already set stays. */
    fun seed() = draft.update { d -> d.copy(marks = arrange(d.marks).map { startingMark(it, latest) }) }
    /** What goes on by itself as long as the practice is open. */
    suspend fun run() = coroutineScope {
        launch { while (true) { delay(15000); keepTime() } }
        launch { snapshotFlow { metronome.pulse to metronome.on }.collect { blocks.follow(it.first) } }
        if (blocks.on) blocks.begin(BlockPhase(false, at, 0))
        // Once per plan: again when the subtasks change.
        snapshotFlow { task.plan.map { it.key } }.collect { seed() }
    }
    private fun keepTime() = draft.update { it.clocked(clock.now(), running) }

    /** Changes the section in hand. */
    fun change(next: SegmentMark) = draft.update { it.copy(marks = marks.mapIndexed { i, m -> if (i == at) next else m }) }
    /** The same, for a change of the click. Without a click nothing sounds: a running metronome stops when its level goes silent. */
    fun changeClick(next: SegmentMark) { if (next.click == ClickLevel.none && mark.click != ClickLevel.none) metronome.stop(); change(next) }
    fun accept(offer: TempoSuggestion) = changeClick(mark.copy(bpm = offer.tempo.bpm, noteVal = offer.tempo.noteVal, click = offer.click ?: mark.click))
    fun toggleMetronome() { if (mark.bpm == null) change(mark.copy(bpm = bpm)); metronome.toggle() }
    fun toggleSkipTempo() { if (!skipTempo) metronome.stop(); draft.update { it.copy(skipTempo = !it.skipTempo) } }
    /** The passage counted or written last: the one the pedal counts. */
    private var passage: String? = null
    fun changeRepetitions(rows: List<PracticeRepetition>) {
        rows.find { it !in mark.repetitions.orEmpty() }?.let { passage = it.id }
        change(mark.copy(repetitions = rows.ifEmpty { null }, methods = withRepetitionMethods(mark.methods, rows, methods)))
    }
    /** One more repetition of that passage; with none to count, the tempo a step up. */
    fun pedalStep() {
        val rows = mark.repetitions.orEmpty(); val row = rows.find { it.id == passage } ?: rows.lastOrNull()
        if (row != null) changeRepetitions(rows.map { if (it.id == row.id) it.copy(count = it.count + 1) else it })
        else if (!skipTempo) change(mark.copy(bpm = clampBpm(bpm + 1)))
    }
    fun pedalToggle() { if (!skipTempo && setup.click != ClickLevel.none) toggleMetronome() }
    fun adopt(hints: List<MethodHint>) = draft.update { it.copy(marks = withHintedMethods(marks, hints)) }
    fun go(index: Int) { show(index); metronome.restart(); blocks.jumpTo(index) }
    /** The order becomes the one of the task, or of its routine; the section in hand stays. */
    fun arrangeBy(next: SubtaskOrder) {
        draft.update { it.copy(section = mark.key) }; order = next
        feedback.attempt { val routine = task.studyRoutineId; if (routine != null) routines.setRoutineOrder(routine, next) else tasks.setOrder(task.id, next) }
    }
    /** Keeps the time so far; false when the device would not store the draft. */
    fun leave(): Boolean { keepTime(); return !draft.failed }
    /** Ready to be logged. */
    fun finish() = draft.update { it.copy(marks = if (skipTempo) marks.map { m -> m.copy(bpm = null, noteVal = null) } else marks).clocked(clock.now(), false) }
}
