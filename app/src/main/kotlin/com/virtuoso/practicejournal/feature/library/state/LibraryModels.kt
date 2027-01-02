package com.virtuoso.practicejournal.feature.library.state

import com.virtuoso.practicejournal.core.domain.byMaterial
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
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collectionLink
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.knownByDay
import com.virtuoso.practicejournal.core.domain.latestMarks
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.partsToMemorize
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.standingOf
import com.virtuoso.practicejournal.core.domain.tempo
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
import com.virtuoso.practicejournal.feature.library.domain.nextNumber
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
    /** `view` outlives the visit's absence from the screen: whoever draws the list keeps it. */
    fun list(view: MutableState<LibraryView>) = LibraryListModel(view, library, subjects, sessions, questions, calendar, feedback, t)
    /** `subjectId`: the subject it starts from. */
    fun search(subjectId: Int? = null) = MaterialSearch(library, subjects, sessions, calendar, t).apply { filter = LibraryFilter(subjectId = subjectId) }
    fun sectionsOf(itemId: Int) = live { library.sectionsOf(itemId) }
    /** A new material, called as it was searched for. */
    fun newMaterial(title: String, subjectId: Int?) = ItemForm(LibraryKind.piece, null, library, subjects, profiles, feedback, t, title, subjectId)
    fun item(id: Int) = ItemModel(id, library, subjects, questions, profiles)
    /** Of a new material of `kind`, with 0; null when it is gone. */
    fun itemForm(id: Int, kind: LibraryKind): ItemForm? { val item = library[id]?.takeIf { it.deletedAt == null }; return if (id != 0 && item == null) null else ItemForm(kind, item, library, subjects, profiles, feedback, t) }
    fun collections(kind: MutableState<CollectionKind>) = CollectionsModel(kind, library, feedback, t)
    fun collection(id: Int) = CollectionModel(id, library, subjects, profiles, feedback, t)
    fun collectionForm(kind: CollectionKind, collection: Collection?) = CollectionForm(kind, collection, library, subjects, feedback, t)
    /** Every session that worked on one section, the latest first. */
    fun sectionHistory(itemId: Int, sectionId: Int) = live { library.sessionsOf(itemId).filter { s -> s.marks.any { it.covers(sectionId) } } }
    fun techniqueNames(ids: List<Int>) = live { subjects.techniqueNames(ids) }
    /** Whether what is played from memory is part of the app. */
    val showsMemory by live { profiles.shows(Feature.memory) }
}

/** What the list shows, kept as it was for whoever comes back to it. */
@Serializable
data class LibraryView(val kind: LibraryKind = LibraryKind.piece, val search: String = "", val sort: LibrarySort = LibrarySort.recent, val favoritesFirst: Boolean = true, val repertoireFirst: Boolean = true, val grouped: Boolean = false)

/** A material with what the list says of it. `waiting`: some of its `questions` are still open. */
data class LibraryRow(val item: LibraryItem, val subject: Subject?, val techniques: List<String>, val sections: Int, val questions: Int, val waiting: Boolean, /** Null without recent sessions. */ val standing: Standing?)

