package com.virtuoso.practicejournal.feature.practice.data

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.feature.planning.domain.wholeItem
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SessionSnapshot
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.SnapshotSegment
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.newSession
import com.virtuoso.practicejournal.core.domain.notStudiedIds
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import kotlinx.serialization.json.add

/** What the musician typed and rated for one session. */
data class SessionInput(
    val date: String, val marks: List<SegmentMark>, val notes: String? = null, val durationMs: Long? = null, val nextFocus: String? = null,
    val clips: List<AudioDraft> = emptyList(), val question: String? = null, val questionSegmentId: Int? = null,
)

/** Writes the sessions, with all that follows from one: its task done or open again, its recordings, the question it raised. */
class SessionLog(
    private val db: Db, private val sessions: SessionRepository, private val tasks: TaskRepository, private val tempo: TempoRepository, private val library: LibraryRepository,
    private val subjects: SubjectRepository, private val questions: QuestionRepository, private val clips: ClipStore, private val clock: Clock,
) {
    /** Names of everything a session is about, kept with it so history survives renames and deletions. */
    private fun snapshot(target: SessionTarget, entries: List<Entry>): SessionSnapshot {
        val item = library[target.itemId]
        return SessionSnapshot(
            taskTitle = target.title, subjectName = subjects[target.subjectId]?.name ?: "—", itemTitle = item?.title, itemComposer = item?.composer,
            segments = library.sections(entries.sectionIds()).map { SnapshotSegment("${it.id}", it.label, it.barStart, it.barEnd) }.ifEmpty { null },
            collectionName = library.collection(target.collectionId)?.name, techniqueNames = subjects.techniques(entries.flatMap { it.techniques }).map { it.name },
        )
    }

    /** The material studied whole in a task on several: what is on no section there is about it. */
    fun wholeOf(taskId: Int?): LibraryItem? = tasks[taskId]?.let { task -> library[task.wholeItem(library.sections(task.plan.sectionIds()).map { it.itemId }.toSet())] }
    /** A result or a clip on no section names that material: nothing else would tell. */
    private fun placed(taskId: Int?, clips: List<AudioDraft>) = wholeOf(taskId)?.id.let { whole -> clips.map { if (it.segmentId == null) it.copy(itemId = whole) else it } }
    private fun named(taskId: Int?, marks: List<SegmentMark>): List<SegmentMark> {
        val whole = wholeOf(taskId)?.id ?: return marks
        return marks.map { if (it.segmentId == null) it.copy(itemId = whole) else it }
    }

    /** Saves what was studied. A target with a `taskId` is the task the session was opened from; without one the session is free. */
    fun logSession(target: SessionTarget, input: SessionInput): Int {
        problems { newSession(input.notes, input.marks, input.durationMs, input.nextFocus) }.firstOrNull()?.let { throw IllegalArgumentException("Invalid session: $it") }
        val at = clock.now()
        return db.transaction {
            tempo.checkReferences(input.marks)
            val id = sessions.add(Session(
                taskId = target.taskId, subjectId = target.subjectId, linkType = target.scope, itemId = target.itemId, collectionId = target.collectionId,
                date = input.date, notes = input.notes.filled(), durationMs = input.durationMs, nextFocus = input.nextFocus.filled(),
                // Labels of planned and studied sections alike.
                notStudied = if (target.taskId == null) null else notStudiedIds(target.plan.sectionIds(), input.marks), snapshot = snapshot(target, target.plan + input.marks), createdAt = at,
            ).withMarks(named(target.taskId, input.marks)), placed(target.taskId, input.clips))
            target.taskId?.let(tasks::syncDone)
            input.question.filled()?.let { questions.ask(target, id, it, input.questionSegmentId, at) }
            id
        }
    }
    /** All of them or none. */
    fun logSessions(all: List<Pair<SessionTarget, SessionInput>>) = db.transaction { all.forEach { (target, input) -> logSession(target, input) } }
    private fun String?.filled() = this?.trim()?.ifEmpty { null }

    fun addRecording(clip: AudioDraft, session: Session) = sessions.addRecording(placed(session.taskId, listOf(clip))[0], session)

    fun updateSession(id: Int, change: (Session) -> Session) = db.transaction {
        val before = sessions[id] ?: return@transaction
        val next = change(before)
        if (next.marks == before.marks) { sessions.save(next); return@transaction }
        requireValid(problems { marks(next.marks) })
        tempo.checkReferences(next.marks)
        sessions.save(next.withMarks(named(next.taskId, next.marks)))
        next.taskId?.let(tasks::syncDone)
    }

    /** Deletes sessions and their clips; the task's completion follows the sessions left. */
    private fun delete(ids: List<Int>, taskId: Int?) = clips.discard(db.transaction { sessions.delete(ids).also { taskId?.let(tasks::syncDone) } })
    fun deleteSession(id: Int) = delete(listOf(id), sessions[id]?.taskId)
    /** Reopens a task: all its sessions and their clips go. */
    fun reopenTask(taskId: Int) = delete(sessions.ofTask(taskId).map { it.id }, taskId)
}
