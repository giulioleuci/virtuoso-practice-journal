package com.virtuoso.practicejournal.feature.planning

import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.holidayOn
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.SkipDay
import com.virtuoso.practicejournal.feature.planning.domain.SkipNotice
import com.virtuoso.practicejournal.feature.planning.domain.SkipShape.mixed
import com.virtuoso.practicejournal.feature.planning.domain.SkipShape.partial
import com.virtuoso.practicejournal.feature.planning.domain.SkipShape.whole
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand.due
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand.elsewhere
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand.open
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand.resumed
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand.scattered
import com.virtuoso.practicejournal.feature.planning.domain.TaskSkips
import com.virtuoso.practicejournal.feature.planning.domain.skipDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkipsTest {
    private val today = "2026-12-28"
    private fun skips(past: List<SkipDay>, planned: Set<Int> = setOf(1, 2), studied: Map<Int, String> = emptyMap(), window: Int = 7, levels: List<Int> = listOf(1, 3, 5), off: (String) -> Boolean = { false }) =
        TaskSkips(planned, past, studied, if (window > 0) shiftDay(today, -window) else null, shiftDay(today, -60), window, levels, off)
    /** Days up to yesterday, the last one on the right: `T` all skipped, `p` part 2 skipped, `c` completed, `.` not planned. */
    private fun days(line: String) = line.reversed().mapIndexedNotNull { i, c -> if (c == '.') null else SkipDay(shiftDay(today, -i - 1), setOf(1, 2), when (c) { 'T' -> setOf(1, 2); 'p' -> setOf(2); else -> emptySet() }) }
    private fun told(n: SkipNotice?) = n?.let { listOf(it.shape, it.level, it.stand, it.count, it.whole) }
    private fun check(line: String, vararg want: Any) = assertEquals(line, want.toList(), told(skips(days(line)).notice))

    @Test fun `a run is of days not completed, whatever was left out`() {
        check("T", whole, 1, open, 1, 1); check("TTTTTT", whole, 3, open, 6, 6); check("p", partial, 1, open, 1, 0); check("pppppp", partial, 3, open, 6, 0)
        check("TTTp", mixed, 2, open, 4, 3); check("ppTTTT", mixed, 3, open, 6, 4); check("pppT", mixed, 2, open, 4, 1)
        check("cT..T", whole, 1, open, 2, 2); assertNull(skips(days("ccc")).notice)
    }
    @Test fun `once completed, it matters whether the skips came in a row`() {
        check("Tc", whole, 1, resumed, 1, 1); check("TTTc", whole, 2, resumed, 3, 3); check("pppc", partial, 2, resumed, 3, 0); check("TTpc", mixed, 2, resumed, 3, 2)
        check("TcTc", whole, 1, scattered, 2, 2); check("pcpc", partial, 1, scattered, 2, 0); check("Tcpc", mixed, 1, scattered, 2, 1); check("TTTcpc", mixed, 2, scattered, 4, 3)
        check("TTTTTTTTcc", whole, 3, resumed, 8, 8); assertNull(skips(days("Tccccccc")).notice); assertNull(skips(days("Tc"), window = 0).notice)
    }
    @Test fun `what is still owed comes before what was made up for`() {
        val past = listOf(SkipDay(shiftDay(today, -1), setOf(1), emptySet()), SkipDay(shiftDay(today, -2), setOf(3), setOf(3)), SkipDay(shiftDay(today, -3), setOf(1, 3), setOf(3)))
        assertEquals(listOf(partial, 1, due, 2, 0), told(skips(past, setOf(1, 3)).notice)); assertEquals(listOf(partial, 1, elsewhere, 2, 0), told(skips(past, setOf(1)).notice))
        assertEquals("studied in another session", listOf(mixed, 1, resumed, 2, 1), told(skips(past, setOf(1), mapOf(3 to shiftDay(today, -1))).notice))
        assertEquals(elsewhere, skips(past, setOf(1), mapOf(3 to shiftDay(today, -3))).notice!!.stand)
        // The last time only something not planned today was left out; or that and something that is.
        val last = SkipDay(shiftDay(today, -1), setOf(1, 2, 3), setOf(2, 3))
        assertEquals(elsewhere, skips(listOf(last), setOf(1)).notice!!.stand); skips(listOf(last), setOf(1, 2)).notice!!.let { assertEquals(open, it.stand); assertTrue(it.also) }; assertFalse(skips(listOf(last), setOf(1, 2, 3)).notice!!.also)
        assertEquals("a group that draws something else is still the same task", open, skips(listOf(SkipDay(shiftDay(today, -1), setOf(3), setOf(3))), setOf(1)).notice!!.stand)
    }
    @Test fun `each part has its own run`() {
        val always = skips(days("pppppp")); assertEquals(listOf(whole, 3, open, 6, 6), told(always.of(setOf(2)))); assertNull(always.of(setOf(1)))
        assertEquals(listOf(whole, 2, resumed, 3, 3), told(skips(days("TTTp")).of(setOf(1))))
        assertEquals("joined sections, one of them studied", listOf(partial, 1, open, 1, 0), told(skips(days("p")).of(setOf(1, 2))))
        assertEquals("studied elsewhere", resumed, skips(days("TT"), studied = mapOf(1 to shiftDay(today, -1))).of(setOf(1))!!.stand)
    }
    @Test fun `days off are passed over, and thresholds are the musician's`() {
        val off = { date: String -> holidayOn(date) != null }
        // The 27th, three days off, then the 23rd and the 22nd.
        assertEquals(3, skips(days("TTTTTT"), off = off).notice!!.count); assertNull(skips(days("TTTc"), off = off).notice)
        assertEquals(1, skips(days("TTTTcT"), off = off).notice!!.count)
        skips(days("TTTTpT"), off = off).let { s -> assertEquals(3, s.notice!!.count); assertEquals(1, s.of(setOf(1))!!.count); assertEquals(3, s.of(setOf(2))!!.count) }
        assertNull(skips(days("T"), levels = listOf(2, 4, 6)).notice); assertEquals(1, skips(days("TT"), levels = listOf(2, 4, 6)).notice!!.level)
    }
    @Test fun `the tasks of one day are one, and a piece planned whole is all of its sections`() {
        fun task(id: Int, plan: List<SegmentEntry>, done: Boolean = false, item: Int? = null) = Task(id = id, date = today, subjectId = 1, title = "T", itemId = item, plan = plan, done = done)
        val sections = { item: Int -> if (item == 7) listOf(1, 2) else emptyList() }; fun studied(vararg marks: SegmentMark) = mapOf(1 to listOf(Session(id = 1, taskId = 1, date = today, subjectId = 1, marks = marks.toList(), createdAt = 0)))
        assertEquals(SkipDay(today, setOf(1, 2), setOf(2)), skipDay(listOf(task(1, listOf(SegmentEntry(1)), done = true), task(2, listOf(SegmentEntry(2)))), emptyMap(), sections))
        assertEquals("a copy that was completed", SkipDay(today, setOf(1), emptySet()), skipDay(listOf(task(1, listOf(SegmentEntry(1)), done = true), task(2, listOf(SegmentEntry(1)))), emptyMap(), sections))
        assertEquals(SkipDay(today, setOf(1, 2), setOf(1, 2)), skipDay(listOf(task(1, emptyList(), item = 7)), emptyMap(), sections)); assertEquals(SkipDay(today, setOf(1, 2), emptySet()), skipDay(listOf(task(1, emptyList(), item = 7)), studied(SegmentMark()), sections))
        val group = task(1, listOf(SegmentEntry(1), SegmentEntry())).copy(drawn = listOf("item:7", "item:9"))
        assertEquals(SkipDay(today, setOf(1, -9), setOf(-9)), skipDay(listOf(group), studied(SegmentMark(1)), sections)); assertEquals(SkipDay(today, setOf(1, -9), setOf(1)), skipDay(listOf(group), studied(SegmentMark()), sections))
    }

    @Test fun `holidays fall on their day every year`() {
        for (easter in listOf("1961-04-02", "2000-04-23", "2008-03-23", "2025-04-20", "2026-04-05", "2027-03-28", "2038-04-25", "2049-04-18", "2076-04-19")) {
            assertEquals(easter, Holiday.easter, holidayOn(easter)); assertEquals(easter, Holiday.easterMonday, holidayOn(shiftDay(easter, 1))); assertNull(holidayOn(shiftDay(easter, -1))); assertNull(holidayOn(shiftDay(easter, 2)))
        }
        assertEquals(listOf(null, Holiday.christmasEve, Holiday.christmas, Holiday.stStephen, null), (23..27).map { holidayOn("2026-12-$it") }); assertEquals(Holiday.assumption, holidayOn("2026-08-15"))
    }
}
