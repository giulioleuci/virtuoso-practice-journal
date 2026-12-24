package com.virtuoso.practicejournal.feature.practice.data

import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.feature.practice.domain.SessionDraft

private const val DRAFT = "virtuoso-session-"
private const val OLD_MARKS = "virtuoso-marks-"

/** The sessions being written, one per `scope`, kept on the device until they are saved or discarded. */
class Drafts(private val storage: Storage) {
    private inline fun <reified T> read(key: String): T? = try { storage[key]?.let { json.decodeFromString<T>(it) } } catch (_: IllegalArgumentException) { null }
    operator fun get(scope: String): SessionDraft? = read(DRAFT + scope)
    operator fun set(scope: String, draft: SessionDraft?) { storage[DRAFT + scope] = draft?.let { json.encodeToString(it) } }
    /** Ratings used to be drafted on their own, a key per task: still read once, dropped with the draft. */
    fun oldMarks(taskId: Int): List<SegmentMark>? = read(OLD_MARKS + taskId)
    fun dropOldMarks(taskId: Int) { storage[OLD_MARKS + taskId] = null }
    fun clear() = (storage.keys(DRAFT) + storage.keys(OLD_MARKS)).forEach { storage[it] = null }
}