/** The materials of one kind, searched, filtered and in order. */
@Stable
class LibraryListModel(
    view: MutableState<LibraryView>, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val sessions: SessionRepository, private val questions: QuestionRepository,
    private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    var view by view
    var filter by mutableStateOf(LibraryFilter())

    private val names by live { alphabetical(t.lang.locale) }
    private val items by live { library.ofKind(this.view.kind) }
    val subjects by live { subjectRepository.active() }
    val techniques by live { subjectRepository.techniques() }
    val collections by live { library.collections().sortedWith(compareBy(names) { it.name }) }
    val composers by live { items.mapNotNull { it.composer }.distinct().sortedWith(names) }
    val isEmpty by live { items.isEmpty() }
    private val links by live { library.links() }

    /** The sessions of the last eight weeks, those the chart draws: the whole history grows for years and is never read. */
    private val itemOf by live { library.sections().associate { it.id to it.itemId } }
    private val recent by live { sessions.between(shiftDay(calendar.today, -55), calendar.today).byMaterial(itemOf) }
    private fun standing(item: LibraryItem, sections: List<Segment>) = recent[item.id]?.let { history ->
        standingOf(sections, item.goal, { tempos -> tempos.none { it.members.isEmpty() } && sections.any { s -> tempos.none { it.covers(s.id) } } }) { has -> latestMarks(history, has).values.toList() }
    }
    val rows by live {
        val subjectOf = subjects.associateBy { it.id }; val techniqueOf = techniques.associate { it.id to it.name }; val sections = library.sections().groupBy { it.itemId }; val asked = questions.all().groupBy { it.itemId }
        val v = this.view; val found = filterLibrary(items, filter, links).filter { matchesSearch(v.search, it.title, it.composer, it.catalog, it.notes, *it.tags.orEmpty().toTypedArray(), *it.techniqueIds.orEmpty().mapNotNull(techniqueOf::get).toTypedArray()) }
        sortLibrary(found, v.sort, t.lang.locale, v.repertoireFirst, v.favoritesFirst).map { item ->
            val questions = asked[item.id].orEmpty()
            LibraryRow(item, subjectOf[item.subjectId], item.techniqueIds.orEmpty().mapNotNull(techniqueOf::get), sections[item.id].orEmpty().size, questions.size, questions.any { !it.resolved }, standing(item, sections[item.id].orEmpty()))
        }
    }
    /** Under each collection; the materials in none come last, under null. */
    val groups by live {
        val inside = links.groupBy({ it.collectionId }, { it.itemId }).mapValues { it.value.toSet() }; val kept = collections.flatMap { inside[it.id].orEmpty() }.toSet()
        collections.map { c -> c to rows.filter { it.item.id in inside[c.id].orEmpty() } } + listOf(null to rows.filter { it.item.id !in kept }).filter { it.second.isNotEmpty() }
    }
    /** The best tempo of each material week by week. */
    val best by live { sessions.weeklyBest(calendar.today, itemOf) }

    fun clearFilters() { filter = LibraryFilter(); view = view.copy(search = "") }
    fun toggleFavorite(item: LibraryItem) { feedback.attempt { library.setFavorite(item.id, item.isFavorite != true) } }
    fun toggleRepertoire(item: LibraryItem) { val kept = item.inRepertoire == true; feedback.attempt(done = t(if (kept) "repertoire.removed" else "repertoire.added")) { library.setInRepertoire(item.id, !kept) } }
    fun delete(item: LibraryItem) { feedback.undoable(t(if (library.isStudied(item.id)) "toast.archivedKeptInHistory" else "toast.deleted"), { library.removeItem(item.id) }) { it?.invoke() } }
}

/** A recording with the tempo its session reached. */
data class Clip(val recording: Recording, val tempo: Tempo?)

/** One material with its sections and everything done on it. */
@Stable
class ItemModel(private val id: Int, private val library: LibraryRepository, private val subjects: SubjectRepository, private val questions: QuestionRepository, private val profiles: ProfileRepository) {
    /** Null when there is none, or no longer. */
    val item by live { library[id]?.takeIf { it.active } }
    val sections by live { library.sectionsOf(id) }
    /** The latest first. */
    val sessions by live { library.sessionsOf(id) }
    val openQuestions by live { questions.countOpen(id) }
    private val recordings by live { library.recordingsOf(id) }
    /** The clips of a section, or all those of the material, the newest first. */
    fun clips(sectionId: Int? = null): List<Clip> = recordings.mapNotNull { r ->
        val marks = sessions.find { it.id == r.sessionId }?.marks.orEmpty()
        val mark = if (sectionId == null) topMark(marks) else marks.find { it.covers(sectionId) }
        val of = r.segmentId
        // One recorded on a section of a group is one of every section studied with it.
        if (sectionId != null && of != sectionId && (of == null || mark?.covers(of) != true)) null else Clip(r, mark?.tempo)
    }.sortedWith(compareByDescending<Clip> { it.recording.date }.thenByDescending { it.recording.createdAt })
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
    /** The parts to be memorised, and how many were known after each day that said so; null with nothing to draw. */
    val memory by live { item?.takeIf { profiles.shows(Feature.memory) }?.let { partsToMemorize(it, sections) }?.takeIf { it.size > 1 }?.let { parts -> knownByDay(parts, sessions).map { (day, known) -> day to known.size.toDouble() }.takeIf { it.isNotEmpty() }?.let { parts.size to it } } }
    val weeks by live { weeklySessionCounts(sessions.map { it.date }, 12, profiles.profile.weekStart) }
}

