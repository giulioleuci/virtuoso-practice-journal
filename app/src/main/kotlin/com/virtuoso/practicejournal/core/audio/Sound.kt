package com.virtuoso.practicejournal.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.CONCERT_A
import com.virtuoso.practicejournal.core.domain.ClickOutput
import com.virtuoso.practicejournal.core.domain.ClickSettings
import com.virtuoso.practicejournal.core.domain.ClickSound
import com.virtuoso.practicejournal.core.domain.ClickTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private val RATE by lazy { AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC) }
private const val BLOCK = 240
private val main = Handler(Looper.getMainLooper())

/** Plays what `fill` writes into each block (it gets the block's first frame) until it answers false or [close] is called. `heard`: the frame at the speaker now. */
private class Output(private val fill: (FloatArray, Long) -> Boolean, private val heard: (Long) -> Unit = {}, private val onError: () -> Unit = {}) {
    @Volatile var open = true; private set
    init { thread(name = "Sound", block = ::run) }
    fun close() { open = false }
    private fun run() = try {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val format = AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).build()
        val track = AudioTrack.Builder().setAudioFormat(format).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY).setBufferSizeInBytes(maxOf(AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT), BLOCK * 16)).build()
        try {
            val block = FloatArray(BLOCK); var at = 0L; val head = { track.playbackHeadPosition.toLong() and 0xffffffffL }
            track.play()
            while (open) {
                block.fill(0f)
                if (!fill(block, at)) break
                check(track.write(block, 0, BLOCK, AudioTrack.WRITE_BLOCKING) == BLOCK) { "Audio output lost" }
                at += BLOCK; heard(head())
            }
            track.stop(); Thread.sleep(((at - head()) * 1000 / RATE).coerceIn(0, 300)) // what is already written is heard to its end
        } finally { track.release() }
    } catch (e: Exception) { Log.w("Virtuoso", e); open = false; main.post(onError); Unit }
}

private enum class Wave { sine, square, triangle }
/** One click: a tone that swells in 5 ms and dies away in `decay` seconds. Built from its harmonics, so that it has none above what the device can play. */
private fun tone(wave: Wave, hz: Double, gain: Double, decay: Double) = FloatArray((decay * RATE).toInt()) { i ->
    val s = i.toDouble() / RATE; val rise = 0.005; val floor = 0.0001
    val level = if (s < rise) floor * (gain / floor).pow(s / rise) else gain * (floor / gain).pow((s - rise) / (decay - rise))
    var sum = 0.0; var k = 1
    while (k == 1 || wave != Wave.sine && k * hz < RATE / 2) {
        val part = sin(2 * PI * hz * k * s)
        sum += when (wave) { Wave.sine -> part; Wave.square -> 4 / PI * part / k; Wave.triangle -> 8 / (PI * PI) * part / (k * k) * (if (k % 4 == 1) 1 else -1) }
        k += 2
    }
    (sum * level).toFloat()
}
private val tones by lazy {
    ClickSound.entries.associateWith {
        when (it) {
            ClickSound.strong -> tone(Wave.square, 1600.0, 0.5, 0.06); ClickSound.medium -> tone(Wave.square, 1350.0, 0.4, 0.06); ClickSound.weak -> tone(Wave.square, 1100.0, 0.32, 0.06)
            // Softer and rounder, so that subdivisions never compete with the beat.
            ClickSound.subdivision -> tone(Wave.sine, 2400.0, 0.12, 0.03)
            ClickSound.poly -> tone(Wave.triangle, 660.0, 0.45, 0.08); ClickSound.count -> tone(Wave.sine, 880.0, 0.4, 0.05); ClickSound.cue -> tone(Wave.sine, 1320.0, 0.5, 0.25)
        }
    }
}
/** The sounds waiting and ringing, mixed block by block. */
private class Mixer {
    private class Voice(val from: Long, val tone: FloatArray)
    private val voices = mutableListOf<Voice>()
    fun add(at: Double, sound: ClickSound) { voices += Voice((at * RATE).toLong(), tones.getValue(sound)) }
    /** False once nothing is left to play. */
    fun mix(block: FloatArray, at: Long): Boolean {
        voices.removeAll { it.from + it.tone.size <= at }
        for (v in voices) for (i in maxOf(0, v.from - at).toInt() until minOf(block.size.toLong(), v.from + v.tone.size - at).toInt()) block[i] += v.tone[(at + i - v.from).toInt()]
        return voices.isNotEmpty()
    }
}

class Metronome {
    @Volatile var settings = ClickSettings(60, 1)
    var on by mutableStateOf(false); private set
    /** The beat sounding now, from 1; 0 before the first. */
    var pulse by mutableIntStateOf(0); private set
    /** The number of the count-in, 0 outside it. */
    var count by mutableIntStateOf(0); private set
    private var output: Output? = null

    fun toggle() { if (on) stop() else start() }
    fun stop() { output?.close(); output = null; on = false; pulse = 0; count = 0 }
    /** Starts over from the count-in; does nothing while stopped. */
    fun restart() { if (on) start() }
    private fun start() {
        stop(); on = true
        class Shown(val from: Long, val count: Int, val pulse: Int)
        val mixer = Mixer(); val waiting = ArrayDeque<Shown>(); val beats = ClickTrack(settings, 0.05); lateinit var mine: Output
        val out = object : ClickOutput {
            override fun play(at: Double, sound: ClickSound) = mixer.add(at, sound)
            override fun show(at: Double, count: Int, pulse: Int) { waiting += Shown((at * RATE).toLong(), count, pulse) }
        }
        mine = Output({ block, at -> beats.advance(at.toDouble() / RATE, (at + block.size).toDouble() / RATE, settings, out); mixer.mix(block, at); true }, { head ->
            var due: Shown? = null; while (waiting.isNotEmpty() && waiting.first().from <= head) due = waiting.removeFirst()
            due?.let { now -> main.post { if (output === mine) { count = now.count; pulse = now.pulse } } }
        }) { if (output === mine) stop() }
        output = mine
    }
    /** Two soft high pings that flag the end of a timed block, running or not. */
    fun cue() { val mixer = Mixer().apply { add(0.01, ClickSound.cue); add(0.2, ClickSound.cue) }; Output(mixer::mix) }
}

/** Concert A, whatever the metronome does. `hz` can change while it sounds. */
class ReferenceTone(private val onError: () -> Unit) {
    var hz by mutableIntStateOf(CONCERT_A)
    var playing by mutableStateOf(false); private set
    @Volatile private var wanted = false
    fun toggle() { if (playing) stop() else start() }
    fun stop() { wanted = false; playing = false }
    private fun start() {
        wanted = true; playing = true; var level = 0f; var phase = 0.0; val ramp = 0.18f / (0.04f * RATE)
        Output({ block, _ ->
            val step = hz.toDouble() / RATE
            for (i in block.indices) { level = if (wanted) minOf(0.18f, level + ramp) else maxOf(0f, level - ramp); block[i] = level * sin(2 * PI * phase).toFloat(); phase = (phase + step) % 1 }
            wanted || level > 0f
        }) { stop(); onError() }
    }
}
