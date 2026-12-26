package com.virtuoso.practicejournal.core.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.ThemeMode

/** Which of the two themes the app and the widget are drawn in: the profile's, light until another is picked. */
class Appearance(profiles: ProfileRepository) {
    /** The theme picked while there is no profile yet. */
    var picked by mutableStateOf<ThemeMode?>(null)
    val mode by live { profiles.profile?.let { it.theme ?: ThemeMode.light } ?: picked ?: ThemeMode.light }
    val dark by live { mode == ThemeMode.dark }
    val widgetDark by live { profiles.profile?.widgetTheme == ThemeMode.dark }
}
