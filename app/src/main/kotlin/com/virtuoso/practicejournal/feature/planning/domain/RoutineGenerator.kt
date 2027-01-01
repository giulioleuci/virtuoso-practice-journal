package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.Matrix
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SectionRef
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.domain.weekday
import kotlin.math.min
import kotlin.math.pow


/** Pure study-routine task generation: pool keys, adaptive weighting, sampling, day loop. The repository resolves pool entries and practice stats first. */
data class PoolItem(
    val key: String, val type: PoolType, val title: String,
    /** For segment entries: the parent library item's title. */
    val parentTitle: String? = null,
    val itemId: Int? = null, val collectionId: Int? = null, val linkType: TaskLinkType, val plan: List<SegmentEntry> = emptyList(),
    /** Whole-item entries: its sections, drawn instead when a day asks for more entries than the pool holds. */
    val sections: List<PoolItem> = emptyList(),
)

/** Practice history for one pool entry. `confidence`: recency-weighted average 1-5, null without history. `tempoShortfall`: fraction of the target tempo still to reach. */
data class PoolStat(val confidence: Double? = null, val tempoShortfall: Double? = null, val lastPracticed: String? = null)

/** Days without practice after which an entry counts as fully "stale". */
private const val STALE_DAYS = 14
/** A full gap spans the same four weight points as the confidence scale. */
private const val MAX_TEMPO_WEIGHT = 4

val StudyPoolEntry.ref get() = SectionRef(id, with)
/** Stable identity of a pool entry. */
val StudyPoolEntry.poolKey get() = if (type == PoolType.segment) "segment:${ref.key}" else "$type:$id"

/** Average of confidence values ordered newest first, giving recent ratings more say than older ones. */
fun decayedAverage(newestFirst: List<Double>): Double? {
    if (newestFirst.isEmpty()) return null
    val factors = newestFirst.indices.map { 0.75.pow(it) }
    return newestFirst.zip(factors) { v, f -> v * f }.sum() / factors.sum()
}

/** Low confidence, time since practice and a tempo below target raise the draw weight. */
fun adaptiveWeight(stat: PoolStat?, adaptivity: StudyAdaptivity, today: String): Double {
    if (adaptivity == StudyAdaptivity.uniform) return 1.0
    // No history yet: a new item that should enter rotation quickly.
    val base = stat?.confidence?.let { (6 - it).coerceIn(1.0, 5.0) } ?: 5.0
    val days = stat?.lastPracticed?.let { daysBetween(it, today).coerceAtLeast(0) } ?: STALE_DAYS
    val raw = base + min(days / STALE_DAYS.toDouble(), 1.0) * 2 + MAX_TEMPO_WEIGHT * (stat?.tempoShortfall ?: 0.0)
    return raw.pow(when (adaptivity) { StudyAdaptivity.obsessive -> 4; StudyAdaptivity.aggressive -> 2; else -> 1 })
}

fun weightedSample(items: List<PoolItem>, count: Int, weights: Map<String, Double>, rng: () -> Double): List<PoolItem> {
    if (count >= items.size) return items
    val remaining = items.toMutableList()
    fun weight(item: PoolItem) = weights[item.key] ?: 3.0
    return List(count) {
        var r = rng() * remaining.sumOf(::weight)
        remaining.removeAt(remaining.indexOfFirst { item -> r -= weight(item); r <= 0 }.let { if (it < 0) remaining.lastIndex else it })
    }
}

/** Whether what was practised changes what comes next: a rotation goes its way whatever the results. */
val StudyRoutine.adapts get() = draws != StudyAdaptivity.uniform && groups.any { it.rotate != true }

/** Weekdays on which the routine draws something. */
val Matrix.days get() = filterValues { counts -> counts.values.any { it > 0 } }.keys.map { it.toInt() }.sorted()

/** How many entries each group draws on a day: its own amounts, when it has any; else none in a pause or on a day off, else those of the week. */
fun StudyRoutine.countsOn(date: String, isOff: (String) -> Boolean): Map<String, Int> =
    exceptions?.find { it.date == date }?.counts ?: if (pauses.cover(date) || skipHolidays == true && isOff(date)) emptyMap() else matrix["${weekday(date)}"].orEmpty()

