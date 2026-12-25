package com.virtuoso.practicejournal.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.ThemeMode
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.Screen
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Opens every screen: none may fail, stay empty or show the name of a missing text. */
class ScreensTest : UiTest() {
    private fun screens(): List<Screen> {
        val d = journal; val item = d.library.rows().first { it.title.startsWith("Ballade") }; val task = d.tasks.active("{date} = ?", today()).first { it.linkType != null }
        val event = d.performances.rows().first(); val section = d.segments.active("{itemId} = ?", item.id).first(); val recurrence = d.recurrences.active().first()
        return listOf(Screen.Today()) + PlanTab.entries.map { Screen.Plan(it) } + ItemTab.entries.map { Screen.Item(item.id, it) } + listOf(
            Screen.NewTask(), Screen.NewTask(today(), TaskPrefill(item.subjectId, item.id, listOf(section.id))), Screen.BulkTasks(), Screen.BulkTasks(item.subjectId), Screen.EditTask(task.id), Screen.Routine(), Screen.Routine(d.studyRoutines.active().first().id),
            Screen.Library, Screen.Section(item.id, section.id), Screen.Collections(), Screen.OneCollection(d.collections.active().first().id), Screen.Repertoire(), Screen.Repertoire(true), Screen.Event(event.id),
            Screen.Readiness(event.id, d.performanceItems.rows("{eventId} = ?", event.id).first().itemId), Screen.Lessons, Screen.LiveLesson(lesson = d.lessons.active().first().id), Screen.LiveLesson(recurrence = recurrence.id, date = today()), Screen.Homework,
            Screen.Metronome, Screen.Rhythms, Screen.Progress, Screen.History(), Screen.Log(), Screen.Log(task.id), Screen.OneSession(d.sessions.ids().last()), Screen.Print(), Screen.Settings(), Screen.Settings("preferences"), Screen.StudySetup(), Screen.StudySetup(item.subjectId), Screen.Today(practice = task.id), Screen.Today(shiftDay(today(), 1)),
            Screen.EditItem(), Screen.EditItem(item.id, item.kind), Screen.EditEvent(), Screen.EditEvent(event.id), Screen.EditTeacher(), Screen.EditTeacher(recurrence.id), Screen.Questions(), Screen.Questions(item.subjectId),
            // Things that no longer exist.
            Screen.EditItem(9999), Screen.EditEvent(9999), Screen.EditTeacher(9999),
            Screen.Item(9999), Screen.EditTask(9999), Screen.Routine(9999), Screen.OneCollection(9999), Screen.Event(9999), Screen.Log(9999), Screen.OneSession(9999), Screen.StudySetup(9999), Screen.Section(item.id, 9999), Screen.LiveLesson(lesson = 9999), Screen.Readiness(9999, 9999),
        )
    }
    private fun visitAll(theme: ThemeMode? = null) {
        start(); graph.profiles.update { it.copy(theme = theme) }; val key = Regex("""[a-z]+[A-Za-z]*(\.[A-Za-z]+)+""")
        for (screen in screens()) {
            try { ui.runOnIdle { nav.go(screen) }; ui.waitForIdle() } catch (e: Throwable) { throw AssertionError("$screen", e) }
            val shown = texts(); assertTrue(shown.count { it.isNotBlank() } > 1, "$screen shows only $shown"); assertEquals(emptyList(), shown.filter { key.matches(it) || "{" in it }, "$screen")
        }
    }
    @Test fun `on a phone`() = visitAll()
    @Test fun `in the dark`() = visitAll(ThemeMode.dark)
    @Test @Config(qualifiers = "w1200dp-h800dp-mdpi") fun `on a tablet`() = visitAll()
    @Test @Config(qualifiers = "w915dp-h412dp-xhdpi") fun `on a phone held sideways`() = visitAll()
    /** At a text size and a width that musicians do set, in every language: no word is divided for want of room, no text is squeezed out of sight. */
    private fun readable(font: Float) {
        RuntimeEnvironment.setFontScale(font); start(); val broken = mutableSetOf<String>(); val screens = screens().filterNot { "9999" in "$it" }
        for (lang in Lang.all) { graph.profiles.update { it.copy(lang = lang) }; for (screen in screens) {
            ui.runOnIdle { nav.go(screen) }; ui.waitForIdle()
            ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
                val laid = mutableListOf<TextLayoutResult>().also { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(it) }.single(); val words = laid.layoutInput.text.text
                val cut = (0..<laid.lineCount - 1).any { val end = laid.getLineEnd(it); words[end - 1].isLetter() && words[end].isLetter() && !Character.isIdeographic(words[end].code) }
                if (cut || words.isNotEmpty() && (laid.size.width == 0 || laid.size.height + 2 < laid.multiParagraph.height)) broken += "${lang.code} $screen: $words"
            }
        } }
        assertEquals(emptySet(), broken)
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w360dp-h780dp-xhdpi") fun `readable in large text`() = readable(1.3f)
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w320dp-h700dp-xhdpi") fun `readable on a narrow screen`() = readable(1f)
    @Test fun `in every language`() { start(); for (lang in Lang.all) { graph.profiles.update { it.copy(lang = lang) }; for (screen in listOf(Screen.Library, Screen.Progress, Screen.Settings(), Screen.Today())) { ui.runOnIdle { nav.go(screen) }; ui.waitForIdle() }; assertTrue(shows(I18n.of(lang)("nav.today")), "$lang") } }
}
