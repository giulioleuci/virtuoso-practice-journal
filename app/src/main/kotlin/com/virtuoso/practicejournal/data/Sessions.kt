package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SessionSnapshot
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.SnapshotSegment
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.newSession
import com.virtuoso.practicejournal.core.domain.notStudiedIds
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planCovered
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.feature.planning.domain.ref

/** Names of everything a session is about, kept with it so history survives renames and deletions. */
fun Db.sessionSnapshot(target: SessionTarget, entries: List<Entry> = target.plan): SessionSnapshot = SessionSnapshot(
    taskTitle = target.title, subjectName = subjects[target.subjectId]?.name ?: "—", itemTitle = library[target.itemId]?.title, itemComposer = library[target.itemId]?.composer,
    segments = segments[entries.sectionIds()].map { SnapshotSegment("${it.id}", it.label, it.barStart, it.barEnd) }.ifEmpty { null },
    collectionName = collections[target.collectionId]?.name, techniqueNames = techniques[entries.flatMap { it.techniques }].map { it.name },
)

/** What the musician typed and rated for one session. */
data class SessionInput(
    val date: String, val marks: List<SegmentMark>, val notes: String? = null, val durationMs: Long? = null, val improved: String? = null, val nextFocus: String? = null,
    val clips: List<AudioDraft> = emptyList(), val question: String? = null, val questionSegmentId: Int? = null,
)
private fun String?.filled() = this?.trim()?.ifEmpty { null }

/** Completion follows the sections covered by all of the task's sessions. */
private fun Db.syncDone(taskId: Int) { tasks.update(taskId) { it.copy(done = planCovered(it.plan, sessions.rows("{taskId} = ?", taskId))) } }

private fun Db.checkProgressions(marks: List<SegmentMark>) = marks.mapNotNull { it.progression }.forEach { ref ->
    check(tempoProgressions[ref.id].let { it != null && ref.cycle <= it.cycle }) { "Invalid tempo progression reference" }
}

fun AudioDraft.of(sessionId: Int, date: String) = Recording(uid = uid, sessionId = sessionId, segmentId = segmentId, date = date, title = title, mimeType = mimeType, durationMs = durationMs, createdAt = now())
/** Saves what was studied. A target with a `taskId` is the task the session was opened from; without one the session is free. */
fun Db.logSession(target: SessionTarget, input: SessionInput): Int {
    problems { newSession(input.notes, input.marks, input.durationMs, input.improved, input.nextFocus) }.firstOrNull()?.let { throw IllegalArgumentException("Invalid session: $it") }
    val at = now()
    return transaction {
        checkProgressions(input.marks)
        // Labels of planned and studied sections alike.
        val id = sessions.add(Session(
            taskId = target.taskId, subjectId = target.subjectId, linkType = target.scope, itemId = target.itemId, collectionId = target.collectionId,
            date = input.date, notes = input.notes.filled(), durationMs = input.durationMs, improved = input.improved.filled(), nextFocus = input.nextFocus.filled(),
            notStudied = if (target.taskId == null) null else notStudiedIds(target.plan.sectionIds(), input.marks), snapshot = sessionSnapshot(target, target.plan + input.marks), createdAt = at,
        ).withMarks(input.marks))
        target.taskId?.let(::syncDone)
        // Audio is already on the device; its metadata commits or rolls back with the session.
        recordings.addAll(input.clips.map { it.of(id, input.date) })
        input.question.filled()?.let { helpRequests.add(HelpRequest(sessionId = id, taskId = target.taskId, itemId = target.itemId, segmentId = input.questionSegmentId.takeIf { target.itemId != null }, question = it, createdAt = at)) }
        id
    }
}

fun Db.updateSession(id: Int, change: (Session) -> Session) = transaction {
    val before = sessions[id] ?: return@transaction
    val next = change(before)
    if (next.marks == before.marks) { sessions.put(next); return@transaction }
    requireValid(problems { marks(next.marks) })
    checkProgressions(next.marks)
    sessions.put(next.withMarks(next.marks))
    next.taskId?.let(::syncDone)
}

/** Deletes sessions and their clips; the task's completion follows the sessions left. */
private fun Db.deleteSessions(ids: List<Int>, taskId: Int?) = discardClips(transaction {
    val clips = recordings.rows("{sessionId} IN ?", ids)
    recordings.deleteAll(clips.map { it.id })
    sessions.deleteAll(ids)
    taskId?.let(::syncDone)
    clips.map { it.uid }
})
fun Db.deleteSession(id: Int) = deleteSessions(listOf(id), sessions[id]?.taskId)
/** Reopens a task: all its sessions and their clips go. */
fun Db.reopenTask(taskId: Int) = deleteSessions(sessions.ids("{taskId} = ?", taskId), taskId)

/** Metadata first: a failed audio delete leaves preserved audio, never a row that promises missing audio. */
fun Db.removeRecording(recording: Recording) { recordings.delete(recording.id); discardClips(listOf(recording.uid)) }

// ---------- Questions for the teacher ----------

fun Db.askQuestion(itemId: Int, question: String, segmentId: Int? = null) = helpRequests.add(HelpRequest(itemId = itemId, segmentId = segmentId, question = question.trim(), createdAt = now()))
/** An empty answer reopens the question. */
fun Db.saveAnswer(id: Int, text: String) { val answer = text.filled(); helpRequests.update(id) { it.copy(answer = answer, answeredAt = answer?.let { now() }, resolved = answer != null) } }
fun Db.resolveQuestions(ids: List<Int>) { helpRequests.updateAll(ids) { it.copy(resolved = true) } }
