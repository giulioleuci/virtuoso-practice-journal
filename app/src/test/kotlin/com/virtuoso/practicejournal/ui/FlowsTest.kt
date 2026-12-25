package com.virtuoso.practicejournal.ui

import android.app.Application
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.virtuoso.practicejournal.Virtuoso
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Tab
import com.virtuoso.practicejournal.core.ui.Visit
import com.virtuoso.practicejournal.fixture
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What a musician does every day, tapped through on the real screens. */
class FlowsTest : UiTest() {
    private fun theme() = journal.tasks.active("{date} = ?", today()).first { it.title.startsWith("Ballade — first theme") }

    @Test fun `a new user is welcomed, then sees an empty day`() {
        start(journal = null)
        assertTrue(shows("Welcome"), "English until another language is picked")
        choose("Choose your language", "🇮🇹  Italiano"); assertTrue(shows("Benvenuto")); choose("Scegli la lingua", "🇺🇸  English (US)"); tap("Continue"); write("What should we call you?", "Ada"); tap("Continue")
        tap("Performances: concerts, exams and auditions"); tap("Continue")
        tap("Piano"); write("New theory subject…", "Counterpoint"); tap("Add theory subject"); tap("Begin")
        assertTrue(shows("Hello, Ada")); assertEquals(listOf("Counterpoint", "Piano"), journal.subjects.active().map { it.name }.sorted()); assertEquals("Ada", journal.profile.value!!.name)
        assertEquals(listOf(Feature.performances), journal.profile.value!!.hiddenFeatures); assertTrue(shows("Lessons"))
    }

    @Test fun `a task is logged, and its session deleted`() {
        start(); val task = theme(); val before = journal.sessions.count()
        tap("Log: ${task.title}"); tap("Save session"); assertEquals(before, journal.sessions.count(), "saved without an answer")
        tap("4 — Secure"); tap("Save session")
        assertTrue(shows("Session saved")); assertEquals(before + 1, journal.sessions.count()); assertTrue(journal.tasks[task.id]!!.done)
        val session = journal.sessions[journal.sessions.ids().max()]!!; assertEquals(4, session.marks.single().confidence); assertEquals(task.id, session.taskId)
        tap("Open session"); tap("Delete session"); tap("Delete")
        assertEquals(before, journal.sessions.count()); assertFalse(journal.tasks[task.id]!!.done)
    }

    @Test fun `a page being left takes no more taps and does not say that its record is gone`() {
        start(Screen.History()); val id = journal.sessions.ids().max(); ui.runOnIdle { nav.go(Screen.Library); nav.go(Screen.OneSession(id)) }; ui.waitForIdle()
        tap("Delete session"); ui.mainClock.autoAdvance = false; tap("Delete"); ui.mainClock.advanceTimeBy(48)
        assertNull(journal.sessions[id]); assertFalse(shows("Session not found."))
        ui.mainClock.autoAdvance = true; ui.runOnIdle { nav.go(Screen.NewTask()) }; ui.waitForIdle(); val before = nav.visits.dropLast(1)
        ui.mainClock.autoAdvance = false; repeat(2) { ui.onNodeWithText("Cancel").performClick(); ui.mainClock.advanceTimeBy(32) }; ui.mainClock.autoAdvance = true; ui.waitForIdle()
        assertEquals(before, nav.visits.toList())
    }

    @Test fun `a sheet goes at once with the page it belongs to`() {
        start(); tap("Log: ${theme().title}"); tap("4 — Secure"); tap("Save session"); assertTrue(shows("Session saved"))
        ui.mainClock.autoAdvance = false; tap("Open session"); ui.mainClock.advanceTimeBy(48); assertFalse(shows("Session saved")); assertTrue(nav.screen is Screen.OneSession)
    }

    @Test fun `what was typed in the log is still there after leaving it`() {
        start(); val task = theme()
        tap("Log: ${task.title}"); tap("2 — Hardly secure"); ui.runOnIdle { nav.back() }; ui.waitForIdle()
        assertTrue(shows("Log: ${task.title}")); tap("Log: ${task.title}"); tap("Save session")
        assertEquals(2, journal.sessions[journal.sessions.ids().max()]!!.marks.single().confidence)
    }

