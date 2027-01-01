package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.RoutineDay
import com.virtuoso.practicejournal.core.domain.Segment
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
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.PoolNames
import com.virtuoso.practicejournal.feature.planning.domain.collectRoutineWarnings
import com.virtuoso.practicejournal.feature.planning.domain.contains
import com.virtuoso.practicejournal.feature.planning.domain.countsOn
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.entriesOf
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.startingPool
import com.virtuoso.practicejournal.feature.planning.domain.studied
import com.virtuoso.practicejournal.feature.planning.domain.weeksUntil
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.planning.domain.without
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.util.UUID

/** The longest name of a routine or of a group. */
private const val NAME_MAX = 80

/** A routine as its editor holds it: the draft, what it implies and the ways to change it. `id` 0 is a new one, for the performance `event` when there is one, on `subject` or on what most of its pieces are of, or one like the routine `copy`. `draft`: what it starts from when it was suggested. */
@Stable
class RoutineForm(private val id: Int, event: Int?, subject: Int?, copy: Int?, draft: StudyRoutine?, private val routines: RoutineRepository, private val performances: PerformanceRepository, private val profiles: ProfileRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar, feedback: Feedback, private val t: Texts) {
    private val initial = routines.active(id)
    val isNew = initial == null
    /** It was deleted, or never was. */
    val missing = id != 0 && initial == null
    /** Where the draft starts from: of a copy, with groups of its own, or the tasks of the two would be taken for each other. */
    private val source = draft ?: initial ?: routines.active(copy)?.let { from ->
        val ids = from.groups.associate { it.id to UUID.randomUUID().toString() }
        from.copy(name = from.name?.let { name -> t("routine.copyName").let { "${name.take(NAME_MAX - it.length - 1)} $it" } }, groups = from.groups.map { it.copy(id = ids.getValue(it.id)) }, matrix = from.matrix.mapValues { (_, counts) -> counts.filterKeys { it in ids }.mapKeys { ids.getValue(it.key) } },
            startDate = shiftDay(calendar.today, 1), exceptions = null, pauses = null)
    }
    private val occasion = if (initial == null) performances[event] else null
    /** Never the name of the performance, which Maestro AI must not send: its kind. */
    var name by mutableStateOf(source?.name ?: occasion?.let { t("performances.kind.${it.kind}") }.orEmpty())
    var subjectId by mutableStateOf(source?.subjectId ?: subjectRepository.active().map { it.id }.let { own ->
        val pieces = occasion?.let { performances.programme(it.id) }.orEmpty().groupingBy { it.subjectId }.eachCount()
        listOfNotNull(subject, occasion?.subjectId, pieces.maxByOrNull { it.value }?.key).find { it in own } ?: own.firstOrNull()
    }); private set
    var groups by mutableStateOf(source?.groups ?: listOf(if (occasion == null) newGroup(t("routine.groupDaily")) else following(occasion.id, emptyList(), name))); private set
    private var matrix by mutableStateOf(source?.matrix.orEmpty())
    var weeks by mutableIntStateOf(source?.weeksAhead ?: occasion?.let { weeksUntil(calendar.today, it.date) } ?: 4)
    private var ownCap by mutableStateOf(source?.repetitionCap)
    var order by mutableStateOf(source?.subtaskOrder ?: SubtaskOrder.library)
    var adaptivity by mutableStateOf(source?.draws ?: if (occasion == null) StudyAdaptivity.uniform else StudyAdaptivity.balanced)
    var apart by mutableStateOf(source?.avoidBackToBack ?: true)
    var start by mutableStateOf(source?.startDate ?: calendar.today)
    private var exceptions by mutableStateOf(source?.exceptions.orEmpty())
    var skipHolidays by mutableStateOf(source?.skipHolidays == true)
    val rules = Rules(source?.tempoRule, source)
    /** From when the edit redraws the days already generated; a new routine has none. */
    var scope by mutableStateOf(ApplyScope())
    private var fillingId by mutableStateOf<String?>(null)
    /** The group that gets the materials picked. */
    val filling get() = groups.find { it.id == fillingId } ?: groups.firstOrNull()

    val subjects by live { subjectRepository.active() }
    val subject by live { subjectRepository[subjectId] }
    val suggestedName by live { t("routine.suggestedName", "subject" to subjects.find { it.id == subjectId }?.name.orEmpty()) }

