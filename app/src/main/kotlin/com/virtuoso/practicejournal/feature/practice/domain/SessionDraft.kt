package com.virtuoso.practicejournal.feature.practice.domain

import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.SegmentMark
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable

/** A session being written, kept on the device until it is saved or discarded. */
@Serializable
data class SessionDraft(
    @EncodeDefault val marks: List<SegmentMark> = emptyList(), @EncodeDefault val notes: String = "",
    /** The practice clock's reading, so a restart resumes the time. */
    val durationMs: Long? = null,
    /** Since when the practice clock runs on from `durationMs`; absent while it is stopped. */
    val since: Long? = null,
    /** The key of the section in hand. */
    val section: String? = null,
    /** Read-through: the tempo is left out of the log. */
    val skipTempo: Boolean = false,
    val nextFocus: String? = null, @EncodeDefault val clips: List<AudioDraft> = emptyList(),
    @EncodeDefault val needHelp: Boolean = false, @EncodeDefault val helpText: String = "", val helpSegmentId: Int? = null,
    val subjectId: Int? = null, val itemId: Int? = null, val title: String? = null, val date: String? = null,
) {
    /** What the practice clock reads; no session is longer than a day. */
    fun practiced(now: Long) = ((durationMs ?: 0) + (since?.let { maxOf(0, now - it) } ?: 0)).coerceAtMost(86_400_000)
    /** The clock read `now`, running on from there or stopped. */
    fun clocked(now: Long, on: Boolean) = copy(durationMs = practiced(now), since = now.takeIf { on })

    /** Whether anything worth discarding was entered: what the plan filled in does not count. */
    val hasContent get() = listOf(notes, nextFocus, title).any { !it.isNullOrBlank() } || clips.isNotEmpty() || needHelp ||
        marks.any { it.hasContent }
}
/** Whether the musician entered anything on this section: `fromMemory` is null until they do. */
val SegmentMark.hasContent get() = RatingKey.entries.any { key -> key.of(this).let { it != null && it != 0 } } || !notes.isNullOrBlank() || fromMemory != null || repetitions.orEmpty().any { it.count > 0 || it.targetCount == null }
