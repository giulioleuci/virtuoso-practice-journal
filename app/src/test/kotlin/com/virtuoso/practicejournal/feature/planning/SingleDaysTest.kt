package com.virtuoso.practicejournal.feature.planning

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.RoutineDay
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.WORKDAYS
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.feature.planning.domain.ApplyMode
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.EndMode
import com.virtuoso.practicejournal.feature.planning.domain.changedTo
import com.virtuoso.practicejournal.feature.planning.state.EditSeriesForm
import com.virtuoso.practicejournal.feature.planning.state.EditTaskForm
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A Monday. */
private const val DAY = "2026-12-21"

/** Days changed one by one, days off and new weekdays, in series and routines. */
@RunWith(RobolectricTestRunner::class)
class SingleDaysTest {
    private val bench = Bench().apply { graph.subjects.initialize(Profile(name = "A", lang = Lang.default, weekStartsOn = 1, onboarded = true), emptyList()) }.also { on(it, DAY) }
    private val graph = bench.graph
    private val subject = graph.subjects.createSubject("Piano", SubjectType.instrument)

    private fun on(bench: Bench, day: String) { val at = LocalDate.parse(day).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); bench.clock = { at } }
    private fun series(rule: TaskRecurrence) = graph.tasks.createTask(Task(date = rule.startDate, subjectId = subject, linkType = TaskLinkType.free, title = "Scales", recurrence = rule))
    private fun weekly(vararg days: Int, start: String = DAY) = TaskRecurrence(RecurrenceKind.weekdays, days.toList(), startDate = start)
    private fun days() = graph.tasks.from("2026-01-01").map { it.date }
    private fun at(day: String) = graph.tasks.on(day).single()
    private fun edit(task: Task, change: EditSeriesForm.() -> Unit) = assertNotNull(graph.planningModels.editSeries(task.seriesRootId!!)).run { change(); assertEquals(emptyList(), errors); assertTrue(save()) }

    private fun edit(task: Int, change: EditTaskForm.() -> Unit) = assertNotNull(graph.planningModels.editTask(task)).run { change(); assertEquals(emptyList(), errors); assertTrue(save()) }

    @Test fun `a series changes weekdays from tomorrow on`() {
        val root = series(weekly(1, 3)); val before = days(); assertEquals(listOf(DAY, "2026-12-23", "2026-12-28", "2026-12-30", "2027-01-04"), before)
        edit(at("2026-12-23")) { repeats = repeats.copy(days = listOf(2)) }
        assertEquals(listOf(DAY, "2026-12-22", "2026-12-29"), days().filter { it <= "2027-01-04" }, "today stays")
        on(bench, "2027-01-10"); graph.routines.extendSchedule(); assertTrue(days().drop(1).all { weekday(it) == 2 }); assertTrue(days().last() >= "2027-01-19"); assertEquals(root, at(DAY).id)
    }
    @Test fun `what was moved, deleted, done or edited by hand is left alone when the weekdays change`() {
        series(weekly(1, 3, 5)); graph.tasks.moveTasks(listOf(at("2026-12-23").id), "2026-12-24"); graph.tasks.removeTasks(listOf(at("2026-12-25").id))
        graph.tasks.setDone(listOf(at("2026-12-28").id), true); bench.journal.tasks.update(at("2026-12-30").id) { it.copy(customized = true) }
        edit(at(DAY)) { repeats = repeats.copy(days = listOf(3, 5)) }
        assertEquals(listOf(DAY, "2026-12-24", "2026-12-28", "2026-12-30", "2027-01-01"), days().filter { it < "2027-01-04" }); assertFalse("2027-01-04" in days())
    }
    @Test fun `a series not begun yet outlives its first day`() {
        val root = series(weekly(1, start = "2026-12-28")); edit(at("2026-12-28")) { repeats = repeats.copy(days = listOf(2)) }
        assertEquals("2026-12-29", graph.tasks[root]!!.date); assertNull(graph.tasks[root]!!.deletedAt); assertEquals(days().distinct(), days()); assertTrue(days().all { weekday(it) == 2 })
    }
    @Test fun `days of a series are excluded and put back, today too`() {
        series(weekly(1, 3)); val before = days(); val (first, second) = listOf(DAY, "2026-12-28")
        edit(at("2026-12-23")) { repeats = repeats.copy(excluded = listOf(first, second)) }; assertEquals(before - setOf(first, second), days())
        edit(at("2026-12-23")) { assertEquals(listOf(first, second), repeats.excluded); repeats = repeats.copy(excluded = emptyList()) }; assertEquals(before, days())
    }
    @Test fun `a series keeps off the days off that are on in the settings`() {
        graph.profiles.update { it.setOff(Holiday.christmasEve, false) }
        series(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = DAY)); val before = days(); assertTrue("2026-12-25" in before)
        edit(at(DAY)) { repeats = repeats.copy(skipHolidays = true) }
        assertEquals(before - setOf("2026-12-25", "2026-12-26", "2026-12-31", "2027-01-01"), days())
    }
    @Test fun `a series that ends after some times counts the ones gone by`() {
        val old = weekly(1, 3, 5, start = "2026-12-07").copy(occurrences = 10)
        assertEquals(TaskRecurrence(RecurrenceKind.weekdays, listOf(1), startDate = "2026-12-22", occurrences = 3), old.changedTo(old.copy(days = listOf(1)), DAY) { false })
        assertEquals(old.copy(occurrences = 12), old.changedTo(old.copy(occurrences = 12), DAY) { false })
        assertEquals(4, old.copy(excluded = listOf("2026-12-09")).let { it.changedTo(it.copy(days = listOf(1)), DAY) { false } }.occurrences, "a day excluded was not one of them")
    }
    @Test fun `days left out of a series that ends after some times are made up for at its end`() {
        series(weekly(1, 3).copy(occurrences = 4)); val before = days(); assertEquals(listOf(DAY, "2026-12-23", "2026-12-28", "2026-12-30"), before)
        edit(at(DAY)) { repeats = repeats.copy(excluded = listOf("2026-12-23")) }; assertEquals(before - "2026-12-23" + "2027-01-04", days())
        edit(at(DAY)) { repeats = repeats.copy(excluded = listOf("2026-12-23", "2027-01-04")) }; assertEquals(before - "2026-12-23", days(), "two weeks are written ahead")
        on(bench, "2026-12-23"); graph.routines.extendSchedule(); assertEquals(before - "2026-12-23" + "2027-01-06", days())
        edit(at(DAY)) { repeats = repeats.copy(excluded = emptyList()) }; assertEquals(before, days())
    }
    @Test fun `days off are made up for too, except those that had their task`() {
        val root = series(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = DAY, occurrences = 12)); assertEquals("2027-01-01", days().last()); on(bench, "2026-12-27")
        edit(at("2026-12-27")) { repeats = repeats.copy(skipHolidays = true) }
        assertEquals(12, days().size); assertEquals(listOf("2026-12-30", "2027-01-02", "2027-01-03"), days().takeLast(3)); val rule = graph.tasks[root]!!.recurrence
        edit(at("2026-12-28")) { task.name("Other") }; assertEquals(rule, graph.tasks[root]!!.recurrence); assertEquals(12, days().size)
    }
    @Test fun `a series ended today keeps its past, and what was moved or edited by hand`() {
        val root = series(weekly(1, 3, 5)); on(bench, "2026-12-23"); graph.tasks.moveTasks(listOf(at("2026-12-25").id), "2026-12-26"); bench.journal.tasks.update(at("2026-12-28").id) { it.copy(customized = true) }
        assertEquals(2, graph.tasks.keptAfterEnd(root)); graph.tasks.endSeries(root); assertEquals(listOf(DAY, "2026-12-23", "2026-12-26", "2026-12-28"), days())
        assertTrue(graph.tasks.isOver(graph.tasks[root]!!)); assertEquals(listOf(root), graph.tasks.series().map { it.id }); on(bench, "2027-01-10"); graph.routines.extendSchedule(); assertEquals(4, days().size)
    }
    @Test fun `an ended series begins again today when its end is taken away`() {
        val root = series(weekly(1, 3)); on(bench, "2026-12-23"); graph.tasks.endSeries(root); on(bench, "2027-01-11"); graph.routines.extendSchedule(); assertEquals(listOf(DAY, "2026-12-23"), days())
        edit(graph.tasks[root]!!) { assertEquals("2027-01-11", repeats.startDate); repeats = repeats.copy(endMode = EndMode.never) }
        assertEquals(listOf(DAY, "2026-12-23", "2027-01-11", "2027-01-13"), days().take(4)); assertFalse(graph.tasks.isOver(graph.tasks[root]!!))
    }
    @Test fun `a series whose first task was moved ahead is not lost when it ends, and can begin again`() {
        val root = series(weekly(1, 3)); val studied = at("2026-12-23").id; edit(at(DAY)) { repeats = repeats.copy(excluded = listOf(DAY)) }
        assertEquals("2026-12-23", graph.tasks[root]!!.date); assertFalse(studied == root); graph.tasks.endSeries(root); assertEquals(emptyList(), days()); assertNotNull(graph.tasks[root])
    }
    @Test fun `a series is edited from today on, and its past stays as it was`() {
        val root = series(weekly(1, 3).copy(skipHolidays = true)); val first = at(DAY); on(bench, "2027-01-10"); graph.routines.extendSchedule(); val edited = at("2027-01-13"); edit(edited.id) { task.name("By hand") }
        edit(first) { assertEquals("2027-01-11", scope.range("2027-01-11").from); task.name("Arpeggios"); task.notes = "Slowly" }
        assertEquals(first.title, graph.tasks[root]!!.title); assertNull(graph.tasks[root]!!.executionNotes); assertEquals("By hand", at("2027-01-13").title)
        assertEquals("Arpeggios" to "Slowly", at("2027-01-11").run { title to executionNotes }); assertEquals("Arpeggios", graph.tasks.series().single().title, "it is called as it goes on")
        on(bench, "2027-02-10"); graph.routines.extendSchedule(); assertEquals("Arpeggios" to "Slowly", graph.tasks.from("2027-02-11").first().run { title to executionNotes }, "written later")
    }
    @Test fun `an edit from the next days on leaves today, and one that reaches no day is refused`() {
        series(weekly(1, 3)); edit(at(DAY)) { scope = ApplyScope(ApplyMode.next); task.name("Arpeggios") }; assertEquals(listOf("Scales", "Arpeggios"), listOf(DAY, "2026-12-23").map { at(it).title })
        assertNotNull(graph.planningModels.editSeries(at(DAY).id)).run { scope = ApplyScope(ApplyMode.custom, "2027-05-01"); task.name("Thirds"); assertFalse(save()) }; assertFalse("Thirds" in graph.tasks.from(DAY).map { it.title })
    }
    @Test fun `an ended series that begins again takes the edit, its old days do not`() {
        val root = series(weekly(1, 3)); graph.tasks.endSeries(root); on(bench, "2027-01-11"); edit(at(DAY)) { repeats = repeats.copy(endMode = EndMode.never); task.name("Arpeggios") }
        assertEquals(listOf("Scales", "Arpeggios", "Arpeggios"), graph.tasks.from(DAY).take(3).map { it.title })
    }
    @Test fun `the tempo of a section changes on every day, and the rest keeps the one of each`() {
        val item = graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = "Piece", createdAt = 0))
        val root = graph.tasks.createTask(Task(date = DAY, subjectId = subject, linkType = TaskLinkType.item, itemId = item, title = "Piece", plan = listOf(SegmentEntry(bpm = 60)), recurrence = weekly(1, 3)))
        edit(graph.tasks[root]!!) { task.plan = task.plan.map { it.copy(bpm = 72) } }; assertEquals(setOf<Int?>(72), graph.tasks.from(DAY).map { it.plan.single().bpm }.toSet())
    }
    @Test fun `a series not begun takes another first day`() {
        val root = series(weekly(1, 3, start = "2026-12-28")); edit(graph.tasks[root]!!) { repeats = repeats.copy(startDate = "2027-01-04") }; assertEquals("2027-01-04", days().first()); assertEquals(days().distinct(), days())
    }
    @Test fun `a task of a series is edited alone`() {
        series(weekly(1, 3)); edit(at(DAY).id) { task.name("Thirds"); task.importance = TaskImportance.high }
        assertEquals(true, at(DAY).customized); assertEquals(setOf<Any?>("Scales" to null), graph.tasks.from("2026-12-22").map { it.title to it.importance }.toSet())
        edit(at("2026-12-23").id) { }; assertNull(at("2026-12-23").customized, "saved as it was")
    }
    @Test fun `opening a series and saving it leaves its days as they are`() {
        series(weekly(1, 3).copy(endDate = "2026-12-30")); val before = days(); edit(at("2026-12-23")) { assertEquals(EndMode.date, repeats.endMode); task.name("Arpeggios") }; assertEquals(before, days())
    }

    private fun routine(weeks: Int = 4, start: String = DAY, change: (StudyRoutine) -> StudyRoutine = { it }): Int {
        val pool = List(4) { StudyPoolEntry(PoolType.item, graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = "Piece $it", createdAt = 0))) }
        return graph.routines.createRoutine(change(StudyRoutine(subjectId = subject, groups = listOf(StudyGroup("g", "G", pool)), matrix = WORKDAYS.associate { "$it" to mapOf("g" to 1) }, weeksAhead = weeks, repetitionCap = 9, startDate = start)))
    }
    private fun counts() = days().groupingBy { it }.eachCount()

    @Test fun `days of a routine are excluded or changed whatever the edit reaches`() {
        val id = routine(); val far = shiftDay(DAY, 21)
        for (mode in listOf(ApplyMode.next, ApplyMode.only)) {
            graph.planningModels.routine(id, null, null).run { scope = ApplyScope(mode); exclude(DAY); exclude("2026-12-22"); set("2026-12-27", "g", 3); set(far, "g", 2); assertEquals(3, totals["2026-12-27"]); assertTrue(save()) }
            assertNull(counts()[DAY], "$mode"); assertNull(counts()["2026-12-22"]); assertEquals(3, counts()["2026-12-27"]); assertEquals(1, counts()["2026-12-23"])
            graph.planningModels.routine(id, null, null).run { scope = ApplyScope(mode); assertEquals(setOf(DAY, "2026-12-22", "2026-12-27", far), ownDays); ownDays.forEach(::likeWeek); assertTrue(save()) }
            assertEquals(1, counts()[DAY]); assertEquals(1, counts()["2026-12-22"]); assertNull(counts()["2026-12-27"]); assertNull(graph.routines[id]!!.exceptions)
        }
        graph.planningModels.routine(id, null, null).run { set(far, "g", 2); save() }; on(bench, shiftDay(DAY, 10)); graph.routines.extendSchedule(); assertEquals(2, counts()[far], "written later")
    }
    @Test fun `a routine keeps off the days off, unless one has amounts of its own`() {
        val id = routine(); graph.planningModels.routine(id, null, null).run { skipHolidays = true; set("2026-12-31", "g", 2); assertTrue(save()) }
        val after = counts(); assertEquals(listOf(null, null, 2, null), listOf("2026-12-24", "2026-12-25", "2026-12-31", "2027-01-01").map { after[it] }); assertEquals(1, after["2026-12-28"])
    }
    @Test fun `a routine that starts later stays empty until then when it is edited`() {
        val start = shiftDay(DAY, 7); val id = routine(start = start); assertEquals(start, days().first())
        graph.planningModels.routine(id, null, null).run { name = "Later"; assertTrue(save()) }; assertEquals(start, days().first())
    }
    @Test fun `single days travel with a backup, and one that is no day is refused`() {
        val id = routine { it.copy(exceptions = listOf(RoutineDay("2026-12-23")), skipHolidays = true) }; val file = graph.backup.export()
        assertEquals(graph.routines[id]!!.exceptions, Bench().apply { graph.backup.import(file) }.graph.routines[id]!!.exceptions)
        assertTrue(runCatching { Bench().graph.backup.import(file.replace("\"exceptions\":[{\"date\":\"2026-12-23\"", "\"exceptions\":[{\"date\":\"someday\"")) }.isFailure)
    }
}