    @Test fun `practice mode ends in a session`() {
        start(); val task = theme(); tap("Start practice: ${task.title}"); assertTrue(shows("Close practice mode"))
        tap("Outcome"); tap("5 — Very secure"); tap("Finish & log session"); assertEquals(Screen.Log(task.id, true), nav.screen)
        tap("Save session"); assertEquals(5, journal.sessions[journal.sessions.ids().max()]!!.marks.single().confidence)
    }

    @Test fun `a task is added, renamed, ticked off and deleted`() {
        start(Screen.NewTask())
        tap("Add task"); assertTrue(nav.screen is Screen.NewTask, "added without a subject")
        choose("Subject", "Piano"); tap("Free task"); write("Title", "Sight-reading"); tap("Add task")
        val task = journal.tasks.active("{title} = ?", "Sight-reading").single(); assertEquals(today(), task.date)
        ui.runOnIdle { nav.go(Screen.EditTask(task.id)) }; ui.waitForIdle(); write("Title", "Sight-reading, grade 5"); tap("Save"); assertEquals("Sight-reading, grade 5", journal.tasks[task.id]!!.title)
        val open = journal.tasks.active("{date} = ?", today()).first { !it.done && it.title.startsWith("Hanon") }; ui.runOnIdle { nav.go(Screen.Today()) }; ui.waitForIdle()
        tap("Mark complete"); assertTrue(journal.tasks[open.id]!!.done)
    }

    @Test fun `a changed form asks before it is left, an untouched one closes at once`() {
        start(); go(Screen.NewTask()); back(); assertTrue(nav.screen is Screen.Today)
        go(Screen.NewTask()); tap("Free task"); write("Title", "Sight-reading"); back(); assertTrue(shows("Discard changes?"))
        tap("Keep editing"); assertTrue(nav.screen is Screen.NewTask); assertTrue(shows("Sight-reading")); tap("Cancel"); tap("Discard"); assertTrue(nav.screen is Screen.Today)
        go(Screen.Collections(CollectionKind.collection)); tap("New collection"); tap("Cancel"); assertFalse(shows("Discard changes?")); assertFalse(shows("Create collection"))
        tap("New collection"); write("Name", "Encores"); tap("Close"); tap("Keep editing"); assertTrue(shows("Encores"))
        ui.onAllNodesWithText("New collection").onLast().performTouchInput { swipeDown(endY = 2000f) }; ui.waitForIdle(); tap("Keep editing"); assertTrue(shows("Encores"), "dragged away"); tap("Cancel"); tap("Discard"); assertFalse(shows("Encores"))
        tap("New collection"); ui.onAllNodesWithText("New collection").onLast().performTouchInput { swipeDown(endY = 2000f) }; ui.waitForIdle(); assertFalse(shows("Create collection"))
    }
    @Test fun `each tab keeps its pages, and Back ends on Today`() {
        start(); val piece = journal.library.rows().first { it.title.startsWith("Ballade No. 1") }; go(Screen.Item(piece.id)); assertEquals(Tab.today, nav.tab)
        ui.runOnIdle { nav.show(Tab.library) }; ui.waitForIdle(); write("Title or composer…", "ballade"); go(Screen.Item(piece.id)); ui.runOnIdle { nav.show(Tab.today) }; ui.waitForIdle(); assertEquals(Screen.Item(piece.id), nav.screen)
        ui.runOnIdle { nav.show(Tab.today) }; ui.waitForIdle(); assertTrue(nav.screen is Screen.Today)
        ui.runOnIdle { nav.show(Tab.library) }; ui.waitForIdle(); assertEquals(Screen.Item(piece.id), nav.screen); back(); assertEquals(Screen.Library, nav.screen); assertTrue(shows("ballade"), "the search is forgotten")
        back(); assertEquals(Tab.today, nav.tab); assertFalse(stays())
        go(Screen.Item(piece.id)); ui.runOnIdle { nav.show(Tab.library); nav.open(Screen.Today(today())) }; ui.waitForIdle(); assertEquals(listOf(Screen.Today(today())), nav.visits.map { (it as Visit).screen })
    }
    @Test @Config(qualifiers = "w1200dp-h800dp-mdpi") fun `the sidebar asks too`() {
        start(Screen.NewTask()); tap("Free task"); write("Title", "Sight-reading"); tap("Library"); assertTrue(nav.screen is Screen.NewTask); tap("Discard"); assertTrue(nav.screen is Screen.Library)
    }

