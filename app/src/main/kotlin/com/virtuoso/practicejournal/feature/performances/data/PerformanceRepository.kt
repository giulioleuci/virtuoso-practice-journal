package com.virtuoso.practicejournal.feature.performances.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceItem
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.MaterialUser
import com.virtuoso.practicejournal.feature.performances.domain.Stop
import com.virtuoso.practicejournal.feature.performances.domain.Upcoming
import com.virtuoso.practicejournal.feature.performances.domain.stopsOf

/** A performance `before` and `after` a save, or about to be deleted when there is no `after`. `gone`: the pieces out of its programme. `emptied`: the routines asked to give them up when it is deleted. */
class PerformanceChange(val before: PerformanceEvent, val after: PerformanceEvent?, val gone: Set<Int>, val emptied: Set<Int> = emptySet())
/** What a save did: the id of the performance and those of the routines drawn again after it. */
class PerformanceSaved(val id: Int, val routines: List<Int>)

/** Concerts, exams and auditions, each with its programme. `follow`: who goes by them, told of every change within it; answers with the ids of the routines that changed too. */
class PerformanceRepository(private val db: Db, private val events: Table<PerformanceEvent>, private val programme: Table<PerformanceItem>, private val library: LibraryRepository, private val profiles: ProfileRepository, private val clock: Clock, private val follow: (PerformanceChange) -> List<Int>) : MaterialUser {
    fun active(): List<PerformanceEvent> = events.active()
    operator fun get(id: Int?): PerformanceEvent? = events[id]
    /** The days of all of them, past ones too: practicing is not expected on them, also with performances switched off. */
    fun days(): Set<String> = events.texts("date", "{deletedAt} IS NULL").toSet()
    /** The performances from `today` on, the nearest first: all of them, or the ones on a subject or with materials of it, and then with those alone. None while they are switched off. */
    fun upcoming(today: String, subjectId: Int? = null): List<Upcoming> = if (!profiles.shows(Feature.performances)) emptyList() else events.active("{date} >= ?", today, order = "{date}, id").mapNotNull { event ->
        val pieces = programme(event.id).filter { subjectId == null || it.subjectId == subjectId }
        if (subjectId != null && pieces.isEmpty() && event.subjectId != subjectId) null else Upcoming(event, pieces.map { it to library.evidenceOf(it) })
    }
    /** The programme with what is drawn of it. A material deleted since is no longer in it, whatever a draw says. */
    fun stops(eventId: Int): List<Stop> = stopsOf(programme(eventId), events[eventId]?.draws, library::sectionsOf)
    /** In the order they are played. */
    fun programme(eventId: Int): List<LibraryItem> = programmeIds(eventId).mapNotNull { library[it]?.takeIf { item -> item.active } }
    fun programmeIds(eventId: Int): List<Int> = rowsOf(eventId).map { it.itemId }
    private fun rowsOf(eventId: Int) = programme.rows("{eventId} = ?", eventId).sortedBy { it.position ?: Int.MAX_VALUE }

    /** Saves an event with its whole programme, in the order of `itemIds`. */
    fun save(event: PerformanceEvent, itemIds: List<Int>): PerformanceSaved = db.transaction {
        library.demandItems(itemIds); val before = events[event.id]
        val kept = event.copy(draws = event.draws?.map { d -> d.copy(from = d.from.filter { it.item in itemIds }) }?.filter { it.from.isNotEmpty() }?.ifEmpty { null })
        val id = events.put(if (event.id == 0) kept.copy(createdAt = clock.now()) else kept); val present = rowsOf(id)
        val gone = present.filter { it.itemId !in itemIds }; programme.deleteAll(gone.map { it.id })
        programme.addAll((itemIds.distinct() - present.map { it.itemId }.toSet()).map { PerformanceItem(eventId = id, itemId = it, createdAt = clock.now()) })
        // Places are written only once the order is another than the one they were added in.
        if (programmeIds(id) != itemIds.distinct()) programme.putAll(rowsOf(id).map { it.copy(position = itemIds.indexOf(it.itemId)) })
        PerformanceSaved(id, if (before == null) emptyList() else follow(PerformanceChange(before, events[id], gone.map { it.itemId }.toSet())))
    }
    /** `emptied`: the routines whose groups on it give up its pieces; the others keep them. */
    fun remove(id: Int, emptied: Set<Int> = emptySet()) = db.transaction { events[id]?.let { follow(PerformanceChange(it, null, programmeIds(id).toSet(), emptied)) }; programme.deleteWhere("{eventId} = ?", id); events.delete(id) }

    override fun forget(itemId: Int, segmentIds: Set<Int>) = programme.take("{itemId} = ?", itemId)
}
