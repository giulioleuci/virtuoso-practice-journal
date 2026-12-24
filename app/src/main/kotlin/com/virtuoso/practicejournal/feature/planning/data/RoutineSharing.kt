@file:OptIn(ExperimentalSerializationApi::class)

package com.virtuoso.practicejournal.feature.planning.data

import androidx.compose.runtime.getValue
import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Refused
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.now
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.domain.ROUTINE_KIND
import com.virtuoso.practicejournal.feature.planning.domain.RoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.SharedEntry
import com.virtuoso.practicejournal.feature.planning.domain.SharedGroup
import com.virtuoso.practicejournal.feature.planning.domain.SharedRoutine
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.util.UUID
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

private val pretty = Json(json) { prettyPrint = true; prettyPrintIndent = "  " }

data class RoutineImport(val routineId: Int, val created: Int, val skipped: Int)

/** Routines as files for other musicians: materials go by name, not by id. */
class RoutineSharing(private val db: Db, private val routines: RoutineRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val clock: Clock) {
    /** The name and text of a routine's file. Tempo rule and per-section repetitions are the owner's own and stay out. */
    fun exportRoutine(id: Int): Pair<String, String> {
        val routine = checkNotNull(routines[id]) { "Routine disappeared" }
        fun entry(pool: StudyPoolEntry): SharedEntry? {
            if (pool.type == PoolType.collection) return library.collection(pool.id)?.let { SharedEntry(pool.type, name = it.name) }
            val section = if (pool.type == PoolType.segment) library.section(pool.id) else null
            val item = library[if (pool.type == PoolType.segment) section?.itemId else pool.id] ?: return null
            return SharedEntry(pool.type, item.title, item.composer, item.kind, section?.label, pool.with?.mapNotNull { library.section(it)?.label }?.ifEmpty { null })
        }
        val column = routine.groups.withIndex().associate { (i, g) -> g.id to "$i" }
        val file = RoutineFile(ROUTINE_KIND, 1, SharedRoutine(
            routine.name, subjects[routine.subjectId]?.name.orEmpty(), routine.groups.map { g -> SharedGroup(g.name, g.repetitionCap, g.combine, g.importance, g.pool.mapNotNull(::entry)) },
            routine.matrix.mapValues { (_, counts) -> counts.filterKeys { it in column }.mapKeys { column.getValue(it.key) } }, routine.weeksAhead, routine.repetitionCap, routine.subtaskOrder, routine.adaptivity, routine.avoidBackToBack,
        ))
        val slug = (routine.name ?: file.routine.subjectName).lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "routine" }
        return "$slug.routine.json" to pretty.encodeToString(file)
    }

    /** Builds a routine in `subjectId` from a file, matching materials by title and composer and creating what is missing. */
    fun importRoutine(file: RoutineFile, subjectId: Int, startDate: String): RoutineImport = db.transaction {
        fun norm(value: String?) = value.orEmpty().trim().lowercase()
        var created = 0; var skipped = 0
        fun item(e: SharedEntry): LibraryItem = library.ofSubject(subjectId).find { norm(it.title) == norm(e.title) && norm(it.composer) == norm(e.composer) }
            ?: library[library.saveItem(LibraryItem(subjectId = subjectId, kind = e.kind!!, title = e.title!!, composer = e.composer, createdAt = clock.now()))]!!.also { created++ }
        fun section(item: LibraryItem, label: String): Int {
            fun present() = library.sectionsOf(item.id)
            present().find { norm(it.label) == norm(label) }?.let { return it.id }
            library.saveItem(item, present().let { it + Segment(label = label, position = it.size) }); created++
            return present().first { norm(it.label) == norm(label) }.id
        }
        fun entry(e: SharedEntry): StudyPoolEntry? = when (e.type) {
            PoolType.collection -> library.collections().find { norm(it.name) == norm(e.name) }?.let { StudyPoolEntry(e.type, it.id) }.also { if (it == null) skipped++ }
            PoolType.item -> StudyPoolEntry(e.type, item(e).id)
            PoolType.segment -> item(e).let { item -> StudyPoolEntry(e.type, section(item, e.label!!), e.with?.map { section(item, it) }?.ifEmpty { null }) }
        }
        val r = file.routine
        val groups = r.groups.withIndex().associate { (i, g) -> "$i" to StudyGroup("${UUID.randomUUID()}", g.name, g.pool.mapNotNull(::entry), g.repetitionCap, g.combine, g.importance) }.filterValues { it.pool.isNotEmpty() }
        if (groups.isEmpty()) throw Refused("routine.importEmpty")
        val id = routines.createRoutine(StudyRoutine(
            name = r.name, subjectId = subjectId, groups = groups.values.toList(), matrix = r.matrix.mapValues { (_, counts) -> counts.filterKeys { it in groups }.mapKeys { groups.getValue(it.key).id } },
            weeksAhead = r.weeksAhead, repetitionCap = r.repetitionCap, subtaskOrder = r.subtaskOrder, adaptivity = r.adaptivity, avoidBackToBack = r.avoidBackToBack, startDate = startDate,
        ))
        RoutineImport(id, created, skipped)
    }
}
