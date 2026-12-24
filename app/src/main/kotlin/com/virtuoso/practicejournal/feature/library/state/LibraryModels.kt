package com.virtuoso.practicejournal.feature.library.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionItem
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collectionLink
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.domain.filterLibrary
import com.virtuoso.practicejournal.feature.library.domain.sortLibrary
import com.virtuoso.practicejournal.feature.progress.domain.weeklySessionCounts
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import kotlinx.serialization.Serializable

/** The library, for every screen that shows it or changes it. */
@Stable
class LibraryModels(
    private val library: LibraryRepository, private val subjects: SubjectRepository, private val sessions: SessionRepository, private val questions: QuestionRepository,
    private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    val showsPerformances by live { profiles.shows(Feature.performances) }
    /** `view` outlives the visit's absence from the screen: whoever draws the list keeps it. */
    fun list(view: MutableState<LibraryView>) = LibraryListModel(view, library, subjects, sessions, questions, calendar, feedback, t)
    fun item(id: Int) = ItemModel(id, library, subjects, sessions, questions, profiles)
    fun itemForm(kind: LibraryKind, item: LibraryItem?) = ItemForm(kind, item, library, subjects, profiles, feedback, t)
    fun collections(kind: MutableState<CollectionKind>) = CollectionsModel(kind, library, feedback, t)
    fun collection(id: Int) = CollectionModel(id, library, subjects, feedback, t)
    fun collectionForm(kind: CollectionKind, collection: Collection?) = CollectionForm(kind, collection, library, subjects, feedback, t)
    /** Every session that worked on one section, the latest first. */
    fun sectionHistory(itemId: Int, sectionId: Int) = live { sessions.ofItem(itemId).filter { s -> s.marks.any { it.covers(sectionId) } } }
    fun techniqueNames(ids: List<Int>) = live { subjects.techniqueNames(ids) }
}

/** What the list shows, kept as it was for whoever comes back to it. */
@Serializable
data class LibraryView(val kind: LibraryKind = LibraryKind.piece, val search: String = "", val sort: LibrarySort = LibrarySort.recent, val favoritesFirst: Boolean = true, val repertoireFirst: Boolean = true, val grouped: Boolean = false)

/** A material with what the list says of it. `waiting`: some of its `questions` are still open. */
data class LibraryRow(val item: LibraryItem, val subject: Subject?, val techniques: List<String>, val sections: Int, val questions: Int, val waiting: Boolean)

/** The materials of one kind, searched, filtered and in order. */
@Stable
class LibraryListModel(
    view: MutableState<LibraryView>, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val sessions: SessionRepository, private val questions: QuestionRepository,
    private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    var view by view
    var filter by mutableStateOf(LibraryFilter())
    /** Studied already: deleting it asks first. */
    var deleting by mutableStateOf<LibraryItem?>(null)

    private val names by live { alphabetical(t.lang.locale) }
    private val items by live { library.ofKind(this.view.kind) }
    val subjects by live { subjectRepository.active() }
    val techniques by live { subjectRepository.techniques() }
    val collections by live { library.collections().sortedWith(compareBy(names) { it.name }) }
    val composers by live { items.mapNotNull { it.composer }.distinct().sortedWith(names) }
    val isEmpty by live { items.isEmpty() }
    private val links by live { library.links() }

    val rows by live {
        val subjectOf = subjects.associateBy { it.id }; val techniqueOf = techniques.associate { it.id to it.name }; val sections = library.sections().groupingBy { it.itemId }.eachCount(); val asked = questions.all().groupBy { it.itemId }
        val v = this.view; val found = filterLibrary(items, filter, links).filter { matchesSearch(v.search, it.title, it.composer, it.catalog, it.notes, *it.tags.orEmpty().toTypedArray()) }
        sortLibrary(found, v.sort, t.lang.locale, v.repertoireFirst, v.favoritesFirst).map { item ->
            val questions = asked[item.id].orEmpty()
            LibraryRow(item, subjectOf[item.subjectId], item.techniqueIds.orEmpty().mapNotNull(techniqueOf::get), sections[item.id] ?: 0, questions.size, questions.any { !it.resolved })
        }
    }
    /** Under each collection; the materials in none come last, under null. */
    val groups by live {
        val inside = links.groupBy({ it.collectionId }, { it.itemId }).mapValues { it.value.toSet() }; val kept = collections.flatMap { inside[it.id].orEmpty() }.toSet()
        collections.map { c -> c to rows.filter { it.item.id in inside[c.id].orEmpty() } } + listOf(null to rows.filter { it.item.id !in kept }).filter { it.second.isNotEmpty() }
    }
    /** The best tempo of each material week by week. */
    val best by live { sessions.weeklyBest(calendar.today) }

    fun clearFilters() { filter = LibraryFilter(); view = view.copy(search = "") }
    fun toggleFavorite(item: LibraryItem) { feedback.attempt { library.setFavorite(item.id, item.isFavorite != true) } }
    fun toggleRepertoire(item: LibraryItem) { val kept = item.inRepertoire == true; feedback.attempt(done = t(if (kept) "repertoire.removed" else "repertoire.added")) { library.setInRepertoire(item.id, !kept) } }
    fun delete(item: LibraryItem) { if (library.isStudied(item.id)) deleting = item else feedback.undoable(t("toast.deleted"), { library.removeItem(item.id) }) { it?.invoke() } }
    fun archive(item: LibraryItem) = feedback.attempt(done = t("toast.archivedKeptInHistory")) { library.removeItem(item.id) }
}

