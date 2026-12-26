package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.SectionRef
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.knownByDay
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.partsToMemorize
import com.virtuoso.practicejournal.core.domain.with
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository

/** Whether results are played from memory, for whoever writes `marks` on the material `itemId`: asked only of what is to be memorised, and as the last time until the musician says so. */
@Stable
class Recall(private val library: LibraryRepository, private val sessions: SessionRepository, private val profiles: ProfileRepository, private val itemId: () -> Int?, marks: () -> List<SegmentMark>) {
    private val entries by live { marks().map { SectionRef(it.segmentId, it.with) } }
    /** The last answers by key; none on what is not asked. */
    private val last by live { if (!profiles.shows(Feature.memory)) emptyMap() else entries.mapNotNull { e -> lastOn(e)?.let { e.key to it } }.toMap() }
    private fun lastOn(e: SectionRef): Boolean? {
        val item = library[library.section(e.segmentId)?.itemId ?: itemId()] ?: return null
        val parts = partsToMemorize(item, library.sectionsOf(item.id)).filter { e.segmentId == null || it in e.members }.ifEmpty { return null }
        return knownByDay(parts, (sessions.ofItem(item.id) + sessions.studying(null, e.members)).distinctBy { it.id }).lastOrNull()?.second.orEmpty().containsAll(parts)
    }
    /** Null where it is not asked. */
    fun of(mark: SegmentMark): Boolean? = last[mark.key]?.let { mark.fromMemory ?: it }
    /** With the answers nobody touched, as they are shown. */
    fun answered(marks: List<SegmentMark>) = marks.map { it.copy(fromMemory = of(it) ?: it.fromMemory) }
}
