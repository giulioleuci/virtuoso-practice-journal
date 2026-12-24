@file:OptIn(ExperimentalSerializationApi::class)

package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Matrix
import com.virtuoso.practicejournal.core.domain.MetronomePreset
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.preset
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import java.util.UUID
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Files meant for other musicians: a routine, metronome presets. */

/** One entry of a shared routine: materials by name, not id. `label`: a section; `with`: the sections drawn together with it. */
@Serializable
data class SharedEntry(val type: PoolType, val title: String? = null, val composer: String? = null, val kind: LibraryKind? = null, val label: String? = null, val with: List<String>? = null, val name: String? = null)
@Serializable
data class SharedGroup(val name: String, val repetitionCap: Int? = null, val combine: Boolean? = null, val importance: TaskImportance? = null, @EncodeDefault val pool: List<SharedEntry> = emptyList())
@Serializable
data class SharedRoutine(
    val name: String? = null, val subjectName: String, @EncodeDefault val groups: List<SharedGroup> = emptyList(), @EncodeDefault val matrix: Matrix = emptyMap(), val weeksAhead: Int, val repetitionCap: Int,
    val subtaskOrder: SubtaskOrder? = null, val adaptivity: StudyAdaptivity? = null, val avoidBackToBack: Boolean? = null,
)
@Serializable data class RoutineFile(val kind: String, val version: Int, val routine: SharedRoutine)
private const val ROUTINE_KIND = "virtuoso-routine"

private val pretty = Json(json) { prettyPrint = true; prettyPrintIndent = "  " }

/** The name and text of a routine's file. Tempo rule and per-section repetitions are the owner's own and stay out. */
fun Db.exportRoutine(id: Int): Pair<String, String> {
    val routine = checkNotNull(studyRoutines[id]) { "Routine disappeared" }
    fun entry(pool: StudyPoolEntry): SharedEntry? {
        if (pool.type == PoolType.collection) return collections[pool.id]?.let { SharedEntry(pool.type, name = it.name) }
        val section = if (pool.type == PoolType.segment) segments[pool.id] else null
        val item = library[if (pool.type == PoolType.segment) section?.itemId else pool.id] ?: return null
        return SharedEntry(pool.type, item.title, item.composer, item.kind, section?.label, pool.with?.mapNotNull { segments[it]?.label }?.ifEmpty { null })
    }
    val column = routine.groups.withIndex().associate { (i, g) -> g.id to "$i" }
    val file = RoutineFile(ROUTINE_KIND, 1, SharedRoutine(
        routine.name, subjects[routine.subjectId]?.name.orEmpty(), routine.groups.map { g -> SharedGroup(g.name, g.repetitionCap, g.combine, g.importance, g.pool.mapNotNull(::entry)) },
        routine.matrix.mapValues { (_, counts) -> counts.filterKeys { it in column }.mapKeys { column.getValue(it.key) } }, routine.weeksAhead, routine.repetitionCap, routine.subtaskOrder, routine.adaptivity, routine.avoidBackToBack,
    ))
    val slug = (routine.name ?: file.routine.subjectName).lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "routine" }
    return "$slug.routine.json" to pretty.encodeToString(file)
}

/** Reads a routine file; throws when it is not one. */
fun parseRoutineFile(text: String): RoutineFile = json.decodeFromString<RoutineFile>(text).also { file ->
    require(file.kind == ROUTINE_KIND && file.version == 1) { "Not a routine file" }
    val r = file.routine
    requireValid(problems {
        r.name?.let { text(it, 80, "name") }; max(r.subjectName, 80, "subjectName"); range(r.groups.size, 1..50, "groups"); range(r.weeksAhead, 1..52, "weeksAhead"); range(r.repetitionCap, 1..50, "repetitionCap")
        check(r.matrix.all { (day, counts) -> day in listOf("0", "1", "2", "3", "4", "5", "6") && counts.values.all { it in 0..20 } }, "matrix")
        each("groups", r.groups) { g ->
            text(g.name, 80, "name"); positive(g.repetitionCap, "repetitionCap"); range(g.pool.size, 0..200, "pool")
            each("pool", g.pool) { e ->
                if (e.type == PoolType.collection) text(e.name.orEmpty(), 120, "name")
                else { text(e.title.orEmpty(), 140, "title"); check(e.kind != null, "kind"); check(e.composer == null || e.composer.isNotBlank(), "composer"); max(e.composer, 120, "composer") }
                if (e.type == PoolType.segment) { text(e.label.orEmpty(), 140, "label"); check(e.with.orEmpty().size <= 20, "with"); e.with?.forEach { text(it, 140, "with") } }
            }
        }
    })
}