/** One material with its sections and everything done on it. */
@Stable
class ItemModel(private val id: Int, private val library: LibraryRepository, private val subjects: SubjectRepository, private val sessionRepository: SessionRepository, private val questions: QuestionRepository, private val profiles: ProfileRepository) {
    /** Null when there is none, or no longer. */
    val item by live { library[id]?.takeIf { it.active } }
    val sections by live { library.sectionsOf(id) }
    /** The latest first. */
    val sessions by live { sessionRepository.ofItem(id) }
    val openQuestions by live { questions.countOpen(id) }
    val collections by live { library.collectionsOf(id) }
    private val techniques by live { subjects.allTechniques().associate { it.id to it.name } }
    fun techniqueNames(ids: List<Int>?): List<String> = ids.orEmpty().mapNotNull(techniques::get)
    fun section(sectionId: Int): Segment? = sections.find { it.id == sectionId }

    /** The marks of the last session with a tempo. */
    val lastPlayed by live { sessions.find { s -> s.marks.any { it.bpm != null } }?.marks }
    val hasTempo by live { lastPlayed != null }
    val hasTopTempo by live { sessions.any { topMark(it.marks) != null } }
    /** The mean confidence of each day practised, oldest first. */
    val confidence by live { sessions.asReversed().mapNotNull { s -> meanConfidence(s.marks)?.let { s.date to it } } }
    val weeks by live { weeklySessionCounts(sessions.map { it.date }, 12, profiles.profile.weekStart) }
}

/** Collections of one kind, searched and in order. */
@Stable
class CollectionsModel(kind: MutableState<CollectionKind>, private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    private val shownKind = kind
    var kind: CollectionKind
        get() = shownKind.value
        set(value) { shownKind.value = value; composer = null }
    var search by mutableStateOf("")
    var composer by mutableStateOf<String?>(null)

    private val names by live { alphabetical(t.lang.locale) }
    private val all by live { library.collections(this.kind) }
    val isEmpty by live { all.isEmpty() }
    val composers by live { all.mapNotNull { it.composer }.distinct().sortedWith(names) }
    val found by live { all.filter { (composer == null || it.composer == composer) && matchesSearch(search, it.name, it.composer, it.catalog, it.edition) }.sortedWith(compareBy(names) { it.name }) }
    /** How many materials each collection holds. */
    val sizes by live { library.links().groupingBy { it.collectionId }.eachCount() }

    fun clearFilters() { search = ""; composer = null }
    fun remove(collection: Collection) { feedback.undoable(t("toast.collectionRemoved"), { library.removeCollection(collection.id) }) { library.restoreCollection(collection, it) } }
}

/** A material in its place in a collection. */
data class Placed(val link: CollectionItem, val item: LibraryItem)

/** One collection: its materials in order, and the rest of the library to add from. */
@Stable
class CollectionModel(private val id: Int, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val feedback: Feedback, private val t: Texts) {
    val collection by live { library.collection(id)?.takeIf { it.active } }
    val subjects by live { subjectRepository.active().associateBy { it.id } }
    private val names by live { alphabetical(t.lang.locale) }
    private val materials by live { library.active() }
    private val links by live { library.linksOf(id) }
    val inside by live { val byId = materials.associateBy { it.id }; links.mapNotNull { link -> byId[link.itemId]?.let { Placed(link, it) } } }

    var search by mutableStateOf("")
    var composer by mutableStateOf<String?>(null)
    private val rest by live { val held = links.map { it.itemId }.toSet(); materials.filter { it.id !in held } }
    val composers by live { rest.mapNotNull { it.composer }.distinct().sortedWith(names) }
    val candidates by live { rest.filter { (composer == null || it.composer == composer) && matchesSearch(search, it.title, it.composer) }.sortedWith(compareBy(names) { it.title }) }
    fun clearFilters() { search = ""; composer = null }

    fun add(item: LibraryItem) { feedback.attempt(done = t("toast.pieceAdded")) { library.addToCollection(id, listOf(item.id)) } }
    fun remove(placed: Placed) { feedback.undoable(t("toast.pieceRemoved"), { library.removeFromCollection(id, listOf(placed.item.id)) }) { library.restoreLink(placed.link) } }
    /** Swaps two neighbours shown, whatever deleted material lies between. */
    fun swap(i: Int, other: Int) { val ids = links.map { it.itemId }; feedback.attempt { library.reorderCollection(id, ids.moved(ids.indexOf(inside[i].item.id), ids.indexOf(inside[other].item.id))) } }

    /** The reference and pages of a material being written. */
    var linking by mutableStateOf<CollectionItem?>(null)
    val linkValid by live { linking?.let { problems { collectionLink(it) }.isEmpty() } == true }
    fun saveLink() { val link = linking; if (link != null && linkValid && feedback.attempt { library.updateLink(link) }) linking = null }
}
