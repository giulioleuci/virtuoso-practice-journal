package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.WEEK
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.PoolNames
import com.virtuoso.practicejournal.feature.planning.domain.collectRoutineWarnings
import com.virtuoso.practicejournal.feature.planning.domain.contains
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.planning.domain.without
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.util.UUID

/** A routine as its editor holds it: the draft, what it implies and the ways to change it. `id` 0 is a new one. */
@Stable
class RoutineForm(id: Int, private val routines: RoutineRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar, feedback: Feedback, private val t: Texts) {
    private val initial = routines.active(id)
    val isNew = initial == null
    /** It was deleted, or never was. */
    val missing = id != 0 && initial == null
    var name by mutableStateOf(initial?.name.orEmpty())
    var subjectId by mutableStateOf(initial?.subjectId ?: subjectRepository.active().firstOrNull()?.id); private set
    var groups by mutableStateOf(initial?.groups ?: listOf(newGroup(t("routine.groupDaily")))); private set
    private var matrix by mutableStateOf(initial?.matrix.orEmpty())
    var weeks by mutableIntStateOf(initial?.weeksAhead ?: 4)
    private var ownCap by mutableStateOf(initial?.repetitionCap)
    var order by mutableStateOf(initial?.subtaskOrder ?: SubtaskOrder.library)
    var adaptivity by mutableStateOf(initial?.draws ?: StudyAdaptivity.uniform)
    var apart by mutableStateOf(initial?.avoidBackToBack ?: true)
    var start by mutableStateOf(initial?.startDate ?: calendar.today)
    var tempo by mutableStateOf(initial?.tempoRule)
    var tempoValid by mutableStateOf(true)
    var skip by mutableStateOf(SkipChoice(initial?.skipLevels, initial?.skipWindow, initial?.skipRunDays))
    /** From when the edit redraws the days already generated; a new routine has none. */
    var scope by mutableStateOf(ApplyScope())
    private var fillingId by mutableStateOf<String?>(null)
    /** The group that gets the materials picked. */
    val filling get() = groups.find { it.id == fillingId } ?: groups.firstOrNull()

    val subjects by live { subjectRepository.active() }
    val subject by live { subjectRepository[subjectId] }
    val suggestedName by live { t("routine.suggestedName", "subject" to subjects.find { it.id == subjectId }?.name.orEmpty()) }

    private fun newGroup(name: String) = StudyGroup(UUID.randomUUID().toString(), name)
    fun addGroup() { groups += newGroup("") }
    fun fill(id: String?) { fillingId = id }
    fun patch(group: StudyGroup) { groups = groups.map { if (it.id == group.id) group else it } }
    fun move(from: Int, to: Int) { fillingId = filling?.id; groups = groups.moved(from, to) }
    fun remove(id: String) { groups = groups.filter { it.id != id }; matrix = matrix.mapValues { it.value - id } }
    fun changeSubject(id: Int) { subjectId = id; groups = groups.map { it.copy(pool = emptyList()) } }
    /** Picks or drops entries of the group being filled. */
    fun pick(entries: List<StudyPoolEntry>, on: Boolean) { filling?.let { patch(if (on) it.with(entries) else it.without(entries)) } }

    // Amounts per day.
    fun count(day: Int, group: String) = matrix["$day"]?.get(group) ?: 0
    fun total(day: Int) = groups.sumOf { count(day, it.id) }
    fun set(day: Int, group: String, n: Int) { matrix = matrix + ("$day" to matrix["$day"].orEmpty() + (group to n)) }
    private fun row(day: Int) = groups.associate { it.id to count(day, it.id) }
    fun copyDay(from: Int, to: List<Int>) { val row = row(from); matrix = matrix + to.map { "$it" to row } }
    val days get() = WEEK.filter { total(it) > 0 }
    /** The days that ask for something else than the first one. */
    val uneven get() = days.filter { row(it) != row(days[0]) }
    fun even() = copyDay(days[0], days)
    /** The one amount of a routine with a single group and equal days. */
    val perDay get() = groups.singleOrNull()?.takeIf { days.isNotEmpty() && uneven.isEmpty() }?.let { count(days[0], it.id) }
    fun toggle(day: Int, on: Boolean) { val n = if (on) perDay ?: 1 else 0; matrix = matrix + ("$day" to groups.associate { it.id to n }) }
    fun setPerDay(n: Int) { val id = groups.single().id; matrix = matrix + days.map { "$it" to mapOf(id to n) } }
    var cap: Int get() = ownCap ?: days.size.coerceIn(1, 20); set(n) { ownCap = n }
    val warnings get() = collectRoutineWarnings(groups, matrix, cap).distinctBy { it.groupName }
    /** The most tasks it can generate. */
    val most get() = days.sumOf(::total) * weeks
    val studyDays get() = (0 until weeks * 7).map { shiftDay(start, it) }.filter { weekday(it) in days }.toSet()

    fun nameOf(g: StudyGroup) = g.name.ifBlank { t("routine.groupFallback") }
    // What is missing, by row.
    val noGroups get() = listOfNotNull(t("studyRoutine.errorNoGroups").takeIf { groups.isEmpty() }, t("routine.errorGroupName").takeIf { groups.any { it.name.isBlank() } })
    val noMaterials get() = groups.withIndex().filter { it.value.pool.isEmpty() }.map { (i, g) -> t("routine.errorGroupEmpty", "group" to g.name.ifBlank { t("routine.groupName", "n" to i + 1) }) }
    val noDays get() = listOfNotNull(t("studyRoutine.errorNoDays").takeIf { days.isEmpty() })
    val valid get() = subjectId != null && noGroups.isEmpty() && noMaterials.isEmpty() && noDays.isEmpty() && (initial == null || scope.problem == null) && tempoValid

