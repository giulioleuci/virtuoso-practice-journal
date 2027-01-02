package com.virtuoso.practicejournal.feature.practice.state

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.SESSION_NOTES
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.SummaryRow
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.TempoProgressionRef
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alignMarks
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.marksFromHistory
import com.virtuoso.practicejournal.core.domain.marksFromPlan
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.restartFrom
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.domain.sessionSummary
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.practice.domain.hasContent
import com.virtuoso.practicejournal.feature.practice.domain.newSessionErrors
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** A session just saved, with what changed since the last time. */
class Logged(val id: Int, val title: String, val summary: List<SummaryRow>)

/** What both ways of logging share: the draft that survives leaving and the one way to finish, saving. */
@Stable
abstract class LogForm(val draft: Draft, library: LibraryRepository, sessions: SessionRepository, private val profiles: ProfileRepository, protected val feedback: Feedback, protected val t: Texts) {
    abstract val item: LibraryItem?
    abstract val options: MarkOptions
    /** Id and name of what can be rated on its own; none for a whole. */
    abstract val sections: List<Pair<Int, String>>
    abstract val marks: List<SegmentMark>
    /** What a clip on no section is of, when the task joins several materials and one is studied whole. */
    open val whole: String? get() = null
    val recall = Recall(library, profiles, { item?.id }) { marks }
    /** The sections left blank beside others that were not: taken as not studied, once the musician confirms it. */
    val blank by live { marks.filter { !it.hasContent }.takeIf { it.size < marks.size }.orEmpty() }
    val blankNames get() = blank.map { m -> sections.find { it.first == m.segmentId }?.second ?: item?.title ?: "—" }
    /** Whether that confirmation is being asked. */
    var confirming by mutableStateOf(false)
    fun dropBlank() = rate(marks - blank)
    /** What still stands in the way of saving, ready to show. */
    abstract val errors: List<String>
    /** What a section switched on starts from. */
    abstract fun seed(sectionId: Int): SegmentMark
    protected abstract fun write(): Logged
    /** The draft has served its purpose. */
    protected open fun forget() = draft.clear()
    /** What a saved session sets in motion. `onPlan`: opens the plan it changed. */
    protected open fun afterwards(onPlan: () -> Unit) {}

    fun rate(next: List<SegmentMark>) = draft.update { it.copy(marks = next) }
    /** Fills in what was `told` in words, over what is there: what was not said stays as it is, to complete by hand. */
    fun fill(told: List<SegmentMark>, minutes: Int?, notes: String, next: String) {
        val now = marks; val filled = told.mapNotNull { m -> (now.find { it.segmentId == m.segmentId } ?: m.segmentId?.let(::seed))?.let { old ->
            old.copy(bpm = m.bpm ?: old.bpm, noteVal = if (m.bpm == null) old.noteVal else m.noteVal ?: old.noteVal ?: old.targetNoteVal ?: NoteVal.quarter, minutes = m.minutes ?: old.minutes, confidence = m.confidence ?: old.confidence, relaxation = m.relaxation ?: old.relaxation,
                fromMemory = m.fromMemory ?: old.fromMemory, methods = m.methods ?: old.methods, assisted = m.assisted ?: old.assisted)
        } }
        fun add(old: String?, new: String) = listOf(old.orEmpty(), new).filter { it.isNotBlank() }.joinToString("\n")
        draft.update { d -> d.copy(
            marks = now.map { old -> filled.find { it.segmentId == old.segmentId } ?: old } + filled.filter { f -> now.none { it.segmentId == f.segmentId } }, durationMs = minutes?.let { it * 60_000L } ?: d.durationMs,
            notes = add(d.notes, notes).take(SESSION_NOTES), nextFocus = add(d.nextFocus, next).ifEmpty { null },
        ) }
    }
    /** How often saving was tried with something missing. */
    var attempts by mutableIntStateOf(0); private set
    private var logged by mutableStateOf<Logged?>(null)
    val done get() = logged != null
    /** The session to sum up, once saved: null when there is nothing to say or the musician does not want it. */
    var summary by mutableStateOf<Logged?>(null); private set
    /** Answers whether all is finished: not when something is missing, nor when sections left blank are to be confirmed or there is a summary to read. `onOpen` opens the saved session, `onPlan` the plan it changed. */
    fun save(onOpen: (Int) -> Unit, onPlan: () -> Unit): Boolean {
        if (errors.isNotEmpty()) attempts += 1
        if (errors.isNotEmpty() || done) return false
        if (blank.isNotEmpty()) { confirming = true; return false }
        if (!feedback.attempt { logged = write() }) return false
        forget(); val saved = logged!!
        if (saved.summary.isNotEmpty() && profiles.profile?.hideSessionSummary != true) summary = saved
        else feedback.toast(saved.title, action = t("toast.openSession"), over = t("toast.sessionLogged")) { onOpen(saved.id) }
        afterwards(onPlan)
        return summary == null
    }
    fun closeSummary() { summary = null }
    fun discard() = feedback.attempt { draft.discardClips(); forget() }
    protected val asksTeachers get() = profiles.shows(Feature.lessons)
    /** One left in the draft by lessons switched off since is not asked, nor in the way. */
    protected val asks get() = draft.value.needHelp && asksTeachers
    protected val helpMissing get() = t("session.helpDescribe").takeIf { asks && draft.value.helpText.isBlank() }
    protected fun input(date: String, marks: List<SegmentMark>, canAsk: Boolean = true) = draft.value.let { d ->
        SessionInput(date, recall.answered(marks), d.notes, d.durationMs, d.nextFocus, d.clips, d.helpText.trim().takeIf { asks && canAsk }, d.helpSegmentId)
    }
}

