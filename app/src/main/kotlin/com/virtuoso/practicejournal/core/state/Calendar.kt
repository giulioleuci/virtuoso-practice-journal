package com.virtuoso.practicejournal.core.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.weekStart

/** The day it is, for what a screen shows: whatever reads it is worked out again when the day turns with the app open. */
class Calendar(private val clock: Clock, profiles: ProfileRepository) {
    private val day = mutableStateOf(clock.today())
    val today: String get() { day.value; return clock.today() }
    /** The days of the week (0 = Sunday), from the one the musician starts with. */
    val week by live { val first = profiles.profile.weekStart; List(7) { (first + it) % 7 } }
    /** Looks at the clock again: called every minute and whenever the app comes to the front. */
    fun follow() { day.value = clock.today() }
}
