package com.virtuoso.practicejournal.ui

import android.app.Application
import android.net.Uri
import android.view.KeyEvent
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.virtuoso.practicejournal.BuildConfig
import com.virtuoso.practicejournal.Virtuoso
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.ProgrammeDraw
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Tab
import com.virtuoso.practicejournal.core.ui.Visit
import com.virtuoso.practicejournal.core.ui.rememberNav
import com.virtuoso.practicejournal.en
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.answerMaestro
import com.virtuoso.practicejournal.feature.maestro.connectMaestro
import com.virtuoso.practicejournal.feature.maestro.domain.Call
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.fixture
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** What a musician does every day, tapped through on the real screens. */
class FlowsTest : UiTest() {
    private fun menu(task: Task, entry: String) { tap("More: ${task.title}"); tap(entry) }
    private fun theme() = journal.tasks.active("{date} = ?", today()).first { it.title.startsWith("Ballade — first theme") }

    @Test fun `a request near the monthly cap waits for a yes`() {
        start(); app.answerMaestro(); app.maestroStorage["spend"] = """{"month":"${today().take(7)}","usd":0.9}"""; app.connectMaestro(); graph.maestroModels.main.allowPaid(Provider.google, true); graph.maestroModels.main.setModel("gemini-3.1-pro-preview"); graph.maestroModels.limitSpend(1)
        go(Screen.Maestro); assertTrue(shows("This month: \$0.90 of \$1.00", exact = false))
        tap("Test: Texts"); assertTrue(shows("Send it?")); assertTrue(shows("you pass 80% of the cap of \$1.00", exact = false)); assertEquals(0, app.asked.size); tap("Send anyway"); ui.waitUntil(5000) { app.asked.size == 1 }
    }
    @Test fun `a switch of Maestro AI turns off the kind it names`() {
        start(); go(Screen.Settings()); tap("Maestro AI: advice from an AI model, with your own API key"); go(Screen.MaestroBehaviour); tap("Advice for today")
        mapOf("A tempo" to ProposalKind.tempo, "Methods" to ProposalKind.method, "Minutes" to ProposalKind.minutes).forEach { (words, kind) -> tap(words); assertFalse(kind in graph.maestroModels.behaviour.proposals, words) }
    }

