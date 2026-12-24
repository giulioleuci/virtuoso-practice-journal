package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SectionRepetitions
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.mergeEntries
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planCovered
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.SeriesEdit
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.domain.windowedRecurrenceDates

/** `tasks` without the ones a session was already logged for. */
private fun Db.unstudied(tasks: List<Task>): List<Task> = studied(tasks).let { ids -> tasks.filter { it.id !in ids } }
internal fun Db.studied(tasks: List<Task>): Set<Int> = if (tasks.isEmpty()) emptySet() else sessions.ints("taskId", "{taskId} IN ?", tasks.map { it.id })

/** Deletes tasks; the ones history, a series or a tempo progression still points at only softly. Returns how many of each. */
data class Removed(val soft: Int, val hard: Int)
fun Db.removeTasks(ids: List<Int>): Removed = transaction {
    if (ids.isEmpty()) return@transaction Removed(0, 0)
    val withSessions = sessions.ints("taskId", "{taskId} IN ?", ids)
    val protectedRoots = tasks.rows("{recurrenceTaskId} IN ?", ids).filter { it.id !in ids || it.id in withSessions }.map { it.recurrenceTaskId }.toSet()
    val owners = tempoProgressions.rows("{owner.id} IN ? AND {owner.kind} = ?", ids, OwnerKind.recurrence).map { it.owner.id }.toSet()
    val (soft, hard) = ids.partition { it in withSessions || it in protectedRoots || it in owners }
    val at = now()
    tasks.updateAll(soft) { it.copy(deletedAt = at) }
    tasks.deleteAll(hard)
    Removed(soft.size, hard.size)
}
fun Db.removeSeries(rootId: Int): Removed = removeTasks(listOf(rootId) + tasks.ids("{recurrenceTaskId} = ?", rootId))

/** Every task of a series, the one it started from included. */
private fun Db.series(root: Int) = tasks.rows("id = ? OR {recurrenceTaskId} = ?", root, root)

private fun List<SegmentEntry>.repeating(config: List<SectionRepetitions>) = map { e -> config.entryFor(e)?.let { e.copy(repetitions = it.repetitions, methods = it.methods) } ?: e }

/** Saves a new task, or the first stretch of a series when it has a `recurrence`; returns the id of the first. */
fun Db.createTask(input: Task): Int = transaction {
    val task = input.copy(id = 0, done = false, createdAt = now())
    val rule = task.recurrence
    requireValid(problems { plan(task.plan); tempoRule(task.tempoRule) })
    require(task.tempoRule == null || rule != null) { "Tempo rule requires recurrence" }
    if (rule == null) return@transaction tasks.add(if (task.tempoOwner == null || task.customized == true) task else withTempoHistory(task))
    val dates = windowedRecurrenceDates(rule, null, today())
    require(dates.isNotEmpty()) { "Recurrence produced no dates" }
    val root = tasks.add(task.copy(date = dates[0], materializedUntil = dates.last(), tempoRuleRevision = task.tempoRule?.let { 1 }))
    tasks.addAll(dates.drop(1).map { task.occurrence(it, root) })
    root
}
/** A copy for another day of the series starting at `root`: the series' own traits stay on the root. */
private fun Task.occurrence(date: String, root: Int?) = copy(
    id = 0, date = date, done = false, skipped = null, recurrence = null, recurrenceTaskId = root, seriesRepetitions = null, materializedUntil = null, tempoRule = null, tempoRuleRevision = null,
    skipLevels = null, skipWindow = null, skipRunDays = null, deletedAt = null, createdAt = now(),
)

/** Writes the next stretch of one recurring series; idempotent per `materializedUntil`. */
private fun Db.extendSeries(rootId: Int, today: String) = transaction {
    val root = tasks[rootId] ?: return@transaction
    val live = series(rootId).filter { it.active }.sortedBy { it.date }
    if (!root.active && live.none { it.date >= today }) return@transaction
    val dates = windowedRecurrenceDates(root.recurrence ?: return@transaction, root.materializedUntil ?: live.lastOrNull()?.date, today).ifEmpty { return@transaction }
    val source = live.lastOrNull { it.customized != true } ?: live.lastOrNull() ?: root
    val template = source.occurrence(root.date, rootId).copy(executionNotes = null, customized = null, subtaskOrder = root.subtaskOrder).let { t ->
        if (root.seriesRepetitions != null && t.subjectId == root.subjectId && t.itemId == root.itemId && t.collectionId == root.collectionId) t.copy(plan = t.plan.repeating(root.seriesRepetitions)) else t
    }.let(::withTempoHistory)
    val have = live.map { it.date }.toSet() // a touched row left past the window must not be doubled
    tasks.addAll(dates.filter { it !in have }.map { template.copy(date = it) })
    tasks.update(rootId) { it.copy(materializedUntil = dates.last()) }
}
/** Tops every live recurring series and routine up to the rolling window. */
fun Db.extendSchedule(today: String = today()) {
    tasks.ids("{recurrence.kind} IS NOT NULL").forEach { extendSeries(it, today) }
    extendRoutines(today)
}