    private fun newGroup(name: String) = StudyGroup(UUID.randomUUID().toString(), name)
    /** A group on a performance, with the pieces of its programme that neither these groups nor another routine hold. */
    private fun following(eventId: Int, groups: List<StudyGroup>, name: String): StudyGroup {
        val held = routines.piecesIn(groups.flatMap { it.pool }) + routines.studying(performances[eventId]!!.date).filterValues { others -> others.any { it.id != id } }.keys
        return newGroup(name).copy(eventId = eventId, pool = startingPool(performances.programme(eventId), performances.sections(eventId), subjectId, held))
    }
    /** `eventId`: the performance it follows. */
    fun addGroup(eventId: Int? = null) { groups += if (eventId == null) newGroup("") else following(eventId, groups, "") }
    fun fill(id: String?) { fillingId = id }
    fun patch(group: StudyGroup) { groups = groups.map { if (it.id == group.id) group else it } }
    /** The names other groups are merged into, for this one to join. */
    fun merges(g: StudyGroup) = groups.mapNotNull { it.mergeInto?.trim() }.distinctBy { it.lowercase() }.filter { !it.equals(g.mergeInto?.trim(), true) }
    fun move(from: Int, to: Int) { fillingId = filling?.id; groups = groups.moved(from, to) }
    fun remove(id: String) { groups = groups.filter { it.id != id }; matrix = matrix.mapValues { it.value - id }; exceptions = exceptions.map { it.copy(counts = it.counts - id) } }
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
    val most get() = totals.values.sum()

    // Single days.
    private fun on(date: String) = StudyRoutine(subjectId = 0, matrix = matrix, weeksAhead = weeks, repetitionCap = 1, startDate = start, exceptions = exceptions, skipHolidays = skipHolidays, pauses = initial?.pauses).countsOn(date, profiles::isOff)
    /** How much each day of the routine asks for. */
    val totals by live { (0 until weeks * 7).map { shiftDay(start, it) }.associateWith { date -> on(date).let { counts -> groups.sumOf { counts[it.id] ?: 0 } } } }
    /** The days that do not go like the week, excluded ones too. */
    val ownDays get() = exceptions.map { it.date }.toSet()
    fun count(date: String, group: String) = on(date)[group] ?: 0
    fun set(date: String, group: String, n: Int) = change(date, groups.associate { it.id to count(date, it.id) } + (group to n))
    fun exclude(date: String) = change(date, emptyMap())
    private fun change(date: String, counts: Map<String, Int>) { likeWeek(date); exceptions += RoutineDay(date, counts.filterValues { it > 0 }) }
    fun likeWeek(date: String) { exceptions = exceptions.filter { it.date != date } }

    fun nameOf(g: StudyGroup) = g.name.ifBlank { t("routine.groupFallback") }
    // What is missing, by row.
    val noGroups get() = listOfNotNull(t("studyRoutine.errorNoGroups").takeIf { groups.isEmpty() }, t("routine.errorGroupName").takeIf { groups.any { it.name.isBlank() } })
    val noMaterials get() = groups.withIndex().filter { it.value.pool.isEmpty() && it.value.eventId == null }.map { (i, g) -> t("routine.errorGroupEmpty", "group" to g.name.ifBlank { t("routine.groupName", "n" to i + 1) }) }
    val noDays get() = listOfNotNull(t("studyRoutine.errorNoDays").takeIf { days.isEmpty() })
    val valid get() = subjectId != null && noGroups.isEmpty() && noMaterials.isEmpty() && noDays.isEmpty() && (initial == null || scope.problem == null) && rules.valid

    val changed by changes { listOf(name, subjectId, groups, matrix, weeks, ownCap, order, adaptivity, apart, start, exceptions, skipHolidays, rules.tempo, rules.skip, scope) }
    private val once = SaveOnce(feedback)
    fun save() = once(t(if (isNew) "toast.routineCreated" else "toast.routineUpdated")) {
        val change = { r: StudyRoutine -> r.copy(
            name = name.trim().ifEmpty { suggestedName }, subjectId = subjectId!!, groups = groups.map { it.copy(mergeInto = it.mergeInto?.trim()) }, matrix = days.associate { "$it" to row(it) }, weeksAhead = weeks, repetitionCap = cap, subtaskOrder = order, adaptivity = adaptivity, avoidBackToBack = apart,
            startDate = start, exceptions = exceptions.sortedBy { it.date }.ifEmpty { null }, skipHolidays = true.takeIf { skipHolidays }, tempoRule = rules.tempo, skipLevels = rules.skip.skipLevels, skipWindow = rules.skip.skipWindow, skipRunDays = rules.skip.skipRunDays,
        ) }
        if (initial != null) routines.updateRoutine(initial.id, scope.range(calendar.today), change) else routines.createRoutine(change(StudyRoutine(subjectId = subjectId!!, weeksAhead = weeks, repetitionCap = cap, startDate = start)))
    }

    // ---------- Performances ----------