    @Test fun `a piece is added to the library and found there`() {
        start(Screen.Library)
        tap("Add to library"); choose("Subject", "Piano"); write("Title", "Clair de lune"); tap("Save to library")
        val item = journal.library.active("{title} = ?", "Clair de lune").single(); assertEquals(LibraryKind.piece, item.kind)
        write("Title or composer…", "clair"); assertTrue(shows("Clair de lune")); assertFalse(shows("Ballade No. 1", false))
    }

    @Test fun `questions are answered on their page, and Back returns to it from a piece`() {
        start(Screen.Lessons); tap("Recap"); assertTrue(nav.screen is Screen.Questions); val open = graph.questionModels.waiting(journal.library.rows().first { it.title.startsWith("Ballade No. 1") }.subjectId).value; assertTrue(open > 0)
        tap("Ballade No. 1", false); tap("Open in library"); assertTrue(nav.screen is Screen.Item); back(); assertTrue(nav.screen is Screen.Questions); assertTrue(shows("Open in library"))
    }

    @Test fun `a long list of choices is searched`() {
        graph.backup.import(fixture()); val subject = journal.subjects.ids().first(); repeat(20) { journal.library.add(LibraryItem(subjectId = subject, title = "Study $it", kind = LibraryKind.piece, composer = "Composer $it", createdAt = 0)) }
        start(Screen.Library, null); tap("Filters"); tap("Author"); write("Search", "composer 17"); assertFalse(shows("Composer 3")); tap("Composer 17"); tap("Done"); assertTrue(shows("Study 17")); assertFalse(shows("Study 3"))
    }

    @Test fun `a lesson is written and its homework becomes a task`() {
        start(); val rec = journal.recurrences.active().first(); ui.runOnIdle { nav.go(Screen.LiveLesson(recurrence = rec.id, date = today())) }; ui.waitForIdle()
        write("Homework", "Learn the coda"); tap("Finish lesson")
        val homework = journal.assignments.rows("{text} = ?", "Learn the coda").single(); assertEquals(today(), journal.lessons[homework.lessonId]!!.date)
        ui.runOnIdle { nav.go(Screen.Homework) }; ui.waitForIdle(); val more = journal.tasks.count()
        tap("Make task"); tap("Today"); tap("Create task"); assertEquals(more + 1, journal.tasks.count())
    }

    @Test fun `settings are kept, and a wipe starts over`() {
        start(Screen.Settings())
        tap("Hide hero quote"); assertEquals(true, journal.profile.value!!.hideHeroQuote); tap("Name"); write("Name", "Clara"); tap("Save"); assertEquals("Clara", journal.profile.value!!.name)
        tap("Delete all data"); write("Type DELETE to confirm.", "delete"); assertNotNull(journal.profile.value); write("Type DELETE to confirm.", "DELETE"); tap("Confirm")
        assertNull(journal.profile.value); assertEquals(0, journal.sessions.count()); assertTrue(shows("Welcome")); assertFalse(shows("Settings"))
    }

    @Test fun `performances are switched off, and nothing leads to them`() {
        start(Screen.Library); assertTrue(shows("Events")); val event = graph.performances.active().first(); nav.go(Screen.Event(event.id)); ui.waitForIdle(); assertTrue(shows(event.name))
        nav.go(Screen.Settings()); ui.waitForIdle(); tap("Performances: concerts, exams and auditions"); assertEquals(listOf(Screen.Library, Screen.Settings()), nav.visits.map { (it as Visit).screen })
        nav.back(); ui.waitForIdle(); assertFalse(shows("Events")); tap("Repertoire"); assertFalse(shows("Performances")); assertNotNull(graph.performances[event.id])
    }