/**
 * Edits task `id`. `series`: traits of its whole series (`sequence`: the sections in the custom order). `range`: the days of the series the edit
 * reaches besides `id` itself (open, unstudied, untouched occurrences from today on): title, notes, importance when they changed, and with
 * `repeatInSeries` the sections and their repetitions. Without it, only `id` changes, plus the older series traits.
 */
fun Db.updateTask(id: Int, series: SeriesEdit = SeriesEdit(), sequence: List<Int>? = null, repeatInSeries: Boolean = false, range: DateRange? = null, edit: (Task) -> Task = { it }) = transaction {
    val current = tasks[id] ?: return@transaction
    val next = edit(current); val root = current.seriesRootId
    requireValid(problems { plan(next.plan) })
    series.tempo?.let { tempo -> configureTempo(TempoOwner(OwnerKind.recurrence, requireNotNull(root) { "Tempo rule requires recurrence" }), tempo.rule) }
    tasks.update(id) { next.copy(tempoRule = it.tempoRule, tempoRuleRevision = it.tempoRuleRevision, plan = if (next.plan == current.plan) it.plan else next.plan, subtaskOrder = series.order ?: next.subtaskOrder) }
    series.skip?.let { s -> tasks.update(root ?: id) { it.copy(skipLevels = s.skipLevels, skipWindow = s.skipWindow, skipRunDays = s.skipRunDays) } }
    if (root != null) {
        val importance = next.importance != current.importance; val title = next.title != current.title; val notes = next.executionNotes != current.executionNotes
        val others = series(root).filter { it.id != id && it.active && !it.done && it.customized != true }
        // Importance is a series trait: later undone, untouched occurrences follow it.
        if (range == null && importance) tasks.updateAll(others.filter { it.date > current.date }.map { it.id }) { it.copy(importance = next.importance) }
        if (range != null && (title || notes || importance)) tasks.updateAll(unstudied(others.filter { it.date >= today() && it.date in range }).map { it.id }) {
            it.copy(title = if (title) next.title else it.title, executionNotes = if (notes) next.executionNotes else it.executionNotes, importance = if (importance) next.importance else it.importance)
        }
        if (repeatInSeries) repeatPlan(current, next, root, range)
        series.order?.let { order ->
            val rank = (sequence ?: next.plan.sectionIds()).withIndex().associate { (index, section) -> section to index }
            tasks.putAll(series(root).map { t -> t.copy(subtaskOrder = order, plan = if (order == SubtaskOrder.custom) t.plan.sortedBy { rank[it.segmentId] ?: rank.size } else t.plan) })
        }
    }
    // Sections added to an already logged plan need their own coverage.
    if (next.plan != current.plan) sessions.rows("{taskId} = ?", id).let { logged -> if (logged.isNotEmpty()) tasks.update(id) { it.copy(done = planCovered(next.plan, logged)) } }
}

/** The edited sections of one occurrence become the series' sections: kept ones keep each occurrence's own targets, new ones take the edit. */
private fun Db.repeatPlan(current: Task, next: Task, root: Int, range: DateRange?) {
    fun Task.sameTarget() = subjectId == current.subjectId && itemId == current.itemId && collectionId == current.collectionId
    check(tasks[root]?.sameTarget() == true && next.sameTarget()) { "Series target changed" }
    val config = next.plan.map { SectionRepetitions(it.segmentId, it.repetitions, it.methods) }
    // Later days still to be written follow the series only when the edit has no end.
    if (range?.to == null) tasks.update(root) { owner -> owner.copy(seriesRepetitions = owner.seriesRepetitions.orEmpty().filter { config.entryFor(it) == null } + config) }
    val future = tasks.active("{recurrenceTaskId} = ?", root).filter { it.id != current.id && it.date >= today() && (if (range != null) it.date in range else it.date > current.date) && !it.done && it.customized != true && it.sameTarget() }
    tasks.putAll(unstudied(future).map { t -> t.copy(plan = next.plan.map { t.plan.entryFor(it) ?: it }.repeating(config)) })
}

