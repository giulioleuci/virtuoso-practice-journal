package com.virtuoso.practicejournal.feature.planning

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.RoutineDay
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StepKind
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.TempoStep
import com.virtuoso.practicejournal.core.domain.pauses
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.today.state.DayView
import com.virtuoso.practicejournal.graph
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A Monday. */
private const val DAY = "2026-12-21"

/** Series and routines suspended and gone on with, and copies of a routine. */
@RunWith(RobolectricTestRunner::class)
class PausesTest {
    private val bench = Bench().apply { graph.subjects.initialize(Profile(name = "A", lang = Lang.default, weekStartsOn = 1, onboarded = true), emptyList()) }.also { on(it, DAY) }
    private val graph = bench.graph
    private val subject = graph.subjects.createSubject("Piano", SubjectType.instrument)

    private fun on(bench: Bench, day: String) { val at = LocalDate.parse(day).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); bench.clock = { at } }
    private fun series(rule: TaskRecurrence = TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = DAY)) = TempoOwner(OwnerKind.recurrence, graph.tasks.createSeries(Task(date = rule.startDate, subjectId = subject, linkType = TaskLinkType.free, title = "Scales").repeated(rule)))
    private fun routine(change: (StudyRoutine) -> StudyRoutine = { it }): TempoOwner {
        val pool = List(4) { StudyPoolEntry(PoolType.item, graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = "Piece $it", createdAt = 0))) }
        return TempoOwner(OwnerKind.routine, graph.routines.createRoutine(change(StudyRoutine(name = "Daily", subjectId = subject, groups = listOf(StudyGroup("g", "G", pool, rotate = true)), matrix = (0..6).associate { "$it" to mapOf("g" to 1) }, weeksAhead = 6, repetitionCap = 9, startDate = DAY))))
    }
    private fun days() = graph.tasks.from("2026-01-01").map { it.date }
    private fun at(day: String) = graph.tasks.on(day).single()
    private fun log(task: Int?) = bench.journal.sessions.add(Session(date = bench.today, subjectId = subject, taskId = task, marks = emptyList(), createdAt = 0))
    private fun d(n: Int) = shiftDay(DAY, n)
    private fun pause(owner: TempoOwner, from: Int, to: Int, keep: Set<Int> = emptySet()) {
        val pause = Pause(d(from), d(to)); fun days() = graph.tasks.from("2026-01-01").filter { it.tempoOwner == owner }.map { it.date }
        val before = days(); val inside = before.count { it in pause }; val (gone, kept) = graph.routines.pausing(listOf(owner), pause, keep); assertEquals(inside, gone + kept)
        graph.routines.pause(listOf(owner), pause, keep); assertEquals(kept, days().count { it in pause }, "the numbers told before")
    }
    private fun resume(vararg owners: TempoOwner) = graph.routines.pause(owners.toList(), null, emptySet())

    @Test fun `the days of a pause are empty and come back`() = listOf(series(), routine()).forEach { owner ->
        fun own() = graph.tasks.from("2026-01-01").filter { it.tempoOwner == owner }.map { it.date }
        val before = own(); assertEquals(d(0), before.first()); pause(owner, 0, 2); assertEquals(before.filter { it > d(2) }, own()); assertEquals(Pause(d(0), d(2)), graph.routines.pauseOf(owner))
        resume(owner); assertEquals(before, own()); assertNull(graph.routines.pauseOf(owner))
    }
    @Test fun `one to come leaves the days before it, and is moved or called off`() = listOf(series(), routine()).forEach { owner ->
        fun own() = graph.tasks.from("2026-01-01").filter { it.tempoOwner == owner }.map { it.date }
        val before = own(); pauseOnly(owner, 3, 5); assertEquals(before - setOf(d(3), d(4), d(5)), own()); pauseOnly(owner, 5, 6); assertEquals(before - setOf(d(5), d(6)), own()); resume(owner); assertEquals(before, own())
        assertNull(if (owner.kind == OwnerKind.routine) graph.routines[owner.id]!!.pauses else graph.tasks.series(owner.id)!!.rule.pauses)
    }
    private fun pauseOnly(owner: TempoOwner, from: Int, to: Int) = graph.routines.pause(listOf(owner), Pause(d(from), d(to)), emptySet())
    @Test fun `what was done, studied, begun or changed by hand stays`() = listOf(series(), routine()).forEach { owner ->
        val own = graph.tasks.from("2026-01-01").filter { it.tempoOwner == owner }.associateBy { it.date }; fun id(n: Int) = own.getValue(d(n)).id
        graph.tasks.setDone(listOf(id(1)), true); log(id(2)); bench.journal.tasks.update(id(3)) { it.copy(customized = true) }
        assertEquals(3 to 4, graph.routines.pausing(listOf(owner), Pause(d(0), d(6)), setOf(id(4)))); graph.routines.pause(listOf(owner), Pause(d(0), d(6)), setOf(id(4)))
        assertEquals(listOf(id(1), id(2), id(3), id(4)), graph.tasks.from("2026-01-01").filter { it.tempoOwner == owner && it.date <= d(6) }.map { it.id })
        resume(owner); val back = graph.tasks.from("2026-01-01").filter { it.tempoOwner == owner && it.date <= d(6) }; assertEquals((0..6).map(::d), back.map { it.date }.sorted())
    }
    @Test fun `an early return keeps the days gone by`() {
        val owner = routine { it.copy(exceptions = listOf(RoutineDay(d(2), mapOf("g" to 2)))) }; pause(owner, 0, 20); assertEquals(listOf(d(2), d(2)), days(), "a day changed one by one holds in a pause"); on(bench, d(2)); graph.routines.extendSchedule(); resume(owner)
        assertEquals(listOf(Pause(d(0), d(1))), graph.routines[owner.id]!!.pauses); assertEquals(listOf(d(2), d(2), d(3)), days().take(3))
        assertEquals(setOf(d(0), d(1)), graph.tasks.restDays())
    }
    @Test fun `a day added to a series stays through a pause`() {
        val owner = series(TaskRecurrence(RecurrenceKind.interval, everyXDays = 7, startDate = DAY, included = listOf(d(2)))); pauseOnly(owner, 0, 10)
        assertEquals(d(2), days().first()); assertEquals(0 to 1, graph.routines.pausing(listOf(owner), Pause(d(0), d(10)), emptySet()))
    }
    @Test fun `rotation goes on from where it was`() {
        val owner = routine(); val before = graph.tasks.from(DAY).map { it.title }; pause(owner, 2, 20); on(bench, d(21)); graph.routines.extendSchedule()
        assertEquals(before.take(4), graph.tasks.from(DAY).take(4).map { it.title })
    }
    @Test fun `ten times are ten, pause or not`() {
        val owner = series(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = DAY, occurrences = 10)); assertEquals(10, days().size); pause(owner, 2, 4); assertEquals(d(12), days().last()); assertEquals(10, days().size)
        // An edit during the pause does not lose it.
        assertNotNull(graph.planningModels.editSeries(owner.id)).run { repeats = repeats.copy(excluded = listOf(d(6))); assertTrue(save()) }; assertEquals(d(13), days().last()); assertFalse(d(3) in days()); assertEquals(Pause(d(2), d(4)), graph.routines.pauseOf(owner))
    }
    @Test fun `a pause beyond the end leaves the series where it can be taken up again`() {
        val owner = series(TaskRecurrence(RecurrenceKind.interval, everyXDays = 3, startDate = DAY, endDate = d(9))); val before = days(); assertEquals(4, before.size); pause(owner, 0, 30); assertEquals(emptyList(), days())
        assertEquals(listOf(owner.id), graph.tasks.series().map { it.id }); assertTrue(owner in graph.routines.running()); resume(owner); assertEquals(before, days())
        pause(owner, 0, 30); on(bench, d(9)); assertTrue(graph.tasks.isOver(graph.tasks.series(owner.id)!!)); assertFalse(owner in graph.routines.running())
    }
    @Test fun `a series ended or deleted during a pause is over`() {
        val owner = series(); on(bench, d(1)); log(at(d(0)).id); pause(owner, 2, 9); graph.tasks.endSeries(owner.id); assertTrue(graph.tasks.isOver(graph.tasks.series(owner.id)!!))
        val other = series(); log(graph.tasks.on(d(0)).last().id); pause(other, 2, 9); graph.tasks.removeSeries(other.id); assertFalse(other.id in graph.tasks.series().map { it.id })
    }
    @Test fun `with the app closed for the whole pause it goes on by itself`() = listOf(series(), routine()).forEach { owner ->
        pauseOnly(owner, 1, 25); on(bench, d(28)); graph.routines.extendSchedule(); val own = graph.tasks.from("2026-01-01").filter { it.tempoOwner == owner }.map { it.date }
        assertFalse(own.any { it in Pause(d(1), d(25)) }); assertTrue(d(29) in own); assertEquals(own.distinct(), own); on(bench, DAY)
    }
    @Test fun `a pause is refused in the past or back to front`() { val owner = series(); assertFailsWith<IllegalArgumentException> { pauseOnly(owner, -1, 3) }; assertFails { pauseOnly(owner, 3, 1) }; assertEquals(null, graph.routines.pauseOf(owner)) }

    @Test fun `days nothing was planned for do not break the run`() {
        val owner = series(); val other = routine(); fun practice(n: Int) { on(bench, d(n)); log(null) }; fun streak(day: Int): Int { on(bench, d(day)); return graph.todayModels.day(mutableStateOf(DayView())).streak.streak }
        graph.profiles.update { it.copy(graceDay = false) }; practice(0); practice(1); on(bench, d(2)); pauseOnly(owner, 2, 5); assertEquals(0, streak(6), "the routine goes on")
        on(bench, d(2)); pauseOnly(other, 2, 5); assertEquals(2, streak(6)); practice(4); assertEquals(3, streak(6))
        graph.tasks.createTask(Task(date = d(2), subjectId = subject, linkType = TaskLinkType.free, title = "One")); assertEquals(1, streak(6), "a task put there by hand counts")
    }

    @Test fun `the panel suspends one or all, and going on asks which`() {
        val a = series(); val b = routine(); val model = graph.planningModels.routines().pauses; model.ask(b); assertEquals(1, model.others); assertEquals(DAY, model.from); assertNull(model.tasks)
        model.to = d(1); assertEquals(2 to 0, model.tasks); model.all = true; assertEquals(4 to 0, model.tasks); assertTrue(model.save()); assertEquals(emptyList(), days().filter { it <= d(1) })
        model.resume(a); assertEquals(a, model.resuming); model.resume(a, true); assertNull(model.pauseOf(a)); assertNull(model.pauseOf(b)); model.resuming = null; model.ask(a); model.to = d(2); model.save(); model.resume(a); assertNull(model.resuming); assertNull(model.pauseOf(a))
    }

    @Test fun `a copy has all but the past of the routine`() {
        val rule = TempoProgressionRule(enabled = true, successes = 2, minConfidence = 4, increase = TempoStep(StepKind.percent, 5.0))
        val from = routine { it.copy(name = "N".repeat(80), exceptions = listOf(RoutineDay(d(2))), skipHolidays = true, tempoRule = rule, skipWindow = 9, subtaskOrder = SubtaskOrder.furthest, weeksAhead = 3) }; pause(from, 3, 4); val before = days(); val count = graph.routines.active().size
        val form = graph.planningModels.routine(0, null, null, from.id); assertTrue(form.isNew); assertFalse(form.changed); assertEquals(80, form.name.length); assertTrue(form.name.endsWith("N (copy)")); assertEquals(before, days()); assertEquals(count, graph.routines.active().size)
        assertTrue(form.save()); val old = graph.routines[from.id]!!; val new = graph.routines.active().last(); val id = new.groups.single().id; assertNotEquals("g", id)
        assertEquals(old.copy(id = new.id, name = new.name, groups = listOf(old.groups[0].copy(id = id)), matrix = old.matrix.mapValues { mapOf(id to 1) }, startDate = d(1), exceptions = null, pauses = null, materializedUntil = new.materializedUntil, adaptivity = new.adaptivity, avoidBackToBack = new.avoidBackToBack, tempoRuleRevision = new.tempoRuleRevision, createdAt = new.createdAt), new)
        assertTrue(graph.tasks.from(DAY).any { it.studyRoutineId == new.id && it.date == d(2) })
    }
}
