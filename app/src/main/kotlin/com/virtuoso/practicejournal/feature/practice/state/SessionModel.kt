package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.carryMarksToPlan
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.fasterThanPlan
import com.virtuoso.practicejournal.core.domain.followUpTasks
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.loggedSections
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.named
import com.virtuoso.practicejournal.core.domain.notStudiedIds
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.state.finish
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.practice.domain.editedSessionErrors
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** One logged session, with the context of its day, and its editor. */
@Stable
class SessionModel(
    private val id: Int, private val log: SessionLog, private val sessions: SessionRepository, private val tasks: TaskRepository, private val routines: RoutineRepository, private val drafts: Drafts, private val library: LibraryRepository, private val subjects: SubjectRepository,
    private val clips: ClipStore, profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    val session by live { sessions[id] }
    /** Its task, while there is one. */
    val task by live { tasks[session?.taskId]?.takeIf { it.active } }
    val item by live { library[session?.itemId] }
    val options by live { markOptions(subjects[session?.subjectId], item, subjects, t.current) }
    /** Id and name of every section planned or studied, as they were. */
    val sections by live { session?.let { s -> loggedSections(s) { it.named(t.current) } }.orEmpty() }

    /** What a clip on no section is of, when the task joined several materials and one was studied whole. */
    val whole by live { log.wholeOf(session?.taskId)?.title }
    val recordings by live { sessions.recordings(id) }
    /** The recordings of the other sessions on the piece. */
    val others by live { session?.itemId?.let { library.recordingsOf(it) }.orEmpty().filter { it.sessionId != id } }
    fun record(clip: AudioDraft) { if (!feedback.attempt { log.addRecording(clip, session!!) }) clips.discard(listOf(clip.uid)) }
    fun rename(recording: Recording, title: String) { if (title.trim() != recording.title.orEmpty()) feedback.attempt { sessions.renameRecording(recording.id, title.trim().orNull()) } }
    fun remove(recording: Recording) = feedback.attempt { sessions.removeRecording(recording) }

    /** The session as it is being edited, null when it is not. */
    var edited by mutableStateOf<Session?>(null); private set
    val showsMemory by live { profiles.shows(Feature.memory) }
    private val recall = Recall(library, profiles, { session?.itemId }) { edited?.marks.orEmpty() }
    /** Whether a result was played from memory, null where it is not asked; what was never said is not made up. */
    fun fromMemory(mark: SegmentMark) = recall.of(mark)?.let { mark.fromMemory == true }
    /** A session of no task and no material is called as the musician says. */
    val named by live { session?.let { it.taskId == null && it.itemId == null && it.snapshot != null } == true }
    val errors by live { edited?.let { editedSessionErrors(it.date, it.notes.orEmpty(), it.marks, t.current) + listOfNotNull(t("errors.titleRequired").takeIf { _ -> named && it.snapshot?.taskTitle.isNullOrBlank() }) }.orEmpty() }
    fun edit() { edited = session }
    fun change(change: (Session) -> Session) { edited = edited?.let(change) }
    fun cancel() { edited = null }
    fun save() {
        val next = edited ?: return; val planned = if (next.taskId == null) emptyList() else sections.map { it.first }
        val saved = feedback.attempt(done = t("toast.sessionUpdated")) { log.updateSession(id) { it.copy(date = next.date, durationMs = next.durationMs, notes = next.notes?.trim()?.orNull(), nextFocus = next.nextFocus?.trim()?.orNull(), snapshot = next.snapshot?.let { s -> s.copy(taskTitle = s.taskTitle.trim()) }, marks = next.marks, notStudied = notStudiedIds(planned, next.marks)) } }
        if (saved) cancel()
    }
    fun delete() = feedback.attempt(done = t("toast.sessionDeleted")) { log.deleteSession(id) }

    /** Whether its task would be planned again. */
    val canFinish by live { task?.let(routines::canFinish) == true }
    fun finish() { task?.let { feedback.finish(it, routines, drafts, t) } }

    /** Only the newest session of a material may push its results into the next task: older ones would roll the targets back. */
    val canCarryOver by live { session?.let { sessions.isLatest(it) } == true }
    /** The next task on the same material, never one of today's. */
    val next by live { session?.let { s ->
        val done = Task(id = s.taskId ?: 0, date = s.date, subjectId = s.subjectId ?: -1, title = s.snapshot?.taskTitle.orEmpty(), itemId = s.itemId, collectionId = s.collectionId, createdAt = 0)
        followUpTasks(done, s.marks, tasks.from(shiftDay(calendar.today, 1))).firstOrNull()
    } }
}

/** The results of a session carried, where the musician picks them, into the next task on the same material; shown first, applied on request. */
@Stable
class CarryOver(private val session: Session, private val opened: Task, private val tasks: TaskRepository, private val tempo: TempoRepository, private val feedback: Feedback, private val t: Texts) {
    val task by live { tasks[opened.id] ?: opened }
    /** Under a tempo progression the targets are the engine's to move. */
    val managed by live { task.tempoOwner?.let { tempo.tempoData(it).rule?.enabled } == true }
    private val labels = session.snapshot?.segments.orEmpty().associate { it.id.toInt() to it.label }
    /** What is planned next to what was reached. */
    val rows by live { task.plan.mapNotNull { e -> session.marks.entryFor(e)?.let { e to it } } }
    fun nameOf(entry: SegmentEntry) = entry.members.joinToString(" + ") { labels[it] ?: "—" }
    private var picked by mutableStateOf(fasterThanPlan(opened.plan, session.marks).toSet())
    /** The sections whose tempo becomes the target. */
    val tempos by live { if (managed) emptySet() else picked }
    fun pick(entry: SegmentEntry, on: Boolean) { picked = if (on) picked + entry.segmentId else picked - entry.segmentId }
    /** Whether the aspects and techniques go along. */
    var extras by mutableStateOf(false)
    val canApply by live { tempos.isNotEmpty() || extras }
    fun apply() {
        val before = task
        val done = feedback.attempt { tasks.setPlan(before.id, carryMarksToPlan(before.plan, session.marks, tempos, extras), if (before.studyRoutineId != null) true else before.customized) }
        if (done) feedback.toast(t("nextTask.applied"), action = t("common.undo")) { feedback.attempt { tasks.setPlan(before.id, before.plan, before.customized) } }
    }
}
