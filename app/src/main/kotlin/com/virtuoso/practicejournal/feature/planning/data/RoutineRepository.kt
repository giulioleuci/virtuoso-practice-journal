package com.virtuoso.practicejournal.feature.planning.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.EntryRef
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SectionRef
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.pauses
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.skips
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.tempoShortfall
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.core.domain.withHintedMethods
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.performances.data.PerformanceChange
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.PoolItem
import com.virtuoso.practicejournal.feature.planning.domain.PoolStat
import com.virtuoso.practicejournal.feature.planning.domain.RoutineRun
import com.virtuoso.practicejournal.feature.planning.domain.adapts
import com.virtuoso.practicejournal.feature.planning.domain.apart
import com.virtuoso.practicejournal.feature.planning.domain.decayedAverage
import com.virtuoso.practicejournal.feature.planning.domain.finishing
import com.virtuoso.practicejournal.feature.planning.domain.generateRoutineTasks
import com.virtuoso.practicejournal.feature.planning.domain.joinedBy
import com.virtuoso.practicejournal.feature.planning.domain.lettingGo
import com.virtuoso.practicejournal.feature.planning.domain.lettingGoSections
import com.virtuoso.practicejournal.feature.planning.domain.pending
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.reaching
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.planning.domain.replaced
import com.virtuoso.practicejournal.feature.planning.domain.routineEnd
import com.virtuoso.practicejournal.feature.planning.domain.routineWindowEnd
import com.virtuoso.practicejournal.feature.planning.domain.studied
import com.virtuoso.practicejournal.feature.planning.domain.taskPoolKeys
import com.virtuoso.practicejournal.feature.planning.domain.unlinked
import com.virtuoso.practicejournal.feature.planning.domain.without
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import kotlinx.serialization.json.add

private const val RECENT_SESSIONS = 8
private class Practice(val confidence: Double?, val shortfall: Double?, val session: Session)

private fun statOf(rows: List<Practice>): PoolStat = rows.sortedByDescending { it.session.createdAt }.let { newest ->
    PoolStat(decayedAverage(newest.mapNotNull { it.confidence }.take(RECENT_SESSIONS)), newest.filter { it.shortfall != null }.maxByOrNull { it.session.date }?.shortfall, newest.firstOrNull()?.session?.date)
}

/** The place of a task in its day: of two in the same one only the first stays. `sections`: of a task its group makes for them alone. */
private data class Slot(val date: String, val itemId: Int?, val collectionId: Int?, val title: String, val sections: Set<Int>) {
    fun meets(o: Slot) = copy(sections = o.sections) == o && (sections == o.sections || sections.any { it in o.sections })
}
private fun StudyRoutine.slotOf(task: Task) = Slot(task.date, task.itemId, task.collectionId, if (task.itemId != null || task.collectionId != null) "" else task.title, apart(task))