/** A list searched by its `words` and by composer, in the order of its titles, the first of the words. */
@Stable
class ComposerSearch<T>(t: Texts, list: () -> List<T>, private val composerOf: (T) -> String?, private val words: (T) -> List<String?>) {
    var search by mutableStateOf("")
    var composer by mutableStateOf<String?>(null)
    private val names by live { alphabetical(t.lang.locale) }
    private val all by live(list)
    val isEmpty by live { all.isEmpty() }
    val composers by live { all.mapNotNull(composerOf).distinct().sortedWith(names) }
    val found by live { all.filter { (composer == null || composerOf(it) == composer) && matchesSearch(search, *words(it).toTypedArray()) }.sortedWith(compareBy(names) { words(it)[0].orEmpty() }) }
    fun clear() { search = ""; composer = null }
}

/** Collections of one kind, searched and in order. */
@Stable
class CollectionsModel(kind: MutableState<CollectionKind>, private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    private val shownKind = kind
    var kind: CollectionKind
        get() = shownKind.value
        set(value) { shownKind.value = value; list.composer = null }
    val list = ComposerSearch(t, { library.collections(this.kind) }, { it.composer }) { listOf(it.name, it.composer, it.catalog, it.edition) }
    /** How many materials each collection holds. */
    val sizes by live { library.links().groupingBy { it.collectionId }.eachCount() }

    fun remove(collection: Collection) { feedback.undoable(t("toast.collectionRemoved"), { library.removeCollection(collection.id) }) { library.restoreCollection(collection, it) } }
}

/** A material in its place in a collection. */
data class Placed(val link: CollectionItem, val item: LibraryItem)

/** One collection: its materials in order, and the rest of the library to add from. */
@Stable
class CollectionModel(private val id: Int, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val profiles: ProfileRepository, private val feedback: Feedback, private val t: Texts) {
    val collection by live { library.collection(id)?.takeIf { it.active } }
    val subjects by live { subjectRepository.active().associateBy { it.id } }
    private val materials by live { library.active() }
    private val links by live { library.linksOf(id) }
    val inside by live { val byId = materials.associateBy { it.id }; links.mapNotNull { link -> byId[link.itemId]?.let { Placed(link, it) } } }

    /** What can still be added. */
    val rest = ComposerSearch(t, { val held = links.map { it.itemId }.toSet(); materials.filter { it.id !in held } }, { it.composer }) { listOf(it.title, it.composer) }

    fun add(item: LibraryItem) { feedback.attempt(done = t("toast.pieceAdded")) { library.addToCollection(id, listOf(item.id)) } }
    fun remove(placed: Placed) { feedback.undoable(t("toast.pieceRemoved"), { library.removeFromCollection(id, listOf(placed.item.id)) }) { library.restoreLink(placed.link) } }
    /** Swaps two neighbours shown, whatever deleted material lies between. */
    fun swap(i: Int, other: Int) { val ids = links.map { it.itemId }; feedback.attempt { library.reorderCollection(id, ids.moved(ids.indexOf(inside[i].item.id), ids.indexOf(inside[other].item.id))) } }

    /** A new material to write here, called `title`: like the last one here, or like the one just written (`after`), whose number it follows. */
    fun newMaterial(title: String, after: PlacedForm? = null): PlacedForm {
        val like = after?.item?.draft ?: inside.lastOrNull()?.item
        val form = ItemForm(like?.kind ?: LibraryKind.piece, null, library, subjectRepository, profiles, feedback, t, title, after?.item?.draft?.subjectId ?: collection?.defaultSubjectId ?: like?.subjectId, if (after != null) like?.composer else collection?.composer)
        return PlacedForm(id, form, after?.reference?.let(::nextNumber), after?.page, library, feedback, t)
    }

    /** The reference and pages of a material being written. */
    var linking by mutableStateOf<CollectionItem?>(null)
    val linkValid by live { linking?.let { problems { collectionLink(it) }.isEmpty() } == true }
    fun saveLink() { val link = linking; if (link != null && linkValid && feedback.attempt { library.updateLink(link) }) linking = null }
}
