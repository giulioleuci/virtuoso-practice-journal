package com.virtuoso.practicejournal.feature.sessions.data

import com.virtuoso.practicejournal.core.domain.byMaterial
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.isNewestOfMaterial
import com.virtuoso.practicejournal.core.domain.latestMarks
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.topMark
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put

private const val OF_ITEM = "itemId = ?"
private const val OF_TASK = "id IN (SELECT id FROM sessions WHERE {taskId} = ?)"
private const val OF_SECTIONS = "id IN (SELECT id FROM sessions_tempoSegmentIds WHERE key IN ?)"

/**
 * What was practised: the sessions and their recordings. Saving a session has consequences elsewhere (its task, the questions asked): that is the
 * practice feature's `SessionLog`, the only one to use what writes sessions here.
 */
/** What a session on several materials is found by for one of them: its sections, and `-itemId` for a result on no section. */
private fun partsOf(itemId: Int, segmentIds: List<Int>) = segmentIds + -itemId

/** The sessions on some materials, whole or by a section, or (`theirs` false) all the others. */
class Studied(val itemIds: List<Int>, val segmentIds: List<Int>, val theirs: Boolean)

class SessionRepository(private val sessions: Table<Session>, private val recordings: Table<Recording>, private val clips: ClipStore, private val clock: Clock) {
    operator fun get(id: Int?): Session? = sessions[id]
    fun ofTask(taskId: Int): List<Session> = sessions.rows("{taskId} = ?", taskId)
    fun ofTasks(taskIds: List<Int>): List<Session> = if (taskIds.isEmpty()) emptyList() else sessions.rows("{taskId} IN ?", taskIds)
    fun byTask(tasks: List<Task>): Map<Int, List<Session>> = ofTasks(tasks.map { it.id }).groupBy { it.taskId!! }
    /** The ones of these tasks a session was logged for. */
    fun studied(taskIds: List<Int>): Set<Int> = if (taskIds.isEmpty()) emptySet() else sessions.ints("taskId", "{taskId} IN ?", taskIds)
    /** Every session on a material, newest first: also those on several, as far as they are about its `segmentIds`. */
    fun ofItem(itemId: Int, segmentIds: List<Int>): List<Session> =
        sessions.rows("{itemId} = ? OR ({itemId} IS NULL AND $OF_SECTIONS)", itemId, partsOf(itemId, segmentIds), order = "{date} DESC, {createdAt} DESC").byMaterial(segmentIds.associateWith { itemId })[itemId].orEmpty()
    /** The sessions of a day logged without a task. */
    fun freeOn(date: String): List<Session> = sessions.rows("{date} = ? AND {taskId} IS NULL", date)
    fun between(from: String?, to: String?, about: Studied? = null): List<Session> = sessions.rows("{date} >= ? AND {date} <= ?${about.where}", from.orEmpty(), to ?: "\uffff", *about.args, order = "{date}, id")
    fun count(from: String? = null, to: String? = null, about: Studied? = null): Int = sessions.count("{date} >= ? AND {date} <= ?${about.where}", from.orEmpty(), to ?: "\uffff", *about.args)
    private val Studied?.where get() = if (this == null) "" else " AND ({itemId} IN ? OR $OF_SECTIONS) IS ${if (theirs) "" else "NOT "}TRUE"
    private val Studied?.args get() = if (this == null) emptyArray() else arrayOf<Any?>(itemIds, segmentIds + itemIds.map { -it })
    /** The days practiced, oldest first, read from the index alone. */
    fun practiceDays(from: String? = null, to: String? = null): List<String> = sessions.texts("date", "{date} >= ? AND {date} <= ?", from.orEmpty(), to ?: "\uffff")
    /** `segmentIds`: every section the material ever had, which a session on several materials names in its place. */
    fun isStudied(itemId: Int, segmentIds: List<Int>): Boolean = sessions.count("{itemId} = ? OR $OF_SECTIONS", itemId, partsOf(itemId, segmentIds)) > 0 || recordings.count("{itemId} = ?", itemId) > 0
    /** Whether nothing newer was logged on the material of a session. */
    fun isLatest(session: Session) = isNewestOfMaterial(session, if (session.itemId != null) sessions.rows("{itemId} = ?", session.itemId) else ofTask(session.taskId ?: -1))
    /** Every saved session that studied one of `segmentIds` (alone or in a group), or the whole `itemId`. */
    fun studying(itemId: Int?, segmentIds: List<Int>): List<Session> =
        if (segmentIds.isNotEmpty()) sessions.holding("tempoSegmentIds", segmentIds) else if (itemId != null) sessions.rows("{itemId} = ?", itemId) + sessions.holding("tempoSegmentIds", listOf(-itemId)) else emptyList()
    fun underProgressions(ids: List<Int>): List<Session> = sessions.holding("tempoProgressionIds", ids)
    /** Every session on any of these materials, sections or collections. */
    fun practising(itemIds: Set<Int>, segmentIds: Set<Int>, collectionIds: Set<Int>): List<Session> =
        sessions.rows("id IN (SELECT id FROM sessions WHERE {itemId} IN ? UNION SELECT id FROM sessions_tempoSegmentIds WHERE key IN ?) OR {collectionId} IN ?", itemIds, segmentIds, collectionIds)

