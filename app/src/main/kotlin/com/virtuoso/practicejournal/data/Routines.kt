package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.EntryRef
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SectionRef
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.skips
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.tempoShortfall
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.PoolItem
import com.virtuoso.practicejournal.feature.planning.domain.PoolStat
import com.virtuoso.practicejournal.feature.planning.domain.RoutineRun
import com.virtuoso.practicejournal.feature.planning.domain.decayedAverage
import com.virtuoso.practicejournal.feature.planning.domain.generateRoutineTasks
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.planning.domain.routineWindowEnd
import com.virtuoso.practicejournal.feature.planning.domain.taskPoolKeys

/** The pool entries that can still be drawn, with what their tasks plan. */
private fun Db.resolvePool(entries: List<StudyPoolEntry>): Map<String, PoolItem> {
    val byType = entries.groupBy { it.type }
    val items = library[byType[PoolType.item].orEmpty().map { it.id }].filter { it.active }.associateBy { it.id }
    val sections = segments[byType[PoolType.segment].orEmpty().flatMap { it.ref.members }].filter { it.active }.associateBy { it.id }
    val parents = library[sections.values.map { it.itemId }].filter { it.active }.associateBy { it.id }
    val inside = segments.active("{itemId} IN ?", items.keys, order = "{position}, id").groupBy { it.itemId }
    val names = collections[byType[PoolType.collection].orEmpty().map { it.id }].filter { it.active }.associate { it.id to it.name }
    fun section(item: LibraryItem, parts: List<Segment>, ref: EntryRef) = PoolItem("segment:${ref.key}", PoolType.segment, "${item.title} — ${parts.joinToString(" + ") { it.label }}", item.title, item.id,
        linkType = TaskLinkType.item, plan = listOf(syncPlan(emptyList(), parts.take(1), item)[0].copy(with = ref.with?.ifEmpty { null })))
    return entries.mapNotNull { entry -> when (entry.type) {
        PoolType.item -> items[entry.id]?.let { item -> PoolItem(entry.poolKey, entry.type, item.title, itemId = item.id, linkType = TaskLinkType.item, plan = syncPlan(emptyList(), emptyList(), item),
            sections = inside[item.id].orEmpty().map { section(item, listOf(it), SectionRef(it.id)) }) }
        // A group draws as one subtask; it is dropped while any of its sections is gone.
        PoolType.segment -> entry.ref.members.map { sections[it] ?: return@mapNotNull null }.let { parts -> parents[parts[0].itemId]?.takeIf { item -> parts.all { it.itemId == item.id } }?.let { section(it, parts, entry.ref) } }
        PoolType.collection -> names[entry.id]?.let { PoolItem(entry.poolKey, entry.type, it, collectionId = entry.id, linkType = TaskLinkType.collection) }
    } }.associateBy { it.key }
}

private const val RECENT_SESSIONS = 8
private class Practice(val confidence: Double?, val shortfall: Double?, val session: Session)

private fun statOf(rows: List<Practice>): PoolStat = rows.sortedByDescending { it.session.createdAt }.let { newest ->
    PoolStat(decayedAverage(newest.mapNotNull { it.confidence }.take(RECENT_SESSIONS)), newest.filter { it.shortfall != null }.maxByOrNull { it.session.date }?.shortfall, newest.firstOrNull()?.session?.date, newest.size)
}

/** Practice history per pool key; a collection inherits the history of its own tasks plus that of its pieces. */
private fun Db.poolStats(keys: List<String>): Map<String, PoolStat> {
    val sections = segments.active().associateBy { it.id }; val items = library.active().associateBy { it.id }
    val pieces = collectionItems.rows().groupBy({ "collection:${it.collectionId}" }, { "item:${it.itemId}" })
    val rows = mutableMapOf<String, MutableList<Practice>>()
    // Only the sessions that can count: years of the others stay closed.
    val asked = keys.flatMap { listOf(it) + pieces[it].orEmpty() }.toSet(); fun ids(kind: String) = asked.filter { it.startsWith(kind) }.flatMap { key -> Regex("\\d+").findAll(key).map { it.value.toInt() } }.toSet()
    val wanted = ids("item:"); val inside = ids("segment:") + sections.values.filter { it.itemId in wanted }.map { it.id }
    for (session in sessions.rows("id IN (SELECT id FROM sessions WHERE {itemId} IN ? UNION SELECT id FROM sessions_tempoSegmentIds WHERE key IN ?) OR {collectionId} IN ?", wanted, inside, ids("collection:"))) {
        val marks = session.marks.map { m -> val item = sections[m.segmentId]?.itemId ?: session.itemId; Triple(m, item, tempoShortfall(m, sections[m.segmentId]?.goal ?: items[item]?.goal)) }
        fun add(key: String, part: List<Triple<SegmentMark, Int?, Double?>>) { rows.getOrPut(key, ::mutableListOf) += Practice(meanConfidence(part.map { it.first }), part.mapNotNull { it.third }.maxOrNull(), session) }
        marks.groupBy { it.second }.forEach { (item, part) -> if (item != null) add("item:$item", part) }
        session.collectionId?.let { add("collection:$it", marks) }
        marks.forEach { if (it.first.segmentId != null) add("segment:${it.first.key}", listOf(it)) }
    }
    return keys.distinct().associateWith { key -> statOf((listOf(key) + pieces[key].orEmpty()).flatMap { rows[it].orEmpty() }) }
}

