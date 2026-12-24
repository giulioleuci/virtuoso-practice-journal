package com.virtuoso.practicejournal.feature.practice.domain

import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.SegmentMark
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/** A session being written, kept on the device until it is saved or discarded. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SessionDraft(
    @EncodeDefault val marks: List<SegmentMark> = emptyList(), @EncodeDefault val notes: String = "",
    /** The practice clock's reading, so a restart resumes the time. */
    val durationMs: Long? = null,
    val improved: String? = null, val nextFocus: String? = null, @EncodeDefault val clips: List<AudioDraft> = emptyList(),
    @EncodeDefault val needHelp: Boolean = false, @EncodeDefault val helpText: String = "", val helpSegmentId: Int? = null,
    val subjectId: Int? = null, val itemId: Int? = null, val title: String? = null, val date: String? = null,
) {
    /** Whether anything worth discarding was entered: what the plan filled in does not count. */
    val hasContent get() = listOf(notes, improved, nextFocus, title).any { !it.isNullOrBlank() } || clips.isNotEmpty() || needHelp ||
        marks.any { m -> listOf(m.confidence, m.mood, m.focus, m.relaxation).any { it != null && it != 0 } || !m.notes.isNullOrBlank() || m.repetitions.orEmpty().any { it.count > 0 || it.targetCount == null } }
}
