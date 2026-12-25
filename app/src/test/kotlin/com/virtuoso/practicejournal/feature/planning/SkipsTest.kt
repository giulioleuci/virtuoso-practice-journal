package com.virtuoso.practicejournal.feature.planning

import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.holidayOn
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.SkipAlert
import com.virtuoso.practicejournal.feature.planning.domain.taskSkipAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkipsTest {
    private val today = "2026-12-28"
    private fun task(id: Int, daysAgo: Int, sections: Int, done: Boolean = false) = Task(id = id, date = shiftDay(today, -daysAgo), subjectId = 1, linkType = TaskLinkType.free, title = "T", plan = (1..sections).map { SegmentEntry(it) }, done = done, createdAt = 0)
    private fun session(task: Task, sections: List<Int>) = Session(id = task.id, taskId = task.id, date = task.date, subjectId = 1, marks = sections.map { SegmentMark(it) }, createdAt = 0)
    /** `studied`: the sections practiced on each day before today, newest first. */
    private fun alert(sections: Int, studied: List<List<Int>>, off: (String) -> Boolean = { false }): SkipAlert? {
        val past = studied.indices.map { task(it + 1, it + 1, sections) }
        return taskSkipAlert(task(99, 0, sections), past.map(::listOf), past.zip(studied).filter { it.second.isNotEmpty() }.associate { (t, s) -> t.id to listOf(session(t, s)) }, null, shiftDay(today, -60), 7, null, off)
    }

    @Test fun `the level follows how much of the task is left out`() {
        val half = alert(2, List(10) { listOf(1) })!!
        assertEquals(2, half.level(null)); assertEquals(10, half.partial); assertEquals(setOf(2), half.subtasks.keys); assertEquals(3, half.subtasks[2]!!.level(null))
        assertEquals(3, alert(2, List(10) { emptyList() })!!.level(null))
        assertEquals(1, alert(4, List(10) { listOf(1, 2, 3) })!!.level(null)); assertEquals(2, alert(4, List(10) { listOf(1) })!!.level(null))
        assertEquals("a little left out once still shows", 1, alert(4, listOf(listOf(1, 2, 3)))!!.level(null))
        assertEquals("below the first threshold", 0, alert(2, listOf(emptyList()))!!.level(listOf(2, 4, 6)))
        assertNull(alert(2, List(3) { listOf(1, 2) }))
    }

    @Test fun `tasks merged since count as one, done in part when one of them was`() {
        val done = task(2, 1, 1, done = true); val open = task(1, 1, 1).copy(plan = listOf(SegmentEntry(2)))
        val alert = taskSkipAlert(task(99, 0, 2), listOf(listOf(done, open)), emptyMap(), null, shiftDay(today, -60), 7, null) { false }!!
        assertEquals(1, alert.count); assertEquals(1, alert.partial); assertEquals(0.5, alert.share, 0.0)
    }

    @Test fun `a day off is not a skip, but what was studied on it ends the run`() {
        val off = { date: String -> holidayOn(date) != null }
        // 27 December, then three days off, then the 23rd and the 22nd.
        assertEquals(3, alert(2, List(6) { emptyList() }, off)!!.count)
        assertNull(alert(2, listOf(listOf(1, 2)) + List(3) { emptyList() }, off))
        assertEquals(1, alert(2, listOf(emptyList(), listOf(1, 2)) + List(4) { emptyList() }, off)!!.count)
        val part = alert(2, listOf(emptyList(), listOf(1)) + List(4) { emptyList() }, off)!!.subtasks
        assertEquals(1, part[1]!!.count); assertEquals(3, part[2]!!.count)
    }

    @Test fun `holidays fall on their day every year`() {
        for (easter in listOf("1961-04-02", "2000-04-23", "2008-03-23", "2025-04-20", "2026-04-05", "2027-03-28", "2038-04-25", "2049-04-18", "2076-04-19")) {
            assertEquals(easter, Holiday.easter, holidayOn(easter)); assertEquals(easter, Holiday.easterMonday, holidayOn(shiftDay(easter, 1))); assertNull(holidayOn(shiftDay(easter, -1))); assertNull(holidayOn(shiftDay(easter, 2)))
        }
        assertEquals(listOf(null, Holiday.christmasEve, Holiday.christmas, Holiday.stStephen, null), (23..27).map { holidayOn("2026-12-$it") }); assertEquals(Holiday.assumption, holidayOn("2026-08-15"))
    }
}
