package com.virtuoso.practicejournal

import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TunerPreset
import com.virtuoso.practicejournal.core.domain.meanStanding
import com.virtuoso.practicejournal.feature.lessons.domain.LessonAddress
import com.virtuoso.practicejournal.feature.library.domain.pieceEvidence
import com.virtuoso.practicejournal.feature.planning.domain.taskProgress
import com.virtuoso.practicejournal.feature.progress.state.HistoryView
import com.virtuoso.practicejournal.feature.progress.state.Period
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
    @Test fun `a piece stands where the latest clean results of its sections leave it, and what is missing weighs nothing`() {
        val piece = graph.library.active().first { it.title.startsWith("Ballade No. 1") }; val evidence = graph.library.evidenceOf(piece)
        assertTrue(evidence.sections.any { it.lastAssisted != null }); assertEquals(evidence.sections.mapNotNull { it.lastConfidence?.first }.average(), evidence.standing.confidence)
        assertTrue(assertNotNull(evidence.standing.attained) > 0); assertEquals(Standing(null, null, null), pieceEvidence(null, emptyList(), emptyList()).standing)
        assertEquals(Standing(0.5, 3.0, null), meanStanding(listOf(Standing(0.5, 2.0, null), Standing(null, 4.0, null), Standing(null, null, null))))
        val share = graph.progressModels.analysis(mutableStateOf(Period())).share(true).value; assertTrue(share.isNotEmpty()); assertTrue(share.all { it.confidence == null || it.confidence in 1.0..5.0 }); assertTrue(share.any { it.relaxation != null })
    }
    @Test fun `the bar is complete only with every part at its target and full confidence`() {
        val parts = listOf(Segment(1, 1, "A", 0), Segment(2, 1, "B", 1, targetBpm = 120, noteVal = NoteVal.quarter)); val goal = Tempo(100, NoteVal.quarter)
        fun mark(id: Int, bpm: Int, stars: Int = 5, with: List<Int>? = null) = SegmentMark(segmentId = id, with = with, bpm = bpm, noteVal = NoteVal.quarter, confidence = stars)
        fun piece(vararg marks: SegmentMark) = pieceEvidence(100, parts, listOf(Session(id = 1, itemId = 1, date = "2026-01-01", marks = marks.toList(), createdAt = 0)), goal).standing
        assertTrue(piece(mark(1, 100), mark(2, 130)).complete); assertFalse(piece(mark(1, 100), mark(2, 120, stars = 4)).complete)
        val uneven = piece(mark(1, 150), mark(2, 110)); assertTrue(uneven.attained!! > 1); assertFalse(uneven.complete, "a mean past the target hides a section below it")
        assertFalse(piece(mark(1, 100)).complete, "a section never studied"); assertFalse(piece(mark(1, 100, with = listOf(2))).complete, "a group below the target of its second section"); assertTrue(piece(mark(1, 120, with = listOf(2))).complete)
        assertTrue(piece(mark(1, 101), mark(2, 120, stars = 1)).beyond, "past the target, confidence does not count"); assertFalse(piece(mark(1, 100), mark(2, 120)).beyond); assertFalse(piece().beyond)
        val done = Standing(1.0, 5.0, null, true); assertTrue(meanStanding(listOf(done, done)).complete); assertFalse(meanStanding(listOf(done, Standing(null, null, null))).complete); assertFalse(meanStanding(emptyList()).complete)
        val task = Task(subjectId = 1, title = "", date = "", itemId = 1, createdAt = 0); val item = LibraryItem(id = 1, subjectId = 1, title = "", kind = LibraryKind.piece, createdAt = 0, targetBpm = 100, noteVal = NoteVal.quarter)
        fun today(vararg marks: SegmentMark) = taskProgress(task, listOf(Session(id = 1, itemId = 1, date = "2026-01-01", marks = marks.toList(), createdAt = 0)), item, parts).complete
        assertTrue(today(mark(1, 100), mark(2, 120))); assertFalse(today(mark(1, 100))); assertFalse(today(mark(1, 100), mark(2, 120, stars = 4)))
    }
    @Test fun `a pitch saved for the tuner travels with the backup, and one out of reach is refused`() {
        val models = graph.metronomeModels; assertFalse(models.addPitch(" ", 438)); assertTrue(models.addPitch(" Organ ", 438)); models.addPitch("Organ", 438)
        assertEquals(listOf(TunerPreset("Organ", 438)), models.pitches)
        val file = graph.backup.export(); assertEquals(models.pitches, Bench().apply { graph.backup.import(file) }.graph.metronomeModels.pitches)
        assertTrue(runCatching { Bench().graph.backup.import(file.replace("\"hz\":438", "\"hz\":4380")) }.isFailure)
        models.deletePitch(models.pitches.single()); assertTrue(models.pitches.isEmpty()); graph.feedback.toasts.last().onAction(); assertEquals(1, models.pitches.size)
    }
    @Test fun `a list is searched by words and by composer together`() {
        val list = graph.performanceModels.repertoire().list; assertEquals(listOf("Bach", "Beethoven", "Chopin", "Czerny"), list.composers); assertEquals(6, list.found.size)
        list.composer = "Chopin"; assertEquals(listOf("Ballade No. 1", "Nocturne in E"), list.found.map { it.title.take(13).trim() }); list.search = "noct"; assertEquals(1, list.found.size)
        list.composer = "Bach"; assertTrue(list.found.isEmpty()); list.clear(); assertEquals(6, list.found.size)
        val kind = mutableStateOf(CollectionKind.collection); val collections = graph.libraryModels.collections(kind); collections.list.composer = "Bach"; assertEquals(1, collections.list.found.size)
        collections.kind = CollectionKind.manual; assertNull(collections.list.composer); assertEquals(4, collections.list.found.size)
    }
    @Test fun `a feature switched off leaves the screens and keeps its data`() {
        val events = app.journal.performances.count(); assertTrue(events > 0); assertTrue(graph.libraryModels.showsPerformances)
        graph.settingsModels.change { it.show(Feature.performances, false) }
        assertFalse(graph.libraryModels.showsPerformances); assertFalse(graph.performanceModels.showsEvents); assertEquals(events, app.journal.performances.count())
        val copy = Bench().apply { graph.backup.import(app.graph.backup.export()) }; assertFalse(copy.graph.profiles.shows(Feature.performances)); assertEquals(events, copy.journal.performances.count())
        graph.settingsModels.change { it.show(Feature.performances, true) }; assertTrue(graph.libraryModels.showsPerformances); assertNull(assertNotNull(graph.profiles.profile).hiddenFeatures)
    }
}
