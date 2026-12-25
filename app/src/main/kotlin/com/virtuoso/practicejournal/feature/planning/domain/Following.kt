package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.daysBetween

// ---------- Routines with groups that follow a performance ----------

/** The longest a routine can be. */
const val MAX_WEEKS = 48
/** The weeks a routine takes to reach a day. */
fun weeksUntil(start: String, day: String) = ((daysBetween(start, day) + 6) / 7).coerceIn(1, MAX_WEEKS)
/** Lengthened to reach the new day of a performance, when it reached the old one. */
fun StudyRoutine.reaching(before: String, after: String) = if (after > before && routineEnd(this) >= before) copy(weeksAhead = maxOf(weeksAhead, weeksUntil(startDate, after))) else this

/** The groups on a performance let go of these pieces and of their sections; a collection that holds them stays. `pieceOf`: the piece of a section. */
fun StudyRoutine.lettingGo(eventId: Int, pieces: Set<Int>, pieceOf: (Int) -> Int?) = copy(groups = groups.map { g ->
    if (g.eventId != eventId) g else g.copy(pool = g.pool.filterNot { e -> when (e.type) { PoolType.item -> e.id; PoolType.segment -> pieceOf(e.id); PoolType.collection -> null } in pieces })
})
fun StudyRoutine.unlinked(eventId: Int) = copy(groups = groups.map { if (it.eventId == eventId) it.copy(eventId = null) else it })
/** What is left of a routine once a performance is gone: its groups on it go on without the link or, when they give up its `pieces`, only those with something else. Null when no group is left. */
fun StudyRoutine.without(eventId: Int, pieces: Set<Int>?, pieceOf: (Int) -> Int?): StudyRoutine? {
    if (pieces == null) return unlinked(eventId)
    val left = lettingGo(eventId, pieces, pieceOf).groups.filter { it.eventId != eventId || it.pool.isNotEmpty() }; val ids = left.map { it.id }
    return if (left.isEmpty()) null else copy(groups = left, matrix = matrix.mapValues { (_, counts) -> counts.filterKeys { it in ids } }).unlinked(eventId)
}

/** What a new group on a performance starts with: the pieces of its programme, of the subject of the routine, that nothing else holds. */
fun startingPool(programme: List<LibraryItem>, subjectId: Int?, held: Set<Int>) = programme.filter { it.subjectId == subjectId && it.id !in held }.map { StudyPoolEntry(PoolType.item, it.id) }
