package com.virtuoso.practicejournal.feature.performances.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.missingRatings
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.performances.domain.ToPlay
import com.virtuoso.practicejournal.feature.performances.domain.drawn
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.practice.state.Recall
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import kotlinx.serialization.Serializable

/** The longest a session can be. */
private const val DAY = 86_400_000L

/** How far a rehearsal has come: what was drawn of the programme at the start, how long each piece took so far and what was said of it. `since`: when the piece being played began, null before the first and after the last. */
@Serializable
data class Rehearsed(val programme: List<ToPlay> = emptyList(), val since: Long? = null, val times: List<Long> = emptyList(), /** By place in the programme: two sections of a piece may be drawn. */ val marks: Map<Int, SegmentMark> = emptyMap())

/** What is played at a place of the programme, counted from 0. */
data class Turn(val at: Int, val item: LibraryItem, val section: Segment?) { val title get() = listOfNotNull(item.title, section?.label).joinToString(" · ") }

/** The programme of an event played in its order, with a new draw each time where only a part is asked, timed piece by piece; each piece rated at the end becomes a session of its own, or its results could not be told from those of the others. */
@Stable
class RehearsalModel(
    eventId: Int, state: MutableState<Rehearsed>, performances: PerformanceRepository, private val library: LibraryRepository, private val sessions: SessionRepository, private val profiles: ProfileRepository,
    private val log: SessionLog, private val clock: Clock, private val random: () -> Double, feedback: Feedback, private val t: Texts,
) {
    private var kept by state
    val event by live { performances[eventId] }
    val stops by live { performances.stops(eventId) }
    val isPlaying by live { kept.since != null }
    val isOver by live { kept.since == null && kept.times.isNotEmpty() }
    /** Counted from 1. */
    val at by live { kept.times.size + 1 }
    val count by live { kept.programme.size }
    private fun turn(at: Int) = kept.programme.getOrNull(at)?.let { p -> library[p.itemId]?.let { Turn(at, it, library.section(p.sectionId)) } }
    val current by live { turn(kept.times.size) }
    val following by live { turn(kept.times.size + 1) }
    /** Of the piece being played. */
    fun elapsed() = kept.since?.let { (clock.now() - it).coerceIn(0, DAY) } ?: 0
    fun start() { kept = Rehearsed(stops.drawn(random), clock.now()) }
    /** To the next piece, or to the outcome after the last one or on `stop`. */
    fun next(stop: Boolean = false) { val times = kept.times + elapsed(); kept = kept.copy(times = times, since = clock.now().takeUnless { stop || times.size == kept.programme.size }) }

    /** The piece before, or the last one once it is over. */
    val previous by live { turn(kept.times.size - 1) }
    /** Takes back a tap by mistake: the piece before goes on from the time it had, with what passed since if another was being played. */
    fun back() { val before = kept.times.lastOrNull() ?: return; kept = kept.copy(times = kept.times.dropLast(1), since = (kept.since ?: clock.now()) - before) }

    val played by live { kept.times.indices.mapNotNull(::turn) }
    fun timeOf(turn: Turn) = kept.times[turn.at]
    val total by live { kept.times.sum() }
    fun mark(turn: Turn) = kept.marks[turn.at] ?: SegmentMark(turn.section?.id)
    fun rate(turn: Turn, mark: SegmentMark) { kept = kept.copy(marks = kept.marks + (turn.at to mark)) }
    private val recalls = mutableMapOf<Int, Recall>()
    /** Null where it is not asked. */
    fun fromMemory(turn: Turn) = recalls.getOrPut(turn.at) { Recall(library, sessions, profiles, { turn.item.id }) { listOf(mark(turn)) } }.of(mark(turn))
    private val rated by live { played.filter { missingRatings(mark(it)).isEmpty() } }
    val canSave by live { rated.isNotEmpty() }
    private val once = SaveOnce(feedback)
    fun save() = once(t("rehearsal.saved")) {
        // Not `answered`: a "no" nobody gave, on a whole piece, would undo what is known of its sections.
        log.logSessions(rated.map {
            SessionTarget(subjectId = it.item.subjectId, itemId = it.item.id, title = t("rehearsal.session", "piece" to it.title)) to SessionInput(clock.today(), listOf(mark(it)), durationMs = timeOf(it))
        })
    }
}
