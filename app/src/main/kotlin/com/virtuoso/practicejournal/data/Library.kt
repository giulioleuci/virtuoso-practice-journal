package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionItem
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceItem
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Technique
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collectionLink
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.libraryItem
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.domain.trimmed
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t

/** A rule of the library broken by a save; the message is an i18n key. */
class LibraryException(key: String) : IllegalStateException(key)
private fun demand(ok: Boolean, key: String) { if (!ok) throw LibraryException(key) }

private fun Db.demandItems(ids: List<Int>, performable: Boolean = false) = library[ids].let { found ->
    demand(found.size == ids.distinct().size && found.all { it.active }, "library.error.missing")
    demand(!performable || found.all { it.kind.performable }, "performances.error.material")
}

/** Saves a material and, when given, all of its sections (`segments`; the missing ones are removed) and collections. Returns its id. */
fun Db.saveItem(input: LibraryItem, segments: List<Segment>? = null, collectionIds: List<Int>? = null): Int {
    val item = input.trimmed(); val sections = segments?.map { it.trimmed() }
    requireValid(problems { libraryItem(item); each("segments", sections) { segment(it) } })
    val at = now()
    return transaction {
        demand(subjects[item.subjectId]?.active == true, "library.error.subject")
        val existing = if (item.id == 0) emptyList() else this.segments.rows("{itemId} = ?", item.id)
        val wanted = (item.techniqueIds.orEmpty() + (sections ?: existing.filter { it.active }).flatMap { it.techniqueIds.orEmpty() }).distinct()
        demand(techniques[wanted].count { it.active && it.subjectId == item.subjectId } == wanted.size, "library.error.techniques")
        val previous = if (item.id == 0) null else library[item.id]
        demand(item.id == 0 || previous?.active == true, "library.error.missing")
        demand(item.kind.performable || item.inRepertoire != true && previous?.inRepertoire != true && (item.id == 0 || performanceItems.count("{itemId} = ?", item.id) == 0), "library.error.performable")
        val byId = existing.associateBy { it.id }; val kept = sections.orEmpty().map { it.id }.filter { it != 0 }
        demand(kept.distinct().size == kept.size && kept.all { it in byId }, "library.error.segment")
        val id = library.put(item.copy(createdAt = previous?.createdAt ?: at))
        if (sections != null) {
            removeSections(item.copy(id = id), existing.filter { it.id !in kept }, at)
            this.segments.putAll(sections.map { it.copy(itemId = id, createdAt = byId[it.id]?.createdAt ?: at, deletedAt = null) })
        }
        if (collectionIds != null) setItemCollections(id, collectionIds)
        id
    }
}

/** Deletes sections, softly while anything names them; open tasks from today on drop them, and a plan left empty studies the whole item. */
private fun Db.removeSections(item: LibraryItem, removed: List<Segment>, at: Long) {
    if (removed.isEmpty()) return
    val gone = removed.map { it.id }.toSet(); val planned = tasks.rows("{itemId} = ?", item.id)
    val referenced = planned.flatMap { it.plan.sectionIds() }.toSet() + helpRequests.rows("{itemId} = ?", item.id).mapNotNull { it.segmentId } + recordings.ints("segmentId", "{segmentId} IN ?", gone) +
        sessions.rows("id IN (SELECT id FROM sessions_tempoSegmentIds WHERE key IN ?) OR {itemId} = ?", gone, item.id).flatMap { s -> s.marks.sectionIds() + s.notStudied.orEmpty() + s.snapshot?.segments.orEmpty().map { it.id.toInt() } }
    val (named, free) = gone.partition { it in referenced }
    segments.updateAll(named) { it.copy(deletedAt = it.deletedAt ?: at) }
    segments.deleteAll(free)
    val open = planned.filter { t -> !t.done && t.active && t.date >= today() && t.plan.sectionIds().any { it in gone } }
    val studied = studied(open)
    tasks.putAll(open.filter { it.id !in studied }.map { t -> t.copy(plan = t.plan.mapNotNull { e ->
        // A group loses only the removed sections.
        val left = e.members.filter { it !in gone }
        if (e.segmentId == null) e else if (left.isEmpty()) null else e.copy(segmentId = left[0], with = left.drop(1).ifEmpty { null })
    }.ifEmpty { syncPlan(emptyList(), emptyList(), item) }) })
}

fun Db.isStudied(itemId: Int): Boolean = sessions.count("{itemId} = ? OR {taskId} IN (SELECT id FROM tasks WHERE {itemId} = ?)", itemId, itemId) > 0

