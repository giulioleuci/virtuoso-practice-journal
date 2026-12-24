package com.virtuoso.practicejournal.feature.performances.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceItem
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.ui.now
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.MaterialUser
import kotlinx.serialization.json.put

/** Concerts, exams and auditions, each with its programme. */
class PerformanceRepository(private val db: Db, private val events: Table<PerformanceEvent>, private val programme: Table<PerformanceItem>, private val library: LibraryRepository, private val clock: Clock) : MaterialUser {
    fun active(): List<PerformanceEvent> = events.active()
    operator fun get(id: Int): PerformanceEvent? = events[id]
    fun programme(eventId: Int): List<LibraryItem> = programmeIds(eventId).mapNotNull { library[it]?.takeIf { item -> item.active } }
    fun programmeIds(eventId: Int): List<Int> = programme.rows("{eventId} = ?", eventId).map { it.itemId }

    /** Saves an event with its whole programme. */
    fun save(event: PerformanceEvent, itemIds: List<Int>): Int = db.transaction {
        library.demandItems(itemIds, performable = true)
        val id = events.put(if (event.id == 0) event.copy(createdAt = clock.now()) else event); val present = programme.rows("{eventId} = ?", id)
        programme.deleteAll(present.filter { it.itemId !in itemIds }.map { it.id })
        programme.addAll((itemIds.distinct() - present.map { it.itemId }.toSet()).map { PerformanceItem(eventId = id, itemId = it, createdAt = clock.now()) })
        id
    }
    fun remove(id: Int) = db.transaction { programme.deleteWhere("{eventId} = ?", id); events.delete(id) }

    override fun performs(itemId: Int) = programme.count("{itemId} = ?", itemId) > 0
    override fun forget(itemId: Int, segmentIds: Set<Int>): () -> Unit { val mine = programme.rows("{itemId} = ?", itemId); programme.deleteWhere("{itemId} = ?", itemId); return { programme.putAll(mine) } }
}
