package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.audio.ClipPlayer
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.EntryRef
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.blankMarks
import com.virtuoso.practicejournal.core.domain.layerLabel
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.marksFromPlan
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.recentRuns
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.MetronomeDesk
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.data.FREE
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.practice.domain.SessionDraft
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** Practising a task, logging a session and going back to one, for whatever shows them. */
@Stable
class PracticeModels(
    private val log: SessionLog, private val drafts: Drafts, private val clips: ClipStore, private val sessions: SessionRepository, private val tasks: TaskRepository, private val routines: RoutineRepository, private val tempo: TempoRepository,
    private val library: LibraryRepository, private val subjects: SubjectRepository, private val questions: QuestionRepository, private val profiles: ProfileRepository, private val desk: MetronomeDesk, private val clock: Clock, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    val player = ClipPlayer(clips::file)
    fun recorder(record: Record, ask: () -> Unit, onClip: (AudioDraft) -> Unit) = Recorder(clips, feedback, t, record, ask, onClip)

    private fun draftOf(task: Task) = Draft(task.draftScope, drafts, clips) { SessionDraft(blankMarks(task.plan)) }
    /** The session under way on the task, or a new one: practice mode and the widget each hold a model of the same. */
    fun practice(task: Task) =
        PracticeModel(task, desk, draftOf(task).also { settle(task, it) }, tasks, routines, sessions, library, subjects, tempo, profiles, clock, calendar, feedback, t)
    /** A clock left running by an app that was ended is not practice; the one of the widget, which runs without the app, is. */
    private fun settle(task: Task, draft: Draft, stop: Boolean = false) { if (draft.value.since != null && (stop || drafts.inWidget != task.id)) draft.update { if (drafts.inWidget == task.id) it.clocked(clock.now(), false) else it.copy(since = null) } }
    /** The last sessions that studied a subtask. One merged since shows the results of its sections, a section later studied in a group those of the group. */
    fun recentRuns(itemId: Int?, entry: EntryRef) = live { recentRuns(sessions.studying(itemId, entry.members), entry) }

    private val made = mutableSetOf<Int>()
    /** To practice a material at once; `practicing`: see [StudyModel]. */
    fun study(practicing: MutableState<Int?>) = StudyModel(practicing, made, drafts, ::draftOf, sessions, tasks, routines, library, subjects, questions, clock, calendar, feedback, t)
    /** The task to go back to practicing, on the page its log was opened from. */
    var resuming by mutableStateOf<Int?>(null)

    /** Null when there is no such task. The log is written after playing: its page stops the clock and the metronome of the task. */
    fun logTask(id: Int, stop: Boolean = true) = tasks[id]?.takeIf { it.active }?.let { task ->
        val draft = Draft(task.draftScope, drafts, clips) { SessionDraft(drafts.oldMarks(id) ?: marksFromPlan(task.plan)) }
        if (stop) { settle(task, draft, stop = true); desk.silence(draft.scope) }
        TaskLogForm(task, draft, drafts, log, tasks, routines, sessions, library, subjects, questions, profiles, calendar, feedback, t)
    }
    /** A session of no task. */
    fun logFree() = FreeLogForm(Draft(FREE, drafts, clips) { SessionDraft(marksFromPlan(emptyList()), title = "", date = calendar.today) }, log, sessions, library, subjects, profiles, calendar, feedback, t)

    fun session(id: Int) = SessionModel(id, log, sessions, tasks, routines, drafts, library, subjects, clips, profiles, calendar, feedback, t)
    /** `next`: the task to carry the results of `session` into. */
    fun carryOver(session: Session, next: Task) = CarryOver(session, next, tasks, tempo, feedback, t)
}

/** What a session can say of what it studied, id or key and name: the aspects of its subject (in view from the start when `aspectsOpen`), techniques and study methods, and whether a tempo makes sense. */
data class MarkOptions(val layers: List<Pair<String, String>>, val techniques: List<Pair<Int, String>>, val methods: List<String>, val aspectsOpen: Boolean, val tempo: Boolean)
internal fun markOptions(subject: Subject?, item: LibraryItem?, subjects: SubjectRepository, t: I18n) = MarkOptions(
    layersOf(subject).map { it to layerLabel(subject, it, t) }, subject?.let { subjects.techniquesOf(it.id) }.orEmpty().map { it.id to it.name }, subject?.practiceModifiers.orEmpty(),
    subject?.type?.aspects.orEmpty().isNotEmpty(), item?.kind?.tempo ?: subject?.type?.tempo ?: true,
)
