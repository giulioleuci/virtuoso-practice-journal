package com.virtuoso.practicejournal.core.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.TunerReading
import com.virtuoso.practicejournal.core.domain.findPitch
import com.virtuoso.practicejournal.core.domain.nearestNote
import java.io.File
import java.util.UUID
import kotlin.concurrent.thread
import kotlin.math.sqrt

private const val RATE = 44100

/** Listens for a pitch until closed; `onReading` gets null when the note has died away. Needs the microphone permission. */
class PitchListener(private val onReading: (TunerReading?) -> Unit, private val onError: () -> Unit) {
    @Volatile private var open = true
    init { thread(name = "Tuner", block = ::run) }
    fun close() { open = false }
    private fun post(action: () -> Unit) { Handler(Looper.getMainLooper()).post { if (open) action() } }
    @SuppressLint("MissingPermission")
    private fun run() = try {
        val size = maxOf(AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_FLOAT), 4096 * 4 * 2)
        val input = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_FLOAT, size)
        try {
            input.startRecording(); check(input.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "Microphone busy" }
            val window = FloatArray(8192); val chunk = FloatArray(4096); var heard = 0L
            while (open) {
                check(input.read(chunk, 0, chunk.size, AudioRecord.READ_BLOCKING) == chunk.size) { "Microphone lost" }
                window.copyInto(window, 0, chunk.size); chunk.copyInto(window, window.size - chunk.size)
                val loudness = sqrt(window.sumOf { it.toDouble() * it } / window.size); val (frequency, clarity) = findPitch(window, RATE); val now = System.currentTimeMillis()
                if (loudness > 0.008 && clarity > 0.92 && frequency in 20.0..5000.0) { heard = now; post { onReading(nearestNote(frequency)) } } else if (now - heard > 450) post { onReading(null) }
            }
        } finally { input.release() }
    } catch (e: Exception) { Log.w("Virtuoso", e); post(onError) }
}

enum class AudioProblem { denied, unavailable, interrupted, quota }
class AudioError(val problem: AudioProblem, cause: Throwable? = null) : Exception(problem.name, cause)

/** One practice clip being recorded. Clips are files of their own, so that backups and data wipes of the tables never see them. */
@Suppress("DEPRECATION")
class ClipRecording(context: Context, private val file: (uid: String) -> File, onInterrupt: () -> Unit) {
    private val take = File(context.cacheDir, "take.m4a"); private val startedAt: Long
    private val recorder = (if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()).apply {
        try {
            setAudioSource(MediaRecorder.AudioSource.MIC); setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(RATE); setAudioChannels(2); setAudioEncodingBitRate(128000); setOutputFile(take.path); setOnErrorListener { _, _, _ -> onInterrupt() }
            prepare(); start()
        } catch (e: Exception) { release(); throw AudioError(AudioProblem.unavailable, e) }
    }
    init { startedAt = System.currentTimeMillis() }
    /** Ends the clip and keeps it under a name of its own. */
    fun stop(): AudioDraft {
        val length = System.currentTimeMillis() - startedAt
        try { recorder.stop() } catch (e: RuntimeException) { take.delete(); throw AudioError(AudioProblem.interrupted, e) } finally { recorder.release() }
        if (take.length() == 0L) throw AudioError(AudioProblem.interrupted)
        val uid = "${UUID.randomUUID()}"
        try { file(uid).also { it.parentFile?.mkdirs(); take.copyTo(it) } } catch (e: Exception) { file(uid).delete(); throw AudioError(AudioProblem.quota, e) } finally { take.delete() }
        return AudioDraft(uid, "audio/mp4", length.toDouble())
    }
}
