package com.virtuoso.practicejournal.feature.performances.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceItem
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.MaterialUser
import kotlinx.serialization.json.put

/** A performance `before` and `after` a save, or about to be deleted when there is no `after`. `gone`: the pieces out of its programme. `emptied`: the routines asked to give them up when it is deleted. */
class PerformanceChange(val before: PerformanceEvent, val after: PerformanceEvent?, val gone: Set<Int>, val emptied: Set<Int> = emptySet())
/** What a save did: the id of the performance and those of the routines drawn again after it. */
class PerformanceSaved(val id: Int, val routines: List<Int>)

/** Concerts, exams and auditions, each with its programme. `follow`: who goes by them, told of every change within it; answers with the ids of the routines that changed too. */
class PerformanceRepository(private val db: Db, private val events: Table<PerformanceEvent>, private val programme: Table<PerformanceItem>, private val library: LibraryRepository, private val clock: Clock, private val follow: (PerformanceChange) -> List<Int>) : MaterialUser {
    fun active(): List<PerformanceEvent> = events.active()
    operator fun get(id: Int?): PerformanceEvent? = events[id]
    fun programme(eventId: Int): List<LibraryItem> = programmeIds(eventId).mapNotNull { library[it]?.takeIf { item -> item.active } }
    fun programmeIds(eventId: Int): List<Int> = programme.rows("{eventId} = ?", eventId).map { it.itemId }

    /** Saves an event with its whole programme. */
    fun save(event: PerformanceEvent, itemIds: List<Int>): PerformanceSaved = db.transaction {
        library.demandItems(itemIds); val before = events[event.id]
        val id = events.put(if (event.id == 0) event.copy(createdAt = clock.now()) else event); val present = programme.rows("{eventId} = ?", id)
        val gone = present.filter { it.itemId !in itemIds }; programme.deleteAll(gone.map { it.id })
        programme.addAll((itemIds.distinct() - present.map { it.itemId }.toSet()).map { PerformanceItem(eventId = id, itemId = it, createdAt = clock.now()) })
        PerformanceSaved(id, if (before == null) emptyList() else follow(PerformanceChange(before, events[id], gone.map { it.itemId }.toSet())))
    }
    /** `emptied`: the routines whose groups on it give up its pieces; the others keep them. */
    fun remove(id: Int, emptied: Set<Int> = emptySet()) = db.transaction { events[id]?.let { follow(PerformanceChange(it, null, programmeIds(id).toSet(), emptied)) }; programme.deleteWhere("{eventId} = ?", id); events.delete(id) }

    override fun forget(itemId: Int, segmentIds: Set<Int>) = programme.take("{itemId} = ?", itemId)
}
