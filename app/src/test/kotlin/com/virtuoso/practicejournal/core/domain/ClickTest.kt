package com.virtuoso.practicejournal.core.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class ClickTest {
    private class Tape : ClickOutput {
        val sounds = mutableListOf<Pair<Double, ClickSound>>(); val shown = mutableListOf<Triple<Double, Int, Int>>()
        override fun play(at: Double, sound: ClickSound) { sounds += at to sound }
        override fun show(at: Double, count: Int, pulse: Int) { shown += Triple(at, count, pulse) }
        fun of(sound: ClickSound) = sounds.filter { it.second == sound }.map { Math.round(it.first * 1000) / 1000.0 }
    }
    private fun play(seconds: Double, step: Double = 0.03, settings: (Double) -> ClickSettings): Tape {
        val tape = Tape(); val track = ClickTrack(settings(0.0), 0.0) { 0.0 }; var now = 0.0
        while (now < seconds) { track.advance(now, now + step, settings(now), tape); now += step }
        return tape
    }
    private val four = ClickSettings(120, 4)

    @Test fun `beats stay on the clock however long it runs`() {
        val beats = play(600.0) { four }.shown
        assertTrue(beats.withIndex().all { (i, beat) -> abs(beat.first - i * 0.5) < 1e-6 && beat.third == i + 1 }); assertTrue(beats.size >= 1200)
    }
    @Test fun `the first beat of the bar is strong, subdivisions fall between`() {
        val tape = play(1.9) { four.copy(meter = Meter.compound, subdivisionClicks = true) }
        assertEquals(listOf(0.0), tape.of(ClickSound.strong)); assertEquals(listOf(0.5, 1.0, 1.5), tape.of(ClickSound.weak)); assertEquals(listOf(0.167, 0.333, 0.667), tape.of(ClickSound.subdivision).take(3))
    }
    @Test fun `a bar is counted in first`() {
        val tape = play(3.0) { four.copy(countIn = 1) }
        assertEquals(listOf(0.0, 0.5, 1.0, 1.5), tape.of(ClickSound.count)); assertEquals(listOf(1, 2, 3, 4, 0), tape.shown.take(5).map { it.second }); assertEquals(listOf(2.0), tape.of(ClickSound.strong))
    }
    @Test fun `a new tempo moves the next beat, never into the past`() {
        val beats = play(4.0) { if (it < 1.1) four else four.copy(bpm = 60) }.shown.map { it.first }
        assertEquals(listOf(0.0, 0.5, 1.0, 2.0, 3.0), beats.take(5).map { Math.round(it * 1000) / 1000.0 }); assertEquals(beats.sorted(), beats)
        val faster = play(4.0) { if (it < 1.4) four.copy(bpm = 40) else four.copy(bpm = 240) }.shown.map { it.first }; assertTrue(faster[1] >= 1.4)
    }
    @Test fun `silent bars and muting drop the sound, not the beat`() {
        val gaps = play(7.9) { four.copy(dropout = Dropout.Bars(1, 1)) }
        assertEquals(listOf(0.0, 4.0), gaps.of(ClickSound.strong)); assertEquals(16, gaps.shown.size); assertEquals(0, play(2.0) { four.copy(muted = true) }.sounds.size)
    }
    @Test fun `a tone is recognised across the range`() {
        for (hertz in listOf(82.41, 196.0, 440.0, 987.77, 2093.0)) {
            val (found, clarity) = findPitch(FloatArray(4096) { i -> (0.5 * sin(2 * PI * hertz * i / 44100) + 0.25 * sin(4 * PI * hertz * i / 44100)).toFloat() }, 44100)
            assertTrue(abs(found - hertz) / hertz < 0.002, "$hertz heard as $found"); assertTrue(clarity > 0.95)
        }
        assertEquals(0.0 to 0.0, findPitch(FloatArray(4096), 44100)); assertEquals(9, nearestNote(440.0)!!.noteIndex); assertEquals(4, nearestNote(440.0)!!.octave)
    }
    @Test fun `the tuner follows the A it is given`() {
        val low = nearestNote(415.0, 415)!!; assertEquals(Pitch.A, CHROMATIC[low.noteIndex]); assertEquals(0.0, low.cents, 1e-9)
        assertEquals(Pitch.Gs, CHROMATIC[nearestNote(415.0)!!.noteIndex]); assertEquals(12, CHROMATIC.size); assertTrue(HISTORIC_PITCHES.all { it in PITCH_RANGE })
    }
}
