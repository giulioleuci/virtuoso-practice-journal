package com.virtuoso.practicejournal.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import kotlinx.serialization.Serializable

enum class ItemTab { overview, segments, sessions, analysis, questions }
enum class PlanTab { tasks, series, routines }

@Serializable
sealed interface Screen {
    @Serializable data class Today(val date: String? = null, val practice: Int? = null) : Screen
    @Serializable data class Plan(val tab: PlanTab = PlanTab.tasks) : Screen
    /** `repeats`: a series, unless it is changed there. */
    @Serializable data class NewTask(val date: String? = null, val prefill: TaskPrefill = TaskPrefill(), val repeats: Boolean = false) : Screen
    @Serializable data class EditTask(val id: Int) : Screen
    /** By the id of the task that holds the series. */
    @Serializable data class EditSeries(val id: Int) : Screen
    /** 0 is a new one, for a performance (`event`) and on a subject when they are given, or like another (`copy`). */
    @Serializable data class Routine(val id: Int = 0, val event: Int? = null, val subject: Int? = null, val copy: Int? = null) : Screen
    @Serializable data object Library : Screen
    /** Editors: 0 is a new one, a material of `kind`. */
    @Serializable data class EditItem(val id: Int = 0, val kind: LibraryKind = LibraryKind.piece) : Screen
    @Serializable data class Item(val id: Int, val tab: ItemTab = ItemTab.overview) : Screen
    @Serializable data class Section(val item: Int, val id: Int) : Screen
    @Serializable data class Collections(val kind: CollectionKind? = null) : Screen
    @Serializable data class OneCollection(val id: Int) : Screen
    @Serializable data object Repertoire : Screen
    @Serializable data object Performances : Screen
    @Serializable data class Event(val id: Int) : Screen
    @Serializable data class EditEvent(val id: Int = 0) : Screen
    @Serializable data class Readiness(val event: Int, val item: Int) : Screen
    /** The programme of a performance played from the first piece to the last. */
    @Serializable data class Rehearsal(val event: Int) : Screen
    @Serializable data object Lessons : Screen
    /** A logged lesson opens on its own date; a teacher or a subject needs the `date`. */
    @Serializable data class LiveLesson(val lesson: Int? = null, val recurrence: Int? = null, val subject: Int? = null, val date: String? = null) : Screen
    @Serializable data object Homework : Screen
    /** The lesson of a teacher (`recurrence`) on a day. */
    @Serializable data class PrepareLesson(val recurrence: Int, val date: String) : Screen
    @Serializable data class EditTeacher(val id: Int = 0) : Screen
    /** The questions for the teacher: all of them, or those on a subject. */
    @Serializable data class Questions(val subject: Int? = null) : Screen
    @Serializable data object Metronome : Screen
    @Serializable data object Rhythms : Screen
    @Serializable data object Progress : Screen
    @Serializable data class History(val from: String? = null, val to: String? = null) : Screen
    /** Without a task: a free session. */
    @Serializable data class Log(val task: Int? = null, val fromPractice: Boolean = false) : Screen
    @Serializable data class OneSession(val id: Int) : Screen
    @Serializable data class Print(val subject: Int? = null, val from: String? = null) : Screen
    @Serializable data class Settings(val section: String? = null) : Screen
    /** All that Maestro AI can be asked for. */
    @Serializable data object MaestroHome : Screen
    /** The settings of Maestro AI. */
    @Serializable data object Maestro : Screen
    /** How Maestro AI behaves: choices and questions about the musician. */
    @Serializable data object MaestroBehaviour : Screen
    /** What Maestro AI suggests from a text, of the musician's own or a homework, or answers to a `question`. */
    @Serializable data class FromText(val homework: Int? = null, val text: String? = null, val question: Boolean = false) : Screen
    /** One of its suggestions (`id`) in the editor of what it is, before it is saved. */
    @Serializable data class Suggested(val homework: Int?, val id: Int, val question: Boolean = false, /** From an answer of the history. */ val past: Long? = null) : Screen
    /** What Maestro AI was asked and answered, and one answer by the moment it came. */
    @Serializable data object MaestroPasts : Screen
    @Serializable data class MaestroPast(val at: Long) : Screen
    @Serializable data class StudySetup(val subject: Int? = null) : Screen
}

/** A visit to a screen: opening the same one again starts it afresh. */
@Serializable data class Visit(val screen: Screen, val key: Int = 0) : NavKey

/** The screen, whichever of its tabs is open. */
private val Screen.place get() = when (this) { is Screen.Item -> Screen.Item(id); is Screen.Collections -> Screen.Collections(); is Screen.Plan -> Screen.Plan(); is Screen.History -> Screen.History(); else -> this }