/** Ready-made starting points for a routine. */
enum class RoutineTemplate {
    technique, reading;
    fun file(t: I18n): RoutineFile {
        fun entry(kind: LibraryKind, key: String) = SharedEntry(PoolType.item, t(key), kind = kind)
        val groups = if (this == technique) listOf(
            SharedGroup(t("template.warmup"), pool = listOf(entry(LibraryKind.technique, "template.warmup"))),
            SharedGroup(t("library.kind.technique"), pool = listOf(entry(LibraryKind.technique, "template.scales"), entry(LibraryKind.technique, "template.arpeggios"))),
        ) else listOf(SharedGroup(t("template.reading"), pool = listOf(entry(LibraryKind.exercise, "template.sightReading"), entry(LibraryKind.exercise, "template.rhythm"))))
        val days = if (this == technique) 1..5 else 2..6 step 2
        return RoutineFile(ROUTINE_KIND, 1, SharedRoutine(t("template.$this"), "", groups, days.associate { "$it" to groups.indices.associate { g -> "$g" to 1 } }, 2, 5))
    }
}

data class RoutineImport(val routineId: Int, val created: Int, val skipped: Int)

/** Builds a routine in `subjectId` from a file, matching materials by title and composer and creating what is missing. */
fun Db.importRoutine(file: RoutineFile, subjectId: Int, startDate: String): RoutineImport = transaction {
    fun norm(value: String?) = value.orEmpty().trim().lowercase()
    var created = 0; var skipped = 0
    fun item(e: SharedEntry): LibraryItem = library.active("{subjectId} = ?", subjectId).find { norm(it.title) == norm(e.title) && norm(it.composer) == norm(e.composer) }
        ?: library[saveItem(LibraryItem(subjectId = subjectId, kind = e.kind!!, title = e.title!!, composer = e.composer, createdAt = now()))]!!.also { created++ }
    fun section(item: LibraryItem, label: String): Int {
        fun present() = segments.active("{itemId} = ?", item.id, order = "{position}, id")
        present().find { norm(it.label) == norm(label) }?.let { return it.id }
        saveItem(item, present().let { it + Segment(label = label, position = it.size) }); created++
        return present().first { norm(it.label) == norm(label) }.id
    }
    fun entry(e: SharedEntry): StudyPoolEntry? = when (e.type) {
        PoolType.collection -> collections.active().find { norm(it.name) == norm(e.name) }?.let { StudyPoolEntry(e.type, it.id) }.also { if (it == null) skipped++ }
        PoolType.item -> StudyPoolEntry(e.type, item(e).id)
        PoolType.segment -> item(e).let { item -> StudyPoolEntry(e.type, section(item, e.label!!), e.with?.map { section(item, it) }?.ifEmpty { null }) }
    }
    val r = file.routine
    val groups = r.groups.withIndex().associate { (i, g) -> "$i" to StudyGroup("${UUID.randomUUID()}", g.name, g.pool.mapNotNull(::entry), g.repetitionCap, g.combine, g.importance) }.filterValues { it.pool.isNotEmpty() }
    if (groups.isEmpty()) throw LibraryException("routine.importEmpty")
    val id = createRoutine(StudyRoutine(
        name = r.name, subjectId = subjectId, groups = groups.values.toList(), matrix = r.matrix.mapValues { (_, counts) -> counts.filterKeys { it in groups }.mapKeys { groups.getValue(it.key).id } },
        weeksAhead = r.weeksAhead, repetitionCap = r.repetitionCap, subtaskOrder = r.subtaskOrder, adaptivity = r.adaptivity, avoidBackToBack = r.avoidBackToBack, startDate = startDate,
    ))
    RoutineImport(id, created, skipped)
}

@Serializable private data class PresetFile(val kind: String, val version: Int, val presets: List<MetronomePreset>)
private const val PRESETS_KIND = "virtuoso-metronome-presets"
fun exportPresets(presets: List<MetronomePreset>): String = json.encodeToString(PresetFile(PRESETS_KIND, 1, presets))
/** Presets from a file, with fresh ids; throws when it is not a preset file. */
fun parsePresets(text: String): List<MetronomePreset> = json.decodeFromString<PresetFile>(text).also { file ->
    require(file.kind == PRESETS_KIND && file.version == 1 && file.presets.size <= 100) { "Not a preset file" }
    requireValid(problems { each("presets", file.presets) { preset(it) } })
}.presets.map { it.copy(id = "${UUID.randomUUID()}") }
