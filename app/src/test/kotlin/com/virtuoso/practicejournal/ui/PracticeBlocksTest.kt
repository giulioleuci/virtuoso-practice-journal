package com.virtuoso.practicejournal.ui

import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.domain.clock
import com.virtuoso.practicejournal.feature.practice.ui.PracticeBlocks
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PracticeBlocksTest {
    private var at = 0L
    private val real = clock
    private val sections = mutableListOf<Int>()
    private var done = 0
    private val blocks = PracticeBlocks(Metronome(), { sections += it }) { done++ }.apply { minutes = listOf(1, 2) }
    private fun pass(minutes: Double) { at += (minutes * 60_000).toLong(); blocks.tick() }

    @BeforeTest fun freeze() { clock = { at } }
    @AfterTest fun release() { clock = real }

    @Test fun `sections follow one another through rounds and breaks`() {
        blocks.rounds = 2; blocks.breakMinutes = 1; blocks.jumpTo(0)
        pass(0.9); assertEquals(emptyList(), sections)
        pass(0.1); assertEquals(true, blocks.phase?.isBreak); assertEquals(60_000, blocks.left(at))
        pass(1.0); assertEquals(listOf(1), sections); assertEquals(120_000, blocks.left(at))
        pass(2.0); pass(1.0); assertEquals(listOf(1, 0), sections); assertEquals(1, blocks.phase?.round)
        pass(1.0); pass(1.0); pass(2.0) // no break after the last section
        assertEquals(listOf(1, 0, 1), sections); assertNull(blocks.phase); assertEquals(1, done)
        pass(5.0); assertEquals(1, done)
    }

    @Test fun `a pause freezes the time left`() {
        blocks.jumpTo(1); pass(0.5); blocks.togglePause()
        pass(10.0); assertEquals(90_000, blocks.left(at)); assertEquals(0, done)
        blocks.jumpTo(0); assertEquals(60_000, blocks.left(at)); pass(3.0); assertEquals(60_000, blocks.left(at))
        blocks.togglePause(); pass(1.0); assertEquals(listOf(1), sections)
    }
}
