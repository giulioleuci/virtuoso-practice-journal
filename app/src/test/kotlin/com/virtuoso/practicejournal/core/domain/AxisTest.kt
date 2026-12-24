package com.virtuoso.practicejournal.core.domain

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class AxisTest {
    @Test fun `names on an axis keep apart and hold both ends`() {
        for (last in 0..120) for (apart in 1..130) {
            val at = spread(last, apart)
            assertEquals(last, at.last()); assertTrue(at.zipWithNext().all { (a, b) -> b - a >= apart }, "$last $apart $at"); if (last >= apart) assertEquals(0, at.first())
        }
    }
    @Test fun `ticks are whole and cover the values`() {
        for ((lo, hi) in listOf(0.0 to 1.0, 0.0 to 5.0, 1.0 to 5.0, 0.0 to 90.0, 62.0 to 178.5)) { val t = ticks(lo, hi); assertTrue(t.first() <= lo && t.last() >= hi && t.all { it % 1 == 0.0 }, "$lo..$hi $t") }
    }
}
