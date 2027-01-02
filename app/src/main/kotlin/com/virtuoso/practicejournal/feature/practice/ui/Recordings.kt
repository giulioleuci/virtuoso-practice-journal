package com.virtuoso.practicejournal.feature.practice.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.virtuoso.practicejournal.core.audio.ClipRecording
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.clipFile
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.ClipBar
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.ShareClip
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.metronome.ui.rememberMicrophone
import com.virtuoso.practicejournal.feature.practice.state.Draft
import com.virtuoso.practicejournal.feature.practice.state.Recorder

// ---------- Recordings ----------

/** Where the audio lives, told next to the recordings and on the backup screen. */
@Composable
fun AudioNotice() = Txt(t("audio.notice"), T.xs.muted)

/** A recorder that ends by itself, keeping what was taken, when the app is hidden or the screen goes. */
@Composable
fun rememberRecorder(onClip: (AudioDraft) -> Unit): Recorder {
    val context = LocalContext.current; val models = LocalPractice.current; lateinit var recorder: Recorder
    val ask by rememberUpdatedState(rememberMicrophone { recorder.begin(it) })
    recorder = remember { models.recorder({ file, onInterrupt -> ClipRecording(context, file, onInterrupt) }, { ask() }, onClip) }
    LifecycleStartEffect(Unit) { onStopOrDispose { recorder.stop(true) } }
    return recorder
}
@Composable
private fun StopRecording(recorder: Recorder) = Btn(t("audio.stop"), Icons.Square, look = Look.destructive, label = "${t("audio.stop")}. ${t("audio.recording")}") { recorder.stop() }
/** An icon alone, for a row of them: the clip goes to section `segmentId`. */
@Composable
fun RecordButton(recorder: Recorder, segmentId: Int?, modifier: Modifier = Modifier) = if (recorder.on) (if (wide) StopRecording(recorder) else IconBtn(Icons.Square, "${t("audio.stop")}. ${t("audio.recording")}", modifier, Look.destructive) { recorder.stop() }) else IconBtn(Icons.Mic, t("audio.record"), modifier, tint = C.foreground, glyph = 20.dp) { recorder.start(segmentId) }

/** The clips of a session not saved yet: kept on the device already, discarded only on request. */
@Composable
fun ClipDrafts(draft: Draft, sections: List<Pair<Int, String>>) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    draft.value.clips.forEach { clip ->
        key(clip.uid) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt(t("audio.draft") + (clip.segmentId?.let { id -> " · ${sections.find { it.first == id }?.second.orEmpty()}" } ?: ""), T.xs.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Input(clip.title.orEmpty(), { draft.renameClip(clip.uid, it) }, t("audio.rename"), Modifier.weight(1f), t("audio.rename"), max = 160)
                    IconBtn(Icons.Trash, t("audio.discard")) { draft.discardClip(clip.uid) }
                }
                ClipBar(clip.uid, clip.title ?: t("audio.draft"))
            }
        }
    }
}
/** Records a clip, of the whole or of one of the sections. `whole`: the material a clip on no section is of, where the session is on several. */
@Composable
fun ClipRecorder(recorder: Recorder, sections: List<Pair<Int, String>>, whole: String? = null) {
    var section by remember { mutableStateOf<Int?>(null) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        if (sections.isNotEmpty()) Select(section, listOf(null to (whole ?: t("audio.noSegment"))) + sections, { section = it }, t("audio.segment"), enabled = !recorder.on)
        if (recorder.on) { StopRecording(recorder); Txt(t("audio.recording"), T.sm.medium.destructive) } else Btn(t("audio.record"), Icons.Mic, look = Look.outline) { recorder.start(section) }
    }
}

/** Saved clips: play, rename, share, delete with their audio. `material`: what they are of. */
@Composable
fun ClipList(material: String?, recordings: List<Recording>, sections: List<Pair<Int, String>>, onRename: (Recording, String) -> Unit, onRemove: (Recording) -> Boolean) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
    var deleting by remember { mutableStateOf<Recording?>(null) }
    recordings.forEach { r ->
        key(r.uid) {
            var title by remember { mutableStateOf(r.title.orEmpty()) }; val section = sections.find { it.first == r.segmentId }?.second; val name = listOfNotNull(formatDate(r.date, i18n.lang, DateStyle.medium), section).joinToString(" · ")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Input(title, { title = it }, t("audio.rename"), Modifier.weight(1f), name, max = 160, onBlur = { onRename(r, title) })
                    ShareClip(r.uid, clipFile(material, r.title ?: section, r.date), r.title ?: name); IconBtn(Icons.Trash, "${t("audio.delete")}: ${r.title ?: name}") { deleting = r }
                }
                ClipBar(r.uid, r.title ?: name)
            }
        }
    }
    deleting?.let { r -> ConfirmDialog(t("audio.delete"), t("audio.deleteDesc"), { deleting = null }) { onRemove(r) } }
}
