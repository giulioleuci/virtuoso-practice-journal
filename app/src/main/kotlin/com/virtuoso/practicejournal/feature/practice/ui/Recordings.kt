package com.virtuoso.practicejournal.feature.practice.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.virtuoso.practicejournal.core.audio.AudioError
import com.virtuoso.practicejournal.core.audio.AudioProblem
import com.virtuoso.practicejournal.core.audio.ClipRecording
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.formatClock
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Slider
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.ask
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.data.removeRecording
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.metronome.ui.rememberMicrophone
import java.io.IOException
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------- Recordings ----------

/** Where the audio lives, told next to the recordings and on the backup screen. */
@Composable
fun AudioNotice() = Txt(t("audio.notice"), T.xs.muted)

/** Starts and stops one recording at a time; it ends by itself, keeping what was taken, when the app is hidden or the screen goes. */
@Stable
class Recorder internal constructor(private val context: Context, private val ask: () -> Unit) {
    internal var onClip: (AudioDraft) -> Unit = {}
    private var clip by mutableStateOf<ClipRecording?>(null)
    private var section: Int? = null
    val on get() = clip != null
    fun start(segmentId: Int?) { if (!on) { section = segmentId; ask() } }
    internal fun begin(granted: Boolean) = report { if (!granted) throw AudioError(AudioProblem.denied); clip = ClipRecording(context, db::clip) { stop(true) } }
    fun stop(interrupted: Boolean = false) { val ending = clip ?: return; clip = null; report { onClip(ending.stop().copy(segmentId = section)); if (interrupted) toast(t("audio.error.interrupted")) } }
    private fun report(action: () -> Unit) = try { action() } catch (e: AudioError) { toast(t("audio.error.${e.problem}")) }
}
@Composable
fun rememberRecorder(onClip: (AudioDraft) -> Unit): Recorder {
    val context = LocalContext.current; lateinit var recorder: Recorder
    val ask by rememberUpdatedState(rememberMicrophone { recorder.begin(it) })
    recorder = remember { Recorder(context) { ask() } }; SideEffect { recorder.onClip = onClip }
    LifecycleStartEffect(Unit) { onStopOrDispose { recorder.stop(true) } }
    return recorder
}
@Composable
private fun StopRecording(recorder: Recorder) = Btn(t("audio.stop"), Icons.Square, look = Look.destructive, label = "${t("audio.stop")}. ${t("audio.recording")}") { recorder.stop() }
/** For tight headers: the clip goes to section `segmentId`. */
@Composable
fun RecordButton(recorder: Recorder, segmentId: Int?) = if (recorder.on) StopRecording(recorder) else IconBtn(Icons.Mic, t("audio.record"), look = Look.outline) { recorder.start(segmentId) }

private val playing = mutableStateOf<MediaPlayer?>(null)
/** Plays one clip; starting it pauses any other, so that two takes can be compared back to back. */
@Composable
private fun ClipPlayer(uid: String, label: String) {
    val player = remember(uid) { MediaPlayer().run { try { setDataSource(db.clip(uid).path); prepare(); this } catch (_: IOException) { release(); null } } }
        ?: return Txt(t("audio.unavailable"), T.xs.muted)
    val length = maxOf(1, player.duration); var at by remember(uid) { mutableIntStateOf(0) }; val on = playing.value === player
    DisposableEffect(player) {
        player.setOnCompletionListener { if (playing.value === player) playing.value = null; at = length }
        onDispose { if (playing.value === player) playing.value = null; player.release() }
    }
    LaunchedEffect(on) { while (on) { at = player.currentPosition; delay(100) } }
    Row(Modifier.fillMaxWidth().height(48.dp).background(C.background, R4.full).border(1.dp, C.border, R4.full).padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        IconBtn(if (on) Icons.Pause else Icons.Play, "${t(if (on) "audio.stop" else "practice.start")}: $label") {
            playing.value?.pause()
            if (on) playing.value = null else { if (at >= length - 50) player.seekTo(0); player.start(); playing.value = player }
        }
        Txt("${formatClock(at.toLong())} / ${formatClock(length.toLong())}", T.xs.num)
        Slider(minOf(at, length), { at = it; player.seekTo(it) }, 0..length, label, Modifier.weight(1f).padding(end = 12.dp), valueText = formatClock(at.toLong()))
    }
}

/** The clips of a session not saved yet: kept on the device already, discarded only on request. */
@Composable
fun ClipDrafts(clips: List<AudioDraft>, sections: List<Pair<Int, String>>, onChange: (List<AudioDraft>) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    clips.forEach { clip ->
        key(clip.uid) {
            val patch = { title: String -> onChange(clips.map { if (it.uid == clip.uid) it.copy(title = title.orNull()) else it }) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt(t("audio.draft") + (clip.segmentId?.let { id -> " · ${sections.find { it.first == id }?.second.orEmpty()}" } ?: ""), T.xs.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Input(clip.title.orEmpty(), patch, t("audio.rename"), Modifier.weight(1f), t("audio.rename"), max = 160)
                    IconBtn(Icons.Trash, t("audio.discard")) { db.discardClips(listOf(clip.uid)); onChange(clips.filter { it.uid != clip.uid }) }
                }
                ClipPlayer(clip.uid, clip.title ?: t("audio.draft"))
            }
        }
    }
}
/** The log page's recordings: a recorder with the section to record, and the clips taken so far. */
@Composable
fun ClipRecorder(recorder: Recorder, clips: List<AudioDraft>, sections: List<Pair<Int, String>>, titled: Boolean = true, onChange: (List<AudioDraft>) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    var section by remember { mutableStateOf<Int?>(null) }
    if (titled) Heading(t("audio.title"), T.sm.medium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        if (sections.isNotEmpty()) Select(section, listOf(null to t("audio.noSegment")) + sections, { section = it }, t("audio.segment"), enabled = !recorder.on)
        if (recorder.on) { StopRecording(recorder); Txt(t("audio.recording"), T.sm.medium.destructive) } else Btn(t("audio.record"), Icons.Mic, look = Look.outline) { recorder.start(section) }
    }
    ClipDrafts(clips, sections, onChange)
}

/** Saved clips: play, rename, delete with their audio. */
@Composable
fun ClipList(recordings: List<Recording>, sections: List<Pair<Int, String>>) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
    var deleting by remember { mutableStateOf<Recording?>(null) }
    recordings.forEach { r ->
        key(r.uid) {
            var title by remember { mutableStateOf(r.title.orEmpty()) }; val name = listOfNotNull(formatDate(r.date, i18n.lang, DateStyle.medium), sections.find { it.first == r.segmentId }?.second).joinToString(" · ")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Input(title, { title = it }, t("audio.rename"), Modifier.weight(1f), name, max = 160, onBlur = { if (title.trim() != r.title.orEmpty()) attempt { db.recordings.update(r.id) { it.copy(title = title.trim().orNull()) } } })
                    IconBtn(Icons.Trash, t("audio.delete")) { deleting = r }
                }
                ClipPlayer(r.uid, r.title ?: name)
            }
        }
    }
    deleting?.let { r -> ConfirmDialog(t("audio.delete"), t("audio.deleteDesc"), { deleting = null }) { db.removeRecording(r) } }
}
