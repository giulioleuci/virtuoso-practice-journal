package com.virtuoso.practicejournal.core.state

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang

/** The texts of the profile's language, else the default one; what shows them follows a change of language. */
class Texts(profiles: ProfileRepository) {
    /** The language picked while there is no profile yet. */
    var picked by mutableStateOf<Lang?>(null)
    operator fun invoke(key: String, vararg vars: Pair<String, Any?>): String = current(key, *vars)
    val lang: Lang get() = current.lang
    val current: I18n by derivedStateOf { I18n.of(profiles.profile?.lang ?: picked ?: Lang.default) }
}
