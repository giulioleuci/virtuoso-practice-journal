package com.virtuoso.practicejournal.core.audio

import android.media.MediaPlayer
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException

/** Plays the recordings one at a time: starting one pauses any other, so that two takes can be compared back to back. */
class ClipPlayer(private val file: (uid: String) -> File) {
    private var playing by mutableStateOf<Take?>(null)
    /** A recording ready to play, null when its audio is not there; to be closed by whoever opened it. */
    fun open(uid: String): Take? = MediaPlayer().run { try { setDataSource(file(uid).path); prepare(); Take(this) } catch (_: IOException) { release(); null } }

    @Stable
    inner class Take(private val player: MediaPlayer) {
        val length = maxOf(1, player.duration)
        /** Where it is, in milliseconds. */
        var at by mutableIntStateOf(0); private set
        val on get() = playing === this
        init { player.setOnCompletionListener { if (on) playing = null; at = length } }
        fun toggle() {
            val stopping = on
            playing?.player?.pause()
            playing = if (stopping) null else { if (at >= length - 50) player.seekTo(0); player.start(); this }
        }
        fun seek(to: Int) { at = to; player.seekTo(to) }
        /** Reads the position again: called while it plays. */
        fun follow() { at = player.currentPosition }
        fun close() { if (on) playing = null; player.release() }
    }
}
