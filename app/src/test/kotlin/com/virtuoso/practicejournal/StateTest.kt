package com.virtuoso.practicejournal

import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.feature.lessons.domain.LessonAddress
import com.virtuoso.practicejournal.feature.progress.state.HistoryView
import com.virtuoso.practicejournal.feature.today.state.DayView
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** The state holders without a screen: what they show follows the journal, and what they are asked for reaches it. */
class StateTest {
    private val app = Bench().apply { graph.backup.import(fixture()) }
    private val graph = app.graph
    private fun day() = graph.todayModels.day(mutableStateOf(DayView()))

    @Test fun `the day follows the journal and takes a completion back`() {
        val day = day(); val task = day.shown.first { !it.done }; val before = day.done
        day.toggle(task); assertEquals(before + 1, day.done); assertEquals(task.id, day.completed?.id)
        day.undoCompletion(); assertEquals(before, day.done); assertNull(day.completed)
        graph.tasks.setDone(listOf(task.id), true); assertEquals(before + 1, day.done, "a change made elsewhere")
    }
    @Test fun `several tasks are moved at once`() {
        val day = day(); day.select(true); day.pickAll(true); val open = day.pickedOpen.map { it.id }; assertTrue(open.isNotEmpty())
        assertTrue(day.movePicked()); assertTrue(day.picked.isEmpty()); assertTrue(day.all.none { it.id in open }); assertTrue(graph.tasks[open].all { it.date > day.today })
    }
    @Test fun `a log says what is missing, keeps its draft and saves once`() {
        val task = day().all.first { !it.done && it.plan.isNotEmpty() }; val form = graph.practiceModels.logTask(task.id)!!; val before = graph.sessions.count()
        assertFalse(form.save({}, {})); assertEquals(1, form.attempts); assertTrue(form.errors.isNotEmpty()); assertEquals(before, graph.sessions.count())
        form.rate(form.marks.map { it.copy(confidence = 4, mood = 4, focus = 4, relaxation = 4, bpm = null, noteVal = null, methods = emptyList()) }); assertEquals(emptyList(), form.errors)
        assertEquals(form.marks, graph.practiceModels.logTask(task.id)!!.marks, "the draft outlives the form")
        form.save({}, {}); form.save({}, {}); assertTrue(form.done); assertEquals(before + 1, graph.sessions.count()); assertTrue(graph.tasks[task.id]!!.done)
        assertNull(graph.practiceModels.logTask(task.id)!!.marks.first().confidence, "and goes with the save")
    }
    @Test fun `the history turns its pages and starts over when filtered`() {
        val history = graph.progressModels.history(mutableStateOf(HistoryView())); assertEquals(graph.sessions.count(), history.count); assertTrue(history.pageCount > 1)
        val first = history.groups.first(); history.turnTo(1); assertTrue(history.groups.first().key < first.key); assertEquals(1, history.page)
        history.view = history.view.copy(subjectId = first.subjectIds.first()); assertEquals(0, history.page); assertTrue(history.groups.flatMap { it.sessions }.all { it.subjectId == first.subjectIds.first() })
    }
    @Test fun `without lessons nothing waits for one, and the one being taken is still there after`() {
        val lessons = graph.lessonModels; val at = LessonAddress(recurrence = lessons.teachers.first().id, date = day().today); graph.liveLesson.address = at; assertEquals(at, lessons.open)
        app.journal.assignments.add(Assignment(lessonId = app.journal.lessons.ids().first(), text = "Scales", createdAt = 0)); assertTrue(lessons.toPlan.isNotEmpty())
        val log = graph.practiceModels.logFree(); log.draft.update { it.copy(needHelp = true) }; val missing = log.errors
        graph.settingsModels.change { it.show(Feature.lessons, false) }; lessons.forgetMissing()
        assertNull(lessons.open); assertTrue(lessons.toPlan.isEmpty()); assertTrue(day().lessonsToday.isEmpty()); assertFalse(graph.questionModels.shown); assertTrue(log.errors.size < missing.size, "a question no longer on screen is not asked for")
        graph.settingsModels.change { it.show(Feature.lessons, true) }; assertEquals(at, lessons.open); assertTrue(lessons.toPlan.isNotEmpty())
    }
    @Test fun `a feature switched off leaves the screens and keeps its data`() {
        val events = app.journal.performances.count(); assertTrue(events > 0); assertTrue(graph.libraryModels.showsPerformances)
        graph.settingsModels.change { it.show(Feature.performances, false) }
        assertFalse(graph.libraryModels.showsPerformances); assertFalse(graph.performanceModels.showsEvents); assertEquals(events, app.journal.performances.count())
        val copy = Bench().apply { graph.backup.import(app.graph.backup.export()) }; assertFalse(copy.graph.profiles.shows(Feature.performances)); assertEquals(events, copy.journal.performances.count())
        graph.settingsModels.change { it.show(Feature.performances, true) }; assertTrue(graph.libraryModels.showsPerformances); assertNull(assertNotNull(graph.profiles.profile).hiddenFeatures)
    }
}