/** Exclusive last day of a routine. */
fun routineEnd(routine: StudyRoutine): String = shiftDay(routine.startDate, routine.weeksAhead * 7)
/** Exclusive end of what is written now: the routine end or the rolling window, whichever comes first. */
fun routineWindowEnd(routine: StudyRoutine, today: String): String = minOf(routineEnd(routine), shiftDay(scheduleWindowEnd(routine.startDate, today), 1))

/** Pool keys a generated task counts against. */
fun taskPoolKeys(task: Task): List<String> =
    if (task.drawn != null) task.drawn else if (task.collectionId != null) listOf("collection:${task.collectionId}")
    else if (task.plan.sectionIds().isNotEmpty()) task.plan.filter { it.segmentId != null }.map { "segment:${it.key}" }
    else listOfNotNull(task.itemId?.let { "item:$it" })

/** `section`: null for the whole piece. */
private fun StudyGroup.gives(task: Task, section: Int?) = pool.any { e -> if (e.type == PoolType.item) e.id == task.itemId else e.type == PoolType.segment && section in e.ref.members }
/** The sections of a task its group makes for them alone; none for the others. */
fun StudyRoutine.apart(task: Task): Set<Int> {
    val own = task.plan.sectionIds().toSet()
    fun held(apart: Boolean) = groups.any { g -> (g.perSection == true) == apart && own.any { g.gives(task, it) } }
    return if (task.itemId != null && held(true) && (task.plan.size == 1 || !held(false))) own else emptySet()
}

/** What a task is from one day to the next, whatever was drawn for it. `joined`: the one task of a group, or of the groups merged into a name. */
data class Occurrence(val title: String, val sections: Set<Int> = emptySet(), val joined: Boolean = false)
fun StudyRoutine.occurrence(task: Task, divided: (Int) -> Boolean): Occurrence =
    joinedBy(task, divided).firstOrNull()?.let { Occurrence(it.taskTitle.lowercase(), joined = true) } ?: Occurrence(task.itemId?.toString() ?: task.title, apart(task))
/** The groups `task` is the one task of: the ones it names or, for a task older than that, the ones its title tells. `divided`: whether a piece has sections. One without may be a task beside that of its group, so it stands for itself. */
fun StudyRoutine.joinedBy(task: Task, divided: (Int) -> Boolean): List<StudyGroup> {
    if (task.groups != null) return groups.filter { it.combine == true && it.id in task.groups }
    val (joining, others) = groups.partition { it.combine == true }; val own = task.plan.sectionIds().ifEmpty { listOf(null) }
    fun List<StudyGroup>.give() = own.all { id -> any { it.gives(task, id) } }
    // On a day that draws from one piece only, the task of the group is called like the piece.
    return if (task.linkType == TaskLinkType.free) joining.filter { it.taskTitle.equals(task.title, true) }
        else if (task.itemId == null || joining.isEmpty() || others.give() || own == listOf(null) && !divided(task.itemId)) emptyList() else joining.groupBy { it.taskTitle.lowercase() }.values.find { it.give() }.orEmpty()
}

/** The pool of a group with the repetitions and methods its entries plan; whole pieces give way to their sections when the day asks for more than the pool holds. */
private fun plannedItems(items: List<PoolItem>, group: StudyGroup, count: Int): List<PoolItem> {
    val configs = group.pool.filter { !it.repetitions.isNullOrEmpty() || !it.methods.isNullOrEmpty() }.associateBy { it.poolKey }
    return items.flatMap { item ->
        val config = configs[item.key]
        fun planned(e: SegmentEntry) = e.copy(
            repetitions = config?.repetitions?.find { it.segmentId == e.segmentId }?.repetitions?.ifEmpty { null } ?: e.repetitions, methods = config?.methods?.ifEmpty { null } ?: e.methods,
        )
        val sections = if (config == null) item.sections else item.sections.map { it.copy(plan = it.plan.map(::planned)) }
        if (count > items.size && sections.isNotEmpty()) return@flatMap sections
        if (config == null) return@flatMap listOf(item)
        val sectionPlan = sections.flatMap { it.plan }
        val own = sectionPlan.any { !it.repetitions.isNullOrEmpty() || !it.methods.isNullOrEmpty() }
        listOf(item.copy(sections = sections, plan = if (own) sectionPlan else item.plan.ifEmpty { listOf(SegmentEntry()) }.map(::planned)))
    }
}