private data class Slot(val date: String, val itemId: Int?, val collectionId: Int?, val title: String)
private val Task.slot get() = Slot(date, itemId, collectionId, if (itemId != null || collectionId != null) "" else title)

/** Draws and saves the tasks of a routine from `from` until `until` (exclusive), continuing the week and the day before. */
private fun Db.generate(id: Int, from: String, until: String) {
    val routine = studyRoutines[id]?.takeIf { it.active } ?: return
    val weekStart = profile.weekStart; val week = weekKey(from, weekStart); val before = shiftDay(from, -1)
    val own = tasks.active("{studyRoutineId} = ?", id)
    val entries = routine.groups.flatMap { it.pool }; val pool = resolvePool(entries)
    val drawn = generateRoutineTasks(routine, routine.groups.associate { g -> g.id to g.pool.mapNotNull { pool[it.poolKey] } }, RoutineRun(
        from, now(), until,
        stats = if (routine.draws == StudyAdaptivity.uniform) emptyMap() else poolStats(entries.map { it.poolKey } + pool.values.flatMap { item -> item.sections.map { it.key } }),
        lastUsed = own.filter { it.date == before }.flatMap(::taskPoolKeys).associateWith { before },
        seedCounters = own.filter { it.date >= week && it.date < shiftDay(week, 7) && (it.date < from || it.done) }.flatMap(::taskPoolKeys).groupingBy { it }.eachCount(),
        weekStartsOn = weekStart, progressions = tempoProgressions.rows("{owner.id} = ? AND {owner.kind} = ?", id, OwnerKind.routine),
    ))
    // ponytail: a kept task only suppresses the identical draw on its day; a different draw still lands beside it. Make generation slot-aware if days feel crowded.
    val taken = own.filter { it.date >= from }.map { it.slot }.toSet()
    tasks.addAll(drawn.filter { it.slot !in taken })
    // A run limited to a range must not pull back what the routine already wrote beyond it.
    studyRoutines.update(id) { it.copy(materializedUntil = maxOf(it.materializedUntil.orEmpty(), shiftDay(until, -1))) }
}

/** Draws again the open, untouched tasks of a routine from `from` on. The past is never touched, nor is a day already studied; today only when the edit was aimed at it (`includeToday`). */
fun Db.regenerate(id: Int, from: String, to: String? = null, includeToday: Boolean = false) = transaction {
    val routine = studyRoutines[id]?.takeIf { it.active } ?: return@transaction
    val start = maxOf(from, if (includeToday) today() else shiftDay(today(), 1))
    val future = tasks.rows("{studyRoutineId} = ? AND {date} >= ?", id, start).filter { !it.done && (to == null || it.date <= to) }
    val studied = studied(future); val (customized, drawn) = future.partition { it.customized == true }
    // Customized copies sharing a slot (left by earlier duplicate runs) collapse to one.
    tasks.deleteAll((drawn.filter { it.id !in studied } + (customized - customized.distinctBy { it.slot }.toSet())).map { it.id })
    val end = routineWindowEnd(routine, today())
    val until = if (to == null) end else minOf(end, shiftDay(to, 1))
    if (start < until) generate(id, start, until)
}

