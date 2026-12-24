package com.virtuoso.practicejournal

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.reminders.data.Reminders
import com.virtuoso.practicejournal.feature.settings.data.isNewer
import com.virtuoso.practicejournal.feature.settings.data.latestRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the app around the screens shows and keeps going. */
@Stable
class ShellModel(private val profiles: ProfileRepository, private val routines: RoutineRepository, private val reminders: Reminders, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    val isOnboarded by live { profiles.profile?.onboarded == true }
    val name by live { profiles.profile?.name.orEmpty() }
    val hiddenFeatures by live { profiles.profile?.hiddenFeatures.orEmpty() }
    /** What the phone should remind of. */
    val notices by live { reminders.notices() }
    /** What was asked for from outside the app: Today, or a task to practice on it. */
    var asked by mutableStateOf<Screen.Today?>(null)
    fun follow() = calendar.follow()
    /** The app comes to the front: the day may have turned, and series and routines are written further ahead. */
    fun resume() { follow(); try { routines.extendSchedule() } catch (e: Exception) { Log.w("Virtuoso", e) } }
    /** Offers the latest release when it is newer than this build. Says nothing offline. */
    suspend fun offerUpdate(open: () -> Unit) {
        val latest = withContext(Dispatchers.IO) { latestRelease() } ?: return
        if (isOnboarded && isNewer(latest, BuildConfig.VERSION_NAME)) feedback.toast(t("update.available", "version" to latest.removePrefix("v")), null, t("update.download")) { feedback.attempt(write = open) }
    }
}