    /** Whether the performances are part of the app: when not, a group that follows one only says until when it goes on. */
    val showsEvents by live { profiles.shows(Feature.performances) }
    private val events by live { performances.active().sortedBy { it.date } }
    /** What a group can follow: the performances to come, and its own. */
    fun choices(g: StudyGroup) = events.filter { it.date > calendar.today || it.id == g.eventId }
    /** The performances to come that the groups follow: each can have more of them. */
    val followed get() = if (showsEvents) events.filter { e -> e.date > calendar.today && groups.any { it.eventId == e.id } } else emptyList()
    /** The last day of a group that follows a performance. */
    fun until(g: StudyGroup) = events.find { it.id == g.eventId }?.let { shiftDay(it.date, -1) }
    /** The performance a group follows and, by piece, what there is to study of its programme. */
    internal fun programme(g: StudyGroup) = events.find { showsEvents && it.id == g.eventId }?.let { e -> val parts = performances.sections(e.id); e to performances.programme(e.id).associate { it.id to entriesOf(it, parts) } }
    /** The other routines that study each material, by name. */
    internal val elsewhere by live { routines.studying(shiftDay(calendar.today, 1)).mapValues { (_, all) -> all.filter { it.id != id }.map { it.name ?: subjectRepository[it.subjectId]?.name ?: "—" } } }

    // ---------- Materials ----------

    internal val materials by live { library.ofSubject(subjectId) }
    internal val collections by live { library.collections() }
    private val sections by live { library.sections() }
    internal val sectionsOf by live { sections.groupBy { it.itemId } }
    /** The materials of each collection. */
    internal val inside by live { val byId = materials.associateBy { it.id }; library.links().groupBy({ it.collectionId }, { it.itemId }).mapValues { (_, ids) -> ids.mapNotNull(byId::get) } }
    val names by live { PoolNames(materials, sections, collections) }
    fun picker(groupId: String) = PoolPicker(this, groupId)
    fun studied(group: StudyGroup) = group.studied(order, names::head)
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
    /** [ALL], [PROGRAMME], [REPERTOIRE], [COLLECTIONS] or the name of a kind of material. */
    var kind by mutableStateOf(ALL)
    /** The collection being looked into. */
    var within by mutableStateOf<Int?>(null); private set
    val collection by live { form.collections.find { it.id == within } }
    /** The rows picked when "selected only" was switched on, so that unticking one does not make it vanish under the finger. */
    private var pinned by mutableStateOf<Set<String>?>(null)

    private val programme by live { form.programme(group) }
    /** The performance whose programme is among the kinds. */
    val event by live { programme?.first }
    private val source by live { within?.let { form.inside[it].orEmpty() } ?: form.materials }
    private fun matches(i: LibraryItem) = matchesSearch(search, i.title, i.composer, i.catalog, *form.sectionsOf[i.id].orEmpty().map { it.label }.toTypedArray())
    private val rows by live {
        source.filter { matches(it) && (kind == ALL || when (kind) { PROGRAMME -> it.id in programme?.second.orEmpty(); REPERTOIRE -> it.inRepertoire == true; else -> it.kind.name == kind }) }.map { PoolRow(StudyPoolEntry(PoolType.item, it.id), it.title, it.composer, it) } +
            form.collections.filter { c -> within == null && (kind == ALL || kind == COLLECTIONS) && (matchesSearch(search, c.name, c.composer) || form.inside[c.id].orEmpty().any(::matches)) }.map { PoolRow(StudyPoolEntry(PoolType.collection, it.id), it.name, it.composer, null) }
    }
    val shown by live { pinned?.let { kept -> rows.filter { it.entry.poolKey in kept } } ?: rows }
    val kinds by live { listOfNotNull(ALL, PROGRAMME.takeIf { programme != null }, REPERTOIRE) + LibraryKind.entries.filter { k -> source.any { it.kind == k } }.map { it.name } + listOfNotNull(COLLECTIONS.takeIf { within == null && form.collections.isNotEmpty() }) }
    val isEmpty by live { source.isEmpty() && form.collections.isEmpty() }
    val selectedOnly get() = pinned != null

    fun sections(row: PoolRow) = form.sectionsOf[row.item?.id].orEmpty().map { it to StudyPoolEntry(PoolType.segment, it.id) }
    /** The other groups that draw the same. */
    fun others(row: PoolRow) = form.groups.filter { it.id != groupId && row.entry in it }.joinToString { form.nameOf(it) }
    /** The other routines that study it. */
    fun elsewhere(row: PoolRow) = row.item?.let { form.elsewhere[it.id] }.orEmpty().joinToString()
    fun showSelected(on: Boolean) { pinned = if (on) rows.filter { r -> r.entry in group || sections(r).any { it.second in group } }.map { it.entry.poolKey }.toSet() else null }
    /** Of a programme, only the sections played. */
    fun pickShown(on: Boolean) = form.pick(shown.flatMap { r -> val parts = programme?.second?.get(r.item?.id)?.takeIf { kind == PROGRAMME }; if (parts == null) listOf(r.entry) else if (on) parts else parts + r.entry }, on)
    fun enter(collectionId: Int) { within = collectionId; kind = ALL; search = "" }
    fun leave() { within = null; kind = COLLECTIONS }
    fun clearFilters() { search = ""; kind = ALL }
    companion object { const val ALL = "all"; const val PROGRAMME = "programme"; const val REPERTOIRE = "repertoire"; const val COLLECTIONS = "collection" }
}
