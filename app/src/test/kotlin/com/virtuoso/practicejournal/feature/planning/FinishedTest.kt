package com.virtuoso.practicejournal.feature.planning

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.feature.planning.domain.EndMode
import com.virtuoso.practicejournal.feature.planning.domain.finishing
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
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

/** What is over before its end: declared by hand, or once everything has been studied. */
@RunWith(RobolectricTestRunner::class)
class FinishedTest {
    private val bench = Bench().apply { graph.subjects.initialize(Profile(name = "A", lang = Lang.default, weekStartsOn = 1, onboarded = true), emptyList()) }.also { on(it, 0) }
    private val graph = bench.graph
    private val subject = graph.subjects.createSubject("Piano", SubjectType.instrument)
    private val sonata = piece("Sonata")
    private val movements = List(3) { bench.journal.segments.add(Segment(itemId = sonata, label = "Movement $it", position = it)) }

    private fun d(n: Int) = shiftDay(DAY, n)
    private fun on(bench: Bench, n: Int) { val at = LocalDate.parse(d(n)).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); bench.clock = { at } }
    private fun piece(title: String) = graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = title, createdAt = 0))
    private fun series(once: Boolean = true) = graph.tasks.createSeries(Task(date = DAY, subjectId = subject, linkType = TaskLinkType.item, itemId = sonata, title = "Sonata", plan = movements.map { SegmentEntry(it) })
        .repeated(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = DAY, endDate = d(9), once = DAY.takeIf { once })))
    private fun at(n: Int) = graph.tasks.on(d(n)).single()
    private fun all() = graph.tasks.from("2026-01-01")
    private fun days() = all().map { it.date }
    private fun planned(n: Int) = at(n).plan.sectionIds()
    private fun log(task: Task, vararg sections: Int?) = graph.log.logSession(task.target, SessionInput(task.date, sections.map { SegmentMark(it, confidence = 3) }))

    @Test fun `each day plans what is left, and with nothing left the series is over`() {
        val id = series(); assertEquals(movements, planned(0)); log(at(0), movements[1]); assertTrue(at(0).done, "one of them is a day's work"); assertEquals(movements - movements[1], planned(1))
        on(bench, 1); graph.routines.extendSchedule(); assertNull(graph.tasks.skips(d(1)).values.single().notice); log(at(1), movements[0]); assertEquals(listOf(movements[2]), planned(2))
        on(bench, 3); val last = log(at(3), movements[2]); assertEquals((0..3).map(::d), days()); assertTrue(graph.tasks.isOver(graph.tasks.series(id)!!)); on(bench, 5); graph.routines.extendSchedule(); assertEquals(4, days().size)
        graph.log.deleteSession(last); assertEquals((0..3).map(::d) + (5..9).map(::d), days()); assertEquals(listOf(movements[2]), planned(5)); assertFalse(graph.tasks.isOver(graph.tasks.series(id)!!))
    }
    @Test fun `days written later plan what is left too`() {
        val id = series(); log(at(0), movements[0]); bench.journal.series.update(id) { it.copy(rule = it.rule.copy(endDate = d(30))) }; on(bench, 10); graph.routines.extendSchedule(); assertEquals(movements.drop(1), planned(20))
    }
    @Test fun `a day ticked off counts for all it planned, and can be taken back`() {
        val before = series().let { all() }; graph.tasks.setDone(listOf(at(0).id), true); assertEquals(listOf(DAY), days()); graph.tasks.setDone(listOf(at(0).id), false); assertEquals(before.map { it.date to it.plan }, all().map { it.date to it.plan })
    }
    @Test fun `without the switch every section comes back every day`() { series(once = false); log(at(0), movements[1]); assertFalse(at(0).done); assertEquals(movements, planned(1)); log(at(0), movements[0], movements[2]); assertTrue(at(0).done); assertEquals(10, days().size) }
    @Test fun `switched on later it counts from then, and a series that is over begins anew`() {
        val id = series(once = false); log(at(0), *movements.toTypedArray()); on(bench, 2)
        assertNotNull(graph.planningModels.editSeries(id)).run { repeats = repeats.copy(once = true); assertTrue(save()) }; assertEquals(d(2), graph.tasks.series(id)!!.rule.once); assertEquals(movements, planned(3))
        log(at(2), *movements.toTypedArray()); assertEquals((0..2).map(::d), days()); on(bench, 4)
        assertNotNull(graph.planningModels.editSeries(id)).run { assertEquals(d(2), repeats.endDate); repeats = repeats.copy(endMode = EndMode.date, endDate = d(6)); assertTrue(save()) }; assertEquals((0..2).map(::d) + (4..6).map(::d), days()); assertEquals(movements, planned(4))
    }
    @Test fun `methods added to the sections left do not lose the ones studied`() {
        val id = series(); log(at(0), movements[0]); graph.tasks.updateTask(at(1).id, repeatInSeries = true) { t -> t.copy(plan = t.plan.map { it.copy(methods = listOf("Slow")) }) }
        assertEquals(movements.toSet(), graph.tasks.series(id)!!.plan.sectionIds().toSet()); assertEquals(movements.drop(1), planned(2)); assertTrue(at(2).plan.all { it.methods == listOf("Slow") })
    }

    @Test fun `finished by hand, a series ends there and can be taken back`() {
        val id = series(once = false); assertFalse(graph.routines.canFinish(at(1)), "still to come"); on(bench, 2); graph.tasks.moveTasks(listOf(at(5).id), d(12)); val before = all(); val rule = graph.tasks.series(id)!!
        val yesterday = at(1); assertTrue(graph.routines.canFinish(yesterday)); val undo = graph.routines.finish(yesterday, emptySet())
        assertEquals(listOf(d(0), d(1), d(12)), days(), "what was moved stays"); assertTrue(at(1).done); assertFalse(graph.routines.canFinish(at(1))); graph.routines.extendSchedule(); assertEquals(3, days().size)
        undo(); assertEquals(before, all()); assertEquals(rule, graph.tasks.series(id))
    }
    @Test fun `finished by hand, a day with a session begun stays`() { series(once = false); graph.routines.finish(at(0), setOf(at(3).id)); assertEquals(listOf(d(0), d(3)), days()) }
    @Test fun `a number of days ends a series even with something left to study`() {
        val id = series(); graph.tasks.updateSeries(id, DateRange(DAY)) { it.copy(rule = it.rule.copy(endDate = null, occurrences = 3)) }; assertEquals((0..2).map(::d), days()); log(at(0), movements[0]); assertEquals((0..2).map(::d), days())
        on(bench, 3); graph.routines.extendSchedule(); assertEquals(3, days().size); assertTrue(graph.tasks.isOver(graph.tasks.series(id)!!)); assertFalse(graph.routines.canFinish(at(2)))
    }
    @Test fun `finished by hand, a material leaves its routine and can be taken back`() {
        val pool = listOf(sonata, piece("Waltz"), piece("Etude")).map { StudyPoolEntry(PoolType.item, it) }
        val id = graph.routines.createRoutine(StudyRoutine(subjectId = subject, groups = listOf(StudyGroup("g", "G", pool, rotate = true)), matrix = (0..6).associate { "$it" to mapOf("g" to 1) }, weeksAhead = 4, repetitionCap = 9, startDate = DAY))
        val before = all(); val routine = graph.routines[id]; val undo = graph.routines.finish(at(0), emptySet())
        assertTrue(at(0).done); assertEquals(before.size, all().size); assertFalse(all().any { it.date > DAY && it.itemId == at(0).itemId }); assertFalse(graph.routines.canFinish(at(0))); undo(); assertEquals(before, all()); assertEquals(routine, graph.routines[id])
    }
    @Test fun `a piece finished in part leaves its other sections to the routine`() {
        val group = StudyGroup("g", "G", listOf(StudyPoolEntry(PoolType.item, sonata, methods = listOf("Slow")), StudyPoolEntry(PoolType.collection, 1)))
        val left = group.finishing(setOf("segment:${movements[0]}+${movements[2]}")) { movements }; assertEquals(listOf(StudyPoolEntry(PoolType.segment, movements[1], methods = listOf("Slow")), group.pool[1]), left.pool)
        assertEquals(group, group.finishing(setOf("item:99")) { movements }); assertEquals(emptyList(), group.finishing(setOf("item:$sonata", "collection:1")) { movements }.pool)
    }
}
