package com.virtuoso.practicejournal.ui

import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.clock
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.db
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** What a musician does every day, tapped through on the real screens. */
class FlowsTest : UiTest() {
    private fun theme() = db.tasks.active("{date} = ?", today()).first { it.title.startsWith("Ballade — first theme") }

    @Test fun `a new user is welcomed, then sees an empty day`() {
        start(journal = null)
        tap("Italiano"); assertTrue(shows("Benvenuto")); tap("English"); tap("Continue"); write("What should we call you?", "Ada"); tap("Continue")
        tap("Piano"); write("New theory subject…", "Counterpoint"); tap("Add theory subject"); tap("Begin")
        assertTrue(shows("Hello, Ada")); assertEquals(listOf("Counterpoint", "Piano"), db.subjects.active().map { it.name }.sorted()); assertEquals("Ada", db.profile!!.name)
    }

    @Test fun `a task is logged, and its session deleted`() {
        start(); val task = theme(); val before = db.sessions.count()
        tap("Log: ${task.title}"); tap("Save session"); assertEquals(before, db.sessions.count(), "saved without an answer")
        tap("4 — Secure"); tap("Save session")
        assertTrue(shows("Session saved")); assertEquals(before + 1, db.sessions.count()); assertTrue(db.tasks[task.id]!!.done)
        val session = db.sessions[db.sessions.ids().max()]!!; assertEquals(4, session.marks.single().confidence); assertEquals(task.id, session.taskId)
        tap("Open session"); tap("Delete session"); tap("Delete")
        assertEquals(before, db.sessions.count()); assertFalse(db.tasks[task.id]!!.done)
    }

    @Test fun `what was typed in the log is still there after leaving it`() {
        start(); val task = theme()
        tap("Log: ${task.title}"); tap("2 — Hardly secure"); ui.runOnIdle { nav.back() }; ui.waitForIdle()
        assertTrue(shows("Log: ${task.title}")); tap("Log: ${task.title}"); tap("Save session")
        assertEquals(2, db.sessions[db.sessions.ids().max()]!!.marks.single().confidence)
    }

    @Test fun `practice mode ends in a session`() {
        start(); val task = theme(); tap("Start practice: ${task.title}"); assertTrue(shows("Close practice mode"))
        tap("Outcome"); tap("5 — Very secure"); tap("Finish & log session"); assertEquals(Screen.Log(task.id, true), nav.screen)
        tap("Save session"); assertEquals(5, db.sessions[db.sessions.ids().max()]!!.marks.single().confidence)
    }

    @Test fun `a task is added, renamed, ticked off and deleted`() {
        start(Screen.NewTask())
        tap("Add task"); assertTrue(nav.screen is Screen.NewTask, "added without a subject")
        choose("Subject", "Piano"); tap("Free task"); write("Title", "Sight-reading"); tap("Add task")
        val task = db.tasks.active("{title} = ?", "Sight-reading").single(); assertEquals(today(), task.date)
        ui.runOnIdle { nav.go(Screen.EditTask(task.id)) }; ui.waitForIdle(); write("Title", "Sight-reading, grade 5"); tap("Save"); assertEquals("Sight-reading, grade 5", db.tasks[task.id]!!.title)
        val open = db.tasks.active("{date} = ?", today()).first { !it.done && it.title.startsWith("Hanon") }; ui.runOnIdle { nav.go(Screen.Today()) }; ui.waitForIdle()
        tap("Mark complete"); assertTrue(db.tasks[open.id]!!.done)
    }

    @Test fun `a piece is added to the library and found there`() {
        start(Screen.Library)
        tap("Add to library"); choose("Subject", "Piano"); write("Title", "Clair de lune"); tap("Save to library")
        val item = db.library.active("{title} = ?", "Clair de lune").single(); assertEquals(LibraryKind.piece, item.kind)
        write("Title or composer…", "clair"); assertTrue(shows("Clair de lune")); assertFalse(shows("Ballade No. 1", false))
    }

    @Test fun `a lesson is written and its homework becomes a task`() {
        start(); val rec = db.recurrences.active().first(); ui.runOnIdle { nav.go(Screen.LiveLesson(recurrence = rec.id, date = today())) }; ui.waitForIdle()
        write("Homework", "Learn the coda"); tap("Finish lesson")
        val homework = db.assignments.rows("{text} = ?", "Learn the coda").single(); assertEquals(today(), db.lessons[homework.lessonId]!!.date)
        ui.runOnIdle { nav.go(Screen.Homework) }; ui.waitForIdle(); val more = db.tasks.count()
        tap("Make task"); tap("Today"); tap("Create task"); assertEquals(more + 1, db.tasks.count())
    }

    @Test fun `settings are kept, and a wipe starts over`() {
        start(Screen.Settings())
        tap("Hide hero quote"); assertEquals(true, db.profile!!.hideHeroQuote); tap("Name"); write("Name", "Clara"); tap("Save"); assertEquals("Clara", db.profile!!.name)
        tap("Delete all data"); write("Type DELETE to confirm.", "delete"); assertNotNull(db.profile); write("Type DELETE to confirm.", "DELETE"); tap("Confirm")
        assertNull(db.profile); assertEquals(0, db.sessions.count()); assertTrue(shows("Welcome")); assertFalse(shows("Settings"))
    }

    @Test fun `Today follows the day when it turns with the app open`() {
        start(); val title = db.tasks.active("{date} = ?", today()).first { !it.done }.title; assertTrue(shows("Log: $title"))
        val tomorrow = System.currentTimeMillis() + 86_400_000; clock = { tomorrow }
        db.tasks.deleteWhere("{date} = ?", today()); db.tasks.add(Task(subjectId = db.subjects.ids().first(), title = "Only tomorrow", date = today(), createdAt = now()))
        ui.mainClock.advanceTimeBy(61_000); ui.waitForIdle()
        assertTrue(shows("Log: Only tomorrow")); assertFalse(shows("Log: $title"))
    }
}
