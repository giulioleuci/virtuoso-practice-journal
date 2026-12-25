package com.virtuoso.practicejournal

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.reminders.data.Reminders

/** What the app around the screens shows and keeps going. */
@Stable
class ShellModel(private val profiles: ProfileRepository, private val routines: RoutineRepository, private val reminders: Reminders, private val calendar: Calendar) {
    val isOnboarded by live { profiles.profile?.onboarded == true }
    val name by live { profiles.profile?.name.orEmpty() }
    val hiddenFeatures by live { profiles.profile?.hiddenFeatures.orEmpty() }
    /** What the phone should remind of. */
    val notices by live { reminders.notices() }
    /** The screen asked for from outside the app. */
    var asked by mutableStateOf<Screen?>(null)
    fun follow() = calendar.follow()
    /** The app comes to the front: the day may have turned, and series and routines are written further ahead. */
    fun resume() { follow(); try { routines.extendSchedule() } catch (e: Exception) { Log.w("Virtuoso", e) } }
}
