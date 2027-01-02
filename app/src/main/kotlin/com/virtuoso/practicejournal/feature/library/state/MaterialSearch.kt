package com.virtuoso.practicejournal.feature.library.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.domain.filterLibrary
import com.virtuoso.practicejournal.feature.library.domain.sortLibrary
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** How far back a material counts as practiced lately, and how many are offered before typing. */
private const val LATELY = 60
private const val OFFERED = 8

/** One search over the materials and the collections of every subject, for whoever picks what to study. */
@Stable
class MaterialSearch(private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val sessions: SessionRepository, private val calendar: Calendar, private val t: Texts) {
    var query by mutableStateOf("")
    var filter by mutableStateOf(LibraryFilter())
    private val all by live { library.active() }
    private val links by live { library.links() }
    private val names by live { alphabetical(t.lang.locale) }
    val subjects by live { subjectRepository.active() }
    val composers by live { all.mapNotNull { it.composer }.distinct().sortedWith(names) }
    val allCollections by live { library.collections().sortedWith(compareBy(names) { it.name }) }
    val techniques by live { subjectRepository.techniques() }
    /** Of what was added last: a new one likely belongs with it. */
    val lastSubject by live { all.maxByOrNull { it.createdAt }?.subjectId }
    /** Something was asked. */
    val asked by live { query.isNotBlank() || filter != LibraryFilter() }

    val items by live { sortLibrary(filterLibrary(all, filter, links).filter { matchesSearch(query, it.title, it.composer, it.catalog) }, LibrarySort.title, t.lang.locale) }
    /** With the materials inside; a filter is about materials, and leaves them out. */
    val collections by live {
        val there = all.map { it.id }.toSet(); val inside = links.filter { it.itemId in there }.groupBy({ it.collectionId }, { it.itemId })
        if (filter != LibraryFilter()) emptyList() else allCollections.filter { it.id in inside && matchesSearch(query, it.name, it.composer, it.catalog) }.map { it to inside.getValue(it.id) }
    }
    /** Ids of what was practiced lately, the latest first. */
    val recent by live {
        val lately = sessions.between(shiftDay(calendar.today, -LATELY), null).asReversed(); val sections = library.sections(lately.flatMap { it.marks.sectionIds() }.distinct()).associate { it.id to it.itemId }
        lately.flatMap { s -> listOfNotNull(s.itemId).ifEmpty { s.marks.sectionIds().mapNotNull(sections::get) + s.marks.mapNotNull { it.itemId } } }.distinct()
    }
    /** What was practiced last, then what was added last. */
    val offered by live { val byId = all.associateBy { it.id }; (recent + all.sortedByDescending { it.createdAt }.map { it.id }).distinct().mapNotNull(byId::get).take(OFFERED) }
    fun clear() { query = ""; filter = LibraryFilter() }
}
