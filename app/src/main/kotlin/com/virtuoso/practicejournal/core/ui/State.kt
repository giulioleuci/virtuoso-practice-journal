package com.virtuoso.practicejournal.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts

val LocalTexts = staticCompositionLocalOf<Texts> { error("No texts") }
val LocalCalendar = staticCompositionLocalOf<Calendar> { error("No calendar") }
val LocalFeedback = staticCompositionLocalOf<Feedback> { error("No feedback") }

/** The texts of the moment: what shows them is drawn again when the language changes. */
val i18n: I18n @Composable @ReadOnlyComposable get() = LocalTexts.current.current
/** A text. Where nothing is drawn, as in the answer to a tap, take `LocalTexts.current` first, or leave the words to the model. */
@Composable
@ReadOnlyComposable
fun t(key: String, vararg vars: Pair<String, Any?>): String = i18n(key, *vars)
/** Today, for what a screen shows: drawn again when the day turns with the app open. */
@Composable
@ReadOnlyComposable
fun today(): String = LocalCalendar.current.today
/** The days of the week (0 = Sunday), from the one the musician starts with. */
@Composable
@ReadOnlyComposable
fun week(): List<Int> = LocalCalendar.current.week