/** The routines, and the tasks they draw. `random`: from 0 to 1, for the draws. */
class RoutineRepository(
    private val db: Db, private val routines: Table<StudyRoutine>, private val tasks: Table<Task>, private val progressions: Table<TempoProgression>, private val library: LibraryRepository,
    private val sessions: SessionRepository, private val profiles: ProfileRepository, private val tempo: TempoRepository, private val planned: TaskRepository, private val performances: PerformanceRepository, private val clock: Clock, private val random: () -> Double,
) {
    fun active(): List<StudyRoutine> = routines.active()
    /** The routines with the materials of each group in the order the editor shows them, which may not be the one they are kept in. */
    fun ordered(): List<StudyRoutine> = routines.active().let { all -> val heads = heads(all.flatMap { it.groups }); all.map { r -> r.copy(groups = r.groups.map { it.copy(pool = it.studied(r.subtaskOrder, heads)) }) } }
    /** The first section of an entry made of sections. */
    private fun heads(groups: List<StudyGroup>): (StudyPoolEntry) -> Segment? = library.sections(groups.flatMap { it.pool }.filter { it.type == PoolType.segment }.map { it.id }).associateBy { it.id }.let { all -> { e -> all[e.id].takeIf { e.type == PoolType.segment } } }
    /** The deleted ones too. */
    fun all(): List<StudyRoutine> = routines.rows()
    /** A deleted one too. */
    operator fun get(id: Int?): StudyRoutine? = routines[id]
    fun active(id: Int?): StudyRoutine? = routines[id]?.takeIf { it.active }

    // ---------- Performances ----------

    /** The day a group stops: the one of the performance it follows. */
    private fun stop(g: StudyGroup) = g.eventId?.let { performances[it]?.date }
    private fun pieceOf(sectionId: Int) = library.section(sectionId)?.itemId
    fun following(eventId: Int): List<StudyRoutine> = active().filter { r -> r.groups.any { it.eventId == eventId } }
    /** What is left of a routine without a performance: see [StudyRoutine.without]. */
    fun left(routine: StudyRoutine, eventId: Int, pieces: Set<Int>?) = routine.without(eventId, pieces, ::pieceOf)
    /** The pieces a pool draws from: whole, by some of their sections or within a collection. */
    fun piecesIn(pool: List<StudyPoolEntry>): Set<Int> = pool.groupBy({ it.type }, { it.id }).flatMap { (type, ids) -> when (type) {
        PoolType.item -> ids; PoolType.segment -> library.sections(ids).map { it.itemId }; PoolType.collection -> ids.flatMap(library::linksOf).map { it.itemId }
    } }.toSet()
    /** The routines still going, each with all it draws from. A group that stops before `day` does not count. */
    private fun pools(day: String) = active().filter { routineEnd(it) > clock.today() }.map { r -> r to r.groups.filter { g -> stop(g).let { it == null || it >= day } }.flatMap { it.pool } }
    /** The routines still going on `day` that study each piece. */
    fun studying(day: String): Map<Int, List<StudyRoutine>> = pools(day).flatMap { (r, pool) -> piecesIn(pool).map { it to r } }.groupBy({ it.first }, { it.second })
    /** The sections they study: all those of a piece they take whole or within a collection. */
    fun sectionsStudied(day: String): Set<Int> = pools(day).flatMap { it.second }.partition { it.type == PoolType.segment }.let { (parts, whole) -> (parts.flatMap { it.ref.members } + library.sectionsOf(piecesIn(whole)).map { it.id }).toSet() }

    /** A performance changed or is about to go: the groups that follow it do as it does, from tomorrow on. Answers with the routines drawn again. */
    fun follow(change: PerformanceChange): List<Int> = db.transaction {
        val id = change.before.id; val after = change.after
        val drawn = following(id).mapNotNull { r ->
            val next = if (after == null) left(r, id, change.gone.takeIf { r.id in change.emptied }) else r.lettingGo(id, change.gone, ::pieceOf).lettingGoSections(id, change.dropped) { item -> library.sectionsOf(item).map { it.id } }.reaching(change.before.date, after.date)
            if (next == null) { removeRoutine(r.id); return@mapNotNull null }
            if (next == r && after?.date == change.before.date) return@mapNotNull null
            routines.put(next); regenerate(r.id, clock.today()); r.id
        }
        // Deleted routines let go of it too: a backup must not name a performance that is not there.
        if (after == null) routines.putAll(routines.rows().filter { r -> r.groups.any { it.eventId == id } }.map { it.unlinked(id) })
        drawn
    }

    /** Tops every live series and routine up to the rolling window. */
    fun extendSchedule() { val today = clock.today(); planned.extendAllSeries(today); extendRoutines(today) }

    /** The pool entries that can still be drawn, with what their tasks plan. */
    private fun resolvePool(entries: List<StudyPoolEntry>): Map<String, PoolItem> {
        val byType = entries.groupBy { it.type }
        val items = library[byType[PoolType.item].orEmpty().map { it.id }].filter { it.active }.associateBy { it.id }
        val sections = library.sections(byType[PoolType.segment].orEmpty().flatMap { it.ref.members }).filter { it.active }.associateBy { it.id }
        val parents = library[sections.values.map { it.itemId }].filter { it.active }.associateBy { it.id }
        val inside = library.sectionsOf(items.keys).groupBy { it.itemId }
        val names = library.collections(byType[PoolType.collection].orEmpty().map { it.id }).filter { it.active }.associate { it.id to it.name }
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

    /** Practice history per pool key; a collection inherits the history of its own tasks plus that of its pieces. */
    private fun poolStats(keys: List<String>): Map<String, PoolStat> {
        val sections = library.sections().associateBy { it.id }; val items = library.active().associateBy { it.id }
        val pieces = library.links().groupBy({ "collection:${it.collectionId}" }, { "item:${it.itemId}" })
        val rows = mutableMapOf<String, MutableList<Practice>>()
        // Only the sessions that can count: years of the others stay closed.
        val asked = keys.flatMap { listOf(it) + pieces[it].orEmpty() }.toSet(); fun ids(kind: String) = asked.filter { it.startsWith(kind) }.flatMap { key -> Regex("\\d+").findAll(key).map { it.value.toInt() } }.toSet()
        val wanted = ids("item:"); val inside = ids("segment:") + sections.values.filter { it.itemId in wanted }.map { it.id }
        for (session in sessions.practising(wanted, inside, ids("collection:"))) {
            val marks = session.marks.map { m -> val item = sections[m.segmentId]?.itemId ?: m.itemId ?: session.itemId; Triple(m, item, tempoShortfall(m, sections[m.segmentId]?.goal ?: items[item]?.goal)) }
            fun add(key: String, part: List<Triple<SegmentMark, Int?, Double?>>) { rows.getOrPut(key, ::mutableListOf) += Practice(meanConfidence(part.map { it.first }), part.mapNotNull { it.third }.maxOrNull(), session) }
            marks.groupBy { it.second }.forEach { (item, part) -> if (item != null) add("item:$item", part) }
            session.collectionId?.let { add("collection:$it", marks) }
            marks.forEach { if (it.first.segmentId != null) add("segment:${it.first.key}", listOf(it)) }
        }
        return keys.distinct().associateWith { key -> statOf((listOf(key) + pieces[key].orEmpty()).flatMap { rows[it].orEmpty() }) }
    }

    /** Draws and saves the tasks of a routine from `from` until `until` (exclusive), continuing the week and the day before. */
    private fun generate(id: Int, from: String, until: String) {
        val routine = routines[id]?.takeIf { it.active } ?: return
        val weekStart = profiles.profile.weekStart; val week = weekKey(from, weekStart)
        val own = tasks.active("{studyRoutineId} = ?", id)
        val entries = routine.groups.flatMap { it.pool }; val pool = resolvePool(entries)
        val heads = heads(routine.groups); fun ordered(g: StudyGroup) = if (g.rotate == true) g.studied(routine.subtaskOrder, heads) else g.pool
        val drawn = generateRoutineTasks(routine, routine.groups.associate { g -> g.id to ordered(g).mapNotNull { pool[it.poolKey] } }, RoutineRun(
            from, clock.now(), until,
            stats = if (!routine.adapts) emptyMap() else poolStats(entries.map { it.poolKey } + pool.values.flatMap { item -> item.sections.map { it.key } }),
            lastUsed = own.filter { it.date < from }.sortedBy { it.date }.flatMap { task -> taskPoolKeys(task).map { it to task.date } }.toMap(),
            seedCounters = own.filter { it.date >= week && it.date < shiftDay(week, 7) && (it.date < from || it.done) }.flatMap(::taskPoolKeys).groupingBy { it }.eachCount(),
            weekStartsOn = weekStart, rng = random, progressions = progressions.rows("{owner.id} = ? AND {owner.kind} = ?", id, OwnerKind.routine),
            stops = routine.groups.mapNotNull { g -> stop(g)?.let { g.id to it } }.toMap(), isOff = profiles::isOff,
        ))
        // ponytail: a kept task only suppresses the draw of its slot; a different draw still lands beside it. Make generation slot-aware if days feel crowded.
        val taken = own.filter { it.date >= from }.map(routine::slotOf)
        tasks.addAll(drawn.filter { task -> routine.slotOf(task).let { slot -> taken.none(slot::meets) } })
        // A run limited to a range must not pull back what the routine already wrote beyond it.
        routines.update(id) { it.copy(materializedUntil = maxOf(it.materializedUntil.orEmpty(), shiftDay(until, -1))) }
    }

    /** Draws again the open, untouched tasks of a routine from `from` on. The past is never touched, nor is a day already studied; today only when the edit was aimed at it (`includeToday`), and those in `keep` stay. */
    fun regenerate(id: Int, from: String, to: String? = null, includeToday: Boolean = false, keep: Set<Int> = emptySet()) = db.transaction {
        val routine = routines[id]?.takeIf { it.active } ?: return@transaction
        val start = maxOf(from, if (includeToday) clock.today() else shiftDay(clock.today(), 1))
        tasks.deleteAll(untouched(routine, start, to, keep))
        val end = routineWindowEnd(routine, clock.today())
        val until = if (to == null) end else minOf(end, shiftDay(to, 1))
        maxOf(start, routine.startDate).let { first -> if (first < until) generate(id, first, until) }
    }

    /** The open tasks of a routine from a day on that nobody studied, edited or began. */
    private fun untouched(routine: StudyRoutine, from: String, to: String?, keep: Set<Int>): List<Int> {
        val future = tasks.active("{studyRoutineId} = ? AND {date} >= ?", routine.id, from).filter { !it.done && (to == null || it.date <= to) }
        val (customized, drawn) = future.partition { it.customized == true }
        // Customized copies sharing a slot (left by earlier duplicate runs) collapse to one.
        return (drawn + (customized - customized.distinctBy(routine::slotOf).toSet())).map { it.id } - planned.studied(future) - keep
    }

    // ---------- Pauses ----------

    /** The series and the routines that go on after today. */
    fun running(): List<TempoOwner> = planned.series().filter { !planned.isOver(it) }.map { TempoOwner(OwnerKind.recurrence, it.id) } + active().filter { routineEnd(it) > clock.today() }.map { TempoOwner(OwnerKind.routine, it.id) }
    /** The pause of a series or routine that is not over yet. */
    fun pauseOf(owner: TempoOwner): Pause? = (if (owner.kind == OwnerKind.routine) routines[owner.id]?.pauses else planned.series(owner.id)?.rule?.pauses).pending(clock.today())
    /** Suspends series and routines, each in place of the pause it had; null: they go on from today. Tasks in `keep`, those with a session being written, stay. */
    fun pause(owners: List<TempoOwner>, pause: Pause?, keep: Set<Int>) = db.transaction {
        requireValid(problems { pauses(listOfNotNull(pause)) }); val today = clock.today(); require(pause == null || pause.from >= today) { "A pause cannot begin in the past" }
        for (owner in owners) {
            if (owner.kind == OwnerKind.recurrence) { planned.pause(owner.id, pause, keep); continue }
            val touched = listOfNotNull(pauseOf(owner), pause).ifEmpty { continue }
            routines.update(owner.id) { it.copy(pauses = it.pauses.replaced(pause, today)) }
            regenerate(owner.id, touched.minOf { it.from }, touched.maxOf { it.to }, includeToday = true, keep)
        }
    }
    /** How many tasks that pause would remove, and how many it would leave. */
    fun pausing(owners: List<TempoOwner>, pause: Pause, keep: Set<Int>): Pair<Int, Int> = owners.map { owner ->
        if (owner.kind == OwnerKind.recurrence) planned.pausing(owner.id, pause, keep)
        else {
            val routine = routines[owner.id]!!; val inside = tasks.active("{studyRoutineId} = ? AND {date} >= ? AND {date} <= ?", owner.id, pause.from, pause.to)
            // A day chosen by hand is drawn again despite the pause: its tasks are not lost.
            val chosen = routine.exceptions.orEmpty().filter { it.counts.isNotEmpty() }.map { it.date }.toSet()
            untouched(routine, pause.from, pause.to, keep + inside.filter { it.date in chosen }.map { it.id }).size.let { it to inside.size - it }
        }
    }.let { all -> all.sumOf { it.first } to all.sumOf { it.second } }

    // ---------- Finished for good ----------

    /** The routine of a task without what the task is about; null when there is nothing to take out. The task of a group is about several materials. */
    private fun withoutMaterial(task: Task): StudyRoutine? = active(task.studyRoutineId)?.takeIf { task.linkType != TaskLinkType.free && routineEnd(it) > clock.today() }?.let { r ->
        val keys = taskPoolKeys(task).toSet(); r.copy(groups = r.groups.map { it.finishing(keys, library::sectionIds) }).takeIf { it != r }
    }
    /** Whether a task, not one still to come, would be planned again. */
    fun canFinish(task: Task): Boolean = task.date <= clock.today() && if (task.seriesId != null) planned.series(task.seriesId)?.let { it.active && !planned.isOver(it) } == true else withoutMaterial(task) != null
    /** What a task is about is finished: the task counts as done, its series ends or its routine lets go of the material and draws the days ahead again. Tasks in `keep`, those with a session being written, stay. Answers with the way back. */
    fun finish(task: Task, keep: Set<Int>): () -> Unit = db.transaction {
        if (task.seriesId != null) return@transaction planned.finish(task.seriesId, task.id, keep)
        val old = routines[task.studyRoutineId]!!; val next = withoutMaterial(task)!!; val today = clock.today(); val keys = taskPoolKeys(task)
        fun ahead() = tasks.active("{studyRoutineId} = ? AND {date} >= ?", old.id, today)
        val before = (ahead() + tasks[task.id]!!).distinctBy { it.id }
        tasks.deleteAll(untouched(old, today, today, keep + task.id).filter { id -> taskPoolKeys(tasks[id]!!).let { it.isNotEmpty() && keys.containsAll(it) } })
        tasks.update(task.id) { it.copy(done = true) }; updateRoutine(old.id) { next }
        return@transaction { db.transaction { tasks.deleteAll(ahead().map { it.id } - before.map { it.id }.toSet()); routines.put(old); tasks.putAll(before) } }
    }

    fun createRoutine(input: StudyRoutine): Int {
        require(input.weeksAhead >= 1) { "Study routine requires at least one week" }
        require(input.repetitionCap >= 1) { "Study routine requires a positive repetition cap" }
        require(input.groups.isNotEmpty() && input.groups.all { it.pool.isNotEmpty() || it.eventId != null }) { "Study routine requires a non-empty pool for every group that follows no performance" }
        requireValid(problems { each("groups", input.groups) { group(it) }; tempoRule(input.tempoRule); skips(input) })
        return db.transaction {
            val id = routines.add(input.copy(id = 0, tempoRuleRevision = input.tempoRule?.let { 1 }, createdAt = clock.now()))
            generate(id, input.startDate, routineWindowEnd(input, clock.today()))
            id
        }
    }

    /** Re-plans an adaptive routine once a session was logged; false when it has nothing to adapt. */
    fun adaptRoutine(id: Int, from: String): Boolean {
        if (routines[id]?.adapts != true) return false
        regenerate(id, from)
        return true
    }

    /** Tops every live routine up to the rolling window. */
    private fun extendRoutines(today: String) = routines.active().forEach { routine ->
        val from = maxOf(routine.materializedUntil?.let { shiftDay(it, 1) } ?: routine.startDate, today); val until = routineWindowEnd(routine, today)
        if (from < until) db.transaction { generate(routine.id, from, until) }
    }

    /** Edits a routine. `range`: the days whose open, untouched tasks are drawn again (default: the days after today), besides those excluded or changed one by one; the routine itself is always saved. */
    fun updateRoutine(id: Int, range: DateRange? = null, change: (StudyRoutine) -> StudyRoutine) = db.transaction {
        val current = routines[id] ?: return@transaction
        val next = change(current)
        requireValid(problems { each("groups", next.groups) { group(it) }; skips(next) })
        // Tasks written before they named their groups are known by the title these had: name them while it still says so.
        val named = tasks.active("{studyRoutineId} = ?", id).filter { it.groups == null }.associate { it.id to current.joinedBy(it) { piece -> library.sectionIds(piece).isNotEmpty() } }.filterValues { it.isNotEmpty() }
        tasks.updateAll(named.keys.toList()) { it.copy(groups = named.getValue(it.id).map { g -> g.id }) }
        tempo.configureTempo(TempoOwner(OwnerKind.routine, id), next.tempoRule)
        routines.update(id) { next.copy(tempoRuleRevision = it.tempoRuleRevision) }
        regenerate(id, range?.from ?: clock.today(), range?.to, includeToday = range != null)
        val before = current.exceptions.orEmpty(); val after = next.exceptions.orEmpty(); val drawn = range ?: DateRange(shiftDay(clock.today(), 1))
        (before - after.toSet() + (after - before.toSet())).map { it.date }.distinct().filter { it !in drawn }.forEach { regenerate(id, it, it, includeToday = true) }
    }
    private fun openTasks(id: Int) = tasks.rows("{studyRoutineId} = ? AND {date} >= ?", id, clock.today()).filter { !it.done }.map { it.id }
    /** A new order alone (chosen while practicing) reorders the open tasks; it must not redraw them. */
    fun setRoutineOrder(id: Int, order: SubtaskOrder) = db.transaction {
        routines.update(id) { it.copy(subtaskOrder = order) }
        tasks.updateAll(openTasks(id)) { it.copy(subtaskOrder = order) }
    }

    /** `parts` (sections) drawn as one subtask in every group that holds them all; tasks from `from` on are drawn again. */
    fun mergeRoutineSections(id: Int, parts: List<StudyPoolEntry>, from: String) = db.transaction {
        val keys = parts.map { it.poolKey }
        val merged = StudyPoolEntry(PoolType.segment, parts[0].id, parts.flatMap { it.ref.members }.drop(1), methods = parts.flatMap { it.methods.orEmpty() }.distinct().ifEmpty { null })
        check(routines.update(id) { routine -> routine.copy(groups = routine.groups.map { g ->
            if (!g.pool.map { it.poolKey }.containsAll(keys)) g else g.copy(pool = g.pool.mapNotNull { if (it.poolKey == keys[0]) merged else if (it.poolKey in keys) null else it })
        }) }) { "Routine is missing" }
        regenerate(id, from)
    }

    /** Plans the methods last added on the fly by default, on a task and from then on: in the rest of its series, or in the pool of its routine. */
    fun applyMethods(task: Task, hints: List<MethodHint>) = db.transaction {
        planned.updateTask(task.id, repeatInSeries = task.studyRoutineId == null) { it.copy(plan = withHintedMethods(it.plan.ifEmpty { listOf(SegmentEntry()) }, hints)) }
        task.studyRoutineId?.let { addRoutineMethods(it, hints, task.itemId) }
    }
    /** Study methods planned by default from tomorrow on, on the pool entry drawing each hinted subtask: its own section entry, else its piece's, which plans them on every section it draws. */
    fun addRoutineMethods(id: Int, hints: List<MethodHint>, itemId: Int?) = db.transaction {
        val pool = checkNotNull(routines[id]) { "Routine is missing" }.groups.flatMap { it.pool }.map { it.poolKey }.toSet()
        val add = hints.mapNotNull { hint ->
            val piece = library.section(hint.segmentId)?.itemId ?: itemId
            listOfNotNull(hint.segmentId?.let { "segment:${hint.key}" }, piece?.let { "item:$it" }).find { it in pool }?.let { it to hint.methods }
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.flatten() }
        if (add.isNotEmpty()) updateRoutine(id) { r -> r.copy(groups = r.groups.map { g -> g.copy(pool = g.pool.map { e -> add[e.poolKey]?.let { e.copy(methods = (e.methods.orEmpty() + it).distinct()) } ?: e }) }) }
    }

    fun removeRoutine(id: Int) = db.transaction {
        planned.removeTasks(openTasks(id))
        routines.update(id) { it.copy(deletedAt = clock.now(), pauses = it.pauses.replaced(null, clock.today())) }
    }
}
