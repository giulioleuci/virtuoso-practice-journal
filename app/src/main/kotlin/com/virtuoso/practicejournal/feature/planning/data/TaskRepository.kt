package com.virtuoso.practicejournal.feature.planning.data

import com.virtuoso.practicejournal.feature.planning.domain.wholeItem
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.meanStanding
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
import com.virtuoso.practicejournal.core.domain.Refused
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.addedMethods
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.mergeEntries
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planCovered
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.MaterialUser
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.Occurrence
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand
import com.virtuoso.practicejournal.feature.planning.domain.SkipCount
import com.virtuoso.practicejournal.feature.planning.domain.TaskSkips
import com.virtuoso.practicejournal.feature.planning.domain.cover
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.lastStudied
import com.virtuoso.practicejournal.feature.planning.domain.occurrence
import com.virtuoso.practicejournal.feature.planning.domain.on
import com.virtuoso.practicejournal.feature.planning.domain.parts
import com.virtuoso.practicejournal.feature.planning.domain.pending
import com.virtuoso.practicejournal.feature.planning.domain.replaced
import com.virtuoso.practicejournal.feature.planning.domain.skipDay
import com.virtuoso.practicejournal.feature.planning.domain.skipDefaults
import com.virtuoso.practicejournal.feature.planning.domain.taskProgress
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.domain.wholeParts
import com.virtuoso.practicejournal.feature.planning.domain.windowedRecurrenceDates
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put

/** How far back a method hint looks for the last studied occurrence. */
private const val HINT_DAYS = 90

