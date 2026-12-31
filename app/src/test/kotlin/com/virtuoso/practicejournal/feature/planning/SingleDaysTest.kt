package com.virtuoso.practicejournal.feature.planning

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.RoutineDay
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.WORKDAYS
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.feature.planning.domain.ApplyMode
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.EndMode
import com.virtuoso.practicejournal.feature.planning.domain.RecurrenceState
import com.virtuoso.practicejournal.feature.planning.domain.changedTo
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.repeated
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
    private fun series(rule: TaskRecurrence) = graph.tasks.createSeries(Task(date = rule.startDate, subjectId = subject, linkType = TaskLinkType.free, title = "Scales").repeated(rule))
    private fun weekly(vararg days: Int, start: String = DAY) = TaskRecurrence(RecurrenceKind.weekdays, days.toList(), startDate = start)
    private fun days() = graph.tasks.from("2026-01-01").map { it.date }
    private fun at(day: String) = graph.tasks.on(day).single()
    private fun edit(task: Task, change: EditSeriesForm.() -> Unit) = assertNotNull(graph.planningModels.editSeries(task.seriesId!!)).run { change(); assertEquals(emptyList(), errors); assertTrue(save()) }

    private fun edit(task: Int, change: EditTaskForm.() -> Unit) = assertNotNull(graph.planningModels.editTask(task)).run { change(); assertEquals(emptyList(), errors); assertTrue(save()) }

    @Test fun `a series changes weekdays from tomorrow on`() {
        val root = series(weekly(1, 3)); val before = days(); assertEquals(listOf(DAY, "2026-12-23", "2026-12-28", "2026-12-30", "2027-01-04"), before)
        edit(at("2026-12-23")) { repeats = repeats.copy(days = listOf(2)) }
        assertEquals(listOf(DAY, "2026-12-22", "2026-12-29"), days().filter { it <= "2027-01-04" }, "today stays")
        on(bench, "2027-01-10"); graph.routines.extendSchedule(); assertTrue(days().drop(1).all { weekday(it) == 2 }); assertTrue(days().last() >= "2027-01-19"); assertEquals(root, at(DAY).seriesId)
    }
    @Test fun `what was moved, deleted, done or edited by hand is left alone when the weekdays change`() {
        series(weekly(1, 3, 5)); graph.tasks.moveTasks(listOf(at("2026-12-23").id), "2026-12-24"); graph.tasks.removeTasks(listOf(at("2026-12-25").id))
        graph.tasks.setDone(listOf(at("2026-12-28").id), true); bench.journal.tasks.update(at("2026-12-30").id) { it.copy(customized = true) }
        edit(at(DAY)) { repeats = repeats.copy(days = listOf(3, 5)) }
        assertEquals(listOf(DAY, "2026-12-24", "2026-12-28", "2026-12-30", "2027-01-01"), days().filter { it < "2027-01-04" }); assertFalse("2027-01-04" in days())
    }
    @Test fun `a series not begun yet outlives its first day`() {
        val root = series(weekly(1, start = "2026-12-28")); edit(at("2026-12-28")) { repeats = repeats.copy(days = listOf(2)) }
        assertEquals("2026-12-29", days().first()); assertNull(graph.tasks.series(root)!!.deletedAt); assertEquals(days().distinct(), days()); assertTrue(days().all { weekday(it) == 2 })
    }
    @Test fun `days of a series are excluded and put back, today too`() {
        series(weekly(1, 3)); val before = days(); val (first, second) = listOf(DAY, "2026-12-28")
        edit(at("2026-12-23")) { repeats = repeats.copy(excluded = listOf(first, second)) }; assertEquals(before - setOf(first, second), days())
        edit(at("2026-12-23")) { assertEquals(listOf(first, second), repeats.excluded); repeats = repeats.copy(excluded = emptyList()) }; assertEquals(before, days())
    }
    @Test fun `a day off the pattern is added to a series and taken away, today too`() {
        series(weekly(3)); val before = days(); val tuesday = "2026-12-22"
        edit(at("2026-12-23")) { repeats = repeats.copy(included = listOf(DAY, tuesday)) }; assertEquals(listOf(DAY, tuesday) + before, days())
        edit(at("2026-12-23")) { assertEquals(listOf(DAY, tuesday), repeats.included); repeats = repeats.copy(included = emptyList()) }; assertEquals(before, days())
    }
    @Test fun `a day added to a series that ends after some times is one of them`() {
        series(weekly(1, 3).copy(occurrences = 4)); val before = days()
        edit(at(DAY)) { repeats = repeats.copy(included = listOf("2026-12-22")) }; assertEquals(listOf(DAY, "2026-12-22", "2026-12-23", "2026-12-28"), days())
        edit(at(DAY)) { repeats = repeats.copy(included = emptyList()) }; assertEquals(before, days())
    }
    @Test fun `a day added with new weekdays is counted once`() {
        val old = weekly(1, 3, 5, start = "2026-12-07").copy(occurrences = 10); val next = old.copy(days = listOf(2), included = listOf(DAY, "2026-12-26"))
        val changed = old.changedTo(next, DAY) { false }
        assertEquals(next.included to 4, changed.included to changed.occurrences); assertEquals(listOf(DAY, "2026-12-22", "2026-12-26", "2026-12-29"), expandTaskRecurrence(changed))
    }
    @Test fun `a day added by hand is there on a day off and in a pause`() {
        graph.profiles.update { it.setOff(Holiday.christmasEve, false) }
        val rule = TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = DAY, endDate = "2026-12-27", skipHolidays = true, pauses = listOf(Pause(DAY, "2026-12-23")), included = listOf("2026-12-22", "2026-12-25", "2026-12-30"))
        assertEquals(listOf("2026-12-22", "2026-12-24", "2026-12-25", "2026-12-27"), expandTaskRecurrence(rule, graph.profiles::isOff))
    }
    @Test fun `a daily series without an end reaches the end of the school year`() {
        val rule = RecurrenceState(true, RecurrenceKind.interval, emptyList(), 1, "2026-09-01").build(null)!!
        assertEquals(303 to "2027-06-30", expandTaskRecurrence(rule).let { it.size to it.last() })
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
        assertEquals(12, days().size); assertEquals(listOf("2026-12-30", "2027-01-02", "2027-01-03"), days().takeLast(3)); val rule = graph.tasks.series(root)!!.rule
        edit(at("2026-12-28")) { task.name("Other") }; assertEquals(rule, graph.tasks.series(root)!!.rule); assertEquals(12, days().size)
    }
    @Test fun `a series ended today keeps its past, and what was moved or edited by hand`() {
        val root = series(weekly(1, 3, 5)); on(bench, "2026-12-23"); graph.tasks.moveTasks(listOf(at("2026-12-25").id), "2026-12-26"); bench.journal.tasks.update(at("2026-12-28").id) { it.copy(customized = true) }
        assertEquals(2, graph.tasks.keptAfterEnd(root)); graph.tasks.endSeries(root); assertEquals(listOf(DAY, "2026-12-23", "2026-12-26", "2026-12-28"), days())
        assertTrue(graph.tasks.isOver(graph.tasks.series(root)!!)); assertEquals(listOf(root), graph.tasks.series().map { it.id }); on(bench, "2027-01-10"); graph.routines.extendSchedule(); assertEquals(4, days().size)
    }
    @Test fun `an ended series begins again today when its end is taken away`() {
        val root = series(weekly(1, 3)); on(bench, "2026-12-23"); graph.tasks.endSeries(root); on(bench, "2027-01-11"); graph.routines.extendSchedule(); assertEquals(listOf(DAY, "2026-12-23"), days())
        edit(graph.tasks.from(DAY).first { it.seriesId == root }) { assertEquals("2027-01-11", repeats.startDate); repeats = repeats.copy(endMode = EndMode.never) }
        assertEquals(listOf(DAY, "2026-12-23", "2027-01-11", "2027-01-13"), days().take(4)); assertFalse(graph.tasks.isOver(graph.tasks.series(root)!!))
    }
    @Test fun `a series left without a day when it ends is not lost, and can begin again`() {
        val root = series(weekly(1, 3)); edit(at(DAY)) { repeats = repeats.copy(excluded = listOf(DAY)) }
        assertEquals("2026-12-23", days().first()); graph.tasks.endSeries(root); assertEquals(emptyList(), days())
        assertEquals(listOf(root), graph.tasks.series().map { it.id }); assertNotNull(graph.planningModels.editSeries(root)).run { repeats = repeats.copy(endMode = EndMode.never, excluded = emptyList()); assertTrue(save()) }; assertEquals(DAY, days().first())
    }
    @Test fun `a series is edited from today on, and its past stays as it was`() {
        val root = series(weekly(1, 3).copy(skipHolidays = true)); val first = at(DAY); on(bench, "2027-01-10"); graph.routines.extendSchedule(); val edited = at("2027-01-13"); edit(edited.id) { task.name("By hand") }
        edit(first) { assertEquals("2027-01-11", scope.range("2027-01-11").from); task.name("Arpeggios"); task.notes = "Slowly" }
        assertEquals(first.title, at(DAY).title); assertNull(at(DAY).executionNotes); assertEquals("By hand", at("2027-01-13").title)
        assertEquals("Arpeggios" to "Slowly", at("2027-01-11").run { title to executionNotes }); assertEquals("Arpeggios", graph.tasks.series().single().title, "it is called as it goes on")
        on(bench, "2027-02-10"); graph.routines.extendSchedule(); assertEquals("Arpeggios" to "Slowly", graph.tasks.from("2027-02-11").first().run { title to executionNotes }, "written later")
    }
    @Test fun `an edit from the next days on leaves today, and one that reaches no day is refused`() {
        series(weekly(1, 3)); edit(at(DAY)) { scope = ApplyScope(ApplyMode.next); task.name("Arpeggios") }; assertEquals(listOf("Scales", "Arpeggios"), listOf(DAY, "2026-12-23").map { at(it).title })
        assertNotNull(graph.planningModels.editSeries(at(DAY).seriesId!!)).run { scope = ApplyScope(ApplyMode.custom, "2027-05-01"); task.name("Thirds"); assertFalse(save()) }; assertFalse("Thirds" in graph.tasks.from(DAY).map { it.title })
    }
    @Test fun `an ended series that begins again takes the edit, its old days do not`() {
        val root = series(weekly(1, 3)); graph.tasks.endSeries(root); on(bench, "2027-01-11"); edit(at(DAY)) { repeats = repeats.copy(endMode = EndMode.never); task.name("Arpeggios") }
        assertEquals(listOf("Scales", "Arpeggios", "Arpeggios"), graph.tasks.from(DAY).take(3).map { it.title })
    }
    @Test fun `the tempo of a section changes on every day, and the rest keeps the one of each`() {
        val item = graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = "Piece", createdAt = 0))
        val root = graph.tasks.createSeries(Task(date = DAY, subjectId = subject, linkType = TaskLinkType.item, itemId = item, title = "Piece", plan = listOf(SegmentEntry(bpm = 60))).repeated(weekly(1, 3)))
        edit(graph.tasks.from(DAY).first { it.seriesId == root }) { task.plan = task.plan.map { it.copy(bpm = 72) } }; assertEquals(setOf<Int?>(72), graph.tasks.from(DAY).map { it.plan.single().bpm }.toSet())
    }
    @Test fun `a new order of the sections holds from today on, on the days still to be written too`() {
        val item = graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = "Piece", createdAt = 0), listOf(Segment(label = "A", position = 0), Segment(label = "B", position = 1))); val (a, b) = graph.library.sectionIds(item)
        graph.tasks.createSeries(Task(date = DAY, subjectId = subject, linkType = TaskLinkType.item, itemId = item, title = "Piece", plan = listOf(SegmentEntry(a), SegmentEntry(b))).repeated(weekly(1, 3))); on(bench, "2026-12-23")
        edit(at(DAY)) { order = SubtaskOrder.custom; task.plan = task.plan.reversed() }; on(bench, "2027-01-20"); graph.routines.extendSchedule()
        assertEquals(listOf(listOf(a, b)) + List(days().size - 1) { listOf(b, a) }, graph.tasks.from(DAY).map { it.plan.sectionIds() })
    }
    @Test fun `what is done to the sections of a series reaches the days still to be written`() {
        val item = graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = "Piece", createdAt = 0), List(3) { Segment(label = "S$it", position = it) }); val (a, b, c) = graph.library.sectionIds(item)
        val id = graph.tasks.createSeries(Task(date = DAY, subjectId = subject, linkType = TaskLinkType.item, itemId = item, title = "Piece", plan = listOf(a, b, c).map { SegmentEntry(it) }).repeated(weekly(1, 3))); fun plan() = graph.tasks.series(id)!!.plan
        graph.tasks.mergeSubtasks(at(DAY).id, listOf(a, b).map { SegmentEntry(it).key }); assertEquals(listOf(listOf(a, b), listOf(c)), plan().map { it.members })
        graph.library.saveItem(graph.library[item]!!, graph.library.sectionsOf(item).filter { it.id != c }); assertEquals(listOf(listOf(a, b)), plan().map { it.members })
        graph.tasks.studyWhole(at(DAY).id); assertEquals(listOf(emptyList<Int>()), plan().map { it.members })
        val back = graph.library.removeItem(item)!!; assertNull(graph.tasks.series(id)); assertEquals(emptyList(), days()); back(); assertNotNull(graph.tasks.series(id)); assertEquals(DAY, days().first())
    }
    @Test fun `a homework is planned as long as its series has a day`() {
        val lesson = graph.lessons.ensureLesson(subject, null, DAY); val homework = graph.lessons.addAssignment(lesson, "Scales"); graph.lessons.createSeries(listOf(Task(date = DAY, subjectId = subject, title = "Scales").repeated(weekly(1, 3))), homework)
        fun tasks() = graph.lessons.withTasks(graph.lessons.assignments()).single().second.map { it.date }
        assertEquals(listOf(DAY), tasks()); assertEquals(emptyList(), graph.lessons.homeworkToPlan())
        edit(at(DAY)) { repeats = repeats.copy(excluded = listOf(DAY)) }; assertEquals(listOf("2026-12-23"), tasks())
        graph.tasks.removeSeries(graph.tasks.series().single().id); assertEquals(homework, graph.lessons.homeworkToPlan().single().id)
    }
    @Test fun `a series not begun takes another first day`() {
        val root = series(weekly(1, 3, start = "2026-12-28")); edit(graph.tasks.from(DAY).first { it.seriesId == root }) { repeats = repeats.copy(startDate = "2027-01-04") }; assertEquals("2027-01-04", days().first()); assertEquals(days().distinct(), days())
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