/** The log of a planned task. */
@Stable
class TaskLogForm(
    private val opened: Task, draft: Draft, private val drafts: Drafts, private val log: SessionLog, private val tasks: TaskRepository, private val routines: RoutineRepository, private val sessions: SessionRepository,
    private val library: LibraryRepository, subjects: SubjectRepository, questions: QuestionRepository, profiles: ProfileRepository, calendar: Calendar, feedback: Feedback, t: Texts,
) : LogForm(draft, library, sessions, profiles, feedback, t) {
    val task by live { tasks[opened.id] ?: opened }
    override val item by live { library[task.itemId] }
    override val whole by live { log.wholeOf(task.id)?.title }
    override val options by live { markOptions(subjects[task.subjectId], item, subjects, t.current) }
    private val planned by live { library.sections(task.plan.sectionIds()) }
    private val history by live { sessions.lastMarks(task.id, task.itemId, task.plan.sectionIds(), task.date) }
    /** The session before, on the same material. */
    val last by live { sessions.last(task.id, task.itemId, calendar.today) }
    val answers by live { task.itemId?.takeIf { asksTeachers }?.let { id -> questions.of(id).count { !it.answer.isNullOrEmpty() } } ?: 0 }
    /** Every planned section keeps a row even when the library's was deleted. */
    override val sections by live { orderSubtasks(task.plan, task.scheduledOrder, planned, t.lang.code, history).mapNotNull { e -> e.segmentId?.let { it to (entryLabel(e, planned) ?: "—") } } }
    /** A draft saved before sections were merged or the piece went whole follows the plan as it is now. */
    override val marks by live { alignMarks(task.plan, draft.value.marks) }
    override val errors by live { newSessionErrors(draft.value.notes, marks - blank, t.current) + listOfNotNull(helpMissing) }
    override fun seed(sectionId: Int) = marksFromHistory(task.plan, history.associateBy { it.key }).find { it.segmentId == sectionId } ?: SegmentMark(sectionId)
    fun restartFrom(session: Session) = rate(restartFrom(marks, session.marks))
    /** A tempo progression that starts sets the target of its section. */
    fun follow(progression: TempoProgression, reference: TempoProgressionRef) = rate(marks.map { m ->
        if (resolveTempoContext(task.itemId, m, planned)?.contextKey == progression.contextKey) m.copy(targetBpm = progression.tempo.bpm, targetNoteVal = progression.tempo.noteVal, progression = reference) else m
    })
    override fun write(): Logged {
        val summary = sessionSummary(marks, history, task.itemId?.let { library.sessionsOf(it) }.orEmpty()) { entryLabel(it, planned) ?: task.title }
        return Logged(log.logSession(task.target, input(task.date, marks)), task.title, summary)
    }
    override fun forget() { super.forget(); drafts.dropOldMarks(task.id) }
    /** Saves with no page open to say how it went: from the widget. */
    fun saveQuietly(): Boolean = errors.isEmpty() && feedback.attempt { write() }.also { if (it) {
        forget(); try { task.studyRoutineId?.let { routines.adaptRoutine(it, task.date) } } catch (e: Exception) { Log.w("Virtuoso", e) }
    } }
    /** Adaptive routines plan again after a log; that has an outcome of its own, so a planning that fails never touches the saved session. */
    override fun afterwards(onPlan: () -> Unit) {
        val again = try { routines.adaptRoutine(task.studyRoutineId ?: return, task.date) } catch (e: Exception) {
            Log.w("Virtuoso", e); return feedback.toast(t("routine.regenerateFailed"), action = t("common.retry")) { afterwards(onPlan) }
        }
        if (again) feedback.toast("${t("routine.regenerated")}\n${t("routine.regeneratedKept")}", action = t("routine.openPlan"), onAction = onPlan)
    }
}

