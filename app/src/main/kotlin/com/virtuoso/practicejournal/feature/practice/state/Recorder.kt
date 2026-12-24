package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.audio.AudioError
import com.virtuoso.practicejournal.core.audio.AudioProblem
import com.virtuoso.practicejournal.core.audio.ClipRecording
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import java.io.File

/** Starts a recording on the device's microphone: `file` says where a clip is kept, `onInterrupt` ends it when the device takes the microphone away. */
typealias Record = (file: (uid: String) -> File, onInterrupt: () -> Unit) -> ClipRecording

/** Starts and stops one recording at a time; one cut short keeps what was taken. `ask`: requests the microphone, whose answer goes to `begin`. */
@Stable
class Recorder(private val clips: ClipStore, private val feedback: Feedback, private val t: Texts, private val record: Record, private val ask: () -> Unit, private val onClip: (AudioDraft) -> Unit) {
    private var clip by mutableStateOf<ClipRecording?>(null)
    private var section: Int? = null
    val on get() = clip != null
    fun start(segmentId: Int?) { if (!on) { section = segmentId; ask() } }
    fun begin(granted: Boolean) = report { if (!granted) throw AudioError(AudioProblem.denied); clip = record(clips::file) { stop(true) } }
    fun stop(interrupted: Boolean = false) { val ending = clip ?: return; clip = null; report { onClip(ending.stop().copy(segmentId = section)); if (interrupted) feedback.toast(t("audio.error.interrupted")) } }
    private fun report(action: () -> Unit) = try { action() } catch (e: AudioError) { feedback.toast(t("audio.error.${e.problem}")) }
}
