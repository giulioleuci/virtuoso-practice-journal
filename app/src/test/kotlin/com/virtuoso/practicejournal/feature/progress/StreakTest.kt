package com.virtuoso.practicejournal.feature.progress

import com.virtuoso.practicejournal.feature.progress.domain.Streak
import com.virtuoso.practicejournal.feature.progress.domain.streakOf
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTest {
    private val days = listOf("2026-02-27", "2026-02-28", "2026-03-02", "2026-03-03")

    @Test fun `a grace day bridges one missed day and is not counted`() {
        assertEquals(Streak(4, 4), streakOf(days, "2026-03-03", grace = true))
        assertEquals(Streak(2, 2), streakOf(days, "2026-03-03", grace = false))
    }

    @Test fun `two missed days end a run, and today is not missed until it is over`() {
        assertEquals(Streak(1, 2), streakOf(listOf("2026-03-01", "2026-03-02", "2026-03-05"), "2026-03-05", grace = true))
        assertEquals(Streak(4, 4), streakOf(days, "2026-03-05", grace = true))
        assertEquals(Streak(0, 4), streakOf(days, "2026-03-06", grace = true))
        assertEquals(Streak(2, 2), streakOf(days, "2026-03-04", grace = false))
        assertEquals(Streak(0, 2), streakOf(days, "2026-03-05", grace = false))
    }

    @Test fun `no practice makes no run`() = assertEquals(Streak(0, 0), streakOf(emptyList(), "2026-03-03", grace = true))
}