/** Every row a deleted material took along, so the whole delete can be undone. */
data class RemovedItem(
    val item: LibraryItem, val segments: List<Segment> = emptyList(), val tasks: List<Task> = emptyList(), val links: List<CollectionItem> = emptyList(), val programme: List<PerformanceItem> = emptyList(),
    val progressions: List<TempoProgression> = emptyList(), val questions: List<HelpRequest> = emptyList(), val routines: List<StudyRoutine> = emptyList(),
)

/** Deletes a material: softly once studied, else with every row that points at it. Null when it was already gone. */
fun Db.removeItem(id: Int): RemovedItem? = transaction {
    val item = library[id] ?: return@transaction null
    if (isStudied(id)) { library.put(item.copy(deletedAt = now())); return@transaction RemovedItem(item) }
    val sections = segments.rows("{itemId} = ?", id); val sectionIds = sections.map { it.id }.toSet()
    fun StudyPoolEntry.here() = type == PoolType.item && this.id == id || type == PoolType.segment && this.id in sectionIds
    RemovedItem(
        item, sections, tasks.rows("{itemId} = ?", id), collectionItems.rows("{itemId} = ?", id), performanceItems.rows("{itemId} = ?", id), tempoProgressions.rows("{context.itemId} = ?", id),
        helpRequests.rows("{itemId} = ?", id), studyRoutines.rows().filter { r -> r.groups.any { g -> g.pool.any { it.here() } } },
    ).also { removed ->
        studyRoutines.putAll(removed.routines.map { r -> r.copy(groups = r.groups.map { g -> g.copy(pool = g.pool.filterNot { it.here() }) }) })
        tempoProgressions.deleteWhere("{context.itemId} = ?", id)
        for (table in listOf(helpRequests, segments, tasks, collectionItems, performanceItems)) table.deleteWhere("{itemId} = ?", id)
        library.delete(id)
    }
}
fun Db.restoreItem(removed: RemovedItem) = transaction {
    library.put(removed.item.copy(deletedAt = null)); segments.putAll(removed.segments); tasks.putAll(removed.tasks); collectionItems.putAll(removed.links); performanceItems.putAll(removed.programme)
    tempoProgressions.putAll(removed.progressions); helpRequests.putAll(removed.questions); studyRoutines.putAll(removed.routines)
}

fun Db.dismissMergeHint(itemId: Int, key: String) { library.update(itemId) { it.copy(mergeHintsDismissed = (it.mergeHintsDismissed.orEmpty() + key).distinct()) } }

// ---------- Collections ----------

fun Db.linksOf(collectionId: Int): List<CollectionItem> = collectionItems.rows("{collectionId} = ?", collectionId, order = "{position}, id")

/** Saves a collection's own fields; returns its id. */
fun Db.saveCollection(input: Collection): Int {
    val collection = input.trimmed()
    requireValid(problems { collection(collection) })
    if (collection.id == 0) return collections.add(collection.copy(createdAt = now(), updatedAt = now()))
    demand(collections.update(collection.id) { demand(it.active, "collection.error.missing"); collection.copy(createdAt = it.createdAt, updatedAt = now(), deletedAt = null) }, "collection.error.missing")
    return collection.id
}
/** Returns the links it held, for [restoreCollection]. */
fun Db.removeCollection(id: Int): List<CollectionItem> = transaction {
    linksOf(id).also { collectionItems.deleteAll(it.map { link -> link.id }); collections.update(id) { it.copy(deletedAt = now(), updatedAt = now()) } }
}
fun Db.restoreCollection(collection: Collection, links: List<CollectionItem>) = transaction {
    demandItems(links.map { it.itemId })
    collections.put(collection.copy(deletedAt = null, updatedAt = now())); collectionItems.putAll(links)
}
fun Db.addToCollection(collectionId: Int, itemIds: List<Int>) = transaction {
    demand(collections[collectionId]?.active == true, "collection.error.missing"); demandItems(itemIds)
    val links = linksOf(collectionId); val have = links.map { it.itemId }.toSet(); val start = (links.maxOfOrNull { it.position } ?: -1) + 1
    collectionItems.addAll((itemIds.distinct() - have).mapIndexed { i, itemId -> CollectionItem(collectionId = collectionId, itemId = itemId, position = start + i, createdAt = now()) })
}
fun Db.removeFromCollection(collectionId: Int, itemIds: List<Int>) = collectionItems.deleteWhere("{collectionId} = ? AND {itemId} IN ?", collectionId, itemIds)
fun Db.setItemCollections(itemId: Int, collectionIds: List<Int>) = transaction {
    demandItems(listOf(itemId))
    val links = collectionItems.rows("{itemId} = ?", itemId)
    collectionItems.deleteAll(links.filter { it.collectionId !in collectionIds }.map { it.id })
    (collectionIds.distinct() - links.map { it.collectionId }.toSet()).forEach { addToCollection(it, listOf(itemId)) }
}
/** Puts back a link taken away by [removeFromCollection]. */
fun Db.restoreLink(link: CollectionItem) = transaction { demandItems(listOf(link.itemId)); if (linksOf(link.collectionId).none { it.itemId == link.itemId }) collectionItems.put(link) }
fun Db.updateLink(link: CollectionItem) { val checked = link.copy(reference = link.reference?.trim()); requireValid(problems { collectionLink(checked) }); demand(collectionItems.update(link.id) { checked }, "collection.error.missingLink") }
fun Db.reorderCollection(collectionId: Int, itemIds: List<Int>) = transaction {
    val links = linksOf(collectionId)
    demand(itemIds.size == links.size && itemIds.toSet() == links.map { it.itemId }.toSet(), "collection.error.order")
    collectionItems.putAll(links.map { it.copy(position = itemIds.indexOf(it.itemId)) })
}