    val changed by changes { listOf(name, subjectId, groups, matrix, weeks, ownCap, order, adaptivity, apart, start, tempo, skip, scope) }
    private val once = SaveOnce(feedback)
    fun save() = once(t(if (isNew) "toast.routineCreated" else "toast.routineUpdated")) {
        val change = { r: StudyRoutine -> r.copy(
            name = name.trim().ifEmpty { suggestedName }, subjectId = subjectId!!, groups = groups, matrix = days.associate { "$it" to row(it) }, weeksAhead = weeks, repetitionCap = cap, subtaskOrder = order, adaptivity = adaptivity, avoidBackToBack = apart,
            startDate = start, tempoRule = tempo, skipLevels = skip.skipLevels, skipWindow = skip.skipWindow, skipRunDays = skip.skipRunDays,
        ) }
        if (initial != null) routines.updateRoutine(initial.id, scope.range(calendar.today), change) else routines.createRoutine(change(StudyRoutine(subjectId = subjectId!!, weeksAhead = weeks, repetitionCap = cap, startDate = start)))
    }

    // ---------- Materials ----------

    internal val materials by live { library.ofSubject(subjectId) }
    internal val collections by live { library.collections() }
    private val sections by live { library.sections() }
    internal val sectionsOf by live { sections.groupBy { it.itemId } }
    /** The materials of each collection. */
    internal val inside by live { val byId = materials.associateBy { it.id }; library.links().groupBy({ it.collectionId }, { it.itemId }).mapValues { (_, ids) -> ids.mapNotNull(byId::get) } }
    val names by live { PoolNames(materials, sections, collections) }
    fun picker(groupId: String) = PoolPicker(this, groupId)
    /** The pool in the order it is studied. Outside a custom order it follows the score, so neighbours here are neighbours in the piece. */
    fun studied(group: StudyGroup) = if (order == SubtaskOrder.custom) group.pool else group.pool.sortedWith(compareBy({ names.head(it)?.itemId ?: 0 }, { names.head(it)?.position ?: 0 }))
    /** The sections an entry plans repetitions on: null for the whole of a material without sections. */
    fun planned(e: StudyPoolEntry): List<Segment?> = (if (e.type == PoolType.item) sectionsOf[e.id].orEmpty() else listOfNotNull(names.head(e))).ifEmpty { listOf(null) }
}

/** A material, or a collection when it has no `item`, to pick for a group. */
data class PoolRow(val entry: StudyPoolEntry, val title: String, val composer: String?, val item: LibraryItem?)

/** What a routine may draw from, searched and filtered, for one of its groups. */
@Stable
class PoolPicker(private val form: RoutineForm, private val groupId: String) {
    val group by live { form.groups.find { it.id == groupId } ?: StudyGroup(groupId, "") }
    var search by mutableStateOf("")
    /** [ALL], [REPERTOIRE], [COLLECTIONS] or the name of a kind of material. */
    var kind by mutableStateOf(ALL)
    /** The collection being looked into. */
    var within by mutableStateOf<Int?>(null); private set
    val collection by live { form.collections.find { it.id == within } }
    /** The rows picked when "selected only" was switched on, so that unticking one does not make it vanish under the finger. */
    private var pinned by mutableStateOf<Set<String>?>(null)

    private val source by live { within?.let { form.inside[it].orEmpty() } ?: form.materials }
    private fun matches(i: LibraryItem) = matchesSearch(search, i.title, i.composer, i.catalog, *form.sectionsOf[i.id].orEmpty().map { it.label }.toTypedArray())
    private val rows by live {
        source.filter { matches(it) && (kind == ALL || if (kind == REPERTOIRE) it.inRepertoire == true else it.kind.name == kind) }.map { PoolRow(StudyPoolEntry(PoolType.item, it.id), it.title, it.composer, it) } +
            form.collections.filter { c -> within == null && (kind == ALL || kind == COLLECTIONS) && (matchesSearch(search, c.name, c.composer) || form.inside[c.id].orEmpty().any(::matches)) }.map { PoolRow(StudyPoolEntry(PoolType.collection, it.id), it.name, it.composer, null) }
    }
    val shown by live { pinned?.let { kept -> rows.filter { it.entry.poolKey in kept } } ?: rows }
    val kinds by live { listOf(ALL, REPERTOIRE) + LibraryKind.entries.filter { k -> source.any { it.kind == k } }.map { it.name } + listOfNotNull(COLLECTIONS.takeIf { within == null && form.collections.isNotEmpty() }) }
    val isEmpty by live { source.isEmpty() && form.collections.isEmpty() }
    val selectedOnly get() = pinned != null

    fun sections(row: PoolRow) = form.sectionsOf[row.item?.id].orEmpty().map { it to StudyPoolEntry(PoolType.segment, it.id) }
    /** The other groups that draw the same. */
    fun others(row: PoolRow) = form.groups.filter { it.id != groupId && row.entry in it }.joinToString { form.nameOf(it) }
    fun showSelected(on: Boolean) { pinned = if (on) rows.filter { r -> r.entry in group || sections(r).any { it.second in group } }.map { it.entry.poolKey }.toSet() else null }
    fun pickShown(on: Boolean) = form.pick(shown.map { it.entry }, on)
    fun enter(collectionId: Int) { within = collectionId; kind = ALL; search = "" }
    fun leave() { within = null; kind = COLLECTIONS }
    fun clearFilters() { search = ""; kind = ALL }
    companion object { const val ALL = "all"; const val REPERTOIRE = "repertoire"; const val COLLECTIONS = "collection" }
}
