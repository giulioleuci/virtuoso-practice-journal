package com.virtuoso.practicejournal.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.today as clockDay
import com.virtuoso.practicejournal.data.Db
import com.virtuoso.practicejournal.db

/** The texts of the profile's language, else the device's; what shows them follows a change of language. */
val i18n: I18n by derivedStateOf { I18n.of(db.profile?.lang ?: firstLang ?: Lang.device()) }
/** The language picked while there is no profile yet. */
var firstLang by mutableStateOf<Lang?>(null)
fun t(key: String, vararg vars: Pair<String, Any?>): String = i18n(key, *vars)

/** A read kept current: done at once, and again when a table it used changes. `keys`: every value of the screen that `read` uses. */
@Composable
fun <R> live(vararg keys: Any?, read: Db.() -> R): R = remember(*keys) { derivedStateOf(structuralEqualityPolicy()) { db.read() } }.value

private val day = mutableStateOf(clockDay())
/** Today, for what a screen shows: read here, it is drawn again when the day turns. */
fun today(): String { day.value; return clockDay() }
fun followDay() { day.value = clockDay() }