// ---------- Repertoire and performances ----------

fun Db.setInRepertoire(itemId: Int, inRepertoire: Boolean) = transaction {
    demandItems(listOf(itemId), performable = inRepertoire)
    library.update(itemId) { it.copy(inRepertoire = inRepertoire, repertoireAddedAt = if (inRepertoire) it.repertoireAddedAt ?: now() else it.repertoireAddedAt) }
}
/** Saves an event with its whole programme. */
fun Db.saveEvent(event: PerformanceEvent, itemIds: List<Int>): Int = transaction {
    demandItems(itemIds, performable = true)
    val id = performances.put(if (event.id == 0) event.copy(createdAt = now()) else event); val present = performanceItems.rows("{eventId} = ?", id)
    performanceItems.deleteAll(present.filter { it.itemId !in itemIds }.map { it.id })
    performanceItems.addAll((itemIds.distinct() - present.map { it.itemId }.toSet()).map { PerformanceItem(eventId = id, itemId = it, createdAt = now()) })
    id
}
fun Db.removeEvent(id: Int) = transaction { performanceItems.deleteWhere("{eventId} = ?", id); performances.delete(id) }

// ---------- Subjects and techniques ----------

fun Db.createSubject(name: String, type: SubjectType) = subjects.add(Subject(name = name, type = type, layers = type.aspects, createdAt = now()))
/** Soft deletes: materials, plans and history keep pointing at these rows, and backups validate those references. */
fun Db.removeSubject(id: Int) = transaction { val at = now(); techniques.updateAll(techniques.ids("{subjectId} = ?", id)) { it.copy(deletedAt = at) }; subjects.update(id) { it.copy(deletedAt = at) } }
fun Db.editLayers(subjectId: Int, change: (List<String>) -> List<String>) { subjects.update(subjectId) { it.copy(layers = change(layersOf(it)).distinct()) } }
fun Db.setPracticeModifiers(subjectId: Int, names: List<String>) { val trimmed = names.map { it.trim() }; requireValid(problems { methods(trimmed, "practiceModifiers") }); check(subjects.update(subjectId) { it.copy(practiceModifiers = trimmed) }) { "Missing subject" } }
fun Db.addTechnique(subjectId: Int, name: String) = techniques.add(Technique(subjectId = subjectId, name = name, createdAt = now()))
/** Materials and sections drop the technique so they stay editable; plans and history keep it. */
fun Db.removeTechnique(id: Int) = transaction {
    library.putAll(library.rows("{techniqueIds} IS NOT NULL").filter { id in it.techniqueIds!! }.map { it.copy(techniqueIds = it.techniqueIds!! - id) })
    segments.putAll(segments.rows("{techniqueIds} IS NOT NULL").filter { id in it.techniqueIds!! }.map { it.copy(techniqueIds = it.techniqueIds!! - id) })
    techniques.update(id) { it.copy(deletedAt = now()) }
}

/** Ends the onboarding: the profile and its first subjects. */
fun Db.initialize(profile: Profile, first: List<Subject>) = transaction {
    val at = now()
    subjects.addAll(first.map { it.copy(layers = layersOf(it), createdAt = at) }); this.profile = profile.copy(createdAt = at)
}