fun Db.createRoutine(input: StudyRoutine): Int {
    require(input.weeksAhead >= 1) { "Study routine requires at least one week" }
    require(input.repetitionCap >= 1) { "Study routine requires a positive repetition cap" }
    require(input.groups.isNotEmpty() && input.groups.all { it.pool.isNotEmpty() }) { "Study routine requires a non-empty pool for every group" }
    requireValid(problems { each("groups", input.groups) { group(it) }; tempoRule(input.tempoRule); skips(input) })
    return transaction {
        val id = studyRoutines.add(input.copy(id = 0, tempoRuleRevision = input.tempoRule?.let { 1 }, createdAt = now()))
        generate(id, input.startDate, routineWindowEnd(input, today()))
        id
    }
}

/** Re-plans an adaptive routine once a session was logged; false when it has nothing to adapt. */
fun Db.adaptRoutine(id: Int, from: String): Boolean {
    if ((studyRoutines[id] ?: return false).draws == StudyAdaptivity.uniform) return false
    regenerate(id, from)
    return true
}

/** Tops every live routine up to the rolling window. */
internal fun Db.extendRoutines(today: String) = studyRoutines.active().forEach { routine ->
    val from = maxOf(routine.materializedUntil?.let { shiftDay(it, 1) } ?: routine.startDate, today); val until = routineWindowEnd(routine, today)
    if (from < until) transaction { generate(routine.id, from, until) }
}

/** Edits a routine. `range`: the days whose open, untouched tasks are drawn again (default: the days after today); the routine itself is always saved. */
fun Db.updateRoutine(id: Int, range: DateRange? = null, change: (StudyRoutine) -> StudyRoutine) = transaction {
    val current = studyRoutines[id] ?: return@transaction
    val next = change(current)
    requireValid(problems { each("groups", next.groups) { group(it) }; skips(next) })
    configureTempo(TempoOwner(OwnerKind.routine, id), next.tempoRule)
    studyRoutines.update(id) { next.copy(tempoRuleRevision = it.tempoRuleRevision) }
    regenerate(id, range?.from ?: today(), range?.to, includeToday = range != null)
}
/** A new order alone (chosen while practicing) reorders the open tasks; it must not redraw them. */
fun Db.setRoutineOrder(id: Int, order: SubtaskOrder) = transaction {
    studyRoutines.update(id) { it.copy(subtaskOrder = order) }
    tasks.updateAll(tasks.rows("{studyRoutineId} = ? AND {date} >= ?", id, today()).filter { !it.done }.map { it.id }) { it.copy(subtaskOrder = order) }
}

/** `parts` (sections) drawn as one subtask in every group that holds them all; tasks from `from` on are drawn again. */
fun Db.mergeRoutineSections(id: Int, parts: List<StudyPoolEntry>, from: String) = transaction {
    val keys = parts.map { it.poolKey }
    val merged = StudyPoolEntry(PoolType.segment, parts[0].id, parts.flatMap { it.ref.members }.drop(1), methods = parts.flatMap { it.methods.orEmpty() }.distinct().ifEmpty { null })
    check(studyRoutines.update(id) { routine -> routine.copy(groups = routine.groups.map { g ->
        if (!g.pool.map { it.poolKey }.containsAll(keys)) g else g.copy(pool = g.pool.mapNotNull { if (it.poolKey == keys[0]) merged else if (it.poolKey in keys) null else it })
    }) }) { "Routine is missing" }
    regenerate(id, from)
}

/** Study methods planned by default from tomorrow on, on the pool entry drawing each hinted subtask: its own section entry, else its piece's, which plans them on every section it draws. */
fun Db.addRoutineMethods(id: Int, hints: List<MethodHint>, itemId: Int?) = transaction {
    val pool = checkNotNull(studyRoutines[id]) { "Routine is missing" }.groups.flatMap { it.pool }.map { it.poolKey }.toSet()
    val add = hints.mapNotNull { hint ->
        val piece = segments[hint.segmentId]?.itemId ?: itemId
        listOfNotNull(hint.segmentId?.let { "segment:${hint.key}" }, piece?.let { "item:$it" }).find { it in pool }?.let { it to hint.methods }
    }.groupBy({ it.first }, { it.second }).mapValues { it.value.flatten() }
    if (add.isNotEmpty()) updateRoutine(id) { r -> r.copy(groups = r.groups.map { g -> g.copy(pool = g.pool.map { e -> add[e.poolKey]?.let { e.copy(methods = (e.methods.orEmpty() + it).distinct()) } ?: e }) }) }
}

fun Db.removeRoutine(id: Int) = transaction {
    removeTasks(tasks.rows("{studyRoutineId} = ? AND {date} >= ?", id, today()).filter { !it.done }.map { it.id })
    studyRoutines.update(id) { it.copy(deletedAt = now()) }
}
