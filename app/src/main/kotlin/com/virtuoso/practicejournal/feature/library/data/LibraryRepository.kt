package com.virtuoso.practicejournal.feature.library.data

import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionItem
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Refused
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collectionLink
import com.virtuoso.practicejournal.core.domain.libraryItem
import com.virtuoso.practicejournal.core.domain.memoryOf
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.trimmed
import com.virtuoso.practicejournal.feature.library.domain.MaterialUser
import com.virtuoso.practicejournal.feature.library.domain.PieceEvidence
import com.virtuoso.practicejournal.feature.library.domain.on
import com.virtuoso.practicejournal.feature.library.domain.pieceEvidence
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.sessions.data.Studied
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put

private fun demand(ok: Boolean, key: String) { if (!ok) throw Refused(key) }
private const val IN_ORDER = "{position}, id"

/** What there is to study: the materials with their sections, and the collections that order them. `users`: who keeps records about them, asked before a deletion. */
class LibraryRepository(
    private val db: Db, private val library: Table<LibraryItem>, private val segments: Table<Segment>, private val collections: Table<Collection>, private val links: Table<CollectionItem>,
    private val subjects: SubjectRepository, private val sessions: SessionRepository, private val clock: Clock, private val users: () -> List<MaterialUser>,
) {
    // ---------- Materials ----------

    /** Deleted ones too, for what still names them. */
    operator fun get(id: Int?): LibraryItem? = library[id]
    operator fun get(ids: Iterable<Int>): List<LibraryItem> = library[ids]
    fun active(): List<LibraryItem> = library.active()
    fun ofKind(kind: LibraryKind): List<LibraryItem> = library.active("{kind} = ?", kind)
    fun ofSubject(subjectId: Int?): List<LibraryItem> = if (subjectId == null) emptyList() else library.active("{subjectId} = ?", subjectId)
    fun repertoire(): List<LibraryItem> = library.active("{inRepertoire} = 1").filter { it.kind.performable }
    /** The sessions on what is in the repertoire now, or on all the rest. */
    fun studied(inRepertoire: Boolean) = repertoire().map { it.id }.let { Studied(it, sectionsOf(it.toSet()).map { s -> s.id }, inRepertoire) }
    /** What has no tempo has nothing to say about it, and is complete by confidence alone. `only`: of these sections, as if there were no others. */
    fun evidenceOf(item: LibraryItem, only: List<Segment>? = null): PieceEvidence {
        val sections = only ?: sectionsOf(item.id); val all = sessionsOf(item.id).let { if (only == null) it else it.on(only) }; val e = pieceEvidence(item.targetBpm, sections, all, item.goal).copy(memory = memoryOf(item, sections, all))
        return if (item.kind.tempo) e else e.copy(sections = e.sections.map { it.copy(lastTempo = null, lastAssisted = null) }, best = emptyList(), standing = e.standing.copy(attained = null, everywhere = e.lastStudied != null && e.toDo.isEmpty()))
    }

    internal fun demandItems(ids: List<Int>, performable: Boolean = false) = library[ids].let { found ->
        demand(found.size == ids.distinct().size && found.all { it.active }, "library.error.missing")
        demand(!performable || found.all { it.kind.performable }, "performances.error.material")
    }

    /** Saves a material and, when given, all of its sections (`segments`; the missing ones are removed) and collections. `then` is written with it, or not at all. Returns its id. */
    fun saveItem(input: LibraryItem, segments: List<Segment>? = null, collectionIds: List<Int>? = null, then: (Int) -> Unit = {}): Int {
        val item = input.trimmed(); val sections = segments?.map { it.trimmed() }
        requireValid(problems { libraryItem(item); each("segments", sections) { segment(it) } })
        val at = clock.now()
        return db.transaction {
            demand(subjects[item.subjectId]?.active == true, "library.error.subject")
            val existing = if (item.id == 0) emptyList() else this.segments.rows("{itemId} = ?", item.id)
            val wanted = (item.techniqueIds.orEmpty() + (sections ?: existing.filter { it.active }).flatMap { it.techniqueIds.orEmpty() }).distinct()
            demand(subjects.techniques(wanted).count { it.active && it.subjectId == item.subjectId } == wanted.size, "library.error.techniques")
            val previous = if (item.id == 0) null else library[item.id]
            demand(item.id == 0 || previous?.active == true, "library.error.missing")
            demand(item.kind.performable || item.inRepertoire != true && previous?.inRepertoire != true, "library.error.performable")
            val byId = existing.associateBy { it.id }; val kept = sections.orEmpty().map { it.id }.filter { it != 0 }
            demand(kept.distinct().size == kept.size && kept.all { it in byId }, "library.error.segment")
            val id = library.put(item.copy(createdAt = previous?.createdAt ?: at))
            if (sections != null) {
                removeSections(item.copy(id = id), existing.filter { it.active && it.id !in kept }.map { it.id }, at)
                this.segments.putAll(sections.map { it.copy(itemId = id, createdAt = byId[it.id]?.createdAt ?: at, deletedAt = null) })
            }
            if (collectionIds != null) setItemCollections(id, collectionIds)
            then(id); id
        }
    }
    /** Saves all of them, or none. */
    fun saveItems(all: List<Pair<LibraryItem, List<Segment>>>, collectionIds: List<Int>) = db.transaction { all.forEach { (item, sections) -> saveItem(item, sections, collectionIds) } }
    /** Always softly: plans, pools, tempo ladders and history may name them. */
    private fun removeSections(item: LibraryItem, gone: List<Int>, at: Long) {
        if (gone.isEmpty()) return
        segments.updateAll(gone) { it.copy(deletedAt = at) }
        users().forEach { it.sectionsRemoved(item, gone.toSet()) }
    }

    fun isStudied(itemId: Int): Boolean = sessions.isStudied(itemId, sectionIds(itemId)) || users().any { it.studied(itemId) }
    /** Deletes a material: softly once studied, else with every row that points at it. Returns what puts it all back; null when it was already gone. */
    fun removeItem(id: Int): (() -> Unit)? = db.transaction {
        val item = library[id] ?: return@transaction null
        val back = { library.put(item.copy(deletedAt = null)); Unit }
        if (isStudied(id)) { library.put(item.copy(deletedAt = clock.now())); return@transaction back }
        val sections = segments.ids("{itemId} = ?", id).toSet()
        val restores = listOf(segments.take("{itemId} = ?", id), links.take("{itemId} = ?", id)) + users().map { it.forget(id, sections) }
        library.delete(id);
        { db.transaction { back(); restores.forEach { it() } } }
    }

    fun setInRepertoire(itemId: Int, inRepertoire: Boolean) = db.transaction {
        demandItems(listOf(itemId), performable = inRepertoire)
        library.update(itemId) { it.copy(inRepertoire = inRepertoire, repertoireAddedAt = if (inRepertoire) it.repertoireAddedAt ?: clock.now() else it.repertoireAddedAt) }
    }
    fun setFavorite(itemId: Int, favorite: Boolean) { library.update(itemId) { it.copy(isFavorite = favorite) } }
    fun dismissMergeHint(itemId: Int, key: String) { library.update(itemId) { it.copy(mergeHintsDismissed = (it.mergeHintsDismissed.orEmpty() + key).distinct()) } }
    fun dismissWholeHint(itemId: Int) { library.update(itemId) { it.copy(wholeHintDismissed = true) } }
    /** Materials and sections drop the technique so they stay editable; plans and history keep it. */
    fun removeTechnique(id: Int) = db.transaction {
        library.putAll(library.rows("{techniqueIds} IS NOT NULL").filter { id in it.techniqueIds!! }.map { it.copy(techniqueIds = it.techniqueIds!! - id) })
        segments.putAll(segments.rows("{techniqueIds} IS NOT NULL").filter { id in it.techniqueIds!! }.map { it.copy(techniqueIds = it.techniqueIds!! - id) })
        subjects.retireTechnique(id)
    }

    // ---------- Sections ----------

    /** Deleted ones too, for what still names them. */
    fun section(id: Int?): Segment? = segments[id]
    fun sections(ids: List<Int>): List<Segment> = segments[ids]
    fun sections(): List<Segment> = segments.active(order = IN_ORDER)
    /** What was practised and recorded on a material, by itself or together with others. */
    fun sessionsOf(itemId: Int): List<Session> = sessions.ofItem(itemId, sectionIds(itemId))
    fun recordingsOf(itemId: Int): List<Recording> = sessions.recordingsOf(itemId, sectionIds(itemId))
    fun sectionsOf(itemId: Int?): List<Segment> = if (itemId == null) emptyList() else segments.active("{itemId} = ?", itemId, order = IN_ORDER)
    fun sectionsOf(itemIds: Set<Int>): List<Segment> = segments.active("{itemId} IN ?", itemIds, order = IN_ORDER)
    /** Every section a material ever had. */
    fun sectionIds(itemId: Int): List<Int> = segments.ids("{itemId} = ?", itemId)

    // ---------- Collections ----------

    fun collection(id: Int?): Collection? = collections[id]
    fun collections(ids: List<Int>): List<Collection> = collections[ids]
    fun collections(): List<Collection> = collections.active()
    fun collections(kind: CollectionKind): List<Collection> = collections.active("{kind} = ?", kind)
    fun allCollections(): List<Collection> = collections.rows()
    fun links(): List<CollectionItem> = links.rows(order = IN_ORDER)
    fun linksOf(collectionId: Int): List<CollectionItem> = links.rows("{collectionId} = ?", collectionId, order = IN_ORDER)
    fun collectionsOf(itemId: Int): List<Collection> = links.rows("{itemId} = ?", itemId).mapNotNull { collections[it.collectionId] }

    /** Saves a collection's own fields; returns its id. */
    fun saveCollection(input: Collection): Int {
        val collection = input.trimmed(); val at = clock.now()
        requireValid(problems { collection(collection) })
        if (collection.id == 0) return collections.add(collection.copy(createdAt = at, updatedAt = at))
        demand(collections.update(collection.id) { demand(it.active, "collection.error.missing"); collection.copy(createdAt = it.createdAt, updatedAt = at, deletedAt = null) }, "collection.error.missing")
        return collection.id
    }
    /** Returns the links it held, for [restoreCollection]. */
    fun removeCollection(id: Int): List<CollectionItem> = db.transaction {
        linksOf(id).also { links.deleteAll(it.map { link -> link.id }); collections.update(id) { c -> c.copy(deletedAt = clock.now(), updatedAt = clock.now()) } }
    }
    fun restoreCollection(collection: Collection, held: List<CollectionItem>) = db.transaction {
        // Archived materials keep their place; one erased meanwhile has none to go back to.
        val there = library[held.map { it.itemId }].map { it.id }.toSet()
        collections.put(collection.copy(deletedAt = null, updatedAt = clock.now())); links.putAll(held.filter { it.itemId in there })
    }
    fun addToCollection(collectionId: Int, itemIds: List<Int>) = db.transaction {
        demand(collections[collectionId]?.active == true, "collection.error.missing"); demandItems(itemIds)
        val present = linksOf(collectionId); val have = present.map { it.itemId }.toSet(); val start = (present.maxOfOrNull { it.position } ?: -1) + 1
        links.addAll((itemIds.distinct() - have).mapIndexed { i, itemId -> CollectionItem(collectionId = collectionId, itemId = itemId, position = start + i, createdAt = clock.now()) })
    }
    /** Puts a material in a collection with its number and page there; where nothing is given, one already there keeps its own. */
    fun place(itemId: Int, collectionId: Int, reference: String?, page: Int?) = db.transaction {
        addToCollection(collectionId, listOf(itemId)); val link = linksOf(collectionId).first { it.itemId == itemId }
        updateLink(link.copy(reference = reference ?: link.reference, pageStart = page ?: link.pageStart))
    }
    fun removeFromCollection(collectionId: Int, itemIds: List<Int>) = links.deleteWhere("{collectionId} = ? AND {itemId} IN ?", collectionId, itemIds)
    fun setItemCollections(itemId: Int, collectionIds: List<Int>) = db.transaction {
        demandItems(listOf(itemId))
        val present = links.rows("{itemId} = ?", itemId)
        links.deleteAll(present.filter { it.collectionId !in collectionIds }.map { it.id })
        (collectionIds.distinct() - present.map { it.collectionId }.toSet()).forEach { addToCollection(it, listOf(itemId)) }
    }
    /** Puts back a link taken away by [removeFromCollection]. */
    fun restoreLink(link: CollectionItem) = db.transaction { demandItems(listOf(link.itemId)); if (linksOf(link.collectionId).none { it.itemId == link.itemId }) links.put(link) }
    fun updateLink(link: CollectionItem) { val checked = link.copy(reference = link.reference?.trim()); requireValid(problems { collectionLink(checked) }); demand(links.update(link.id) { checked }, "collection.error.missingLink") }
    fun reorderCollection(collectionId: Int, itemIds: List<Int>) = db.transaction {
        val present = linksOf(collectionId)
        demand(itemIds.size == present.size && itemIds.toSet() == present.map { it.itemId }.toSet(), "collection.error.order")
        links.putAll(present.map { it.copy(position = itemIds.indexOf(it.itemId)) })
    }
}
