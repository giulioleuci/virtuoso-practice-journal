package com.virtuoso.practicejournal.ui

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
import com.virtuoso.practicejournal.audio.AudioError
import com.virtuoso.practicejournal.audio.AudioProblem
import com.virtuoso.practicejournal.audio.ClipRecording
import com.virtuoso.practicejournal.audio.PitchListener
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.removeRecording
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.domain.AudioDraft
import com.virtuoso.practicejournal.domain.DateStyle
import com.virtuoso.practicejournal.domain.Recording
import com.virtuoso.practicejournal.domain.TunerReading
import com.virtuoso.practicejournal.domain.formatClock
import com.virtuoso.practicejournal.domain.formatDate
import com.virtuoso.practicejournal.domain.segment
import java.io.IOException
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Asks for the microphone when needed, then tells whether it may be used. */
@Composable
private fun rememberMicrophone(onAnswer: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current; val answer by rememberUpdatedState(onAnswer); val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answer(it) }
    return { if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) answer(true) else ask.launch(Manifest.permission.RECORD_AUDIO) }
}

// ---------- Tuner ----------

private val NOTE_NAMES = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
private enum class Hearing { idle, starting, listening, denied, failed }
/** A chromatic tuner over the whole screen; it listens from the moment it opens. */
@Composable
fun TunerSheet(onClose: () -> Unit) = Overlay(onClose, solid = true) {
    var status by remember { mutableStateOf(Hearing.idle) }; var reading by remember { mutableStateOf<TunerReading?>(null) }; var listener by remember { mutableStateOf<PitchListener?>(null) }
    val stop = { listener?.close(); listener = null; reading = null; status = Hearing.idle }
    val microphone = rememberMicrophone { granted ->
        if (!granted) status = Hearing.denied else { listener?.close(); status = Hearing.listening; listener = PitchListener({ reading = it }) { stop(); status = Hearing.failed } }
    }
    val start = { status = Hearing.starting; microphone() }
    val reference = rememberReferenceTone()
    LaunchedEffect(Unit) { start() }
    LifecycleStartEffect(Unit) { onStopOrDispose { stop() } }
    KeepAwake(status == Hearing.listening || reference.playing)
    val roomy = wide; val active = status == Hearing.listening; val heard = reading; val tuned = heard != null && abs(heard.cents) <= 5; val ink = if (tuned) C.success else C.foreground
    Column(Modifier.fillMaxSize().safeDrawingPadding().semantics { paneTitle = t("tuner.title") }, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 768.dp).fillMaxWidth().padding(if (roomy) 32.dp else 20.dp, if (roomy) 16.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) { Heading(t("tuner.title"), T.xl2.serif, Modifier.weight(1f)); IconBtn(Icons.Close, t("common.close"), onClick = onClose) }
        Column(Modifier.weight(1f).widthIn(max = 576.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(if (roomy) 40.dp else 24.dp, if (roomy) 24.dp else 8.dp), Arrangement.spacedBy(if (roomy) 24.dp else 12.dp, Alignment.CenterVertically)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Txt(t("tuner.chromatic"), T.sm.muted)
                val name = heard?.let { NOTE_NAMES[it.noteIndex] } ?: "—"
                Row(Modifier.padding(top = if (roomy) 16.dp else 4.dp).height(if (roomy) 112.dp else 104.dp).clearAndSetSemantics { contentDescription = name + (heard?.octave ?: "") }) {
                    Txt(name.take(1), T.of(96, 96).num.medium.copy(color = ink), Modifier.alignByBaseline())
                    if (name.length > 1) Txt("♯", T.xl4.num.copy(color = ink), Modifier.padding(top = 8.dp))
                    if (heard != null) Txt("${heard.octave}", T.xl2.num.copy(color = ink), Modifier.padding(start = 4.dp).alignByBaseline())
                }
                Txt("${heard?.let { "%.1f".format(Locale.forLanguageTag(i18n.lang.name), it.frequency) } ?: "—"} Hz", T.sm.num.muted, Modifier.height(24.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(if (roomy) 16.dp else 8.dp)) {
                Dial(heard?.cents?.toFloat() ?: 0f, if (heard == null) C.border else if (tuned) C.success else C.primary)
                Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, Arrangement.SpaceBetween) { listOf("−50", "−25", "0", "+25", "+50").forEach { Txt(it, T.xs.num.muted) } }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val side = @Composable { words: String, on: Boolean -> Txt(words, T.sm.center.let { if (on) it.medium.primary else it.muted }, Modifier.weight(1f)) }
                    side("♭ ${t("tuner.flat")}", heard != null && heard.cents < -5)
                    Row(Modifier.weight(1f).height(if (roomy) 48.dp else 32.dp), Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                        if (tuned) Ic(Icons.Check, color = C.success)
                        Txt("${heard?.cents?.roundToInt()?.let { if (it > 0) "+$it" else "$it" } ?: "—"} ${t("tuner.cents")}", T.sm.num.center.copy(color = ink), Modifier.weight(1f, false))
                    }
                    side("${t("tuner.sharp")} ♯", heard != null && heard.cents > 5)
                }
                Txt(if (tuned) t("tuner.inTune") else "A4 = 440 Hz", T.sm.center.let { if (tuned) it.success else it.muted }, Modifier.fillMaxWidth().height(24.dp))
            }
            Column(Modifier.fillMaxWidth().ruleTop().padding(top = if (roomy) 24.dp else 12.dp), Arrangement.spacedBy(if (roomy) 16.dp else 8.dp)) {
                Txt(t("tuner.$status"), T.sm.muted.center, Modifier.fillMaxWidth().heightIn(min = if (roomy) 40.dp else 24.dp).semantics { liveRegion = LiveRegionMode.Polite })
                Cells(listOf(0, 1), if (roomy) 2 else 1, gap = if (roomy) 12.dp else 8.dp) { which ->
                    if (which == 0) Btn(t(if (active) "tuner.stop" else "tuner.start"), if (active) Icons.MicOff else Icons.Mic, Modifier.fillMaxWidth(), enabled = status != Hearing.starting) { reference.stop(); if (active) stop() else start() }
                    else ReferenceButton(reference, Modifier.fillMaxWidth(), status != Hearing.starting) { stop() }
                }
            }
        }
    }
}
/** How far from the note, from 50 cents below to 50 above. */
@Composable
private fun Dial(cents: Float, ink: Color) = Canvas(Modifier.fillMaxWidth().aspectRatio(400 / 150f).label(t("tuner.meter"))) {
    val unit = size.width / 400; fun at(x: Float, y: Float) = Offset(x * unit, y * unit)
    drawPath(Path().apply { moveTo(35 * unit, 110 * unit); quadraticTo(200 * unit, -40 * unit, 365 * unit, 110 * unit) }, C.border, style = Stroke(2 * unit))
    repeat(21) { i ->
        val angle = Math.toRadians(-60.0 + i * 6); val inner = if (i % 5 == 0) 146 else 158; fun spot(r: Int) = at(200 + (sin(angle) * r).toFloat(), 190 - (cos(angle) * r).toFloat())
        drawLine(if (i == 10) C.success else C.mutedForeground, spot(170), spot(inner), (if (i == 10) 3f else 1.5f) * unit)
    }
    rotate(cents * 1.2f, at(200f, 190f)) {
        drawLine(ink, at(200f, 142f), at(200f, 38f), 3 * unit, StrokeCap.Round)
        drawPath(Path().apply { moveTo(195 * unit, 43 * unit); lineTo(200 * unit, 29 * unit); lineTo(205 * unit, 43 * unit); close() }, ink)
    }
}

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
