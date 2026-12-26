package com.virtuoso.practicejournal.feature.lessons

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonFrequency
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.feature.lessons.domain.LookBack
import com.virtuoso.practicejournal.feature.lessons.domain.homeworkMatches
import com.virtuoso.practicejournal.feature.lessons.domain.lookBack
import com.virtuoso.practicejournal.fixture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonsTest {
    private fun piece(id: Int, title: String) = LibraryItem(id = id, subjectId = 1, title = title, kind = LibraryKind.piece, createdAt = 0)
    private val items = listOf(piece(1, "Ballade No. 1 in G minor"), piece(2, "Hanon No. 5"), piece(3, "Hanon No. 7"), piece(4, "Étude révolutionnaire"), piece(5, "C大调音阶"), piece(6, "Ballade No. 2"))
    private val sections = listOf(Segment(id = 11, itemId = 1, label = "Bridge", position = 0), Segment(id = 12, itemId = 1, label = "First theme", position = 1), Segment(id = 13, itemId = 1, label = "A", position = 2), Segment(id = 21, itemId = 2, label = "Bridge", position = 0))
    private fun matches(text: String, recent: List<Int> = emptyList(), tied: List<Picked> = emptyList()): List<Picked> = homeworkMatches(text, items, sections, recent, tied)

    @Test fun `the text of a homework names materials and sections`() {
        assertEquals(listOf(Picked(1, listOf(11)), Picked(6)), matches("Ballade, bridge hands separately", recent = listOf(1, 6))); assertEquals(6, matches("ballade", recent = listOf(6, 1)).first().item)
        assertEquals(listOf(Picked(1, listOf(11, 12))), matches("Ballade 1: first theme, then the bridge"))
        assertEquals(listOf(Picked(2)), matches("Hanon 5")); assertEquals(setOf(2, 3), matches("Hanon").map { it.item }.toSet()); assertEquals(listOf(Picked(2)), matches("Hanon 5 at 80 bpm")); assertEquals(2, matches("Hanon at 80 BPM").size)
        assertEquals(listOf(Picked(4)), matches("etude REVOLUTIONNAIRE, slowly")); assertEquals(listOf(Picked(5)), matches("每天练习C大调音阶"))
        for (none in listOf("", "  ", "80 bpm", "5", "in a No.", "the bridge")) assertTrue(none, matches(none).isEmpty())
        assertTrue(homeworkMatches("Ballade", emptyList(), emptyList(), emptyList()).isEmpty())
        // One already tied comes back only for a section named since.
        assertTrue(matches("Hanon 5", tied = listOf(Picked(2))).isEmpty()); assertEquals(listOf(Picked(2, listOf(21))), matches("Hanon 5, bridge", tied = listOf(Picked(2)))); assertTrue(matches("Hanon 5, bridge", tied = listOf(Picked(2, listOf(21)))).isEmpty())
    }
    @Test fun `five hundred materials keep up with the typing`() {
        val many = List(500) { piece(it + 1, "Study No. $it in the old style") }; val text = "Study 17 in the old style, slowly, with the metronome"; matches(text)
        val start = System.nanoTime(); for (end in 1..text.length) homeworkMatches(text.take(end), many, sections, emptyList()); val each = (System.nanoTime() - start) / 1e6 / text.length
        assertTrue("$each ms a letter", each < 16)
    }

    @Test fun `the preparation looks back to the last lesson`() {
        val teacher = LessonRecurrence(id = 1, subjectId = 1, teacher = "A", startDate = "2026-12-01", schedules = listOf(LessonScheduleSlot(weekday("2026-12-29"), "17:00", "18:00", LessonFrequency.biweekly)), color = ColorKey.terracotta, createdAt = 0)
        fun held(date: String, by: Int = 1) = Lesson(recurrenceId = by, subjectId = 1, date = date, createdAt = 0)
        val next = "2026-12-29"; val today = "2026-12-26"
        assertEquals(LookBack("2026-12-18", "2026-12-17", true), lookBack(teacher, listOf(held("2026-12-10"), held("2026-12-17"), held("2026-12-20", by = 2), held(next)), next, today))
        assertEquals(LookBack("2026-12-16", "2026-12-15", false), lookBack(teacher, listOf(held("2026-12-20", by = 2)), next, today))
        assertEquals(LookBack("2026-12-13", null, false), lookBack(teacher.copy(startDate = "2026-12-28"), emptyList(), next, today))
        // On the day itself, with the lesson already begun.
        assertEquals("2026-12-16", lookBack(teacher, listOf(held(next)), next, next).from)
    }

    private val app = Bench().apply { graph.backup.import(fixture()) }
    private val graph = app.graph
    private val ballade = graph.library.active().first { it.title.startsWith("Ballade No. 1") }
    private val bridge = graph.library.sectionsOf(ballade.id).first()
    private val lesson = app.journal.lessons.active().filter { it.date < app.today }.maxBy { it.date }
    private fun homework(text: String, about: List<Picked>): Assignment = app.journal.assignments[graph.lessons.addAssignment(lesson.id, text, about)]!!

    @Test fun `a homework on three materials and four days makes twelve tasks`() {
        val others = graph.library.active().filter { it.id != ballade.id }.take(2); val a = homework("Hands separately", listOf(Picked(ballade.id, listOf(bridge.id))) + others.map { Picked(it.id) }); val days = (0..3).map { shiftDay(app.today, it) }.toSet()
        assertEquals(12, graph.lessonModels.tasksFor(a, days)); assertTrue(graph.lessonModels.plan(a, lesson.subjectId, days))
        val made = graph.tasks.active(app.journal.assignments[a.id]!!.taskIds); assertEquals(12, made.size); assertEquals(days, made.map { it.date }.toSet()); assertTrue(made.all { it.executionNotes == "Hands separately" && it.linkType == TaskLinkType.item })
        val onBallade = made.first { it.itemId == ballade.id }; assertEquals(listOf(bridge.id), onBallade.plan.map { it.segmentId }); assertTrue(onBallade.title.startsWith(ballade.title))
        val prefill = graph.lessonModels.taskFor(a, lesson.subjectId); assertEquals(3, prefill.items.size); assertNull(prefill.title); assertEquals("Hands separately", graph.planningModels.newTask(app.today, prefill).task.notes)
        val plain = homework("Scales", emptyList()); assertTrue(graph.lessonModels.plan(plain, lesson.subjectId, setOf(app.today))); assertEquals("Scales", graph.tasks.active(app.journal.assignments[plain.id]!!.taskIds).single().title)
    }
    @Test fun `a material or a section that goes leaves its homework, and comes back with the undo`() {
        val fresh = app.journal.library.add(LibraryItem(subjectId = lesson.subjectId, title = "New piece", kind = LibraryKind.piece, createdAt = 0)); val a = homework("x", listOf(Picked(fresh), Picked(ballade.id, listOf(bridge.id)))); fun about() = app.journal.assignments[a.id]!!.about
        val undo = graph.library.removeItem(fresh)!!; assertEquals(listOf(ballade.id), about()!!.map { it.item }); undo(); assertEquals(a.about, about())
        val only = homework("y", listOf(Picked(fresh))); graph.library.removeItem(fresh); assertNull(app.journal.assignments[only.id]!!.about)
        // A studied one is only hidden: it is no longer named, nor planned.
        graph.library.removeItem(ballade.id); assertEquals("", graph.lessonModels.namesOf(about()!!).value); assertEquals(1, graph.lessonModels.tasksFor(a, setOf(app.today)))
    }
    @Test fun `a backup keeps what homework is about, and refuses what is not there`() {
        val a = homework("x", listOf(Picked(ballade.id, listOf(bridge.id)))); val kept = graph.backup.export(); app.journal.assignments.update(a.id) { it.copy(about = null) }; graph.backup.import(kept); assertEquals(a, app.journal.assignments[a.id])
        val other = graph.library.active().first { it.id != ballade.id }
        for (wrong in listOf(listOf(Picked(99999)), listOf(Picked(other.id, listOf(bridge.id))), listOf(Picked(ballade.id), Picked(ballade.id)))) { app.journal.assignments.update(a.id) { it.copy(about = wrong) }; val file = graph.backup.export(); assertThrows(IllegalArgumentException::class.java) { graph.backup.import(file) } }
    }

    @Test fun `the preparation gathers practice, homework and questions`() {
        val teacher = graph.lessonModels.teachers.first { it.id == lesson.recurrenceId }; val date = app.today; val model = graph.lessonModels.prepare(teacher.id, date)!!
        val since = model.since; assertEquals(lesson.date, since.lesson); assertEquals(lesson.date, model.printedFrom); assertTrue(model.practiced.isNotEmpty()); assertEquals(model.practiced.map { it.piece.count }.sortedDescending(), model.practiced.map { it.piece.count })
        val sessions = graph.sessions.between(since.from, app.today).filter { it.itemId == ballade.id }; val row = model.practiced.first { it.piece.title == ballade.title }; assertEquals(sessions.size, row.piece.count)
        val latest = sessions.flatMap { it.marks }.filter { it.confidence != null }.associate { it.key to it.confidence!! }; assertEquals(latest.values.average(), row.piece.quality!!, 1e-9)
        val before = model.homework.size; val done = model.done; val a = homework("Coda", emptyList()); assertEquals(before + 1, model.homework.size); graph.lessonModels.plan(a, teacher.subjectId, setOf(app.today)); assertEquals(done, model.done)
        val task = app.journal.assignments[a.id]!!.taskIds.single(); app.journal.tasks.update(task) { it.copy(done = true) }; assertEquals(done + 1, model.done); graph.lessonModels.ignore(homework("Left out", emptyList())); assertEquals(before + 1, model.homework.size)
        // One on no material is asked at the lesson of its subject.
        val open = graph.questionModels.open(teacher.subjectId); val waiting = open.value.size; graph.questionModels.ask(null, "How long each day?", null, subjectId = teacher.subjectId); assertEquals("How long each day?", open.value.last().question); assertEquals(waiting + 1, open.value.size)
        graph.questionModels.resolve(open.value.last()); assertEquals(waiting, open.value.size); graph.feedback.toasts.last().onAction(); assertEquals(waiting + 1, open.value.size)
        assertNull(graph.lessonModels.prepare(999, date))
    }
}
