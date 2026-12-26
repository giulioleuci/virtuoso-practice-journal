package com.virtuoso.practicejournal.feature.library.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.TechniqueSpec
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.moved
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
class ItemForm(kind: LibraryKind, item: LibraryItem?, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val profiles: ProfileRepository, feedback: Feedback, private val t: Texts, title: String = "", subjectId: Int? = null) {
    val subjects by live { subjectRepository.active() }
    val collections by live { library.collections().sortedBy { it.name.lowercase() } }
    val isNew = item == null
    var draft by mutableStateOf(item ?: LibraryItem(subjectId = subjectId ?: subjects.firstOrNull()?.id ?: 0, kind = kind, title = title.trim(), createdAt = 0))
    var sections by mutableStateOf(library.sectionsOf(item?.id)); private set
    var collectionIds by mutableStateOf(item?.let { library.collectionsOf(it.id).map { c -> c.id } }.orEmpty())
    /** The title the technique made, to tell it apart from one typed. */
    private var made = item?.technique?.let { techniqueTitle(it, t.current) }

    val subject by live { subjects.find { it.id == draft.subjectId } }
    val techniques by live { subjectRepository.techniquesOf(draft.subjectId) }
    /** Whether the material may be a scale, an arpeggio or a cadence in a key. */
    val structured by live { profiles.profile?.structuredTechnique == true && draft.kind.structured }
    /** Whether it can be said what is played from memory. */
    val asksMemory by live { profiles.shows(Feature.memory) }
    private val result by live { if (structured) draft else draft.copy(technique = null) }
    val errors by live { libraryItemErrors(result.trimmed(), sections.map { it.trimmed() }, t.current) }

    fun setTechnique(spec: TechniqueSpec?) {
        val title = spec?.let { techniqueTitle(it, t.current) }
        draft = draft.copy(technique = spec, title = if (title != null && (draft.title.isBlank() || draft.title == made)) title else draft.title); if (title != null) made = title
    }

    /** The name of a section not added yet. */
    var sectionName by mutableStateOf("")
    fun addSection() { if (sectionName.isNotBlank()) place(sections + Segment(label = sectionName.trim(), position = 0)); sectionName = "" }
    fun moveSection(from: Int, to: Int) = place(sections.moved(from, to))
    fun removeSection(section: Segment) = place(sections - section)
    fun updateSection(i: Int, section: Segment) { sections = sections.with(i, section) }
    private fun place(list: List<Segment>) { sections = list.mapIndexed { i, s -> s.copy(position = i) } }

    val changed by changes { listOf(draft, sections, collectionIds, sectionName) }
    private val once = SaveOnce(feedback)
    /** The id it was saved with. */
    var savedId: Int? = null; private set
    fun save() = once(t(if (isNew) "toast.added" else "toast.updated")) { savedId = library.saveItem(result, sections, collectionIds) }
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
