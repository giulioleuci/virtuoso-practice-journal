package com.virtuoso.practicejournal.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Task
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/** A session being written, kept on the device until it is saved or discarded. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SessionDraft(
    @EncodeDefault val marks: List<SegmentMark> = emptyList(), @EncodeDefault val notes: String = "",
    /** The practice clock's reading, so a restart resumes the time. */
    val durationMs: Long? = null,
    val improved: String? = null, val nextFocus: String? = null, @EncodeDefault val clips: List<AudioDraft> = emptyList(),
    @EncodeDefault val needHelp: Boolean = false, @EncodeDefault val helpText: String = "", val helpSegmentId: Int? = null,
    val subjectId: Int? = null, val itemId: Int? = null, val title: String? = null, val date: String? = null,
) {
    /** Whether anything worth discarding was entered: what the plan filled in does not count. */
    val hasContent get() = listOf(notes, improved, nextFocus, title).any { !it.isNullOrBlank() } || clips.isNotEmpty() || needHelp ||
        marks.any { m -> listOf(m.confidence, m.mood, m.focus, m.relaxation).any { it != null && it != 0 } || !m.notes.isNullOrBlank() || m.repetitions.orEmpty().any { it.count > 0 || it.targetCount == null } }
}

private const val DRAFT = "virtuoso-session-"
private const val OLD_MARKS = "virtuoso-marks-"
val Task.draftScope get() = "task-$id-$createdAt"

/** The one draft of `scope`: what is written here is saved at once and seen by whoever else shows it. */
class Draft(private val storage: Storage, private val scope: String, initial: () -> SessionDraft) {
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
/** Ratings used to be drafted on their own, a key per task: still read once, dropped with the draft. */
fun Storage.oldMarks(taskId: Int): List<SegmentMark>? = try { this[OLD_MARKS + taskId]?.let { json.decodeFromString<List<SegmentMark>>(it) } } catch (_: IllegalArgumentException) { null }
fun Storage.dropOldMarks(taskId: Int) { this[OLD_MARKS + taskId] = null }
fun Storage.clearSessionDrafts() = (keys(DRAFT) + keys(OLD_MARKS)).forEach { this[it] = null }

/** The lesson being taken: its address, `lesson=`, `recurrence=` or `subject=` with the `date`, and the texts not sent yet. */
class LiveLesson(private val storage: Storage) {
    private var version by mutableIntStateOf(0)
    var address: String?
        get() { version; return storage[POINTER] }
        set(value) = store(POINTER, value)
    fun draft(scope: String): String { version; return storage[TEXT + scope].orEmpty() }
    fun write(scope: String, text: String) = store(TEXT + scope, text.takeIf { it.isNotBlank() })
    /** Ends the lesson and drops its unsent texts. */
    fun clear() { storage.keys(TEXT).forEach { store(it, null) }; address = null }
    /** On a full device what is being typed stays on screen only. */
    private fun store(key: String, value: String?) { try { storage[key] = value } catch (e: Exception) { android.util.Log.w("Virtuoso", e) }; version++ }
    private companion object { const val POINTER = "virtuoso-lesson-live"; const val TEXT = "virtuoso-lesson-draft-" }
}
