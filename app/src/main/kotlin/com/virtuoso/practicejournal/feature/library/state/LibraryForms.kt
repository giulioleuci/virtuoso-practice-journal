package com.virtuoso.practicejournal.feature.library.state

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
import com.virtuoso.practicejournal.core.domain.Pitch
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.TechniqueFamily
import com.virtuoso.practicejournal.core.domain.TechniqueSpec
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.allKeysTitle
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collectionLink
import com.virtuoso.practicejournal.core.domain.keyName
import com.virtuoso.practicejournal.core.domain.keys
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plain
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.techniqueTitle
import com.virtuoso.practicejournal.core.domain.trimmed
import com.virtuoso.practicejournal.core.domain.with
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.libraryItemErrors
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** A material being written, with its sections and its collections: a new one of `kind`, called `title` until told otherwise, or `item`. */
@Stable
class ItemForm(kind: LibraryKind, item: LibraryItem?, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val profiles: ProfileRepository, feedback: Feedback, private val t: Texts, title: String = "", subjectId: Int? = null, composer: String? = null) {
    val subjects by live { subjectRepository.active() }
    val collections by live { library.collections().sortedBy { it.name.lowercase() } }
    val isNew = item == null
    var draft by mutableStateOf(item ?: LibraryItem(subjectId = subjectId ?: subjects.firstOrNull()?.id ?: 0, kind = kind, title = title.trim(), composer = composer, createdAt = 0))
    var sections by mutableStateOf(library.sectionsOf(item?.id)); private set
    var collectionIds by mutableStateOf(item?.let { library.collectionsOf(it.id).map { c -> c.id } }.orEmpty())
    /** The titles the technique made, to tell them apart from one typed. */
    private var made = item?.technique?.let(::titles).orEmpty()
    private fun titles(spec: TechniqueSpec) = listOf(techniqueTitle(spec, t.current), techniqueTitle(spec, t.current, twins = false))

    val subject by live { subjects.find { it.id == draft.subjectId } }
    val techniques by live { subjectRepository.techniquesOf(draft.subjectId) }
    /** Whether the material may be a scale, an arpeggio or a cadence in a key. */
    val structured by live { draft.kind.structured }
    /** Whether it can be said what is played from memory. */
    val asksMemory by live { profiles.shows(Feature.memory) }
    private val result by live { if (structured) draft else draft.copy(technique = null) }
    val errors by live { if (everyKey) every.flatMap { (item, keys) -> libraryItemErrors(item, keys, t.current) } else libraryItemErrors(result.trimmed(), sections.map { it.trimmed() }, t.current) }

    /** In every key at once: a material for each of `types`, with a section for each key, in place of the one of the page. */
    private var allKeys by mutableStateOf(false)
    val everyKey by live { allKeys && structured && draft.technique != null }
    private var ticked by mutableStateOf(emptyList<String>())
    val types by live { val family = draft.technique?.family?.types.orEmpty(); family.filter { it in ticked }.ifEmpty { family.take(1) } }
    fun pickTypes(next: List<String>) { ticked = next }
    fun inEveryKey(on: Boolean) { allKeys = on; if (draft.technique == null) setTechnique(TechniqueSpec(TechniqueFamily.scale, Pitch.C, TechniqueFamily.scale.types[0])) }
    var chromatic by mutableStateOf(false)
    val every by live { draft.technique?.let { base -> types.map { base.copy(type = it) } }.orEmpty().map { spec ->
        draft.copy(title = allKeysTitle(spec, t.current), technique = null).trimmed() to keys(spec.isMinor, chromatic).mapIndexed { i, key -> Segment(label = keyName(key, spec.isMinor, t.current), position = i) }
    } }

    fun setTechnique(spec: TechniqueSpec?) {
        val next = spec?.let(::titles); if (next == null) allKeys = false
        draft = draft.copy(technique = spec, title = if (next != null && (draft.title.isBlank() || draft.title in made)) next[0] else draft.title); if (next != null) made = next
    }