    @Test fun `lessons are switched off, and the questions for the teacher with them`() {
        val lesson = "Lessons: schedule, homework and questions for the teacher"; val piece = "Ballade No. 1"
        start(Screen.Library); assertTrue(shows("Lessons")); assertTrue(shows("Ask the teacher", false)); val item = journal.library.rows().first { it.title.startsWith(piece) }
        nav.go(Screen.Item(item.id, ItemTab.questions)); nav.go(Screen.Lessons); nav.go(Screen.Settings()); ui.waitForIdle(); val kept = journal.helpRequests.count(); assertTrue(kept > 0)
        tap(lesson); assertFalse(shows("Lessons")); assertEquals(listOf(Screen.Library, Screen.Item(item.id, ItemTab.questions), Screen.Settings()), nav.visits.map { (it as Visit).screen })
        nav.back(); ui.waitForIdle(); assertFalse(shows("Questions")); assertTrue(shows("Studying this material")); nav.back(); ui.waitForIdle(); assertFalse(shows("Ask the teacher", false))
        nav.go(Screen.Log()); ui.waitForIdle(); assertFalse(shows("Ask the teacher")); nav.go(Screen.Print()); ui.waitForIdle(); assertFalse(shows("Since the last lesson")); assertFalse(shows("Assignment notes"))
        nav.go(Screen.Today()); ui.waitForIdle(); assertFalse(shows("Teacher's answers")); assertEquals(kept, journal.helpRequests.count())
        nav.go(Screen.Settings()); ui.waitForIdle(); tap(lesson); assertTrue(shows("Lessons"))
    }

    @Test fun `a backup imported at the first launch ends it`() {
        val file = Uri.parse("content://files/backup.json"); val resolver = ApplicationProvider.getApplicationContext<Application>().contentResolver
        val picker = object : ActivityResultRegistry(), ActivityResultRegistryOwner {
            override val activityResultRegistry get() = this
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) { dispatchResult(requestCode, file) }
        }
        ui.setContent { CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) { Virtuoso(graph) } }
        tap("Continue"); shadowOf(resolver).registerInputStream(file, "{}".byteInputStream()); tap("Import backup"); assertTrue(shows("Invalid file")); assertTrue(shows("What should we call you?"))
        shadowOf(resolver).registerInputStream(file, fixture().byteInputStream()); tap("Import backup")
        assertFalse(shows("What should we call you?")); assertTrue(shows("Today")); assertTrue(journal.sessions.count() > 0)
    }

    @Test fun `whoever cannot read the language picked goes back to English`() {
        start(Screen.Settings()); choose("Choose your language", "🇨🇳  简体中文"); assertTrue(shows("设置")); assertEquals("zh", journal.profile.value!!.lang.code)
        tap("Switch interface to English"); assertTrue(shows("Settings")); assertEquals("en", journal.profile.value!!.lang.code)
    }

    @Test fun `the free metronome is set up in one sheet`() {
        start(Screen.Metronome); tap("Click options: 1 · Simple · Every beat"); tap("3"); assertFalse(shows("Dotted half note"), "a note value means nothing without a target"); tap("Close"); assertTrue(shows("Click options: 3 · Simple · Every beat"))
    }

    @Test fun `the tuner takes another A, keeps it as a preset and starts again from 440`() {
        start(); graph.profiles.update { it.copy(lang = Lang.find("it")!!) }; ui.waitForIdle(); tap("Accordatore"); assertTrue(shows("La4 = 440 Hz")); assertTrue(shows("Suona il La · 440 Hz"))
        tap("Diapason: 440 Hz"); tap("415 Hz"); tap("1 Hz in meno"); assertTrue(shows("Suona il La · 414 Hz")); write("Nome del preset", "Organo"); tap("Salva attuale"); assertTrue(shows("Organo")); assertEquals(414, graph.metronomeModels.pitches.single().hz)
        ui.onAllNodes(hasContentDescription("Chiudi") and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle(); assertTrue(shows("La4 = 414 Hz"))
        tap("Chiudi"); tap("Accordatore"); assertTrue(shows("La4 = 440 Hz"))
    }

    @Test fun `Today follows the day when it turns with the app open`() {
        start(); val title = journal.tasks.active("{date} = ?", today()).first { !it.done }.title; assertTrue(shows("Log: $title"))
        val tomorrow = System.currentTimeMillis() + 86_400_000; app.clock = { tomorrow }
        journal.tasks.deleteWhere("{date} = ?", today()); journal.tasks.add(Task(subjectId = journal.subjects.ids().first(), title = "Only tomorrow", date = today(), createdAt = now()))
        ui.mainClock.advanceTimeBy(61_000); ui.waitForIdle()
        assertTrue(shows("Log: Only tomorrow")); assertFalse(shows("Log: $title"))
    }
}