/** The feature a screen belongs to, for those that can be switched off. */
private val Screen.feature get() = when (this) { is Screen.Performances, is Screen.Event, is Screen.EditEvent, is Screen.Readiness, is Screen.Rehearsal -> Feature.performances; is Screen.Lessons, is Screen.LiveLesson, is Screen.Homework, is Screen.PrepareLesson, is Screen.EditTeacher, is Screen.Questions -> Feature.lessons; is Screen.MaestroHome, is Screen.Maestro, is Screen.MaestroBehaviour, is Screen.FromText, is Screen.Suggested, is Screen.MaestroPasts, is Screen.MaestroPast -> Feature.maestro; else -> null }

/** The places the bar, the sidebar and "More" lead to. Each has its own pages, kept as they were left. */
enum class Tab(val root: Screen) { today(Screen.Today()), plan(Screen.Plan()), library(Screen.Library), lessons(Screen.Lessons), performances(Screen.Performances), progress(Screen.Progress), studySetup(Screen.StudySetup()), print(Screen.Print()), settings(Screen.Settings()), maestro(Screen.MaestroHome) }

class Nav(private val stacks: Map<Tab, MutableList<NavKey>>, tab: MutableState<Tab>) {
    var tab by tab; private set
    /** The pages of the tab in use. */
    val visits get() = stacks.getValue(tab)
    val screen get() = (visits.last() as Visit).screen
    /** The bar at the bottom steps aside while a page is read downwards. */
    var barHidden by mutableStateOf(false)
    /** Set while the page is a form with changes: asks before what would lose them. */
    var guard: ((leave: () -> Unit) -> Unit)? = null
    /** Goes elsewhere from outside the page. */
    fun leave(go: () -> Unit) = guard?.invoke(go) ?: go()
    /** No two visits share a key: pages of two tabs are drawn while one takes the place of the other. */
    private fun visit(to: Screen) = Visit(to, stacks.values.maxOf { pages -> pages.maxOf { (it as Visit).key } } + 1)
    /** To a tab as it was left; to its first page when it is the one in use. */
    fun show(to: Tab) = leave { if (to != tab) tab = to else while (visits.size > 1) visits.removeAt(visits.lastIndex) }
    /** To a page over this one, in the same tab. */
    fun go(to: Screen, replace: Boolean = false) {
        if (to == screen) return
        val visit = visit(to); if (replace) visits[visits.lastIndex] = visit else visits += visit
    }
    /** From outside the app. Today starts anew, without the pages that were over it. */
    fun open(to: Screen) { if (to !is Screen.Today) return go(to); val visit = visit(to); tab = Tab.today; visits.clear(); visits += visit }
    /** To today's tasks, over what was left open there. */
    fun home() { tab = Tab.today; if (screen !is Screen.Today) go(Screen.Today()) }
    /** To a screen above this one: back when it is where the visit came from. */
    fun up(to: Screen) { if ((visits.getOrNull(visits.size - 2) as Visit?)?.screen?.place == to.place) back() else go(to) }
    /** Forgets the visits to what has been switched off. */
    fun forget(hidden: List<Feature>) {
        if (tab.root.feature in hidden) tab = Tab.today
        stacks.forEach { (tab, pages) -> pages.removeAll { (it as Visit).screen.feature in hidden && it.screen != tab.root }; if (pages.isEmpty()) pages += Visit(tab.root, -tab.ordinal) }
    }
    /** To the previous screen of the tab, then to Today, or to `fallback` when there is none. */
    fun back(fallback: Screen = Screen.Today()) { if (visits.size > 1) visits.removeAt(visits.lastIndex) else if (tab != Tab.today) tab = Tab.today else go(fallback, replace = true) }
    /** The pages Back goes through: those of Today lie under those of any other tab. Each tab keeps the state of its own, also while it is not in use. */
    @Composable
    fun entries(page: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
        val all = stacks.mapValues { (_, pages) -> rememberDecoratedNavEntries(pages, listOf(rememberSaveableStateHolderNavEntryDecorator()), page) }
        return setOf(Tab.today, tab).flatMap(all::getValue)
    }
}
val LocalNav = staticCompositionLocalOf<Nav> { error("No navigation") }
/** True in a page another one is taking the place of. */
val LocalLeaving = compositionLocalOf { false }

@Composable
fun rememberNav(first: Screen = Screen.Today()): Nav {
    val start = Tab.entries.find { it.root == first } ?: Tab.today; val tab = rememberSaveable { mutableStateOf(start) }
    val stacks = Tab.entries.associateWith { rememberNavBackStack(Visit(if (it == start) first else it.root, -it.ordinal)) }
    return remember(tab) { Nav(stacks, tab) }
}
