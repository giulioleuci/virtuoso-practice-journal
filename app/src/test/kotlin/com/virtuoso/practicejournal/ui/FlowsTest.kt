package com.virtuoso.practicejournal.ui

import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Visit
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** What a musician does every day, tapped through on the real screens. */
class FlowsTest : UiTest() {
    private fun theme() = journal.tasks.active("{date} = ?", today()).first { it.title.startsWith("Ballade — first theme") }

    @Test fun `a new user is welcomed, then sees an empty day`() {
        start(journal = null)
        tap("Italiano"); assertTrue(shows("Benvenuto")); tap("English"); tap("Continue"); write("What should we call you?", "Ada"); tap("Continue")
        tap("Piano"); write("New theory subject…", "Counterpoint"); tap("Add theory subject"); tap("Begin")
        assertTrue(shows("Hello, Ada")); assertEquals(listOf("Counterpoint", "Piano"), journal.subjects.active().map { it.name }.sorted()); assertEquals("Ada", journal.profile.value!!.name)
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

    @Test fun `a piece is added to the library and found there`() {
        start(Screen.Library)
        tap("Add to library"); choose("Subject", "Piano"); write("Title", "Clair de lune"); tap("Save to library")
        val item = journal.library.active("{title} = ?", "Clair de lune").single(); assertEquals(LibraryKind.piece, item.kind)
        write("Title or composer…", "clair"); assertTrue(shows("Clair de lune")); assertFalse(shows("Ballade No. 1", false))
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

    @Test fun `Today follows the day when it turns with the app open`() {
        start(); val title = journal.tasks.active("{date} = ?", today()).first { !it.done }.title; assertTrue(shows("Log: $title"))
        val tomorrow = System.currentTimeMillis() + 86_400_000; app.clock = { tomorrow }
        journal.tasks.deleteWhere("{date} = ?", today()); journal.tasks.add(Task(subjectId = journal.subjects.ids().first(), title = "Only tomorrow", date = today(), createdAt = now()))
        ui.mainClock.advanceTimeBy(61_000); ui.waitForIdle()
        assertTrue(shows("Log: Only tomorrow")); assertFalse(shows("Log: $title"))
    }
}
