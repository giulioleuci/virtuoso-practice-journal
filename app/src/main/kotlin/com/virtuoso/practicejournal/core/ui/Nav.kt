package com.virtuoso.practicejournal.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import kotlinx.serialization.Serializable

enum class ItemTab { overview, segments, sessions, analysis, questions }
enum class PlanTab { tasks, series, routines, calendar }

@Serializable
sealed interface Screen {
    @Serializable data class Today(val date: String? = null, val practice: Int? = null) : Screen
    @Serializable data class Plan(val tab: PlanTab = PlanTab.tasks) : Screen
    @Serializable data class NewTask(val date: String? = null, val prefill: TaskPrefill = TaskPrefill()) : Screen
    @Serializable data class BulkTasks(val subject: Int? = null) : Screen
    @Serializable data class EditTask(val id: Int) : Screen
    /** 0 is a new one. */
    @Serializable data class Routine(val id: Int = 0) : Screen
    @Serializable data object Library : Screen
    @Serializable data class Item(val id: Int, val tab: ItemTab = ItemTab.overview) : Screen
    @Serializable data class Section(val item: Int, val id: Int) : Screen
    @Serializable data class Collections(val kind: CollectionKind? = null) : Screen
    @Serializable data class OneCollection(val id: Int) : Screen
    @Serializable data class Repertoire(val performances: Boolean = false) : Screen
    @Serializable data class Event(val id: Int) : Screen
    @Serializable data class Readiness(val event: Int, val item: Int) : Screen
    @Serializable data object Lessons : Screen
    /** A logged lesson opens on its own date; a teacher or a subject needs the `date`. */
    @Serializable data class LiveLesson(val lesson: Int? = null, val recurrence: Int? = null, val subject: Int? = null, val date: String? = null) : Screen
    @Serializable data object Homework : Screen
    @Serializable data object Metronome : Screen
    @Serializable data object Rhythms : Screen
    @Serializable data object Progress : Screen
    @Serializable data class History(val from: String? = null, val to: String? = null) : Screen
    /** Without a task: a free session. */
    @Serializable data class Log(val task: Int? = null, val fromPractice: Boolean = false) : Screen
    @Serializable data class OneSession(val id: Int) : Screen
    @Serializable data class Print(val subject: Int? = null) : Screen
    @Serializable data class Settings(val section: String? = null) : Screen
    @Serializable data class StudySetup(val subject: Int? = null) : Screen
}

/** A visit to a screen: opening the same one again starts it afresh. */
@Serializable data class Visit(val screen: Screen, val key: Int = 0) : NavKey

/** The screen, whichever of its tabs is open. */
private val Screen.place get() = when (this) { is Screen.Item -> Screen.Item(id); is Screen.Collections -> Screen.Collections(); is Screen.Repertoire -> Screen.Repertoire(); is Screen.Plan -> Screen.Plan(); is Screen.History -> Screen.History(); else -> this }

/** The feature a screen belongs to, for those that can be switched off. */
private val Screen.feature get() = when (this) { is Screen.Event, is Screen.Readiness -> Feature.performances; is Screen.Lessons, is Screen.LiveLesson, is Screen.Homework -> Feature.lessons; else -> null }
class Nav(val visits: MutableList<NavKey>) {
    val screen get() = (visits.last() as Visit).screen
    /** The bar at the bottom steps aside while a page is read downwards. */
    var barHidden by mutableStateOf(false)
    fun go(to: Screen, replace: Boolean = false) {
        if (to == screen) return
        val key = (visits.last() as Visit).key + 1
        if (replace) visits[visits.lastIndex] = Visit(to, key) else visits += Visit(to, key)
    }
    /** To Today from outside the app: always a new visit, in place of the one already there. */
    fun open(to: Screen.Today) { val visit = Visit(to, (visits.last() as Visit).key + 1); if (screen is Screen.Today) visits[visits.lastIndex] = visit else visits += visit }
    /** To a screen above this one: back when it is where the visit came from. */
    fun up(to: Screen) { if ((visits.getOrNull(visits.size - 2) as Visit?)?.screen?.place == to.place) back() else go(to) }
    /** Forgets the visits to what has been switched off. */
    fun forget(hidden: List<Feature>) {
        visits.removeAll { (it as Visit).screen.feature in hidden }
        if (visits.isEmpty()) visits += Visit(Screen.Today())
    }
    /** To the previous screen, or to `fallback` when there is none. */
    fun back(fallback: Screen = Screen.Today()) { if (visits.size > 1) visits.removeAt(visits.lastIndex) else go(fallback, replace = true) }
}
val LocalNav = staticCompositionLocalOf<Nav> { error("No navigation") }
/** True in a page another one is taking the place of. */
val LocalLeaving = compositionLocalOf { false }

@Composable
fun rememberNav(first: Screen = Screen.Today()): Nav { val visits = rememberNavBackStack(Visit(first)); return remember(visits) { Nav(visits) } }