/** The log of something practiced without a task. */
@Stable
class FreeLogForm(
    draft: Draft, private val log: SessionLog, private val sessions: SessionRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository,
    profiles: ProfileRepository, private val calendar: Calendar, feedback: Feedback, t: Texts,
) : LogForm(draft, library, sessions, profiles, feedback, t) {
    val subjects by live { subjectRepository.active() }
    val subject by live { subjects.find { it.id == draft.value.subjectId } ?: subjects.firstOrNull() }
    val pieces by live { subject?.let { library.ofSubject(it.id) }.orEmpty().sortedBy { it.title.lowercase() } }
    override val item by live { pieces.find { it.id == draft.value.itemId } }
    override val options by live { markOptions(subject, item, subjectRepository, t.current) }
    private val studied by live { item?.let { library.sectionsOf(it.id) }.orEmpty() }
    override val sections by live { studied.map { it.id to it.label } }
    override val marks get() = draft.value.marks
    val date by live { draft.value.date ?: calendar.today }
    /** The first day a session can still be logged for. */
    val earliest by live { shiftDay(calendar.today, -(profiles.profile?.lateRecoveryDays ?: 3)) }
    private val history by live { sessions.lastMarks(null, item?.id, studied.map { it.id }, calendar.today) }
    override val errors by live {
        newSessionErrors(draft.value.notes, marks - blank, t.current) + listOfNotNull(
            t("errors.pickSubject").takeIf { subject == null }, t("session.dateRequired").takeIf { date.isEmpty() }, helpMissing, t("logPage.helpNoItem").takeIf { asks && item == null },
        )
    }
    fun pickSubject(id: Int?) = pick(id, null)
    fun pickPiece(id: Int?) = pick(draft.value.subjectId, pieces.find { it.id == id })
    private fun pick(subjectId: Int?, piece: LibraryItem?) = draft.update {
        it.copy(subjectId = subjectId, itemId = piece?.id, helpSegmentId = null, marks = if (piece != null && library.sectionsOf(piece.id).isNotEmpty()) emptyList() else marksFromPlan(syncPlan(emptyList(), emptyList(), piece)))
    }
    override fun seed(sectionId: Int) = marksFromHistory(syncPlan(emptyList(), studied.filter { it.id == sectionId }, item), history.associateBy { it.key })[0]
    override fun write(): Logged {
        val piece = item; val title = piece?.title ?: draft.value.title.orEmpty().trim().ifEmpty { t("logPage.free") }
        val summary = sessionSummary(marks, history, piece?.let { library.sessionsOf(it.id) }.orEmpty()) { entryLabel(it, studied) ?: title }
        val target = SessionTarget(subjectId = subject!!.id, linkType = if (piece != null) TaskLinkType.item else TaskLinkType.free, itemId = piece?.id, title = title)
        return Logged(log.logSession(target, input(date, marks, canAsk = piece != null)), title, summary)
    }
}