/** What is planned: single tasks and the recurring series, which are written a stretch ahead. */
class TaskRepository(
    private val db: Db, private val tasks: Table<Task>, private val series: Table<Series>, private val routines: Table<StudyRoutine>, private val progressions: Table<TempoProgression>,
    private val library: LibraryRepository, private val sessions: SessionRepository, private val profiles: ProfileRepository, private val tempo: TempoRepository, private val performances: PerformanceRepository, private val clock: Clock,
) : MaterialUser {
    // ---------- Reads ----------

    /** Deleted ones too, for what still names them. */
    operator fun get(id: Int?): Task? = tasks[id]
    operator fun get(ids: Iterable<Int>): List<Task> = tasks[ids]
    fun active(ids: List<Int>): List<Task> = tasks.active("id IN ?", ids)
    fun on(date: String): List<Task> = tasks.active("{date} = ?", date)
    /** From a day up to another, excluded. */
    fun between(from: String, to: String): List<Task> = tasks.active("{date} >= ? AND {date} < ?", from, to)
    /** From a day on, by date. */
    fun from(date: String): List<Task> = tasks.active("{date} >= ?", date, order = "{date}, id")

    /** Earlier occurrences by series, dated from `from` up to `date`, newest first: one read by date, however old the series are. */
    private fun earlierOccurrences(from: String, date: String, repeats: (Task) -> Pair<TempoOwner, Occurrence>?) = tasks.active("{date} >= ? AND {date} < ?", from, date, order = "{date} DESC, id DESC").filter { it.tempoOwner != null }.groupBy(repeats)
    private fun openTasksOn(date: String) = on(date).filter { !it.done && it.tempoOwner != null }
    /** The sections of a piece, each read once. */
    private fun sectionsOf(): (Int) -> List<Int> { val read = mutableMapOf<Int, List<Int>>(); return { id -> read.getOrPut(id) { library.sectionIds(id) } } }
    /** The series or routine a task repeats in, with what it is there; null for a one-off. Each routine is read once. */
    private fun repeats(sectionsOf: (Int) -> List<Int> = sectionsOf()): (Task) -> Pair<TempoOwner, Occurrence>? {
        val read = mutableMapOf<Int, StudyRoutine?>()
        return { task -> task.tempoOwner?.let { owner -> owner to (task.studyRoutineId?.let { id -> read.getOrPut(id) { routines[id] } }?.occurrence(task) { sectionsOf(it).isNotEmpty() } ?: Occurrence(task.title)) } }
    }

    /** The tasks from `from` on, or all of them. */
    fun planned(from: String?): List<Task> = if (from == null) tasks.active() else from(from)
    /** The subject of the last task made. */
    fun lastSubject(): Int? = tasks.rows(order = "id DESC LIMIT 1").firstOrNull()?.subjectId
    /** Every series, over or not. */
    fun series(): List<Series> = series.active()
    /** A deleted one too, for the tasks that stay of it. */
    fun series(id: Int): Series? = series[id]
    /** Whether the app decides the tempos of its series or routine. */
    fun hasTempoRule(task: Task) = (routines[task.studyRoutineId]?.tempoRule ?: series[task.seriesId]?.tempoRule) != null
    /** The first day there is of each of these series. */
    fun firstOf(ids: List<Int>): List<Task> = tasks.active("{seriesId} IN ?", ids, order = "{date}, id").distinctBy { it.seriesId }
    private fun tasksOf(series: Int) = tasks.active("{seriesId} = ?", series)
    /** Whether a series has no day after today left, even without its pause. */
    fun isOver(series: Series): Boolean = clock.today().let { today -> expandTaskRecurrence(series.rule.copy(pauses = series.rule.pauses.replaced(null, today)), profiles::isOff).none { it > today } }
    /** The days on which practicing was not expected: those of the performances, and up to today those in a pause of a series or routine for which nothing was planned. */
    fun restDays(): Set<String> {
        val paused = (routines.rows().map { it.pauses } + series.rows().map { it.rule.pauses }).flatMap { it.orEmpty() }.distinct()
            .flatMap { p -> generateSequence(p.from) { shiftDay(it, 1) }.takeWhile { it <= minOf(p.to, clock.today()) } }.toSet()
        return performances.days() + if (paused.isEmpty()) paused else paused - tasks.texts("date", "{date} IN ? AND {deletedAt} IS NULL", paused.toList()).toSet()
    }
    /** The later tasks of a series that ending it today would leave: those moved, edited or studied. */
    fun keptAfterEnd(id: Int): Int {
        val today = clock.today(); val days = expandTaskRecurrence(series[id]!!.rule, profiles::isOff).toSet()
        val later = tasksOf(id).filter { !it.done && it.date > today }
        return later.size - unstudied(later.filter { it.customized != true && it.date in days }).size
    }

    /** Missed days between `from` and `to` (excluded): the open tasks left behind, or the ones set aside. */
    fun missedTasks(from: String, to: String, skipped: Boolean): List<Task> = tasks.active("{date} >= ? AND {date} < ?", from, to, order = "{date}, id").filter { !it.done && (it.skipped == true) == skipped }

    /** Where each task of `date` stands. One on several materials: the mean of where each material stands. */
    fun dayProgress(date: String): Map<Int, Standing> = on(date).associate { task ->
        val parted = if (task.itemId == null) library.sections(task.plan.sectionIds()).groupBy { it.itemId } else emptyMap()
        val each = (parted.map { (item, own) -> task.copy(itemId = item, plan = task.plan.filter { e -> own.any { e.covers(it.id) } }) } +
            listOfNotNull(task.wholeItem(parted.keys)?.let { item -> task.copy(itemId = item, plan = task.plan.filter { it.segmentId == null }) })).ifEmpty { listOf(task) }
        task.id to each.map { part ->
            val segments = library.sectionsOf(part.itemId)
            taskProgress(part, sessions.newestFor(part, segments.map { it.id }), library[part.itemId]?.takeIf { it.active }, segments)
        }.let { it.singleOrNull() ?: meanStanding(it) }
    }

    /** The tasks in a series or routine left undone the most times in a row, with how many: those open today, and those of the days since `from`. */
    fun behind(from: String): List<Pair<String, Int>> {
        val today = clock.today(); val missed = tasks.active("{date} >= ? AND {date} < ?", from, today, order = "{date} DESC, id DESC").filter { !it.done && it.tempoOwner != null }
        val open = (openTasksOn(today) + missed).filter { it.skipped != true }.distinctBy(repeats()); val skips = skips(today, open)
        return open.mapNotNull { task -> skips[task.id]?.notice?.takeIf { it.stand == SkipStand.open }?.let { task.title to it.count } }.sortedByDescending { it.second }
    }
    /** Per open task of `date` in a series or routine, or per each of `tasks`: what its earlier days left out. */
    fun skips(date: String, tasks: List<Task> = openTasksOn(date)): Map<Int, TaskSkips> {
        class Row(val task: Task, val since: String?, val runSince: String, val days: Int, val levels: List<Int>) { val from = minOf(since ?: runSince, runSince) }
        val settings = profiles.profile; val usual = skipDefaults(settings)
        val open = tasks.map { task ->
            val own: SkipSettings? = if (task.studyRoutineId != null) routines[task.studyRoutineId] else series[task.seriesId]
            val days = own?.skipWindow ?: usual.skipWindow!!
            Row(task, if (days > 0) shiftDay(date, -days) else null, shiftDay(date, -(own?.skipRunDays ?: usual.skipRunDays!!)), days, own?.skipLevels ?: usual.skipLevels!!)
        }.ifEmpty { return emptyMap() }
        // Older days never change a notice.
        val from = open.minOf { it.from }; val sectionsOf = sectionsOf(); val repeats = repeats(sectionsOf); val bySeries = earlierOccurrences(from, date, repeats)
        val byTask = sessions.byTask(open.flatMap { bySeries[repeats(it.task)].orEmpty() }.distinct()); val studied = lastStudied(sessions.between(from, date), sectionsOf); val onStage = performances.days()
        return open.associate { row ->
            val past = bySeries[repeats(row.task)].orEmpty().filter { it.date >= row.from }.groupBy { it.date }.values.map { skipDay(it, byTask, sectionsOf) }
            row.task.id to TaskSkips(row.task.parts(sectionsOf), past, studied, row.since, row.runSince, row.days, row.levels) { it in onStage || profiles.isOff(it) }
        }
    }
    /** Per open task of `date` in a series or routine: how often it was skipped, up to today at the latest, as days still to come are not skipped. */
    fun skipCounts(date: String): Map<Int, SkipCount> = skips(minOf(date, clock.today()), openTasksOn(date)).mapValues { it.value.often }
    /** The parts of `task` a subtask is about. */
    fun partsOf(task: Task, entry: EntryRef): Set<Int> = entry.members.toSet().ifEmpty { task.wholeParts(library::sectionIds) }

    /** Per open task of `date` in a series or routine: the methods its last studied occurrence added on the fly that its plan still lacks, per subtask. */
    fun methodHints(date: String): Map<Int, List<MethodHint>> {
        val open = openTasksOn(date).ifEmpty { return emptyMap() }
        val repeats = repeats(); val bySeries = earlierOccurrences(shiftDay(date, -HINT_DAYS), date, repeats)
        val byTask = sessions.byTask(open.flatMap { bySeries[repeats(it)].orEmpty() }.distinct())
        return open.associate { task ->
            val runs = bySeries[repeats(task)].orEmpty().flatMap { t -> byTask[t.id].orEmpty().map { t.plan to it } }.sortedWith(compareByDescending<Pair<List<SegmentEntry>, Session>> { it.second.date }.thenByDescending { it.second.id }).map { it.first to it.second.marks }
            task.id to task.plan.ifEmpty { listOf(SegmentEntry()) }.mapNotNull { e -> addedMethods(e, runs).ifEmpty { null }?.let { MethodHint(e.segmentId, e.with, it) } }
        }.filterValues { it.isNotEmpty() }
    }

    // ---------- Writes ----------

    /** `tasks` without the ones a session was already logged for. */
    private fun unstudied(tasks: List<Task>): List<Task> = studied(tasks).let { ids -> tasks.filter { it.id !in ids } }
    internal fun studied(tasks: List<Task>): Set<Int> = sessions.studied(tasks.map { it.id })

    /** Deletes tasks; the ones already studied only softly. Returns how many of these. */
    private fun erase(ids: List<Int>): Int {
        val (soft, hard) = ids.partition(sessions.studied(ids)::contains); val at = clock.now()
        tasks.updateAll(soft) { it.copy(deletedAt = at) }
        tasks.deleteAll(hard)
        return soft.size
    }
    /** Softly while a task or a tempo progression still points at it. */
    private fun bury(id: Int) {
        if (tasks.count("{seriesId} = ?", id) == 0 && progressions.count("{owner.id} = ? AND {owner.kind} = ?", id, OwnerKind.recurrence) == 0) series.delete(id)
        else series.update(id) { it.copy(rule = it.rule.copy(pauses = it.rule.pauses.replaced(null, clock.today())), deletedAt = clock.now()) }
    }
    /** Deletes tasks by hand, and with the last of a series the series, unless it is only suspended. */
    fun removeTasks(ids: List<Int>): Int = db.transaction {
        val owners = tasks[ids].mapNotNull { it.seriesId }.distinct()
        erase(ids).also { owners.filter { tasksOf(it).isEmpty() && series[it]?.rule?.pauses.pending(clock.today()) == null }.forEach(::bury) }
    }
    fun removeSeries(id: Int): Int = db.transaction { erase(tasks.ids("{seriesId} = ?", id)).also { bury(id) } }

    /** Saves a new task and returns its id. */
    fun createTask(input: Task): Int = db.transaction {
        requireValid(problems { plan(input.plan) }); val task = input.copy(id = 0, done = false, createdAt = clock.now())
        tasks.add(if (task.tempoOwner == null || task.customized == true) task else tempo.withTempoHistory(task))
    }
    /** Saves a new series with its first stretch, and returns its id. */
    fun createSeries(input: Series): Int = db.transaction {
        requireValid(problems { plan(input.plan); tempoRule(input.tempoRule) })
        val new = input.copy(id = 0, materializedUntil = null, tempoRuleRevision = input.tempoRule?.let { 1 }, createdAt = clock.now())
        val id = series.add(new); extend(new.copy(id = id), clock.today())
        require(tasksOf(id).isNotEmpty()) { "Recurrence produced no dates" }
        id
    }
    /** Writes the next stretch of a series; idempotent per `materializedUntil`. `written`: days that had their task already, wherever it is now. */
    private fun extend(own: Series, today: String, written: Set<String> = emptySet()) = db.transaction {
        val dates = windowedRecurrenceDates(own.rule, own.materializedUntil, today, profiles::isOff).ifEmpty { return@transaction }
        val task = tempo.withTempoHistory(own.copy(plan = left(own)).on(today, clock.now()))
        val have = tasksOf(own.id).map { it.date }.toSet() + written // a touched row left past the window must not be doubled
        tasks.addAll(dates.filter { it !in have }.map { task.copy(date = it) })
        series.update(own.id) { it.copy(materializedUntil = dates.last()) }
    }
    /** Tops every series up to the rolling window. */
    internal fun extendAllSeries(today: String) = series().forEach { extend(it, today) }
    /** Gives a series another recurrence from tomorrow on; today changes only when it was itself left out or put back, or the series is finished or begins again. The open, untouched tasks of the days it loses go, and those moved or deleted by hand stay so, and the ones in `keep` too. */
    private fun reschedule(own: Series, rule: TaskRecurrence, keep: Set<Int> = emptySet()) {
        val old = own.rule; val today = clock.today()
        val before = expandTaskRecurrence(old, profiles::isOff).toSet(); val after = expandTaskRecurrence(rule, profiles::isOff).toSet()
        val from = if ((today in old.excluded.orEmpty()) != (today in rule.excluded.orEmpty()) || (today in old.included.orEmpty()) != (today in rule.included.orEmpty()) || old.pauses.cover(today) != rule.pauses.cover(today) || old.finished != rule.finished || today !in before && today in after) today else shiftDay(today, 1)
        val next = own.copy(rule = rule, materializedUntil = shiftDay(from, -1)); series.put(next)
        extend(next, today, before.filter { it <= own.materializedUntil.orEmpty() }.toSet())
        erase(untouched(own.id, from, keep).filter { it.date in before && it.date !in after }.map { it.id })
    }
    /** The open tasks of a series from a day on that nobody studied, edited or began. */
    private fun untouched(id: Int, from: String, keep: Set<Int>) = unstudied(tasksOf(id).filter { !it.done && it.customized != true && it.date >= from && it.id !in keep }).sortedBy { it.date }
    /** Suspends a series, in place of the pause it had; null: it goes on from today. */
    internal fun pause(id: Int, pause: Pause?, keep: Set<Int>) { series[id]?.let { reschedule(it, it.rule.copy(pauses = it.rule.pauses.replaced(pause, clock.today())), keep) } }
    /** How many tasks of a series a pause from today on would remove, and how many it would leave. */
    internal fun pausing(id: Int, pause: Pause, keep: Set<Int>): Pair<Int, Int> {
        val rule = series[id]!!.rule; val days = expandTaskRecurrence(rule, profiles::isOff).toSet() - rule.included.orEmpty().toSet()
        val gone = untouched(id, pause.from, keep).count { it.date in pause && it.date in days }
        return gone to tasksOf(id).count { it.date in pause } - gone
    }
    /** Today is the last day of a series. */
    fun endSeries(id: Int) = db.transaction { series[id]?.let { reschedule(it, it.rule.copy(endDate = clock.today(), occurrences = null)) } }

    /** A series is finished for good with one of its days, which counts as done: the open, untouched ones after it go, save those in `keep`. Answers with the way back. */
    internal fun finish(id: Int, task: Int, keep: Set<Int>): () -> Unit = db.transaction {
        val own = series[id]!!; val before = tasksOf(id).filter { it.date >= clock.today() || it.id == task }
        reschedule(own, own.rule.copy(finished = tasks[task]!!.date, once = null), keep + task); tasks.update(task) { it.copy(done = true) }
        return@transaction { db.transaction { series.put(own); tasks.putAll(before) } }
    }

    // ---------- Series over once all is studied ----------

    /** What was studied of such a series, day by day: the results or, of a day only ticked off, all it planned. */
    private fun studiedDays(own: Series): Map<String, List<EntryRef>> {
        val days = tasks.rows("{seriesId} = ? AND {date} >= ?", own.id, own.rule.once); val byTask = sessions.byTask(days)
        return days.groupBy({ it.date }) { day -> byTask[day.id].orEmpty().flatMap { it.marks }.ifEmpty { if (day.done) day.plan.ifEmpty { listOf(SegmentEntry()) } else emptyList() } }.mapValues { it.value.flatten() }.filterValues { it.isNotEmpty() }
    }
    private fun List<SegmentEntry>.leftAfter(studied: List<EntryRef>) = studied.sectionIds().toSet().let { seen -> filter { e -> if (e.segmentId == null) studied.isEmpty() else e.members.any { it !in seen } } }
    /** What the next days of a series plan. */
    private fun left(own: Series) = if (own.rule.once == null) own.plan else own.plan.leftAfter(studiedDays(own).values.flatten()).ifEmpty { own.plan }
    /** Brings such a series up to date with what was studied: its open days plan what is left, and with nothing left it is finished. A session deleted takes it back. */
    private fun settle(id: Int) {
        val own = series[id]?.takeIf { it.active && it.rule.once != null } ?: return; val today = clock.today()
        val days = studiedDays(own); val left = own.plan.ifEmpty { listOf(SegmentEntry()) }.leftAfter(days.values.flatten())
        val finished = if (left.isEmpty()) minOf(days.keys.max(), today) else null
        if (finished != own.rule.finished) reschedule(own, own.rule.copy(finished = finished))
        if (finished == null && own.plan.size > 1) tasks.putAll(untouched(id, today, emptySet()).map { task -> task.copy(plan = left.map { task.plan.entryFor(it) ?: it }) })
    }
    /** Whether these sessions make a task done: every section it plans or, in such a series, any of them. */
    fun isDone(task: Task, logged: List<Session>): Boolean = if (series[task.seriesId]?.rule?.once?.let { task.date >= it } == true) logged.any { it.marks.isNotEmpty() } else planCovered(task.plan, logged)

    /** Edits task `id`, and with `repeatInSeries` the sections of the later days of its series and their repetitions. */
    fun updateTask(id: Int, repeatInSeries: Boolean = false, edit: (Task) -> Task) = db.transaction {
        val current = tasks[id] ?: return@transaction
        val next = edit(current)
        requireValid(problems { plan(next.plan) })
        tasks.update(id) { next }
        if (repeatInSeries) current.seriesId?.let { repeatPlan(current, next, it) }
        // Sections added to an already logged plan need their own coverage.
        if (next.plan != current.plan) sessions.ofTask(id).let { logged -> if (logged.isNotEmpty()) tasks.update(id) { it.copy(done = isDone(next, logged)) } }
    }
    /**
     * Edits a series. Its days, tempo rule, skips and order change for all of it; title, notes, importance and sections on its open, unstudied, untouched days in `range`, and on those still to be written when it has no end.
     * Days gone by stay as they are. A section left as it was keeps the targets of each day.
     */
    fun updateSeries(id: Int, range: DateRange, edit: (Series) -> Series) = db.transaction { change(id, range, edit); settle(id) }
    private fun change(id: Int, range: DateRange, edit: (Series) -> Series) {
        val old = series[id] ?: return; val next = edit(old); val today = clock.today()
        requireValid(problems { plan(next.plan) })
        // First, so that a series that begins again has the days to edit.
        if (next.rule != old.rule) reschedule(old, next.rule)
        tempo.configureTempo(TempoOwner(OwnerKind.recurrence, id), next.tempoRule)
        series.update(id) { it.with(next as SkipSettings) }
        val rank = next.plan.sectionIds().withIndex().associate { (index, section) -> section to index }
        fun List<SegmentEntry>.sorted() = if (next.subtaskOrder == SubtaskOrder.custom) sortedBy { rank[it.segmentId] ?: rank.size } else this
        if (next.subtaskOrder != old.subtaskOrder || old.plan.sorted() != old.plan) {
            series.update(id) { it.copy(subtaskOrder = next.subtaskOrder, plan = it.plan.sorted()) }
            tasks.putAll(tasks.rows("{seriesId} = ? AND {date} >= ?", id, today).map { it.copy(subtaskOrder = next.subtaskOrder, plan = it.plan.sorted()) })
        }
        val sections = next.plan.toSet() != old.plan.toSet()
        if (!sections && next.title == old.title && next.executionNotes == old.executionNotes && next.importance == old.importance) return
        val reached = untouched(id, today, emptySet()).filter { it.date in range }.ifEmpty { throw Refused("scope.empty") }
        fun edited(task: Task) = task.copy(
            title = if (next.title != old.title) next.title else task.title, executionNotes = if (next.executionNotes != old.executionNotes) next.executionNotes else task.executionNotes, importance = if (next.importance != old.importance) next.importance else task.importance,
            plan = if (sections) next.plan.map { e -> task.plan.entryFor(e).takeIf { e == old.plan.entryFor(e) } ?: e } else task.plan,
        )
        tasks.putAll(reached.map(::edited))
        if (range.to == null) series.update(id) { it.with(edited(it.on(today))) }
    }

    /** The edited sections of one occurrence become the series' sections: kept ones keep each day's own targets, new ones take the edit. */
    private fun repeatPlan(current: Task, next: Task, id: Int) {
        fun Task.sameTarget() = subjectId == current.subjectId && itemId == current.itemId && collectionId == current.collectionId
        check(series[id]?.on(current.date)?.sameTarget() == true && next.sameTarget()) { "Series target changed" }
        fun List<SegmentEntry>.repeating() = next.plan.map { e -> (entryFor(e) ?: e).copy(repetitions = e.repetitions, methods = e.methods) }
        tasks.putAll(untouched(id, maxOf(clock.today(), shiftDay(current.date, 1)), setOf(current.id)).filter { it.sameTarget() }.map { it.copy(plan = it.plan.repeating()) })
        // What a day no longer plans because it was studied stays in the series.
        series.update(id) { own -> own.copy(plan = own.plan.repeating() + if (own.rule.once == null) emptyList() else own.plan.filter { it.members.none(current.plan.sectionIds()::contains) && next.plan.entryFor(it) == null }) }
    }

    /** Open, unstudied tasks on the item of `task`: itself and those from its date on, not in the past. */
    private fun openFrom(task: Task): List<Task> = unstudied(tasks.active("{itemId} = ?", task.itemId).filter { !it.done && (it.id == task.id || it.date >= task.date && it.date >= clock.today()) })

    /** Whole-item practice instead of sections for `id` and the open tasks on its item from its date on; routines draw the whole item from now
     *  on. Returns the new plan of `id`, or null when `id` itself was left (already studied). */
    fun studyWhole(id: Int): List<SegmentEntry>? = db.transaction {
        val task = tasks[id]; val item = checkNotNull(library[task?.itemId]) { "Task has no library item" }
        val open = tasks.active("{itemId} = ?", item.id).filter { !it.done && it.plan.sectionIds().isNotEmpty() && (it.id == id || it.date >= task!!.date && it.date >= clock.today()) }
        // Sections of one item drawn on the same day of the same series or routine collapse into one whole-item task.
        val slots = unstudied(open.sortedWith(compareByDescending<Task> { it.id == id }.thenBy { it.date })).groupBy { Triple(it.date, it.seriesId, it.studyRoutineId) }.values
        val whole = slots.map { tempo.withTempoHistory(it[0].copy(plan = syncPlan(emptyList(), emptyList(), item))) }
        tasks.putAll(whole)
        erase(slots.flatMap { it.drop(1) }.map { it.id })
        series.updateAll(whole.mapNotNull { it.seriesId }.distinct()) { if (it.itemId == item.id) it.copy(plan = syncPlan(emptyList(), emptyList(), item)) else it }
        val sections = library.sectionIds(item.id).toSet()
        // ponytail: a group asking for more entries a day than its pool holds still splits the item into sections; lower its count if that happens.
        routines.updateAll(open.mapNotNull { it.studyRoutineId }.distinct()) { routine -> routine.copy(groups = routine.groups.map { group ->
            val pool = group.pool.filter { it.type != PoolType.segment || it.id !in sections }
            if (pool.size == group.pool.size) group else group.copy(pool = if (pool.any { it.type == PoolType.item && it.id == item.id }) pool else pool + StudyPoolEntry(PoolType.item, item.id))
        }) }
        whole.find { it.id == id }?.plan
    }

    /** The subtasks with these keys studied as one from task `id` on, in every open task on its item that plans them all. Routine tasks are left
     *  alone (their pools draw sections one by one). Returns the new plan of `id`, if it changed. */
    fun mergeSubtasks(id: Int, keys: List<String>): List<SegmentEntry>? = db.transaction {
        val task = checkNotNull(tasks[id]?.takeIf { it.itemId != null }) { "Task has no library item" }
        fun List<SegmentEntry>.holds() = keys.all { key -> any { it.key == key } }
        fun List<SegmentEntry>.merged(): List<SegmentEntry> { val parts = keys.map { key -> first { it.key == key } }; return flatMap { if (it === parts[0]) listOf(parts.reduce(::mergeEntries)) else if (it in parts) emptyList() else listOf(it) } }
        val merged = openFrom(task).filter { it.studyRoutineId == null && it.plan.holds() }.map { tempo.withTempoHistory(it.copy(plan = it.plan.merged())) }
        tasks.putAll(merged)
        series.updateAll(merged.mapNotNull { it.seriesId }.distinct()) { if (it.plan.holds()) it.copy(plan = it.plan.merged()) else it }
        merged.find { it.id == id }?.plan
    }

    fun setDone(ids: List<Int>, done: Boolean) = db.transaction { tasks.updateAll(ids) { it.copy(done = done) }; tasks[ids].mapNotNull { it.seriesId }.distinct().forEach(::settle) }
    fun setSkipped(ids: List<Int>, skipped: Boolean) { tasks.updateAll(ids) { it.copy(skipped = skipped) } }
    fun carryOver(ids: List<Int>, toDate: String) = db.transaction { ids.forEach { carryOver(it, toDate) } }
    /** A task of a routine counts as edited by hand from then on, or the next draw would erase it. */
    fun moveTasks(ids: List<Int>, date: String) = db.transaction { ids.forEach { id -> updateTask(id) { it.copy(date = date, customized = if (it.studyRoutineId != null) true else it.customized) } } }

    /** Copies a missed task to another day and marks it skipped on its own. The copy counts as edited by hand for the same reason. */
    fun carryOver(id: Int, toDate: String): Int = db.transaction {
        val current = checkNotNull(tasks[id]) { "Task disappeared" }
        val source = if (current.customized == true) current else tempo.withTempoHistory(current)
        val copy = tasks.add(source.copy(id = 0, date = toDate, done = false, skipped = null, deletedAt = null, customized = if (current.studyRoutineId != null) true else current.customized, createdAt = clock.now()))
        setSkipped(listOf(id), true)
        copy
    }
    /** Completion follows the sections covered by all of the task's sessions, and may finish its series. */
    internal fun syncDone(taskId: Int) { tasks.update(taskId) { it.copy(done = isDone(it, sessions.ofTask(taskId))) }; tasks[taskId]?.seriesId?.let(::settle) }
    /** Puts back a task just removed. */
    fun restore(task: Task) { tasks.put(task) }
    /** Gives a task another plan, as it is: nothing else follows. */
    fun setPlan(id: Int, plan: List<SegmentEntry>, customized: Boolean?) { tasks.update(id) { it.copy(plan = plan, customized = customized) } }
    fun setOrder(id: Int, order: SubtaskOrder) { tasks.update(id) { it.copy(subtaskOrder = order) } }

    // ---------- Asked by the library ----------

    override fun studied(itemId: Int) = sessions.studied(tasks.ids("{itemId} = ?", itemId)).isNotEmpty() ||
        library.sectionIds(itemId).toSet().let { own -> tasks.rows("{itemId} IS NULL AND {plan} LIKE '%segmentId%'").any { t -> t.plan.sectionIds().any { it in own } } }
    /** Open tasks from today on drop the sections, and a plan left empty studies the whole item. */
    override fun sectionsRemoved(item: LibraryItem, segmentIds: Set<Int>) {
        fun List<SegmentEntry>.named() = sectionIds().any { it in segmentIds }
        fun List<SegmentEntry>.without() = mapNotNull { e ->
            // A group loses only the removed sections; what is left is another subtask, with a tempo progression of its own.
            val left = e.members.filter { it !in segmentIds }
            if (left == e.members) e else if (left.isEmpty()) null else e.copy(segmentId = left[0], with = left.drop(1).ifEmpty { null }, progression = null)
        }.ifEmpty { syncPlan(emptyList(), emptyList(), item) }
        tasks.putAll(unstudied(tasks.active("{itemId} = ?", item.id).filter { !it.done && it.date >= clock.today() && it.plan.named() }).map { it.copy(plan = it.plan.without()) })
        series.putAll(series.rows("{itemId} = ?", item.id).filter { it.plan.named() }.map { it.copy(plan = it.plan.without()) })
    }
    override fun forget(itemId: Int, segmentIds: Set<Int>): () -> Unit {
        fun StudyPoolEntry.here() = type == PoolType.item && id == itemId || type == PoolType.segment && id in segmentIds
        val drawing = routines.rows().filter { r -> r.groups.any { g -> g.pool.any { it.here() } } }
        routines.putAll(drawing.map { r -> r.copy(groups = r.groups.map { g -> g.copy(pool = g.pool.filterNot { it.here() }) }) })
        // A day of its series given another material by hand stays, on its own.
        val apart = tasks.rows("{seriesId} IN ? AND {itemId} IS NOT ?", series.ids("{itemId} = ?", itemId), itemId); tasks.putAll(apart.map { it.copy(seriesId = null) })
        val repeated = series.take("{itemId} = ?", itemId); val planned = tasks.take("{itemId} = ?", itemId); val ladders = progressions.take("{context.itemId} = ?", itemId)
        return { repeated(); planned(); tasks.putAll(apart); ladders(); routines.putAll(drawing) }
    }
}
