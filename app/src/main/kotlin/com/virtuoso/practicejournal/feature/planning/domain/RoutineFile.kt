package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Matrix
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.text
import kotlin.math.max
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable

/** One entry of a shared routine: materials by name, not id. `label`: a section; `with`: the sections drawn together with it. */
@Serializable
data class SharedEntry(val type: PoolType, val title: String? = null, val composer: String? = null, val kind: LibraryKind? = null, val label: String? = null, val with: List<String>? = null, val name: String? = null)
@Serializable
data class SharedGroup(val name: String, val repetitionCap: Int? = null, val combine: Boolean? = null, val importance: TaskImportance? = null, @EncodeDefault val pool: List<SharedEntry> = emptyList(), val perSection: Boolean? = null, val rotate: Boolean? = null, val mergeInto: String? = null)
@Serializable
data class SharedRoutine(
    val name: String? = null, val subjectName: String, @EncodeDefault val groups: List<SharedGroup> = emptyList(), @EncodeDefault val matrix: Matrix = emptyMap(), val weeksAhead: Int, val repetitionCap: Int,
    val subtaskOrder: SubtaskOrder? = null, val adaptivity: StudyAdaptivity? = null, val avoidBackToBack: Boolean? = null,
)
@Serializable data class RoutineFile(val kind: String, val version: Int, val routine: SharedRoutine)
internal const val ROUTINE_KIND = "virtuoso-routine"

/** Reads a routine file; throws when it is not one. */
fun parseRoutineFile(text: String): RoutineFile = json.decodeFromString<RoutineFile>(text).also { file ->
    require(file.kind == ROUTINE_KIND && file.version == 1) { "Not a routine file" }
    val r = file.routine
    requireValid(problems {
        r.name?.let { text(it, 80, "name") }; max(r.subjectName, 80, "subjectName"); range(r.groups.size, 1..50, "groups"); range(r.weeksAhead, 1..52, "weeksAhead"); range(r.repetitionCap, 1..50, "repetitionCap")
        check(r.matrix.all { (day, counts) -> day.singleOrNull() in '0'..'6' && counts.values.all { it in 0..20 } }, "matrix")
        each("groups", r.groups) { g ->
            text(g.name, 80, "name"); positive(g.repetitionCap, "repetitionCap"); range(g.pool.size, 0..200, "pool"); check(g.combine != true || g.perSection != true, "perSection")
            check(g.mergeInto == null || g.combine == true && g.mergeInto.isNotBlank(), "mergeInto"); max(g.mergeInto, 80, "mergeInto")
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
