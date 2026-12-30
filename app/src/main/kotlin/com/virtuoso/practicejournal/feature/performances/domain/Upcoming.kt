package com.virtuoso.practicejournal.feature.performances.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.feature.library.domain.PieceEvidence
import com.virtuoso.practicejournal.feature.library.domain.behind

/** A performance to come and how ready its `pieces` are, in the order they are played. */
class Upcoming(val event: PerformanceEvent, val pieces: List<Pair<LibraryItem, PieceEvidence>>) {
    /** The pieces with something left to work on, the ones with the most first. */
    val behind get() = pieces.filter { (_, e) -> e.behind > 0 }.sortedByDescending { (_, e) -> e.behind }
}
