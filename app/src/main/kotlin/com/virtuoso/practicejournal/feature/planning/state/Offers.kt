package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.mergeCandidate
import com.virtuoso.practicejournal.core.domain.mergeKey
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.wholePieceReady
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.planning.domain.TempoAccepted
import com.virtuoso.practicejournal.feature.planning.domain.TempoChangeRequest
import com.virtuoso.practicejournal.feature.planning.domain.TempoPreview
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository

/** An offer to study together what has been learnt apart, to the `least` confidence: a `run` of neighbouring sections by their `labels`, or the whole piece when there is no run. */
data class TogetherOffer(val least: Int, val run: List<SegmentEntry>?, val labels: List<String>)

/** What to offer on a task about a piece, following the plan it changes. */
@Stable
class OffersModel(taskId: Int, private val tasks: TaskRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val sessions: SessionRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    val task by live { tasks[taskId] }
    private val item by live { library[task?.itemId]?.takeIf { it.kind.tempo } }
    /** The methods added the last time. */
    val methods by live { if (item == null) null else task?.let { tasks.methodHints(it.date)[it.id] } }

    /**
     * Once every section of the piece holds its target tempo at the confidence threshold, the whole piece from this task on. Else, once two or more subtasks next to each other in the
     * score do, the longest such run as one (a routine: in its pool, from the next day on). An offer turned down is remembered on the piece.
     */
    val together by live { task?.takeIf { !it.done }?.let { task -> item?.let { offer(task, it) } } }
    private fun offer(task: Task, item: LibraryItem): TogetherOffer? {
        val routine = task.studyRoutineId?.let { routines.active(it) ?: return null }
        val sections = library.sectionsOf(item.id); val latest = sessions.lastMarks(null, item.id, sections.map { it.id }, "9999-12-31")
        val least = task.plan.firstNotNullOfOrNull { it.progression }?.minConfidence ?: 4
        if (item.wholeHintDismissed != true && wholePieceReady(sections, item.goal, latest, least)) return TogetherOffer(least, null, emptyList()).takeIf { task.plan.sectionIds().isNotEmpty() }
        // A routine draws each section on its own: its pairs come from the pool groups holding this task's subtasks.
        val plans = if (routine == null) listOf(task.plan) else task.plan.map { "segment:${it.key}" }.toSet().let { mine ->
            routine.groups.filter { g -> g.pool.any { it.poolKey in mine } }.map { g -> g.pool.filter { it.type == PoolType.segment }.map { SegmentEntry(it.id, it.with, methods = it.methods) } }
        }
        val run = plans.firstNotNullOfOrNull { mergeCandidate(it, sections, latest, least, item.mergeHintsDismissed.orEmpty()) } ?: return null
        return TogetherOffer(least, run, run.map { entryLabel(it, sections).orEmpty() })
    }

    /** Answers with the plan of the task when the offer changed it; a routine changes from the next day on. */
    fun accept(offer: TogetherOffer): List<SegmentEntry>? {
        val task = task ?: return null; val run = offer.run; var plan: List<SegmentEntry>? = null; val names = "names" to t.current.list(offer.labels)
        if (run == null) feedback.attempt(done = t("wholeHint.applied")) { plan = tasks.studyWhole(task.id) }
        else if (task.studyRoutineId == null) feedback.attempt(done = t("mergeHint.applied", names)) { plan = tasks.mergeSubtasks(task.id, run.map { it.key }) }
        else feedback.attempt(done = t("mergeHint.appliedNext", names)) { routines.mergeRoutineSections(task.studyRoutineId, run.map { StudyPoolEntry(PoolType.segment, it.segmentId!!, it.with, methods = it.methods) }, shiftDay(maxOf(calendar.today, task.date), 1)) }
        return plan
    }
    fun dismiss(offer: TogetherOffer) = feedback.attempt { val id = item!!.id; if (offer.run == null) library.dismissWholeHint(id) else library.dismissMergeHint(id, mergeKey(offer.run)) }
}

/** Where the tempo progression of one section stands, and its next step to review and accept. */
@Stable
class TempoStepModel(private val owner: TempoOwner, private val context: TempoContext, private val sourceTaskId: Int?, private val tempo: TempoRepository, private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    val view by live { tempo.tempoView(owner, context) }
    val title by live { library[context.itemId]?.title }
    /** Null for a piece studied as a whole. */
    val section by live { if (context.segmentId == null) null else entryLabel(context, library.sections(context.members)) ?: "—" }

    private var typed by mutableStateOf<Pair<Int?, NoteVal?>?>(null)
    private val start by live { typed ?: view.initial?.mark?.let { it.bpm to it.noteVal } ?: (null to NoteVal.quarter) }
    /** The tempo to start from, until the progression has one. */
    val bpm get() = start.first
    val note get() = start.second
    fun type(bpm: Int?, note: NoteVal?) { typed = bpm to note; preview = null }

    /** The change being reviewed. */
    var preview by mutableStateOf<TempoPreview?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    private val offered get() = view.evaluation?.suggestion != null && !view.released
    val canReview by live { view.evaluation?.suggestion != null || view.state == null && bpm.let { it != null && it in BPM_MIN..BPM_MAX } }
    fun review(): Boolean {
        message = null; val chosen = bpm?.takeIf { it in BPM_MIN..BPM_MAX }?.let { bpm -> note?.let { Tempo(bpm, it) } }
        return feedback.attempt(t("tempo.error")) { preview = tempo.previewTempo(TempoChangeRequest(owner, context, chosen.takeIf { view.state == null && !offered }, sourceTaskId)); if (preview == null) message = t("tempo.insufficient") }
    }
    /** Applies the change under review: null when it was not, because the journal had moved on (then there is a new one to review) or for an error. */
    fun accept(): TempoAccepted.Applied? {
        val shown = preview ?: return null; var applied: TempoAccepted.Applied? = null
        feedback.attempt(t("tempo.error")) { when (val result = tempo.acceptTempo(shown)) {
            is TempoAccepted.Stale -> { preview = result.preview; message = t("tempo.stale") }
            is TempoAccepted.Applied -> { applied = result; preview = null; message = t("tempo.applied") }
        } }
        return applied
    }
}