/** One plan for sections of several pieces, each section once. */
private fun combinedPlan(items: List<PoolItem>): List<SegmentEntry> {
    val plan = linkedMapOf<Int, SegmentEntry>()
    for (entry in items.flatMap { item -> item.sections.flatMap { it.plan }.ifEmpty { item.plan } }) plan[entry.segmentId ?: (-plan.size - 1)] = entry
    return plan.values.toList()
}

/** Everything a run needs besides the routine. `toDate` is exclusive; `lastUsed`: pool key to the last day it was drawn before `fromDate`; `seedCounters`: draws already used up this week; `stops`: the groups that draw nothing from a day on; `isOff`: the days off. */
data class RoutineRun(
    val fromDate: String, val createdAt: Long, val toDate: String? = null, val stats: Map<String, PoolStat> = emptyMap(), val lastUsed: Map<String, String> = emptyMap(),
    val seedCounters: Map<String, Int> = emptyMap(), val weekStartsOn: Int = 1, val rng: () -> Double, val progressions: List<TempoProgression> = emptyList(),
    val stops: Map<String, String> = emptyMap(), val isOff: (String) -> Boolean = { false },
)

/** The concrete tasks of a routine over its horizon, given the resolved pool of each group: of one in rotation, in the order it goes round. */
fun generateRoutineTasks(routine: StudyRoutine, groupItems: Map<String, List<PoolItem>>, run: RoutineRun): List<Task> {
    val tasks = mutableListOf<Task>()
    val used = run.seedCounters.toMutableMap(); val lastUsed = run.lastUsed.toMutableMap()
    var week = weekKey(run.fromDate, run.weekStartsOn)

    fun draw(group: StudyGroup, items: List<PoolItem>, count: Int, date: String): List<PoolItem> {
        val available = items.filter { (used[it.key] ?: 0) < (group.repetitionCap ?: routine.repetitionCap) }
        // Prefer entries not practised the previous day, unless nothing is left.
        val from = (if (routine.avoidBackToBack == true) available.filter { lastUsed[it.key] != shiftDay(date, -1) } else available).ifEmpty { available }
        if (group.rotate == true) return from.sortedBy { lastUsed[it.key].orEmpty() }.take(count).toSet().let { next -> from.filter { it in next } }
        val drawn = weightedSample(from, min(count, from.size), from.associate { it.key to adaptiveWeight(run.stats[it.key], routine.draws, date) }, run.rng)
        return if (routine.subtaskOrder == SubtaskOrder.custom) from.filter { it in drawn } else drawn
    }
    fun add(item: PoolItem, date: String, importance: TaskImportance?, by: List<StudyGroup>, from: List<PoolItem> = listOf(item)) {
        val task = Task(date = date, subjectId = routine.subjectId, linkType = item.linkType, itemId = item.itemId, collectionId = item.collectionId, title = item.title, plan = item.plan,
            studyRoutineId = routine.id, createdAt = run.createdAt, importance = importance, subtaskOrder = routine.subtaskOrder, groups = by.map { it.id }.distinct().takeIf { by.isNotEmpty() && by.all { g -> g.combine == true } })
        val keys = from.map { it.key }; tasks += if (taskPoolKeys(task).toSet() == keys.toSet()) task else task.copy(drawn = keys)
    }

    for (date in generateSequence(run.fromDate) { shiftDay(it, 1) }.takeWhile { it < (run.toDate ?: shiftDay(run.fromDate, routine.weeksAhead * 7)) }) {
        weekKey(date, run.weekStartsOn).let { if (it != week) { week = it; used.clear() } }
        val counts = routine.countsOn(date, run.isOff)
        val drawn = mutableListOf<Pair<PoolItem, StudyGroup>>()
        for (group in routine.groups) {
            val count = counts[group.id] ?: 0
            if (count <= 0 || run.stops[group.id]?.let { date >= it } == true) continue
            drawn += draw(group, plannedItems(groupItems[group.id].orEmpty(), group, count), count, date).map { it to group }
        }
        // "Combine" groups, those merged into the same name together, become one task when they span several library items; sections of different items sit in one plan.
        val combined = drawn.filter { (item, group) -> group.combine == true && item.type != PoolType.collection }.groupBy { (_, group) -> group.mergeInto?.lowercase() ?: group.id }.values.map { all ->
            // One piece without sections at most: its "whole piece" row could not be told from another's.
            val (parted, plain) = all.partition { (item) -> item.sections.isNotEmpty() || item.plan.all { it.segmentId != null } }
            (parted + plain.take(1)).let { merge -> all.filter { it in merge } }
        }.filter { merge -> merge.distinctBy { it.first.itemId }.size > 1 }
        val single = drawn - combined.flatten().toSet()
        for ((item) in drawn) { used[item.key] = (used[item.key] ?: 0) + 1; lastUsed[item.key] = date }

        // Sections sharing a parent item become a single task, unless their group wants one for each.
        val (sections, whole) = single.partition { (item, group) -> item.type == PoolType.segment && item.itemId != null && group.perSection != true }
        // A collection, and a piece without sections, never are the task of their group: they stand for themselves.
        for ((item, group) in whole) add(item.copy(title = item.parentTitle ?: item.title), date, group.importance, if (item.sections.isEmpty() && item.type != PoolType.segment) emptyList() else listOf(group))
        for (parts in combined) {
            val title = parts[0].second.taskTitle; val items = parts.map { it.first }
            add(PoolItem("group:$title", PoolType.item, title, linkType = TaskLinkType.free, plan = combinedPlan(items)), date, parts.mapNotNull { it.second.importance }.minOrNull(), parts.map { it.second }, items)
        }
        for ((itemId, parts) in sections.groupBy { it.first.itemId }) {
            val first = parts[0].first
            // Sections drawn by several groups: the most urgent importance wins.
            add(PoolItem("item:$itemId", PoolType.item, first.parentTitle ?: first.title, itemId = itemId, linkType = TaskLinkType.item, plan = parts.flatMap { it.first.plan }), date, parts.mapNotNull { it.second.importance }.minOrNull(), parts.map { it.second }, parts.map { it.first })
        }
    }
    val pool = groupItems.values.flatten().flatMap { listOf(it) + it.sections }
    val segments = pool.flatMap { item -> if (item.itemId == null) emptyList() else item.plan.sectionIds().map { Segment(id = it, itemId = item.itemId, label = "", position = 0) } }
    return tasks.map { inheritTempoProgressions(it, run.progressions, routine.tempoRule, segments) }.sortedWith(compareBy({ it.date }, { routineTaskOrder(it, routine) }))
}