    @Test fun `Maestro AI is switched on, connected, asked and followed`() {
        start(); app.answerMaestro(); val until = { words: String -> ui.waitUntil(5000) { shows(words, exact = false) } }
        assertFalse(shows("Maestro AI", exact = false)); go(Screen.Settings()); tap("Maestro AI: advice from an AI model, with your own API key"); tap("Maestro AI"); assertTrue(shows("To connect"))
        tap("Google (Gemini) · API key"); write("Google (Gemini) · API key", "with a space"); tap("Save"); assertTrue(wrong("This does not look like a key: 8 to 512 characters, without spaces")); write("Google (Gemini) · API key", "made-up-key-4f2a"); ui.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)).assertExists(); tap("Save")
        // A key saved leads to the consent, and the first thing asked for is the test.
        assertTrue(shows("Before connecting to Google (Gemini)")); tap("I am 18 or older, and I accept that this data is sent"); tap("Connect"); assertTrue(shows("••••••••4f2a")); assertTrue(shows("Not tested yet")); assertEquals(0, app.asked.size)
        tap("What it should know about you"); write("What it should know about you", "Sixth year"); tap("Save"); assertTrue(shows("Sixth year"))
        go(Screen.Today()); tap("Maestro AI: Advice for today"); until("The theme has stopped growing."); assertTrue(shows("Give it 25 min today")); assertTrue(shows("Written by an AI model from your data. It can be wrong."))
        tap("Add: Give it 25 min today", exact = false); val task = journal.tasks.active("{date} = ?", today()).first { t -> t.plan.any { it.minutes == 25 } }
        assertTrue("Ballade" in task.title); assertFalse(shows("Give it 25 min today")); tap("Start: Begin with this", exact = false); assertTrue(shows("Close practice mode") || shows("Pause") || shows("Start"))
        // The day as it is goes with the next question.
        go(Screen.Today()); tap("Maestro AI: ", exact = false); write("What is today like?", "Only 30 minutes"); tap("Ask again"); ui.waitUntil(5000) { graph.maestroModels.waiting == null }; assertTrue("Only 30 minutes" in app.asked.last().first.user && "Sixth year" in app.asked.last().first.user); tap("Close")
        // From what the analysis suggests to activities, with its words.
        go(Screen.Item(task.itemId!!, ItemTab.analysis)); tap("Analysis by Maestro AI"); until("Slow down the coda."); assertTrue(shows("Which fingering suits the last bars?")); tap("Ask: Which fingering suits the last bars?"); assertFalse(shows("Which fingering suits the last bars?")); assertEquals("Which fingering suits the last bars?", graph.questions.all().maxBy { it.id }.question)
        tap("Turn into tasks: Slow down the coda."); assertTrue((nav.screen as Screen.FromText).text!!.endsWith("Slow down the coda.")); assertTrue(shows("Slow down the coda.", exact = false)); back(); tap("Discard")
        // A session told in words waits in its log, to complete and save.
        go(Screen.Log(graph.tasks.on(today()).first { t -> !t.done && t.itemId != null && t.plan.count { it.segmentId != null } > 1 }.id)); tap("Tell how it went"); write("Tell how it went", "The first at 61, stiff hands"); tap("Fill in the log"); ui.waitUntil(5000) { !shows("Fill in the log") }; assertTrue(shows("61", exact = false)); assertTrue(shows("Only once", exact = false))
        // Whoever leaves before the answer is not found by it in the log of something else.
        val answers = app.reply; app.reply = { kotlinx.coroutines.awaitCancellation() }; tap("Tell how it went"); write("Tell how it went", "Anything"); tap("Fill in the log"); assertNotNull(graph.maestroModels.doing)
        ui.runOnIdle { nav.show(Tab.today) }; ui.waitUntil(5000) { graph.maestroModels.doing == null }; assertEquals(null, graph.maestroModels.told); app.reply = answers
        go(Screen.Homework); tap("Propose tasks"); until("Maestro AI proposes"); assertTrue(shows("Not in the library? Suggestions from the text")); val before = journal.tasks.ids().size; tap("Create 2 tasks"); assertEquals(before + 2, journal.tasks.ids().size)
        // Words not analysed yet are not lost by going back.
        go(Screen.Plan()); tap("Suggestions from a text"); write("Text", "Something else"); back(); assertTrue(shows("What you changed here has not been saved.")); tap("Discard"); assertFalse(nav.screen is Screen.FromText)
        // From words of one's own: saved as it is, changed first in its editor, or left out.
        go(Screen.Plan()); tap("Suggestions from a text"); write("Text", "Clementi, Sonatina, every day"); tap("Analyze"); until("New material"); tap("Save: New material, Sonatina in C"); val sonatina = graph.library.active().single { it.title == "Sonatina in C" }
        tap("Edit: New series, Sonatina in C — Exposition"); tap("Save"); until("Suggestions from a text"); assertEquals(1, graph.tasks.series().count { it.itemId == sonatina.id }); assertFalse(shows("New series"))
        tap("Discard: New routine, Mornings"); assertFalse(shows("New routine")); assertTrue(shows("Analyze again"))
        // A question is answered on a page of its own, with the pages it was looked up in.
        go(Screen.MaestroHome); tap("Ask a question", exact = false); tap("Search online"); assertTrue(graph.maestroModels.online); write("Question", "How is the Ballade going?"); app.page = { if ("list=search" in it) """{"query":{"search":[{"title":"Ballade No.1"}]}}""" else """{"query":{"pages":{"7":{"title":"Ballade No.1","extract":"In G minor."}}}}""" }
        app.reply = { ask -> if (ask.turns.isEmpty()) Reply.Calls(JsonPrimitive(""), listOf(Call("1", "look_up", JsonObject(mapOf("site" to JsonPrimitive("wikipedia"), "words" to JsonPrimitive("Ballade")))))) else Reply.Text("""{"reading":"It goes well.","suggestions":[]}""") }
        tap("Ask"); until("It goes well."); assertTrue(shows("Pages read") && shows("Ballade No.1")); assertFalse(shows("Suggestions: 0")); assertTrue(shows("Ask again"))
        // Taken off its page, an answer is in the history: a suggestion discarded before is changed and saved from there.
        tap("Clear from this page"); assertFalse(shows("It goes well.")); tap("History"); assertTrue(shows("It goes well.")); tap("Clementi, Sonatina, every day", exact = false); assertTrue(shows("Discarded")); tap("Edit: New routine, Mornings"); tap("Create routine"); until("Save again"); assertTrue(graph.routines.active().any { it.name == "Mornings" }); assertTrue(nav.screen is Screen.MaestroPast)
        // What went wrong with one text is not told on the page of another.
        app.reply = { Reply.Text("sorry") }; go(Screen.FromText(null)); write("Text", "Something else"); tap("Analyze again"); until("The answer could not be used")
        // Also told in a short message, which is gone here before looking at the other page.
        ui.runOnIdle { assertTrue("The answer could not be used" in graph.feedback.toasts.map { it.text }); graph.feedback.clear() }
        go(Screen.FromText(graph.lessons.assignments().first().id)); assertTrue(shows("Suggestions from a text")); assertFalse(shows("The answer could not be used"))
    }
    @Test fun `a new user is welcomed, then sees an empty day`() {
        start(journal = null)
        assertTrue(shows("Welcome"), "English until another language is picked")
        choose("Choose your language", "🇮🇹  Italiano"); assertTrue(shows("Benvenuto")); choose("Scegli la lingua", "🇺🇸  English (US)"); tap("Continue"); write("What should we call you?", "Ada"); tap("Continue")
        tap("Performances: concerts, exams and auditions"); tap("Continue"); tap("Easter Monday"); tap("Continue")
        tap("Piano"); write("New theory subject…", "Counterpoint"); tap("Add theory subject"); tap("Begin")
        assertEquals(listOf("Counterpoint", "Piano"), journal.subjects.active().map { it.name }.sorted()); assertEquals("Ada", journal.profile.value!!.name)
        assertEquals(listOf(Feature.performances), journal.profile.value!!.hiddenFeatures); assertEquals(listOf(Holiday.easterMonday), journal.profile.value!!.countedHolidays); assertTrue(shows("Lessons"))
    }

    @Test fun `practice from the library comes and goes without a trace, or ends on Today`() {
        start(Screen.Library); val piece = "Nocturne in E♭ major, Op. 9 No. 2"; val before = graph.tasks.on(today()).size
        tap("Practice: $piece"); assertTrue(shows("Finish & log session")); assertEquals(before + 1, graph.tasks.on(today()).size)
        tap("Close practice mode"); assertEquals(Screen.Library, nav.screen); assertEquals(before, graph.tasks.on(today()).size)
        tap("Practice: $piece"); tap("Finish & log session"); tap("Practice mode"); assertTrue(shows("Finish & log session"), "back to it, over the library"); assertEquals(Screen.Library, nav.screen)
        tap("Finish & log session"); tap("4 of 5"); tap("Save session"); tap("Close"); assertEquals(Tab.today, nav.tab); assertTrue(nav.screen is Screen.Today); assertTrue(graph.tasks.on(today()).single { it.title == piece }.done)
    }

    @Test fun `the name of a task opens its detail, and practice from there`() {
        start(); val task = theme(); tap(task.title); assertTrue(shows("To study")); tap("Practice"); assertTrue(shows("Finish & log session")); tap("Close practice mode")
        menu(task, "Move to tomorrow"); assertFalse(shows(task.title)); tap("Undo"); assertTrue(shows(task.title))
        tap("Select and sort"); tap("Select"); tap(task.title); assertTrue(shows("1 selected"))
    }

    @Test fun `a click taken away in practice can be given back`() {
        start(); tap("Start practice: ${theme().title}"); assertTrue(shows("Start"))
        tap("Click options", exact = false); tap("No click"); tap("Close"); assertFalse(shows("Start"), "nothing would sound")
        tap("Click options", exact = false); tap("Every beat"); tap("Close"); assertTrue(shows("Start"))
    }

    private fun press(code: Int) { ui.runOnIdle { ShadowDialog.getLatestDialog().window!!.decorView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)) }; ui.waitForIdle() }
    /** The first open task after `logged`, in the order of the day. */
    private fun next(logged: Task) = graph.todayModels.next(logged.id)!!

    @Test fun `a pedal moves the click and the passage in practice`() {
        start(); tap("Start practice: ${theme().title}")
        press(KeyEvent.KEYCODE_SPACE); assertTrue(graph.desk.metronome.on); press(KeyEvent.KEYCODE_PAGE_UP); assertFalse(graph.desk.metronome.on)
        val model = graph.practiceModels.practice(theme()); val before = model.bpm to model.mark.repetitions.orEmpty().sumOf { it.count }
        press(KeyEvent.KEYCODE_PAGE_DOWN); assertEquals(1, model.bpm - before.first + model.mark.repetitions.orEmpty().sumOf { it.count } - before.second)
    }

    @Test fun `after a log from practice the next task is one tap away`() {
        start(); val task = theme(); tap("Start practice: ${task.title}"); tap("Finish & log session"); tap("4 of 5"); tap("Save session")
        val next = next(task); tap("Next: ${next.title}"); assertTrue(shows("Finish & log session")); assertTrue(shows(next.title))
    }

    @Test fun `with the summary off, Today offers the next task`() {
        start(); graph.profiles.update { it.copy(hideSessionSummary = true) }; val task = theme()
        tap("Start practice: ${task.title}"); tap("Finish & log session"); tap("4 of 5"); tap("Save session")
        assertEquals(Screen.Today(), nav.screen); tap("Next: ${next(task).title}"); assertTrue(shows("Finish & log session"))
    }

    @Test fun `a task is logged, and its session deleted`() {
        start(); val task = theme(); val before = journal.sessions.count()
        menu(task, "Log results"); tap("Save session"); assertEquals(before, journal.sessions.count(), "saved without an answer"); assertTrue(wrong("Not answered"))
        tap("4 of 5"); tap("Study methods"); tap("Hands apart"); tap("Save session"); assertFalse(wrong("Not answered")); assertTrue(wrong("Choose with or without methods")); tap("Without methods"); tap("Save session")
        assertTrue(shows("Session saved")); assertEquals(before + 1, journal.sessions.count()); assertTrue(journal.tasks[task.id]!!.done)
        val session = journal.sessions[journal.sessions.ids().max()]!!; assertEquals(4, session.marks.single().confidence); assertEquals(task.id, session.taskId)
        tap("Close"); menu(task, "Open session"); tap("Delete session"); tap("Delete")
        assertEquals(before, journal.sessions.count()); assertFalse(journal.tasks[task.id]!!.done)
    }

    @Test fun `sections left blank are saved as not studied, once confirmed`() {
        start(); val task = graph.tasks.on(today()).first { !it.done && it.plan.size > 1 }; val before = journal.sessions.count(); val ask = graph.texts("log.confirmBlank")
        menu(task, "Log results"); tap("Save session"); assertFalse(shows(ask, exact = false), "nothing studied at all is still an oversight")
        val form = graph.practiceModels.logTask(task.id)!!; val all = form.marks; ui.runOnIdle { form.rate(all.mapIndexed { i, m -> if (i == 0) m.copy(confidence = 4, relaxation = 4, methods = null) else m }) }; ui.waitForIdle()
        tap("Save session"); assertTrue(shows(ask, exact = false)); assertTrue(shows(form.blankNames.last(), exact = false)); tap("Cancel"); assertEquals(before, journal.sessions.count()); assertEquals(all.size, form.marks.size)
        ui.runOnIdle { form.rate(form.marks.mapIndexed { i, m -> if (i == 1) m.copy(notes = "Uneven") else m }) }; ui.waitForIdle(); tap("Save session"); assertFalse(shows(ask, exact = false), "a section with something written still needs its rating")
        ui.runOnIdle { form.rate(form.marks.mapIndexed { i, m -> if (i == 1) m.copy(notes = null) else m }) }; ui.waitForIdle(); tap("Save session"); tap("Confirm")
        val session = journal.sessions[journal.sessions.ids().max()]!!; assertEquals(before + 1, journal.sessions.count()); assertEquals(all.first().segmentId, session.marks.single().segmentId); assertEquals(all.size - 1, session.notStudied!!.size)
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
        start(); tap("Start practice: ${theme().title}"); tap("Last sessions", exact = false); assertTrue(shows("Last sessions", exact = false))
        val last = formatDate(graph.practiceModels.recentRuns(theme().itemId, theme().plan.first()).value.first().first.date, Lang.en, DateStyle.weekdayShort)
        ui.mainClock.autoAdvance = false; tap(last); ui.mainClock.advanceTimeBy(48); assertFalse(shows("Last sessions", exact = false)); assertTrue(nav.screen is Screen.OneSession)
    }

    @Test fun `what was typed in the log is still there after leaving it`() {
        start(); val task = theme()
        menu(task, "Log results"); tap("2 of 5"); ui.runOnIdle { nav.back() }; ui.waitForIdle()
        menu(task, "Log results"); tap("Save session")
        assertEquals(2, journal.sessions[journal.sessions.ids().max()]!!.marks.single().confidence)
    }

    @Test fun `a note is written while practicing, on the section in hand`() {
        start(); val task = theme(); tap("Start practice: ${task.title}"); tap("Note"); write("Note", "Thumb too early"); tap("Done")
        assertTrue(shows("Note: Thumb too early")); assertEquals("Thumb too early", graph.practiceModels.practice(task).mark.notes)
        tap("Note: Thumb too early"); tap("All notes"); assertTrue(shows("How it went before"))
    }

    @Test fun `a saved session takes another length, words and answers`() {
        start(); val task = theme(); menu(task, "Log results"); tap("4 of 5"); tap("Save session"); tap("Close"); menu(task, "Open session"); assertTrue(shows("from memory")); tap("Edit")
        write("Practice time (minutes)", "25"); write("How did it go?", "Even at last"); write("What will you work on next time?", "The coda"); tap("From memory"); tap("Save")
        val session = journal.sessions[journal.sessions.ids().max()]!!; assertEquals(listOf(1_500_000L, "Even at last", "The coda", false), listOf(session.durationMs, session.notes, session.nextFocus, session.marks.single().fromMemory))
        assertTrue(shows("25 min", exact = false)); assertFalse(shows("from memory"))
    }

    @Test fun `practice mode ends in a session`() {
        start(); val task = theme(); tap("Start practice: ${task.title}"); assertTrue(shows("Close practice mode"))
        tap("Outcome"); tap("5 of 5"); tap("Finish & log session"); assertEquals(Screen.Log(task.id, true), nav.screen)
        tap("Save session"); assertEquals(5, journal.sessions[journal.sessions.ids().max()]!!.marks.single().confidence)
    }

    @Test fun `a series gets other days, and single days are excluded from it and from a routine`() {
        start(); val series = journal.series.active("{title} = ?", "Bach — Fugue exposition").first(); val out = shiftDay(today(), 2)
        val label = formatDate(out, Lang.en, DateStyle.weekdayLong); fun calendar() { if (!shows(label)) tap("Next month"); tap(label) }
        go(Screen.EditSeries(series.id)); tap("When"); tap(graph.texts("quick.repeat.daily")); calendar(); assertTrue(shows("$label, excluded")); tap("No tasks on days off"); tap("Done"); tap("Save series")
        val days = journal.tasks.active("{seriesId} = ?", series.id).map { it.date }; assertTrue(shiftDay(today(), 1) in days && shiftDay(today(), 3) in days); assertFalse(out in days)
        assertEquals(listOf(out), journal.series[series.id]!!.rule.excluded); assertEquals(true, journal.series[series.id]!!.rule.skipHolidays)
        val routine = graph.routines.active().first { it.name!!.startsWith("Adaptive") }; fun drawn() = journal.tasks.active("{studyRoutineId} = ? AND {date} = ?", routine.id, out).size
        assertTrue(drawn() > 0); go(Screen.Routine(routine.id)); tap("When"); calendar(); tap("Exclude this day"); tap("Done"); tap(graph.texts("routine.save")); assertEquals(0, drawn())
    }
    @Test fun `a day off the pattern is added to a series from its calendar`() {
        start(); val out = shiftDay(today(), 2); val label = formatDate(out, Lang.en, DateStyle.weekdayLong)
        val id = graph.tasks.createSeries(Task(date = today(), subjectId = graph.subjects.active().first().id, linkType = TaskLinkType.free, title = "Weekly scales").repeated(TaskRecurrence(RecurrenceKind.weekdays, listOf(weekday(today())), startDate = today())))
        go(Screen.EditSeries(id)); tap("When"); if (!shows(label)) tap("Next month"); tap(label); assertTrue(shows("$label, changed")); tap("Done"); tap("Save series")
        assertEquals(listOf(out), journal.series[id]!!.rule.included); assertEquals(1, journal.tasks.active("{seriesId} = ? AND {date} = ?", id, out).size)
    }
    @Test fun `a task is finished for good from its menu or its session, and taken back`() {
        start(); fun ahead(task: Task) = journal.tasks.active("{seriesId} = ? AND {date} > ?", task.seriesId, today()).size
        val task = graph.tasks.on(today()).first { !it.done && it.seriesId != null && graph.routines.canFinish(it) }; val before = ahead(task); assertTrue(before > 0)
        menu(task, "Finished: stop planning it"); assertEquals(0, ahead(task)); assertTrue(journal.tasks[task.id]!!.done); tap("Undo"); assertEquals(before, ahead(task)); assertFalse(journal.tasks[task.id]!!.done)
        val session = graph.log.logSession(task.target, SessionInput(today(), listOf(SegmentMark(confidence = 4)))); go(Screen.OneSession(session)); tap("Finished: stop planning it"); assertEquals(0, ahead(task)); assertFalse(shows("Finished: stop planning it"))
    }
    @Test fun `a new series can stop once everything has been studied`() {
        start(Screen.NewTask(repeats = true)); tap("Free task"); write("Title", "Harmonize a bass"); tap("Repeat"); tap("Stop once everything has been studied"); tap("Done"); assertTrue(shows("or once all studied", exact = false)); tap("Save")
        assertEquals(today(), journal.series.active("{title} = ?", "Harmonize a bass").single().rule.once)
    }
    @Test fun `a task is added, renamed, ticked off and deleted`() {
        start(Screen.NewTask())
        tap("Free task"); tap("Save"); assertTrue(nav.screen is Screen.NewTask, "added without a title")
        write("Title", "Sight-reading"); tap("Save")
        val task = journal.tasks.active("{title} = ?", "Sight-reading").single(); assertEquals(today(), task.date)
        ui.runOnIdle { nav.go(Screen.EditTask(task.id)) }; ui.waitForIdle(); write("Title", "Sight-reading, grade 5"); tap("Save"); assertEquals("Sight-reading, grade 5", journal.tasks[task.id]!!.title)
        val open = journal.tasks.active("{date} = ?", today()).first { !it.done && it.title.startsWith("Hanon") }; ui.runOnIdle { nav.go(Screen.Today()) }; ui.waitForIdle()
        tap("Mark complete"); assertTrue(journal.tasks[open.id]!!.done)
    }

    @Test fun `a slider is one control, with its name, its value and a way to move it`() {
        start(Screen.Metronome); val slider = ui.onNode(hasContentDescription("Beats per minute") and SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(96f) }; ui.waitForIdle(); slider.assertIsDisplayed(); slider.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "96"))
    }

    @Test fun `the bar of a task just done goes by itself, but not under a screen reader`() {
        val reader = shadowOf(ApplicationProvider.getApplicationContext<Application>().getSystemService(AccessibilityManager::class.java)); start()
        tap("Mark complete"); assertTrue(shows("Log results")); ui.mainClock.advanceTimeBy(6_000); ui.waitForIdle(); assertFalse(shows("Log results"))
        reader.setTouchExplorationEnabled(true); tap("Mark complete"); ui.mainClock.advanceTimeBy(60_000); ui.waitForIdle(); assertTrue(shows("Log results"))
    }

    @Test fun `a series is made from its tab`() {
        start(Screen.Plan(PlanTab.series)); tap("New series"); tap("Free task"); write("Title", "Sight-reading"); tap("Save")
        val rule = journal.series.active("{title} = ?", "Sight-reading").single().rule; assertEquals(listOf(RecurrenceKind.interval, 1, today()), listOf(rule.kind, rule.everyXDays, rule.startDate))
    }
    @Test fun `a material that is not in the library is made from the new task`() {
        start(Screen.NewTask()); write("Title, author or collection", "Clair de lune"); tap("Create “Clair de lune” in the library"); assertTrue(shows("Clair de lune")); write("Author", "Debussy"); tap("More details"); assertTrue(shows("Debussy"))
        ui.onAllNodesWithText("Add").onLast().performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle(); val made = journal.library.rows().single { it.title == "Clair de lune" }; assertEquals("Debussy", made.composer)
        assertTrue(nav.screen is Screen.NewTask); assertTrue(shows("Remove Clair de lune")); tap("Save"); assertEquals(made.id, journal.tasks.active("{date} = ?", today()).single { it.title == "Clair de lune" }.itemId)
    }
    @Test fun `a series is ended from the plan, and its rule stays among the ended ones`() {
        start(Screen.Plan(PlanTab.series)); val root = graph.tasks.series().first { !graph.tasks.isOver(it) }; tap("More: ${root.title}"); tap("End today"); tap("End")
        assertTrue(graph.tasks.isOver(graph.tasks.series(root.id)!!)); assertFalse(shows("More: ${root.title}")); tap("Ended"); assertTrue(shows("More: ${root.title}"))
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
    @Test fun `a lesson is prepared, and its homework is tied to a piece and planned`() {
        start(Screen.Lessons); tap("Prepare the lesson"); val screen = nav.screen as Screen.PrepareLesson; assertTrue(shows("Practiced since the last lesson", false)); val subject = journal.recurrences[screen.recurrence]!!.subjectId
        val open = graph.questionModels.open(subject); val waiting = open.value.size; tap("Add a question"); write("New question", "How long each day?"); tap("Add"); assertEquals(waiting + 1, open.value.size); tap("Mark as resolved: How long each day?"); assertEquals(waiting, open.value.size)
        tap("Start the lesson"); assertEquals(Screen.LiveLesson(recurrence = screen.recurrence, date = screen.date), nav.screen)
        write("Homework", "Ballade 1 at 60 bpm"); tap("About Ballade No. 1", false); tap("Add homework"); val a = journal.assignments.rows("{text} = ?", "Ballade 1 at 60 bpm").single(); assertTrue(journal.library[a.about!!.single().item]!!.title.startsWith("Ballade No. 1"))
        // Changed in place, without its piece.
        tap("Edit: Ballade 1 at 60 bpm"); tap("Remove Ballade No. 1", false); tap("Save"); assertNull(journal.assignments[a.id]!!.about)
        back(); tap("Resume lesson"); assertTrue(nav.screen is Screen.LiveLesson)
    }

    @Test fun `settings are kept, and a wipe starts over`() {
        start(Screen.Settings())
        tap("Hide the quote of the day"); assertEquals(true, journal.profile.value!!.hideHeroQuote); tap("Name"); write("Name", "Clara"); tap("Save"); assertEquals("Clara", journal.profile.value!!.name)
        tap("Delete all data"); write("Type DELETE to confirm.", "delete"); assertNotNull(journal.profile.value); write("Type DELETE to confirm.", "DELETE"); tap("Confirm")
        assertNull(journal.profile.value); assertEquals(0, journal.sessions.count()); assertTrue(shows("Welcome")); assertFalse(shows("Settings"))
    }

    @Test fun `performances are switched off, and nothing leads to them`() {
        val part = "Performances: concerts, exams and auditions"; val pages = { nav.visits.map { (it as Visit).screen } }
        start(Screen.Library); val event = graph.performances.active().first(); nav.go(Screen.Event(event.id)); ui.waitForIdle(); assertTrue(shows(event.name)); nav.go(Screen.Settings()); ui.waitForIdle()
        tap(part); assertEquals(listOf(Screen.Library, Screen.Settings()), pages()); nav.back(); ui.waitForIdle(); assertFalse(shows("Performances")); assertTrue(shows("Repertoire")); tap("More"); assertFalse(shows("Performances")); assertTrue(shows("Progress")); back()
        graph.settingsModels.change { it.show(Feature.performances, true) }; ui.waitForIdle(); tap("More"); tap("Performances"); assertEquals(listOf<Screen>(Screen.Performances), pages()); tap(event.name); assertEquals(Screen.Event(event.id), nav.screen)
        // Switched off from under the page: Today, and nothing left open.
        graph.settingsModels.change { it.show(Feature.performances, false) }; ui.waitForIdle(); assertEquals(Tab.today, nav.tab); nav.show(Tab.performances); assertEquals(listOf<Screen>(Screen.Performances), pages()); assertNotNull(graph.performances[event.id])
    }
    @Test @Config(qualifiers = "w1280dp-h800dp-land") fun `the sidebar leads to the performances while they are on`() {
        start(); tap("Performances"); assertEquals(Tab.performances, nav.tab); assertTrue(shows("New performance"))
        graph.settingsModels.change { it.show(Feature.performances, false) }; ui.waitForIdle(); assertFalse(shows("Performances")); assertEquals(Tab.today, nav.tab)
    }

    /** The app from GitHub finds out, at launch, that there is a later one. */
    private fun launch() { app.release = { "v99.0.0" }; runBlocking { graph.settingsModels.updates!!.launch() }; ui.waitForIdle() }
    private val offer = "New version available"
    @Test fun `a new version is downloaded, put off or ignored`() {
        assumeFalse(BuildConfig.STORE); start(); launch(); assertTrue(shows(offer)); assertTrue(shows("From ${BuildConfig.VERSION_NAME} to 99.0.0"))
        tap("Remind me at the next launch"); assertFalse(shows(offer)); launch(); tap("Download"); assertFalse(shows(offer))
        assertEquals("https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest/download/virtuoso.apk", org.robolectric.Shadows.shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity.dataString)
        launch(); tap("Ignore this version"); launch(); assertFalse(shows(offer))
        go(Screen.Settings()); tap("Check now"); ui.waitUntil(5000) { shows(offer) }; tap("Remind me at the next launch"); assertEquals(Screen.Settings(), nav.screen)
        tap("Check for new versions at launch"); tap("Check now"); ui.waitUntil(5000) { shows(offer) }; assertFalse(shows("Ignore this version")); tap("Not now"); assertFalse(shows(offer))
        app.release = { error("Offline") }; tap("Check now"); ui.waitUntil(5000) { shows("Could not check for new versions", false) }
    }
    @Test fun `a new version does not cover what was begun`() {
        assumeFalse(BuildConfig.STORE); start(); go(Screen.Library); launch(); assertFalse(shows(offer)); nav.show(Tab.today); ui.waitForIdle(); assertFalse(shows(offer))
        launch(); assertTrue(shows(offer))
    }
    @Test fun `sample data ask twice before they replace the journal`() {
        start(Screen.Settings()); val before = graph.backup.export().substringAfter("data"); assertFalse(shows("Developer", false)); fun choose() { tap("About"); tap("Load sample data…"); tap("Library only — guitar") }
        choose(); assertTrue(shows("recordings included", false)); tap("Export a backup first"); assertTrue(shows("Continue")); tap("Continue"); assertTrue(shows("This cannot be undone.")); assertEquals(before, graph.backup.export().substringAfter("data"))
        tap("Replace the whole journal"); assertTrue(graph.tasks.on(graph.calendar.today).isEmpty()); assertEquals(Screen.Today(), nav.screen)
        graph.settingsModels.wipe(); assertTrue(graph.settingsModels.isEmpty)
    }
    @Test fun `what changes the counts is under Advanced`() {
        start(Screen.Settings()); assertFalse(shows("Grace day for continuity")); tap("Advanced"); for (label in listOf("Skipped-task notice", "Grace day for continuity", "Carry over uncompleted (days)", "Late recovery (days)")) assertTrue(shows(label), label)
    }
    @Test fun `an app from a store does not speak of updates`() { assumeTrue(BuildConfig.STORE); start(Screen.Settings()); assertTrue(shows("Data")); assertFalse(shows("Updates")); assertFalse(shows("Check now")) }

    @Test fun `a routine is made from a performance and goes with it`() {
        start(Screen.Performances); val event = graph.performances.active().first { it.name.startsWith("End-of-year") }; graph.routines.active().forEach { graph.routines.removeRoutine(it.id) }
        tap(event.name); assertTrue(shows("In no routine")); tap("Create routine"); assertTrue(shows("New routine")); tap("Groups"); val name = "Exam"
        assertTrue(shows("2 materials")); tap("Add group from “${event.name}”"); write("Group 2 name", "Slowly"); assertTrue(shows("0 materials")); tap("Section"); tap("Done")
        tap("When"); tap("Mon–Fri"); tap("Done"); tap("Create routine"); assertEquals(Screen.Event(event.id), nav.screen)
        val routine = graph.routines.active().single(); assertEquals(listOf(name to event.id, "Slowly" to event.id), routine.groups.map { it.name to it.eventId }); assertEquals(true, routine.groups[0].perSection); assertTrue(shows("In routine: $name"))
        tap("Delete"); assertTrue(shows("Go on as before")); assertFalse(shows("the routine will be deleted too", false)); tap("Remove the materials in the program"); assertTrue(shows("the routine will be deleted too", false))
        tap("Delete performance and routine"); assertEquals(Screen.Performances, nav.screen); assertNull(graph.performances[event.id]); assertTrue(graph.routines.active().isEmpty())
    }
    @Test fun `a programme is rehearsed from the first piece to the last`() {
        start(Screen.Performances); val event = graph.performances.active().first { it.name.startsWith("End-of-year") }; val pieces = graph.performances.programme(event.id); val before = graph.sessions.count()
        tap(event.name); tap("Dress rehearsal"); assertTrue(shows("1. ${pieces[0].title}")); tap("Start"); assertTrue(shows("Piece 1 of ${pieces.size}")); assertTrue(shows("Next: ${pieces[1].title}"))
        back(); assertTrue(shows("What you changed here has not been saved.")); tap("Keep editing"); repeat(pieces.size - 1) { tap("Next piece") }; assertFalse(shows("Next piece")); tap("Finish")
        assertTrue(shows("Total time", false)); graph.performances.programme(event.id); assertEquals(before, graph.sessions.count())
    }
    @Test fun `a piece left by mistake in a rehearsal is one tap back, and nothing else is on screen`() {
        val restoration = StateRestorationTester(ui); graph.backup.import(fixture()); val event = graph.performances.active().first { it.name.startsWith("End-of-year") }; val (first, second) = graph.performances.programme(event.id).map { it.title }
        restoration.setContent { Virtuoso(graph) { rememberNav(Screen.Rehearsal(event.id)).also { nav = it } } }; assertFalse(shows("Main navigation")); tap("Start"); assertFalse(shows("Back to", false)); tap("Next piece"); tap("Back to $first"); assertTrue(shows("Piece 1 of 2"))
        tap("Next piece"); restoration.emulateSavedInstanceStateRestore(); assertTrue(shows("Piece 2 of 2")); tap("Finish"); tap("Back to $second"); assertTrue(shows("Piece 2 of 2"))
        ui.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and hasText(second)).assert(hasText("Piece 2 of 2"))
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w915dp-h360dp-xhdpi") fun `the time of a rehearsal is in sight on a phone held sideways`() {
        start(); go(Screen.Rehearsal(graph.performances.active().first { it.name.startsWith("End-of-year") }.id)); tap("Start"); assertTrue(find("0:00").fetchSemanticsNode().boundsInRoot.bottom <= find("Next piece").fetchSemanticsNode().boundsInRoot.top)
    }
    @Test fun `a piece moved in the programme keeps the focus and tells its new place`() {
        start(); val event = graph.performances.active().first { it.name.startsWith("Autumn") }; val pieces = graph.performances.programme(event.id); go(Screen.EditEvent(event.id)); tap("Order of play"); val up = "Move up: ${pieces[2].title}"
        fun place() = find(up).fetchSemanticsNode().let { it.id to it.config[SemanticsProperties.StateDescription] }
        val before = place(); assertEquals("3", before.second); tap(up); assertEquals(before.first to "2", place()); tap(up); assertEquals(before.first to "1", place()); tap("Save"); assertEquals(listOf(2, 0, 1, 3).map { pieces[it].id }, graph.performances.programmeIds(event.id))
    }
    @Test fun `a programme is picked by subject and by the section`() {
        start(); val split = graph.library.active().first { it.title.startsWith("Ballade") }; val sections = graph.library.sectionsOf(split.id); val foreign = graph.library.active().first { it.subjectId != split.subjectId }; val subject = graph.subjects[split.subjectId]!!.name; go(Screen.EditEvent()); write("Name", "Recital")
        write("Title or composer…", foreign.title.dropLast(1)); assertTrue(shows(foreign.title)); choose("Subject", subject); assertFalse(shows(foreign.title)); assertTrue(shows("Subject: $subject"))
        write("Title or composer…", split.title.dropLast(1)); assertFalse(shows("Sections (optional)")); tap(split.title); tap("Sections (optional)"); tap(sections[1].label); back(); assertTrue(shows("Sections 1/${sections.size}")); tap("Save")
        val event = graph.performances.active().first { it.name == "Recital" }; assertEquals(split.subjectId, event.subjectId); assertEquals(mapOf(split.id to listOf(sections[1])), graph.performances.sections(event.id))
    }
    @Test fun `what is asked only in part is drawn from materials and sections`() {
        start(); val event = graph.performances.active().first { it.name.startsWith("End-of-year") }; val split = graph.library.active().first { it.title.startsWith("Ballade") }; val sections = graph.library.sectionsOf(split.id); go(Screen.EditEvent(event.id)); fun draws() = graph.performances[event.id]!!.draws
        fun count(n: String) { ui.onAllNodes(hasSetTextAction() and hasContentDescription("How many to draw")).onLast().performTextReplacement(n); ui.waitForIdle() }
        tap("Add a random draw"); ui.onAllNodes(hasSetTextAction() and hasContentDescription("Name")).onLast().performTextReplacement("Études"); tap("Materials"); write("Title, author or collection", "Ballade"); tap(split.title); ui.onAllNodes(hasText("Done") and hasClickAction()).onLast().performClick(); ui.waitForIdle()
        count("2"); assertTrue(shows("to draw from: 1.", false)); count("1"); assertFalse(shows("to draw from: 1.", false)); assertTrue(shows("From these materials · 1")); tap("Done"); tap("Save")
        assertEquals(listOf(ProgrammeDraw("Études", 1, listOf(Picked(split.id)))), draws()); assertTrue(split.id in graph.performances.programmeIds(event.id)); assertTrue(sections.isNotEmpty())
        go(Screen.EditEvent(event.id)); tap("Études", false); tap("Remove the draw"); tap("Save"); assertNull(draws()); assertTrue(split.id in graph.performances.programmeIds(event.id))
    }
    @Test fun `the analysis is narrowed to the repertoire`() {
        start(Screen.Progress); tap("Filters"); choose("Repertoire", "In the repertoire"); tap("Done"); assertTrue(shows("In the repertoire", false)); tap("Filters (1)"); choose("Repertoire", "All"); tap("Done"); assertFalse(shows("In the repertoire", false))
    }
    @Test fun `with performances switched off a routine only says until when a group goes on`() {
        start(Screen.Performances); val event = graph.performances.active().first { it.name.startsWith("End-of-year") }; val id = graph.routines.active().first().id
        graph.routines.updateRoutine(id) { r -> r.copy(groups = r.groups.map { it.copy(eventId = event.id) }) }
        go(Screen.Routine(id)); tap("Groups"); assertTrue(shows("Follow a performance", false)); assertFalse(shows("Remove the limit"))
        graph.settingsModels.change { it.show(Feature.performances, false) }; ui.waitForIdle(); go(Screen.Routine(id)); if (!shows("Remove the limit")) tap("Groups")
        assertFalse(shows("performance", false)); assertFalse(shows(event.name, false)); assertTrue(shows("Until ", false)); tap("Remove the limit"); tap("Save routine"); assertNull(graph.routines[id]!!.groups[0].eventId); assertEquals(event.id, graph.routines[id]!!.groups[1].eventId)
    }

    @Test fun `Today counts the teacher's answers, and practice turns to a section by its bar`() {
        start(); graph.questions.run { repeat(2) { answer(ask(theme().itemId, "Which fingering?"), "The third.") } }; ui.waitForIdle(); assertTrue(shows("Teacher's answers: 2", false))
        tap("Start practice: Ballade — Intro + First theme", false); assertTrue(shows("1/2")); tap("More"); assertTrue(shows("Tuner")); tap("mm. 9–36 — First theme (9-36)"); assertTrue(shows("2/2"))
    }

    @Test fun `lessons are switched off, and the questions for the teacher with them`() {
        val lesson = "Lessons: schedule, homework and questions for the teacher"; val piece = "Ballade No. 1"
        start(Screen.Library); assertTrue(shows("Lessons")); assertTrue(shows("Ask the teacher", false)); val item = journal.library.rows().first { it.title.startsWith(piece) }
        nav.go(Screen.Item(item.id, ItemTab.questions)); nav.go(Screen.Lessons); nav.go(Screen.Settings()); ui.waitForIdle(); val kept = journal.helpRequests.count(); assertTrue(kept > 0)
        tap(lesson); assertFalse(shows("Lessons")); assertEquals(listOf(Screen.Library, Screen.Item(item.id, ItemTab.questions), Screen.Settings()), nav.visits.map { (it as Visit).screen })
        nav.back(); ui.waitForIdle(); assertFalse(shows("Questions")); assertTrue(shows("Studying this material")); nav.back(); ui.waitForIdle(); assertFalse(shows("Ask the teacher", false))
        nav.go(Screen.Log()); ui.waitForIdle(); assertFalse(shows("Ask the teacher")); nav.go(Screen.Print()); ui.waitForIdle(); assertFalse(shows("Since the last lesson")); assertFalse(shows("Assignment notes"))
        nav.go(Screen.Today()); ui.waitForIdle(); assertFalse(shows("Teacher's answers", false)); assertEquals(kept, journal.helpRequests.count())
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
        start(); val title = journal.tasks.active("{date} = ?", today()).first { !it.done }.title; assertTrue(shows("More: $title"))
        val tomorrow = System.currentTimeMillis() + 86_400_000; app.clock = { tomorrow }
        journal.tasks.deleteWhere("{date} = ?", today()); journal.tasks.add(Task(subjectId = journal.subjects.ids().first(), title = "Only tomorrow", date = today(), createdAt = now()))
        ui.mainClock.advanceTimeBy(61_000); ui.waitForIdle()
        assertTrue(shows("More: Only tomorrow")); assertFalse(shows("More: $title"))
    }
}
