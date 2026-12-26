package com.virtuoso.practicejournal.core.domain

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class MemoryTest {
    private val piece = LibraryItem(1, 1, LibraryKind.piece, "Ballade", createdAt = 1)
    private val sections = listOf("Theme", "Bridge", "Coda").mapIndexed { i, name -> Segment(i + 1, 1, name, i) }
    private fun played(day: Int, vararg answers: Pair<List<Int>, Boolean?>, at: Long = 0) =
        Session(date = "2026-01-0$day", createdAt = at, marks = answers.map { (ids, yes) -> SegmentMark(ids.firstOrNull(), ids.drop(1).ifEmpty { null }, fromMemory = yes) })
    private fun known(vararg sessions: Session, of: List<Segment> = sections, item: LibraryItem = piece) = memoryOf(item, of, sessions.toList())

    @Test fun `the latest answer on each section counts`() {
        assertEquals(Memory(0, 3, listOf("Theme", "Bridge", "Coda")), known())
        assertEquals(Memory(1, 3, listOf("Bridge", "Coda")), known(played(2, listOf(2) to false), played(1, listOf(1) to true, listOf(2) to true)))
        assertEquals(Memory(1, 3, listOf("Theme", "Coda")), known(played(1, listOf(2) to false, at = 1), played(1, listOf(2) to true, at = 2)), "the same day twice")
        assertEquals(2, known(played(1, listOf(1, 2) to true), played(2, listOf(1) to null))!!.known, "sections together, and a session that said nothing")
        assertEquals(3, known(played(1, emptyList<Int>() to true))!!.known, "the whole piece speaks for all")
        assertEquals(listOf("2026-01-01" to 2, "2026-01-02" to 1), knownByDay(listOf(1, 2, 3), listOf(played(1, listOf(1, 2) to true), played(2, listOf(1) to false))).map { it.first to it.second.size })
    }
    @Test fun `only what is to be memorised is counted, as it stands today`() {
        val all = played(1, listOf(1, 2, 3) to true)
        assertEquals(Memory(2, 2, emptyList()), known(all, of = sections.drop(1))); assertEquals(Memory(3, 4, listOf("New")), known(all, of = sections + Segment(4, 1, "New", 3)))
        assertEquals(Memory(2, 2, emptyList()), known(all, of = sections.map { if (it.id == 1) it.copy(toMemorize = false) else it }))
        assertNull(known(all, item = piece.copy(toMemorize = false))); assertEquals(1, known(all, item = piece.copy(kind = LibraryKind.exercise), of = sections.map { it.copy(toMemorize = it.id == 2) })!!.total)
        assertEquals(Memory(1, 1, emptyList()), known(played(1, emptyList<Int>() to true), of = emptyList())); assertNull(known(of = emptyList(), item = piece.copy(kind = LibraryKind.technique)))
    }
}