/** Open, unstudied tasks on the item of `task`: itself and those from its date on, not in the past. */
private fun Db.openFrom(task: Task): List<Task> = unstudied(tasks.active("{itemId} = ?", task.itemId).filter { !it.done && (it.id == task.id || it.date >= task.date && it.date >= today()) })

/** Whole-item practice instead of sections for `id` and the open tasks on its item from its date on; routines draw the whole item from now
 *  on. Returns the new plan of `id`, or null when `id` itself was left (already studied). */
fun Db.studyWhole(id: Int): List<SegmentEntry>? = transaction {
    val task = tasks[id]; val item = checkNotNull(library[task?.itemId]) { "Task has no library item" }
    val open = tasks.active("{itemId} = ?", item.id).filter { !it.done && it.plan.sectionIds().isNotEmpty() && (it.id == id || it.date >= task!!.date && it.date >= today()) }
    // Sections of one item drawn on the same day of the same series or routine collapse into one whole-item task.
    val slots = unstudied(open.sortedWith(compareByDescending<Task> { it.id == id }.thenBy { it.date })).groupBy { Triple(it.date, it.seriesRootId, it.studyRoutineId) }.values
    val whole = slots.map { withTempoHistory(it[0].copy(plan = syncPlan(emptyList(), emptyList(), item))) }
    tasks.putAll(whole)
    removeTasks(slots.flatMap { it.drop(1) }.map { it.id })
    val sections = segments.ids("{itemId} = ?", item.id).toSet()
    // ponytail: a group asking for more entries a day than its pool holds still splits the item into sections; lower its count if that happens.
    studyRoutines.updateAll(open.mapNotNull { it.studyRoutineId }.distinct()) { routine -> routine.copy(groups = routine.groups.map { group ->
        val pool = group.pool.filter { it.type != PoolType.segment || it.id !in sections }
        if (pool.size == group.pool.size) group else group.copy(pool = if (pool.any { it.type == PoolType.item && it.id == item.id }) pool else pool + StudyPoolEntry(PoolType.item, item.id))
    }) }
    whole.find { it.id == id }?.plan
}

/** The subtasks with these keys studied as one from task `id` on, in every open task on its item that plans them all. Routine tasks are left
 *  alone (their pools draw sections one by one). Returns the new plan of `id`, if it changed. */
fun Db.mergeSubtasks(id: Int, keys: List<String>): List<SegmentEntry>? = transaction {
    val task = checkNotNull(tasks[id]?.takeIf { it.itemId != null }) { "Task has no library item" }
    val merged = openFrom(task).filter { t -> t.studyRoutineId == null && keys.all { key -> t.plan.any { it.key == key } } }.map { t ->
        val parts = keys.map { key -> t.plan.first { it.key == key } }
        withTempoHistory(t.copy(plan = t.plan.flatMap { if (it === parts[0]) listOf(parts.reduce(::mergeEntries)) else if (it in parts) emptyList() else listOf(it) }))
    }
    tasks.putAll(merged)
    merged.find { it.id == id }?.plan
}

fun Db.setDone(ids: List<Int>, done: Boolean) { tasks.updateAll(ids) { it.copy(done = done) } }
fun Db.setSkipped(ids: List<Int>, skipped: Boolean) { tasks.updateAll(ids) { it.copy(skipped = skipped) } }
fun Db.moveTasks(ids: List<Int>, date: String) = transaction { ids.forEach { id -> updateTask(id) { it.copy(date = date) } } }

/** Copies a missed task to another day and marks it skipped on its own. */
fun Db.carryOver(id: Int, toDate: String): Int = transaction {
    val current = checkNotNull(tasks[id]) { "Task disappeared" }
    val source = if (current.customized == true) current else withTempoHistory(current)
    val copy = tasks.add(source.occurrence(toDate, source.seriesRootId).copy(skipLevels = source.skipLevels, skipWindow = source.skipWindow, skipRunDays = source.skipRunDays, materializedUntil = source.materializedUntil))
    setSkipped(listOf(id), true)
    copy
}