    /** The sessions, before a day, that hold the newest result of each subtask (or of each `subtask, detail`): what looks for the latest results finds in these few what it would in years of them. */
    private fun newest(clause: String, vararg args: Any?, before: String = "\uffff", each: String = "subtask"): List<Session> =
        sessions.rows("id IN (SELECT id FROM (SELECT id, max(moment) FROM sessions_results WHERE $clause AND moment < ? GROUP BY $each))", *args, before)
    /** The sessions with the newest result of each subtask of a task: on its material and on `segmentIds` whatever the material, else its own. */
    fun newestFor(task: Task, segmentIds: List<Int>): List<Session> = if (task.itemId == null) newest(OF_TASK, task.id) else
        (newest(OF_ITEM, task.itemId) + newest(OF_SECTIONS, partsOf(task.itemId, segmentIds))).distinctBy { it.id }
    /** The sessions with the newest result, for each rating and way of studying, on a material, by any of its tasks or on any of its sections. */
    fun newestWays(itemId: Int, taskIds: List<Int>, segmentIds: List<Int>): List<Session> = newest(
        "id IN (SELECT id FROM sessions WHERE {itemId} = ? UNION SELECT id FROM sessions WHERE {taskId} IN ? UNION SELECT id FROM sessions_tempoSegmentIds WHERE key IN ?)", itemId, taskIds, partsOf(itemId, segmentIds), each = "subtask, detail")

    /** The last session before a day on the same material, or of the same task without one. */
    fun last(taskId: Int?, itemId: Int?, before: String): Session? =
        sessions.rows("{${if (itemId != null) "itemId" else "taskId"}} = ? AND {date} < ?", itemId ?: taskId, before, order = "{date} DESC, id DESC LIMIT 1").firstOrNull()
    /** Newest earlier mark per section across every session that touched it: routines draw different sections each day, so the last session of an item rarely holds them all. */
    fun lastMarks(taskId: Int?, itemId: Int?, segmentIds: List<Int>, before: String = "\uffff"): List<SegmentMark> = latestMarks((
        (if (taskId != null) newest(OF_TASK, taskId, before = before) else emptyList()) + (if (itemId != null) newest(OF_ITEM, itemId, before = before) else emptyList()) +
            (if (itemId != null) partsOf(itemId, segmentIds) else segmentIds).let { if (it.isNotEmpty()) newest(OF_SECTIONS, it, before = before) else emptyList() }).distinctBy { it.id }
        // Not the result on no section of another material studied in the same session.
        .map { s -> if (itemId == null) s else s.copy(marks = s.marks.filter { it.itemId == null || it.itemId == itemId }) }).values.toList()
    /** Best tempo of each of the last 8 weeks by material, in quarters; a week without one repeats the week before, 0 before the first. */
    fun weeklyBest(today: String, itemOf: Map<Int, Int>): Map<Int, List<Double>> = between(shiftDay(today, -55), today).byMaterial(itemOf).mapValues { (_, all) ->
        val best = all.groupBy { 7 - daysBetween(it.date, today) / 7 }.mapValues { (_, week) -> week.mapNotNull { topMark(it.marks)?.tempo?.inUnits(NoteVal.quarter) }.maxOrNull() }
        (0..7).runningFold(0.0) { last, week -> best[week] ?: last }.drop(1)
    }.filterValues { it.last() > 0 }

    /** Audio is already on the device: its metadata is saved with the session. */
    internal fun add(session: Session, drafts: List<AudioDraft>): Int = sessions.add(session).also { id -> recordings.addAll(drafts.map { it.of(id, session.date) }) }
    internal fun save(session: Session) { sessions.put(session) }
    /** Deletes sessions with their recordings; returns the audio to discard once all is saved. */
    internal fun delete(ids: List<Int>): List<String> = recordings.rows("{sessionId} IN ?", ids).let { taken -> recordings.deleteAll(taken.map { it.id }); sessions.deleteAll(ids); taken.map { it.uid } }

    // ---------- Recordings ----------

    fun recordings(sessionId: Int): List<Recording> = recordings.rows("{sessionId} = ?", sessionId, order = "{createdAt}")
    /** The recordings of every session on a material, and those made on it in a session on several. */
    fun recordingsOf(itemId: Int, segmentIds: List<Int>): List<Recording> = recordings.rows("{sessionId} IN (SELECT id FROM sessions WHERE {itemId} = ?) OR {segmentId} IN ? OR {itemId} = ?", itemId, segmentIds, itemId)
    private fun AudioDraft.of(sessionId: Int, date: String) = Recording(uid = uid, sessionId = sessionId, segmentId = segmentId, itemId = itemId, date = date, title = title, mimeType = mimeType, durationMs = durationMs, createdAt = clock.now())
    fun addRecording(draft: AudioDraft, session: Session) { recordings.add(draft.of(session.id, session.date)) }
    fun renameRecording(id: Int, title: String?) { recordings.update(id) { it.copy(title = title) } }
    /** Metadata first: a failed audio delete leaves preserved audio, never a row that promises missing audio. */
    fun removeRecording(recording: Recording) { recordings.delete(recording.id); clips.discard(listOf(recording.uid)) }
}
