package com.virtuoso.practicejournal.ui

import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.graph
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** Opens every screen: none may fail, stay empty or show the name of a missing text. */
class ScreensTest : UiTest() {
    private fun visitAll() {
        start(); val d = journal; val item = d.library.rows().first { it.title.startsWith("Ballade") }; val task = d.tasks.active("{date} = ?", today()).first { it.linkType != null }
        val event = d.performances.rows().first(); val section = d.segments.active("{itemId} = ?", item.id).first(); val recurrence = d.recurrences.active().first()
        val screens = PlanTab.entries.map { Screen.Plan(it) } + ItemTab.entries.map { Screen.Item(item.id, it) } + listOf(
            Screen.NewTask(), Screen.NewTask(today(), TaskPrefill(item.subjectId, item.id, listOf(section.id))), Screen.BulkTasks(), Screen.BulkTasks(item.subjectId), Screen.EditTask(task.id), Screen.Routine(), Screen.Routine(d.studyRoutines.active().first().id),
            Screen.Library, Screen.Section(item.id, section.id), Screen.Collections(), Screen.OneCollection(d.collections.active().first().id), Screen.Repertoire(), Screen.Repertoire(true), Screen.Event(event.id),
            Screen.Readiness(event.id, d.performanceItems.rows("{eventId} = ?", event.id).first().itemId), Screen.Lessons, Screen.LiveLesson(lesson = d.lessons.active().first().id), Screen.LiveLesson(recurrence = recurrence.id, date = today()), Screen.Homework,
            Screen.Metronome, Screen.Rhythms, Screen.Progress, Screen.History(), Screen.Log(), Screen.Log(task.id), Screen.OneSession(d.sessions.ids().last()), Screen.Print(), Screen.Settings(), Screen.Settings("preferences"), Screen.StudySetup(), Screen.StudySetup(item.subjectId), Screen.Today(practice = task.id), Screen.Today(shiftDay(today(), 1)),
            // Things that no longer exist.
            Screen.Item(9999), Screen.EditTask(9999), Screen.Routine(9999), Screen.OneCollection(9999), Screen.Event(9999), Screen.Log(9999), Screen.OneSession(9999), Screen.StudySetup(9999), Screen.Section(item.id, 9999), Screen.LiveLesson(lesson = 9999), Screen.Readiness(9999, 9999),
        )
        val key = Regex("""[a-z]+[A-Za-z]*(\.[A-Za-z]+)+""")
        for (screen in screens) {
            try { ui.runOnIdle { nav.go(screen) }; ui.waitForIdle() } catch (e: Throwable) { throw AssertionError("$screen", e) }
            val shown = texts(); assertTrue(shown.count { it.isNotBlank() } > 1, "$screen shows only $shown"); assertEquals(emptyList(), shown.filter { key.matches(it) || "{" in it }, "$screen")
        }
    }
    @Test fun `on a phone`() = visitAll()
    @Test @Config(qualifiers = "w1200dp-h800dp-mdpi") fun `on a tablet`() = visitAll()
    @Test @Config(qualifiers = "w915dp-h412dp-xhdpi") fun `on a phone held sideways`() = visitAll()
    @Test fun `in every language`() { start(); for (lang in Lang.all) { graph.profiles.update { it.copy(lang = lang) }; for (screen in listOf(Screen.Library, Screen.Progress, Screen.Settings(), Screen.Today())) { ui.runOnIdle { nav.go(screen) }; ui.waitForIdle() }; assertTrue(shows(I18n.of(lang)("nav.today")), "$lang") } }
}
