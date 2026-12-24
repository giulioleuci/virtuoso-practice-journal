package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.domain.SessionDraft

/** One session being written: every change is kept on the device at once. */
@Stable
class Draft(private val scope: String, private val drafts: Drafts, private val clips: ClipStore, initial: () -> SessionDraft) {
    var value by mutableStateOf(drafts[scope] ?: initial()); private set
    /** The device refused to store it: it stays in memory only. */
    var failed by mutableStateOf(false); private set
    private var open = true
    fun update(change: (SessionDraft) -> SessionDraft) {
        if (!open) return // a recording that ends after the save must not bring the draft back
        value = change(value)
        failed = try { drafts[scope] = value; false } catch (_: Exception) { true }
    }
    fun clear() { open = false; try { drafts[scope] = null } catch (_: Exception) { failed = true } }

    // The recordings are files on the device already: discarded only on request.
    fun addClip(clip: AudioDraft) = update { it.copy(clips = it.clips + clip) }
    fun renameClip(uid: String, title: String) = update { d -> d.copy(clips = d.clips.map { if (it.uid == uid) it.copy(title = title.orNull()) else it }) }
    fun discardClip(uid: String) { clips.discard(listOf(uid)); update { d -> d.copy(clips = d.clips.filter { it.uid != uid }) } }
    fun discardClips() = clips.discard(value.clips.map { it.uid })
}
/** The draft of a task, shared by practice mode and its log. */
internal val Task.draftScope get() = "task-$id-$createdAt"
