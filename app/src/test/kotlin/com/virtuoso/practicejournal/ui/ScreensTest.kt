package com.virtuoso.practicejournal.ui

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.ThemeMode
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.monthStart
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.en
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.answerMaestro
import com.virtuoso.practicejournal.feature.maestro.connectMaestro
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.state.Stand
import com.virtuoso.practicejournal.feature.planning.state.PlanView
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Opens every screen: none may fail, stay empty or show the name of a missing text. */
class ScreensTest : UiTest() {
    private fun screens(): List<Screen> {
        val d = journal; val item = d.library.rows().first { it.title.startsWith("Ballade") }; val task = d.tasks.active("{date} = ?", today()).first { it.linkType != null }
        val event = d.performances.rows().first(); val section = d.segments.active("{itemId} = ?", item.id).first(); val recurrence = d.recurrences.active().first()
        // A programme with theory in it, followed by a group of a routine.
        val theory = d.library.active().first { it.kind == LibraryKind.theory }.id; graph.performances.save(event, graph.performances.programmeIds(event.id) + theory)
        d.studyRoutines.active().last().let { r -> d.studyRoutines.put(r.copy(groups = r.groups.map { if (it.name == "Repertoire review") it.copy(eventId = event.id) else it })) }
        return listOf(Screen.Today()) + PlanTab.entries.map { Screen.Plan(it) } + ItemTab.entries.map { Screen.Item(item.id, it) } + listOf(
            Screen.NewTask(), Screen.NewTask(repeats = true), Screen.NewTask(today(), TaskPrefill(item, listOf(section.id))), Screen.NewTask(today(), TaskPrefill(items = listOf(Picked(item.id), Picked(theory)))), Screen.NewTask(prefill = TaskPrefill(title = "Ear training")), Screen.EditTask(task.id), Screen.EditSeries(d.series.rows().first().id), Screen.Routine(), Screen.Routine(d.studyRoutines.active().first().id),
            Screen.Library, Screen.Section(item.id, section.id), Screen.Collections(), Screen.OneCollection(d.collections.active().first().id), Screen.Repertoire, Screen.Performances, Screen.Event(event.id), Screen.Rehearsal(event.id), Screen.Routine(event = event.id), Screen.Routine(d.studyRoutines.active().last().id),
            Screen.Readiness(event.id, theory), Screen.Readiness(event.id, d.performanceItems.rows("{eventId} = ?", event.id).first().itemId), Screen.Lessons, Screen.LiveLesson(lesson = d.lessons.active().first().id), Screen.LiveLesson(recurrence = recurrence.id, date = today()), Screen.PrepareLesson(recurrence.id, today()), Screen.Homework,
            Screen.Metronome, Screen.Rhythms, Screen.Progress, Screen.History(), Screen.Log(), Screen.Log(task.id), Screen.OneSession(d.sessions.ids().last()), Screen.Print(), Screen.Settings(), Screen.Settings("preferences"), Screen.MaestroHome, Screen.Maestro, Screen.MaestroBehaviour, Screen.FromText(), Screen.FromText(9999), Screen.Suggested(null, 1), Screen.StudySetup(), Screen.StudySetup(item.subjectId), Screen.Today(practice = task.id), Screen.Today(shiftDay(today(), 1)),
            Screen.EditItem(), Screen.EditItem(item.id, item.kind), Screen.EditEvent(), Screen.EditEvent(event.id), Screen.EditTeacher(), Screen.EditTeacher(recurrence.id), Screen.Questions(), Screen.Questions(item.subjectId),
            // Things that no longer exist.
            Screen.EditItem(9999), Screen.EditEvent(9999), Screen.EditTeacher(9999),
            Screen.Item(9999), Screen.EditTask(9999), Screen.EditSeries(9999), Screen.Routine(9999), Screen.OneCollection(9999), Screen.Event(9999), Screen.Rehearsal(9999), Screen.Log(9999), Screen.OneSession(9999), Screen.StudySetup(9999), Screen.Section(item.id, 9999), Screen.LiveLesson(lesson = 9999), Screen.PrepareLesson(9999, today()), Screen.Readiness(9999, 9999),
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
    private fun readable(font: Float, only: Screen? = null) {
        RuntimeEnvironment.setFontScale(font); start(); val broken = mutableSetOf<String>(); val screens = only?.let(::listOf) ?: screens().filterNot { "9999" in "$it" }
        fun read(name: String) {
            ui.waitForIdle()
            ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
                val laid = mutableListOf<TextLayoutResult>().also { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(it) }.single(); val words = laid.layoutInput.text.text
                val cut = (0..<laid.lineCount - 1).any { val end = laid.getLineEnd(it); words[end - 1].isLetter() && words[end].isLetter() && !Character.isIdeographic(words[end].code) }
                if (cut || words.isNotEmpty() && (laid.size.width == 0 || laid.size.height + 2 < laid.multiParagraph.height)) broken += "$name: $words"
            }
        }
        app.release = { "v10.20.30" }
        for (lang in Lang.all) {
            graph.profiles.update { it.copy(lang = lang) }; for (screen in screens) { ui.runOnIdle { nav.go(screen) }; read("${lang.code} $screen") }
            // The tabs that have no place in the bar.
            if (only == null) { ui.runOnIdle { nav.go(Screen.Today()) }; tap(I18n.of(lang)("nav.more")); read("${lang.code} more"); tap(I18n.of(lang)("nav.performances")) }
            // What opens over a page or inside it.
            if (only == null) I18n.of(lang).let { t ->
                go(Screen.Today()); graph.library.active().first { it.title.startsWith("Ballade") }.let { piece ->
                    go(Screen.Library); tap("${t("study.practice")}: ${piece.title}"); assertTrue(shows(t("study.planned"))); read("${lang.code} sections"); tap(t("study.whole")); ui.onAllNodes(hasText(t("study.practice")) and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle()
                    assertTrue(shows(t("study.changeTitle"))); read("${lang.code} change"); tap(t("study.another")); tap(t("practice.close"))
                }
                go(Screen.EditItem(kind = LibraryKind.technique)); tap(t("technique.row")); tap(t("technique.family.cadence")); read("${lang.code} key"); tap(t("technique.minor")); read("${lang.code} minor key"); tap(t("technique.everyKey")); read("${lang.code} every key")
                go(Screen.Today()); graph.tasks.on(today()).first { it.title.startsWith("Ballade — introduction done") }.let { task ->
                    tap("${t("common.more")}: ${task.title}"); read("${lang.code} menu"); tap(t("task.details")); assertTrue(shows(t("task.toStudy"))); read("${lang.code} detail"); tap(t("common.close"))
                    tap("${t("common.more")}: ${task.title}"); tap(t("session.delete")); assertTrue(shows(t("task.deleteSessionTitle"))); read("${lang.code} last session"); tap(t("common.cancel"))
                }
                go(Screen.Today(practice = graph.tasks.on(today()).first { it.title.startsWith("Ballade — first theme") }.id)); tap(t("log.noteShort")); assertTrue(shows(t("practice.allNotes"))); read("${lang.code} note"); tap(t("schedule.done")); tap(t("practice.close"))
                go(Screen.NewTask(prefill = TaskPrefill(graph.library.active().first { it.title.startsWith("Ballade") }))); tap(t("pick.addMore")); read("${lang.code} materials"); tap(t("newMaterial.title")); read("${lang.code} new material"); ui.onAllNodes(hasContentDescription(t("common.close"))).onLast().performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle(); tap(t("schedule.done"))
                tap(t("task.tempoAndMethods")); read("${lang.code} tempo"); tap(t("schedule.done")); tap(t("common.cancel"))
                graph.planningModels.view = PlanView.calendar; go(Screen.Plan()); read("${lang.code} calendar"); graph.planningModels.view = PlanView.list
                go(Screen.Plan(PlanTab.series)); tap("${t("common.more")}: ${graph.tasks.series().first { !graph.tasks.isOver(it) }.title}"); read("${lang.code} series menu"); tap(t("pause.suspend")); read("${lang.code} suspend"); tap(t("common.cancel"))
                graph.tasks.series().first { !graph.tasks.isOver(it) }.let { root -> val owner = listOf(TempoOwner(OwnerKind.recurrence, root.id)); graph.routines.pause(owner, Pause(shiftDay(today(), 1), shiftDay(today(), 9)), emptySet()); read("${lang.code} paused"); graph.routines.pause(owner, null, emptySet()) }
                tap("${t("common.more")}: ${graph.tasks.series().first { !graph.tasks.isOver(it) }.title}"); tap(t("series.end")); read("${lang.code} series end"); tap(t("common.cancel"))
                go(Screen.OneSession(journal.sessions.ids().max())); tap(t("common.edit")); read("${lang.code} session"); tap(t("common.cancel"))
                go(Screen.Routine(event = journal.performances.rows().first().id)); tap(t("routine.groups")); read("${lang.code} groups"); back()
                go(Screen.Event(journal.performances.rows().first().id)); tap(t("common.delete")); assertTrue(shows(t("event.routineGoesOn"))); tap(t("event.routineGivesUp")); read("${lang.code} deletion"); tap(t("common.cancel"))
                journal.performances.ids().first { graph.performances.programmeIds(it).size > 2 }.let { event ->
                    go(Screen.EditEvent(event)); tap(t("performances.order")); read("${lang.code} order"); tap(t("draw.add")); read("${lang.code} draw"); ui.onAllNodes(hasText(t("common.cancel")) and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle(); tap(t("common.cancel"))
                    go(Screen.Rehearsal(event)); tap(t("practice.start")); tap(t("rehearsal.next")); read("${lang.code} rehearsal"); tap(t("rehearsal.stop")); read("${lang.code} rehearsed"); tap(t("common.cancel")); tap(t("form.discard"))
                }
                app.answerMaestro(); app.connectMaestro(); graph.maestroModels.limit(Limits(50)); graph.maestroModels.main.agree(false); go(Screen.Today()); assertTrue(shows("Maestro AI: ${t("maestro.connect", "name" to "Maestro AI")}")); go(Screen.MaestroBehaviour); listOf("every", "advice", "reviews", "routine", "more", "you").forEach { tap(t("maestro.how.part.$it")) }; read("${lang.code} how Maestro behaves"); tap(t("maestro.how.q.goal")); read("${lang.code} a question about oneself"); tap(t("common.cancel")); go(Screen.MaestroHome); assertTrue(shows(t("maestro.connectHint"))); read("${lang.code} Maestro page to connect"); go(Screen.Maestro); read("${lang.code} Maestro to connect")
                tap(t("maestro.test")); assertTrue(shows(t("maestro.consent.adult"))); read("${lang.code} consent"); tap(t("maestro.consent.adult")); tap(t("maestro.consent.agree")); ui.waitUntil(5000) { graph.maestroModels.stand == Stand.works }; read("${lang.code} Maestro"); tap(t("maestro.about")); read("${lang.code} about oneself"); tap(t("common.cancel"))
                go(Screen.Log(graph.tasks.on(today()).first { !it.done }.id)); tap(t("maestro.tell")); read("${lang.code} telling"); tap(t("common.close")); go(Screen.Event(graph.performances.upcoming(today()).first { it.pieces.isNotEmpty() }.event.id)); tap(t("maestro.review.first")); ui.waitUntil(5000) { graph.maestroModels.waiting == null }; assertTrue(shows(t("maestro.review.make"))); read("${lang.code} what first"); tap(t("common.close"))
                go(Screen.Today()); tap("Maestro AI: ${graph.maestroModels.row!!.text}"); ui.waitUntil(5000) { graph.maestroDesk.advice(null) != null }; assertTrue(shows(t("maestro.byAi"))); read("${lang.code} advice"); tap(t("common.close"))
                go(Screen.MaestroHome); read("${lang.code} Maestro page"); tap(t("maestro.review.title"), exact = false); assertTrue(shows(t("maestro.review.window"))); read("${lang.code} days to read"); if (shows(t("maestro.ask"))) tap(t("maestro.ask")); ui.waitUntil(5000) { graph.maestroDesk.review(graph.maestroModels.recent) != null }; assertTrue(shows(t("maestro.review.next"))); read("${lang.code} review"); tap(t("common.close"))
                go(Screen.Plan(PlanTab.routines)); read("${lang.code} routines"); ui.onAllNodes(hasText(t("maestro.review.routine")) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle(); ui.waitUntil(5000) { graph.maestroModels.waiting == null }; read("${lang.code} a routine read"); tap(t("common.close"))
                graph.library.active().first().let { go(Screen.Item(it.id)); read("${lang.code} a material to ask about"); tap(t("maestro.askTask", "name" to "Maestro AI")); assertTrue(shows("${it.title}: ")) }
                go(Screen.Homework); if (shows(t("maestro.propose"))) tap(t("maestro.propose")); ui.waitUntil(5000) { graph.maestroModels.waiting == null }; assertTrue(shows(t("maestro.proposes", "name" to "Maestro AI"))); read("${lang.code} proposal")
                graph.maestroModels.run { saveKey(Provider.openrouter, "another-made-up"); quick.choose(Provider.openrouter); quick.setModel("a/b:free"); quick.agree(true) }; go(Screen.Maestro); tap(t("maestro.jobs")); assertTrue(shows(t("maestro.job.quick"))); read("${lang.code} quick decisions")
                go(Screen.Homework); ui.onAllNodes(hasContentDescription(t("common.edit"), substring = true)).onFirst().performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle(); assertTrue(shows(t("homework.recognize"))); read("${lang.code} recognize"); graph.maestroModels.quick.choose(null)
                go(Screen.EditItem(kind = LibraryKind.piece)); tap(t("maestro.score")); read("${lang.code} a score"); tap(t("common.close")); go(Screen.FromText()); tap(t("maestro.text.options")); read("${lang.code} a text"); ui.runOnIdle { graph.maestroModels.compose(null).ask("A new piece") }; ui.waitForIdle(); ui.waitUntil(5000) { graph.maestroModels.waiting == null }; assertTrue(shows(t("maestro.text.again"))); read("${lang.code} suggestions"); go(Screen.FromText(question = true)); read("${lang.code} a question"); ui.runOnIdle { graph.maestroModels.compose(null, true).ask("How is it going?") }; ui.waitForIdle(); ui.waitUntil(5000) { graph.maestroModels.waiting == null }; assertTrue(shows(t("maestro.askAgain"))); read("${lang.code} an answer"); go(Screen.MaestroPasts); assertTrue(shows(t("maestro.past.kept"))); read("${lang.code} the history"); graph.maestroModels.pasts.map { graph.maestroModels.past(it)!! }.distinctBy(graph.maestroModels::kindOf).also { assertEquals(5, it.size) }.forEach { go(Screen.MaestroPast(it.at)); read("${lang.code} ${graph.maestroModels.kindOf(it)} of the history") }; graph.maestroModels.removeKey(Provider.google); graph.profiles.update { it.show(Feature.maestro, false) }
                graph.settingsModels.updates?.let { updates ->
                    runBlocking { updates.check() }; assertTrue(shows(t("update.ignore"))); read("${lang.code} update"); updates.close()
                    updates.atLaunch = false; runBlocking { updates.check() }; assertTrue(shows(t("update.notNow"))); read("${lang.code} update asked for"); updates.close(); updates.atLaunch = true
                }
            }
        }
        assertEquals(emptySet(), broken)
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w411dp-h914dp-420dpi", fontScale = 1.25f) fun `the date and the tools of the day share one line on a Pixel 7a`() {
        start(); val date = formatDate(today(), Lang.en, DateStyle.weekdayLong)
        val middles = listOf("Previous day", date, "Next day", "Log session", "Metronome", "Tuner").map { ui.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot.center.y }
        assertTrue(middles.max() - middles.min() < 2f, "$middles")
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w360dp-h780dp-xhdpi") fun `readable in large text`() = readable(1.3f)
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w320dp-h700dp-xhdpi") fun `readable on a narrow screen`() = readable(1f)
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w840dp-h1280dp-xhdpi") fun `readable in the sidebar`() = readable(1.3f, Screen.Today())
    @Test @Config(qualifiers = "w899dp-h900dp-mdpi") fun `the plan has its two views one at a time`() { start(Screen.Plan()); assertFalse(shows("Next month")); tap("Calendar"); assertTrue(shows("Next month")); tap("List"); assertFalse(shows("Next month")) }
    @Test @Config(qualifiers = "w900dp-h900dp-mdpi") fun `the plan has its two views side by side`() {
        start(Screen.Plan()); assertTrue(shows("Next month")); assertFalse(shows("Calendar")); val day = shiftDay(today(), 1)
        val label = formatDate(day, Lang.en, DateStyle.long); if (monthStart(day) != monthStart(today())) tap("Next month")
        tap(label, exact = false); assertTrue(shows("Remove ${formatDate(day, Lang.en, DateStyle.medium)}")); tap("New task"); assertEquals(day, (nav.screen as Screen.NewTask).date); back()
        tap(label, exact = false); assertFalse(shows("Remove ${formatDate(day, Lang.en, DateStyle.medium)}"))
    }
    @Test fun `in every language`() { start(); for (lang in Lang.all) { graph.profiles.update { it.copy(lang = lang) }; for (screen in listOf(Screen.Library, Screen.Progress, Screen.Settings(), Screen.Today())) { ui.runOnIdle { nav.go(screen) }; ui.waitForIdle() }; assertTrue(shows(I18n.of(lang)("nav.today")), "$lang") } }
}
