package com.virtuoso.practicejournal.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import com.virtuoso.practicejournal.AppGraph
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.graph

val i18n: I18n get() = graph.texts.current
fun t(key: String, vararg vars: Pair<String, Any?>): String = i18n(key, *vars)
/** Today, for what a screen shows. */
fun today(): String = graph.calendar.today
fun now(): Long = graph.clock.now()

/** A read kept current: done at once, and again when a table it used changes. `keys`: every value of the screen that `read` uses. */
@Composable
fun <R> live(vararg keys: Any?, read: AppGraph.() -> R): R = remember(*keys) { derivedStateOf(structuralEqualityPolicy()) { graph.read() } }.value
