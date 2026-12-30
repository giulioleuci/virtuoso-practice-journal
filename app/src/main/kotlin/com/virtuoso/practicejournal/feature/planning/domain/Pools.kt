package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.members

// ---------- Editing what a group of a routine draws from ----------

private fun section(id: Int, with: List<Int>? = null) = StudyPoolEntry(PoolType.segment, id, with)

/** A section drawn within a joined entry counts as held. */
private fun StudyPoolEntry.holds(e: StudyPoolEntry) = poolKey == e.poolKey || type == PoolType.segment && e.type == PoolType.segment && e.with == null && e.id in ref.members
operator fun StudyGroup.contains(e: StudyPoolEntry) = pool.any { it.holds(e) }

/** What becomes one task of those a group gives in a day. */
enum class TaskPer { piece, section, group }
val StudyGroup.per get() = if (combine == true) TaskPer.group else if (perSection == true) TaskPer.section else TaskPer.piece
fun StudyGroup.per(one: TaskPer) = copy(combine = (one == TaskPer.group).takeIf { it }, perSection = (one == TaskPer.section).takeIf { it }, mergeInto = mergeInto.takeIf { one == TaskPer.group })
/** The name of the one task of a group that makes one. */
val StudyGroup.taskTitle get() = mergeInto ?: name

/** The pool in the order it is studied. Outside a custom order it follows the score, so neighbours here are neighbours in the piece. `head`: the first section of an entry made of sections. */
fun StudyGroup.studied(order: SubtaskOrder?, head: (StudyPoolEntry) -> Segment?) = if (order == SubtaskOrder.custom) pool else pool.sortedWith(compareBy({ head(it)?.itemId ?: 0 }, { head(it)?.position ?: 0 }))

fun StudyGroup.with(entries: List<StudyPoolEntry>) = copy(pool = pool + entries.filter { it !in this })
/** A section dropped from a joined entry splits it and keeps its other sections. */
fun StudyGroup.without(entries: List<StudyPoolEntry>) = copy(pool = pool.flatMap { x ->
    if (entries.none { x.holds(it) }) listOf(x) else if (x.with == null) emptyList() else (x.ref.members - entries.filter { it.type == PoolType.segment }.map { it.id }.toSet()).map { section(it) }
})
/** Without what is finished, by pool key. A piece or a joined entry finished only in part leaves its other sections. */
fun StudyGroup.finishing(keys: Set<String>, sectionsOf: (Int) -> List<Int>): StudyGroup {
    val gone = keys.filter { it.startsWith("segment:") }.flatMap { key -> key.substringAfter(":").split("+").map { it.toInt() } }.toSet()
    return copy(pool = pool.flatMap { e ->
        val own = when (e.type) { PoolType.item -> sectionsOf(e.id); PoolType.segment -> e.ref.members; PoolType.collection -> emptyList() }
        if (e.poolKey in keys) emptyList() else if (own.none { it in gone }) listOf(e)
        else (own - gone).map { id -> section(id).copy(repetitions = e.repetitions?.filter { it.segmentId == id }?.ifEmpty { null }, methods = e.methods) }
    }.distinctBy { it.poolKey })
}
fun StudyGroup.replacing(e: StudyPoolEntry) = copy(pool = pool.map { if (it.poolKey == e.poolKey) e else it })
/** Draws the sections of `b` together with those of `a`. */
fun StudyGroup.joining(a: StudyPoolEntry, b: StudyPoolEntry) = copy(pool = pool.mapNotNull { if (it.poolKey == a.poolKey) section(a.id, (a.ref.members + b.ref.members).drop(1)) else if (it.poolKey == b.poolKey) null else it })
fun StudyGroup.splitting(e: StudyPoolEntry) = copy(pool = pool.flatMap { if (it.poolKey == e.poolKey) e.ref.members.map { id -> section(id) } else listOf(it) })

/** Names the entries of the pools of a routine. */
class PoolNames(library: List<LibraryItem>, sections: List<Segment>, collections: List<Collection>) {
    private val items = library.associateBy { it.id }; private val sections = sections.associateBy { it.id }; private val collections = collections.associateBy { it.id }
    /** The first section of an entry made of sections. */
    fun head(e: StudyPoolEntry): Segment? = if (e.type == PoolType.segment) sections[e.id] else null
    fun item(e: StudyPoolEntry): LibraryItem? = items[if (e.type == PoolType.item) e.id else head(e)?.itemId]
    fun sections(e: StudyPoolEntry) = e.ref.members.joinToString(" + ") { sections[it]?.label ?: "—" }
    /** Null when what it points at is gone. */
    fun name(e: StudyPoolEntry): String? = when (e.type) { PoolType.collection -> collections[e.id]?.name; PoolType.item -> item(e)?.title; PoolType.segment -> item(e)?.let { "${it.title} — ${sections(e)}" } }
    /** Whether two entries are sections of the same piece. */
    fun near(a: StudyPoolEntry?, b: StudyPoolEntry) = a != null && head(a) != null && head(a)?.itemId == head(b)?.itemId
}
