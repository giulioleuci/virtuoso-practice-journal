package com.virtuoso.practicejournal.feature.practice.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.feature.practice.domain.SessionDraft

private const val DRAFT = "virtuoso-session-"
private const val OLD_MARKS = "virtuoso-marks-"
val Task.draftScope get() = "task-$id-$createdAt"

/** The one draft of `scope`: what is written here is saved at once and seen by whoever else shows it. */
class Draft internal constructor(private val storage: Storage, private val scope: String, initial: () -> SessionDraft) {
    private val saved: SessionDraft? = try { storage[DRAFT + scope]?.let { json.decodeFromString<SessionDraft>(it) } } catch (_: IllegalArgumentException) { null }
    val restored = saved != null
    var value by mutableStateOf(saved ?: initial()); private set
    /** The device refused to store the draft: it stays in memory only. */
    var failed by mutableStateOf(false); private set
    private var open = true
    fun update(change: (SessionDraft) -> SessionDraft) {
        if (!open) return // a recording that ends after the save must not bring the draft back
        value = change(value)
        failed = try { storage[DRAFT + scope] = json.encodeToString(value); false } catch (_: Exception) { true }
    }
    fun clear() { open = false; try { storage[DRAFT + scope] = null } catch (_: Exception) { failed = true } }
}
/** The sessions being written. */
class Drafts(private val storage: Storage) {
    fun open(scope: String, initial: () -> SessionDraft) = Draft(storage, scope, initial)
    /** Ratings used to be drafted on their own, a key per task: still read once, dropped with the draft. */
    fun oldMarks(taskId: Int): List<SegmentMark>? = try { storage[OLD_MARKS + taskId]?.let { json.decodeFromString<List<SegmentMark>>(it) } } catch (_: IllegalArgumentException) { null }
    fun dropOldMarks(taskId: Int) { storage[OLD_MARKS + taskId] = null }
    fun clear() = (storage.keys(DRAFT) + storage.keys(OLD_MARKS)).forEach { storage[it] = null }
}