/** Where the group has what the task was drawn from; -1 when it is not of this group. */
private fun StudyGroup.placeOf(task: Task) = if (combine == true && task.linkType == TaskLinkType.free && task.title == taskTitle) 0 else pool.indexOfFirst { entry ->
    when (entry.type) { PoolType.item -> entry.id == task.itemId; PoolType.collection -> entry.id == task.collectionId; PoolType.segment -> task.plan.any { it.segmentId == entry.id } }
}
/** Position of the group that draws the task; last when none does. */
fun routineTaskOrder(task: Task, routine: StudyRoutine): Int = routine.groups.indexOfFirst { it.placeOf(task) >= 0 }.let { if (it < 0) Int.MAX_VALUE else it }
/** Position of its material in that group. */
fun groupTaskOrder(task: Task, routine: StudyRoutine): Int = routine.groups.firstNotNullOfOrNull { group -> group.placeOf(task).takeIf { it >= 0 } } ?: 0

/** Schedule problems worth showing before a routine is saved: a day asking for more than the pool holds, or (no day) a weekly cap too low. */
data class RoutineWarning(val day: Int?, val groupName: String)
fun collectRoutineWarnings(all: List<StudyGroup>, matrix: Matrix, repetitionCap: Int): List<RoutineWarning> {
    // One that follows a performance may wait for its materials.
    val groups = all.filter { it.eventId == null || it.pool.isNotEmpty() }
    return matrix.entries.sortedBy { it.key.toInt() }.flatMap { (day, counts) -> counts.mapNotNull { (id, count) -> groups.find { it.id == id }?.takeIf { count > 0 && count > it.pool.size }?.let { RoutineWarning(day.toInt(), it.name) } } } +
        groups.filter { group -> matrix.values.sumOf { it[group.id] ?: 0 } > group.pool.size * (group.repetitionCap ?: repetitionCap) }.map { RoutineWarning(null, it.name) }
}
