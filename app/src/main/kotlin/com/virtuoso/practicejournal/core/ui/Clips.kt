package com.virtuoso.practicejournal.core.ui

import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.audio.ClipPlayer
import com.virtuoso.practicejournal.core.domain.formatClock
import kotlinx.coroutines.delay

/** One for the whole app, so that starting a clip pauses any other. */
val LocalClips = staticCompositionLocalOf<ClipPlayer> { error("No clip player") }

/** Hands a saved clip to another app, as `file`; nothing when its audio is not on the device. */
@Composable
fun ShareClip(uid: String, file: String, label: String) {
    val context = LocalContext.current; val feedback = LocalFeedback.current; val audio = LocalClips.current.file(uid)
    if (remember(uid) { audio.exists() }) IconBtn(Icons.Share, "${t("common.share")}: $label") { feedback.attempt { context.share(file, "audio/mp4") { audio.copyTo(it, overwrite = true) } } }
}
/** Plays one clip. */
@Composable
fun ClipBar(uid: String, label: String) {
    val player = LocalClips.current; val take = remember(uid) { player.open(uid) } ?: return Txt(t("audio.unavailable"), T.xs.muted)
    DisposableEffect(take) { onDispose { take.close() } }
    val on = take.on; val audio = LocalContext.current.getSystemService(AudioManager::class.java)
    // Music of other apps stops for as long as the clip plays, and the clip stops for a call.
    DisposableEffect(take, on) {
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setOnAudioFocusChangeListener { if (it < 0 && take.on) take.toggle() }.build()
        if (on && audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_FAILED) take.toggle()
        onDispose { if (on) audio.abandonAudioFocusRequest(focus) }
    }
    LaunchedEffect(take, on) { while (on) { take.follow(); delay(100) } }
    Row(Modifier.fillMaxWidth().height(48.dp).background(C.background, R4.full).border(1.dp, C.border, R4.full).padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        IconBtn(if (on) Icons.Pause else Icons.Play, "${t(if (on) "audio.stop" else "practice.start")}: $label", onClick = take::toggle)
        Txt("${formatClock(take.at.toLong())} / ${formatClock(take.length.toLong())}", T.xs.num)
        Slider(minOf(take.at, take.length), take::seek, 0..take.length, label, Modifier.weight(1f).padding(end = 12.dp), valueText = formatClock(take.at.toLong()))
    }
}
