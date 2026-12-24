package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.domain.SessionDraft

/** One session being written: every change is kept on the device at once, and whoever else shows the same session follows. */
@Stable
class Draft(val scope: String, private val drafts: Drafts, private val clips: ClipStore, initial: () -> SessionDraft) {
    private val first by lazy(LazyThreadSafetyMode.NONE, initial)
    private val ended = drafts.ended(scope)
    /** As it was when it ended here: what is still on screen does not go blank. */
    private var last by mutableStateOf<SessionDraft?>(null)
    val value by live { last ?: drafts[scope] ?: first }
    /** Saved or discarded elsewhere: in the widget while its page was open, or the other way round. */
    val gone by live { last == null && drafts.ended(scope) != ended }
    /** The device refused to store it: it stays in memory only. */
    var failed by mutableStateOf(false); private set
    fun update(change: (SessionDraft) -> SessionDraft) {
        if (last != null || gone) return // a recording that ends after the save must not bring the draft back
        failed = try { drafts[scope] = change(value); false } catch (_: Exception) { true }
    }
    fun clear() { last = value; try { drafts[scope] = null } catch (_: Exception) { failed = true } }

    // The recordings are files on the device already: discarded only on request.
    fun addClip(clip: AudioDraft) = update { it.copy(clips = it.clips + clip) }
    fun renameClip(uid: String, title: String) = update { d -> d.copy(clips = d.clips.map { if (it.uid == uid) it.copy(title = title.orNull()) else it }) }
    fun discardClip(uid: String) { clips.discard(listOf(uid)); update { d -> d.copy(clips = d.clips.filter { it.uid != uid }) } }
    fun discardClips() = clips.discard(value.clips.map { it.uid })
}
/** The draft of a task, shared by practice mode and its log. */
val Task.draftScope get() = "task-$id-$createdAt"
