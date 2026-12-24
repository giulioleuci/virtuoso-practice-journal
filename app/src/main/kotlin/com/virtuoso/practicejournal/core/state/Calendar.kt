package com.virtuoso.practicejournal.core.state

import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.core.domain.Clock

/** The day it is, for what a screen shows: whatever reads it is worked out again when the day turns with the app open. */
class Calendar(private val clock: Clock) {
    private val day = mutableStateOf(clock.today())
    val today: String get() { day.value; return clock.today() }
    /** Looks at the clock again: called every minute and whenever the app comes to the front. */
    fun follow() { day.value = clock.today() }
}
