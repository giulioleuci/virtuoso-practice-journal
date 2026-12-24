package com.virtuoso.practicejournal.core.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.ClickSettings
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.clampBpm

/** Who has the metronome in hand, a page or the widget: what it plays and how it is moved from elsewhere. Two with the same `key` are the same practice shown twice. `run`: it comes into view, or leaves it. */
class Player(val key: String, val sound: () -> ClickSettings, val note: () -> NoteVal? = { null }, val section: () -> String? = { null }, val tempo: (Int) -> Unit, val toggle: () -> Unit, val run: (Boolean) -> Unit = {})
/** What the notification says of the metronome, with buttons or without. */
data class ClickNotice(val bpm: Int, val note: NoteVal?, val section: String?, val on: Boolean, val controls: Boolean)

/** The one metronome of the app, in one hand at a time: the page in view, the notification and the widget all move the same. */
@Stable
class MetronomeDesk(private val profiles: ProfileRepository) {
    val metronome = Metronome()
    private var player by mutableStateOf<Player?>(null)
    /** The page open with a metronome, also while the app is hidden, and the same while it is in view. */
    private var page by mutableStateOf<Player?>(null)
    private var visible by mutableStateOf<Player?>(null)
    val controls by live { profiles.profile?.metronomeControls != false }
    /** Null when no notification is due. Without controls there is one only for a click that goes on behind other apps, as Android demands. */
    val notice by live {
        player?.takeIf { if (controls) page != null || metronome.on else metronome.on && visible == null }?.let { p -> val sound = p.sound(); ClickNotice(sound.bpm, p.note(), p.section(), metronome.on, controls) }
    }
    /** Whether the service that shows it was asked for. */
    var served = false

    /** What another one was playing ends; the same practice goes on. */
    fun take(next: Player) {
        if (player?.key != next.key) { metronome.stop(); player?.run?.invoke(false) }
        player = next; sync()
    }
    fun show(next: Player) { take(next); page = next; visible = next; next.run(true) }
    fun hide(old: Player) { if (visible === old) { visible = null; old.run(false) } }
    fun close(old: Player) { hide(old); if (page === old) page = null; release(old) }
    fun release(old: Player) { if (player === old) { metronome.stop(); player = page } }
    fun plays(key: String) = metronome.on && player?.key == key
    fun silence(key: String) { if (plays(key)) metronome.stop() }

    /** Hands the metronome what to play now: called after every change. */
    fun sync() { player?.let { metronome.settings = it.sound() } }
    fun step(by: Int) { player?.let { it.tempo(clampBpm(it.sound().bpm + by)) }; sync() }
    fun toggle() { player?.toggle?.invoke(); sync() }
}