    /** The name of a section not added yet. */
    var sectionName by mutableStateOf("")
    fun addSection() { if (sectionName.isNotBlank()) place(sections + Segment(label = sectionName.trim(), position = 0)); sectionName = "" }
    fun moveSection(from: Int, to: Int) = place(sections.moved(from, to))
    fun removeSection(section: Segment) = place(sections - section)
    /** Starts from what was suggested: nothing is saved yet. Ids below zero are of what is not in the library. */
    fun take(item: LibraryItem, all: List<Segment>) { draft = item.copy(id = maxOf(item.id, 0)); place(all) }
    /** Fills in what was read from the score, only where nothing is written: `item` for the material, `parts` for the sections, each with its place among those of the page or null for a new one. */
    fun fill(item: LibraryItem, parts: List<Pair<Int?, Segment>>) {
        val kind = if (isNew && draft.title.isBlank()) item.kind else draft.kind; val tempo = item.goal?.takeIf { kind.tempo && draft.targetBpm == null && draft.noteVal == null }
        draft = draft.copy(kind = kind, title = draft.title.ifBlank { item.title }, composer = draft.composer.orNull() ?: item.composer, catalog = draft.catalog.orNull() ?: item.catalog, targetBpm = tempo?.bpm ?: draft.targetBpm, noteVal = tempo?.noteVal ?: draft.noteVal, techniqueIds = draft.techniqueIds.orEmpty().ifEmpty { item.techniqueIds })
        val all = sections.mapIndexed { i, own -> parts.find { it.first == i }?.second?.takeIf { own.barStart == null && own.barEnd == null }?.let { own.copy(barStart = it.barStart, barEnd = it.barEnd) } ?: own } + parts.filter { it.first == null }.map { (_, s) -> if (kind.tempo) s else s.copy(targetBpm = null, noteVal = null) }
        // New ones among the old: in the order of the score, once every one has its bars. Movements that count from 1 again stay as they were read.
        place(if (sections.isNotEmpty() && all.all { it.barStart != null }) all.sortedBy { it.barStart } else all)
    }
    fun updateSection(i: Int, section: Segment) { sections = sections.with(i, section) }
    /** A section not saved yet has an id of its own, far from those of the suggestions, so that the page can follow it when it moves. */
    private var fresh = Int.MIN_VALUE
    private fun place(list: List<Segment>) { sections = list.mapIndexed { i, s -> s.copy(position = i, id = if (s.id == 0) fresh++ else s.id) } }

    val changed by changes { listOf(draft, sections, collectionIds, sectionName, allKeys, ticked, chromatic) }
    private val once = SaveOnce(feedback)
    /** The id it was saved with. */
    var savedId: Int? = null; private set
    /** `then`: what else is written with it, or not at all. */
    fun save(then: (Int) -> Unit = {}) = if (everyKey) once(t("technique.made", "count" to every.size)) { library.saveItems(every, collectionIds) } else once(t(if (isNew) "toast.added" else "toast.updated")) { savedId = library.saveItem(result, sections.map { it.copy(id = maxOf(it.id, 0)) }, collectionIds, then) }
    /** Another material of the subject with the same title. */
    val twin by live { if (!isNew || draft.title.isBlank()) null else library.ofSubject(draft.subjectId).find { plain(it.title) == plain(draft.title) } }
}

/** A collection being written: its own fields. */
@Stable
class CollectionForm(kind: CollectionKind, collection: Collection?, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, feedback: Feedback, private val t: Texts) {
    val subjects by live { subjectRepository.active() }
    val isNew = collection == null
    var draft by mutableStateOf(collection ?: Collection(kind = kind, name = ""))
    val valid by live { problems { collection(draft.trimmed()) }.isEmpty() }
    val changed by changes { listOf(draft) }
    private val once = SaveOnce(feedback)
    /** Returns the id it was saved with; null when it was not. */
    fun save(): Int? { var id: Int? = null; once(t(if (isNew) "toast.collectionCreated" else "toast.collectionUpdated")) { id = library.saveCollection(draft) }; return id }
}

/** A new material written from inside a collection, with its number and its page there. */
@Stable
class PlacedForm(private val collectionId: Int, val item: ItemForm, reference: String?, page: Int?, private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    var reference by mutableStateOf(reference)
    var page by mutableStateOf(page)
    val valid by live { item.errors.isEmpty() && problems { collectionLink(CollectionItem(collectionId = collectionId, itemId = 1, position = 0, reference = this@PlacedForm.reference, pageStart = this@PlacedForm.page, createdAt = 0)) }.isEmpty() }
    fun save() = item.save { library.place(it, collectionId, reference, page) }
    /** Puts here one that was already in the library. */
    fun use(itemId: Int) = feedback.attempt(done = t("toast.pieceAdded")) { library.place(itemId, collectionId, reference, page) }
}
