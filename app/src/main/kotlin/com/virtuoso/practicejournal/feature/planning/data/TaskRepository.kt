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
import com.virtuoso.practicejournal.core.domain.Refused
import com.virtuoso.practicejournal.core.domain.SectionRepetitions
import com.virtuoso.practicejournal.core.domain.SegmentEntry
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
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.Occurrence
import com.virtuoso.practicejournal.feature.planning.domain.SeriesEdit
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand
import com.virtuoso.practicejournal.feature.planning.domain.TaskSkips
import com.virtuoso.practicejournal.feature.planning.domain.cover
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.lastStudied
import com.virtuoso.practicejournal.feature.planning.domain.occurrence
import com.virtuoso.practicejournal.feature.planning.domain.parts
import com.virtuoso.practicejournal.feature.planning.domain.pending
import com.virtuoso.practicejournal.feature.planning.domain.replaced
import com.virtuoso.practicejournal.feature.planning.domain.skipDay
import com.virtuoso.practicejournal.feature.planning.domain.skipDefaults
import com.virtuoso.practicejournal.feature.planning.domain.taskProgress
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.domain.wholeParts
import com.virtuoso.practicejournal.feature.planning.domain.windowedRecurrenceDates
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put

/** How far back a method hint looks for the last studied occurrence. */
private const val HINT_DAYS = 90

/** A copy for another day of the series starting at `root`: the series' own traits stay on the root. */
private fun Task.occurrence(date: String, root: Int?, now: Long) = copy(
    id = 0, date = date, done = false, skipped = null, recurrence = null, recurrenceTaskId = root, seriesRepetitions = null, materializedUntil = null, tempoRule = null, tempoRuleRevision = null,
    skipLevels = null, skipWindow = null, skipRunDays = null, deletedAt = null, createdAt = now,
)
private fun List<SegmentEntry>.repeating(config: List<SectionRepetitions>) = map { e -> config.entryFor(e)?.let { e.copy(repetitions = it.repetitions, methods = it.methods) } ?: e }

/** What is planned: single tasks and the recurring series, which are written a stretch ahead. */
class TaskRepository(
    private val db: Db, private val tasks: Table<Task>, private val routines: Table<StudyRoutine>, private val progressions: Table<TempoProgression>,
    private val library: LibraryRepository, private val sessions: SessionRepository, private val profiles: ProfileRepository, private val tempo: TempoRepository, private val clock: Clock,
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
    /** The tasks that hold a series, called as it is now: also one deleted, as long as others of its series are there or a pause of it is not over. */
    fun series(): List<Task> = tasks.rows("{recurrence.kind} IS NOT NULL").let { roots ->
        val alive = tasks.active("{recurrenceTaskId} IN ?", roots.filter { !it.active }.map { it.id }).map { it.recurrenceTaskId }.toSet()
        roots.filter { it.active || it.id in alive || it.recurrence!!.pauses.pending(clock.today()) != null }.map { it.copy(title = latest(it.id)?.title ?: it.title) }
    }
    /** What a series goes on with: its last task as planned, not edited by hand. */
    fun latest(rootId: Int): Task? = tasks.active("(id = ? OR {recurrenceTaskId} = ?) AND {customized} IS NOT 1", rootId, rootId, order = "{date} DESC, id DESC LIMIT 1").firstOrNull()
    /** Whether a series has no day after today left, even without its pause. */
    fun isOver(root: Task): Boolean = clock.today().let { today -> val rule = root.recurrence!!
        expandTaskRecurrence(rule.copy(pauses = rule.pauses.replaced(null, today)), profiles::isOff).none { it > today } || !root.active && rule.pauses.pending(today) == null && series(root.id).none { it.active && it.date >= today }
    }
    /** The days up to today in a pause of a series or routine, for which nothing was planned: practicing was not expected. */
    fun restDays(): Set<String> {
        val paused = (routines.rows().map { it.pauses } + tasks.rows("{recurrence.kind} IS NOT NULL").map { it.recurrence!!.pauses }).flatMap { it.orEmpty() }.distinct()
            .flatMap { p -> generateSequence(p.from) { shiftDay(it, 1) }.takeWhile { it <= minOf(p.to, clock.today()) } }.toSet()
        return if (paused.isEmpty()) paused else paused - tasks.texts("date", "{date} IN ? AND {deletedAt} IS NULL", paused.toList()).toSet()
    }
    /** The later tasks of a series that ending it today would leave: those moved, edited or studied. */
    fun keptAfterEnd(rootId: Int): Int {
        val today = clock.today(); val days = expandTaskRecurrence(tasks[rootId]!!.recurrence!!, profiles::isOff).toSet()
        val later = series(rootId).filter { it.active && !it.done && it.date > today }
        return later.size - unstudied(later.filter { it.customized != true && it.date in days }).size
    }

    /** Missed days between `from` and `to` (excluded): the open tasks left behind, or the ones set aside. */
    fun missedTasks(from: String, to: String, skipped: Boolean): List<Task> = tasks.active("{date} >= ? AND {date} < ?", from, to, order = "{date}, id").filter { !it.done && (it.skipped == true) == skipped }

    /** Where each task of `date` stands. */
    fun dayProgress(date: String): Map<Int, Standing> = on(date).associate { task ->
        task.id to taskProgress(task, sessions.newestFor(task), library[task.itemId]?.takeIf { it.active }, library.sectionsOf(task.itemId))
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
            val own: SkipSettings? = if (task.studyRoutineId != null) routines[task.studyRoutineId] else this.tasks[task.seriesRootId]
            val days = own?.skipWindow ?: usual.skipWindow!!
            Row(task, if (days > 0) shiftDay(date, -days) else null, shiftDay(date, -(own?.skipRunDays ?: usual.skipRunDays!!)), days, own?.skipLevels ?: usual.skipLevels!!)
        }.ifEmpty { return emptyMap() }
        // Older days never change a notice.
        val from = open.minOf { it.from }; val sectionsOf = sectionsOf(); val repeats = repeats(sectionsOf); val bySeries = earlierOccurrences(from, date, repeats)
        val byTask = sessions.byTask(open.flatMap { bySeries[repeats(it.task)].orEmpty() }.distinct()); val studied = lastStudied(sessions.between(from, date), sectionsOf)
        return open.associate { row ->
            val past = bySeries[repeats(row.task)].orEmpty().filter { it.date >= row.from }.groupBy { it.date }.values.map { skipDay(it, byTask, sectionsOf) }
            row.task.id to TaskSkips(row.task.parts(sectionsOf), past, studied, row.since, row.runSince, row.days, row.levels, profiles::isOff)
        }
    }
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

    /** Deletes tasks; the ones history, a series or a tempo progression still points at only softly. Returns how many of these. */
    fun removeTasks(ids: List<Int>): Int = db.transaction {
        if (ids.isEmpty()) return@transaction 0
        val withSessions = sessions.studied(ids)
        val protectedRoots = tasks.rows("{recurrenceTaskId} IN ?", ids).filter { it.id !in ids || it.id in withSessions }.map { it.recurrenceTaskId }.toSet()
        val owners = progressions.rows("{owner.id} IN ? AND {owner.kind} = ?", ids, OwnerKind.recurrence).map { it.owner.id }.toSet()
        val (soft, hard) = ids.partition { it in withSessions || it in protectedRoots || it in owners }
        val at = clock.now()
        tasks.updateAll(soft) { it.copy(deletedAt = at) }
        tasks.deleteAll(hard)
        soft.size
    }
    fun removeSeries(rootId: Int): Int = db.transaction {
        tasks.update(rootId) { it.copy(recurrence = it.recurrence?.run { copy(pauses = pauses.replaced(null, clock.today())) }) }
        removeTasks(listOf(rootId) + tasks.ids("{recurrenceTaskId} = ?", rootId))
    }

    /** Every task of a series, the one it started from included. */
    private fun series(root: Int) = tasks.rows("id = ? OR {recurrenceTaskId} = ?", root, root)

    fun createTasks(inputs: List<Task>) = db.transaction { inputs.forEach(::createTask) }
    /** Saves a new task, or the first stretch of a series when it has a `recurrence`; returns the id of the first. */
    fun createTask(input: Task): Int = db.transaction {
        val task = input.copy(id = 0, done = false, createdAt = clock.now())
        val rule = task.recurrence
        requireValid(problems { plan(task.plan); tempoRule(task.tempoRule) })
        require(task.tempoRule == null || rule != null) { "Tempo rule requires recurrence" }
        if (rule == null) return@transaction tasks.add(if (task.tempoOwner == null || task.customized == true) task else tempo.withTempoHistory(task))
        val dates = windowedRecurrenceDates(rule, null, clock.today(), profiles::isOff)
        require(dates.isNotEmpty()) { "Recurrence produced no dates" }
        val root = tasks.add(task.copy(date = dates[0], materializedUntil = dates.last(), tempoRuleRevision = task.tempoRule?.let { 1 }))
        tasks.addAll(dates.drop(1).map { task.occurrence(it, root, task.createdAt) })
        root
    }
    /** Writes the next stretch of one recurring series; idempotent per `materializedUntil`. `written`, for a series just edited: days that had their task already, wherever it is now. */
    private fun extendSeries(rootId: Int, today: String, written: Set<String>? = null) = db.transaction {
        val root = tasks[rootId] ?: return@transaction
        val live = series(rootId).filter { it.active }.sortedBy { it.date }
        if (written == null && !root.active && live.none { it.date >= today }) return@transaction
        val dates = windowedRecurrenceDates(root.recurrence ?: return@transaction, root.materializedUntil ?: live.lastOrNull()?.date, today, profiles::isOff).ifEmpty { return@transaction }
        val source = live.lastOrNull { it.customized != true } ?: live.lastOrNull() ?: root
        val template = source.occurrence(root.date, rootId, clock.now()).copy(customized = null, subtaskOrder = root.subtaskOrder).let { t ->
            if (root.seriesRepetitions != null && t.subjectId == root.subjectId && t.itemId == root.itemId && t.collectionId == root.collectionId) t.copy(plan = t.plan.repeating(root.seriesRepetitions)) else t
        }.let(tempo::withTempoHistory)
        val have = live.map { it.date }.toSet() + written.orEmpty() // a touched row left past the window must not be doubled
        tasks.addAll(dates.filter { it !in have }.map { template.copy(date = it) })
        tasks.update(rootId) { it.copy(materializedUntil = dates.last()) }
    }
    /** Gives a series another recurrence from tomorrow on; today changes only when it was itself left out or put back, or the series begins again. The open, untouched tasks of the days it loses go, and those moved or deleted by hand stay so, and the ones in `keep` too. */
    private fun reschedule(rootId: Int, rule: TaskRecurrence, keep: Set<Int> = emptySet()) {
        val root = tasks[rootId]; val old = root?.recurrence ?: return; val today = clock.today()
        val before = expandTaskRecurrence(old, profiles::isOff).toSet(); val after = expandTaskRecurrence(rule, profiles::isOff).toSet()
        val from = if ((today in old.excluded.orEmpty()) != (today in rule.excluded.orEmpty()) || old.pauses.cover(today) != rule.pauses.cover(today) || today !in before && today in after) today else shiftDay(today, 1)
        tasks.update(rootId) { it.copy(recurrence = rule, materializedUntil = shiftDay(from, -1)) }
        extendSeries(rootId, today, before.filter { it <= root.materializedUntil.orEmpty() }.toSet())
        val (gone, left) = untouched(rootId, from, keep).partition { it.date in before && it.date !in after }
        // The task that holds the series takes the place of the next one instead of going.
        val heir = left.firstOrNull()?.takeIf { gone.any { it.id == rootId } }
        // With no next one it goes softly, or the series would go with it.
        if (heir != null || gone.any { it.id == rootId }) tasks.update(rootId) { if (heir != null) it.copy(date = heir.date) else it.copy(deletedAt = clock.now()) }
        removeTasks(gone.map { it.id }.filter { it != rootId } + listOfNotNull(heir?.id))
    }
    /** The open tasks of a series from a day on that nobody studied, edited or began. */
    private fun untouched(rootId: Int, from: String, keep: Set<Int>) = unstudied(series(rootId).filter { it.active && !it.done && it.customized != true && it.date >= from && it.id !in keep }).sortedBy { it.date }
    /** Suspends a series, in place of the pause it had; null: it goes on from today. */
    internal fun pause(rootId: Int, pause: Pause?, keep: Set<Int>) { tasks[rootId]?.recurrence?.let { reschedule(rootId, it.copy(pauses = it.pauses.replaced(pause, clock.today())), keep) } }
    /** How many tasks of a series a pause from today on would remove, and how many it would leave. */
    internal fun pausing(rootId: Int, pause: Pause, keep: Set<Int>): Pair<Int, Int> {
        val days = expandTaskRecurrence(tasks[rootId]!!.recurrence!!, profiles::isOff).toSet(); val gone = untouched(rootId, pause.from, keep).count { it.date in pause && it.date in days }
        return gone to series(rootId).count { it.active && it.date in pause } - gone
    }
    /** Today is the last day of a series. */
    fun endSeries(rootId: Int) = db.transaction { tasks[rootId]?.recurrence?.let { reschedule(rootId, it.copy(endDate = clock.today(), occurrences = null)) } }
    /** Tops every live recurring series up to the rolling window. */
    internal fun extendAllSeries(today: String) = tasks.ids("{recurrence.kind} IS NOT NULL").forEach { extendSeries(it, today) }

    /** Edits task `id`, and with `repeatInSeries` the sections of the later days of its series and their repetitions. */
    fun updateTask(id: Int, repeatInSeries: Boolean = false, edit: (Task) -> Task) = db.transaction {
        val current = tasks[id] ?: return@transaction
        val next = edit(current)
        requireValid(problems { plan(next.plan) })
        tasks.update(id) { next }
        if (repeatInSeries) current.seriesRootId?.let { repeatPlan(current, next, it) }
        // Sections added to an already logged plan need their own coverage.
        if (next.plan != current.plan) sessions.ofTask(id).let { logged -> if (logged.isNotEmpty()) tasks.update(id) { it.copy(done = planCovered(next.plan, logged)) } }
    }
    /**
     * Edits a series: `traits` for all of it, and what `to` changes of `from` (title, notes, importance, sections) on its open, unstudied, untouched days in `range`.
     * Days gone by stay as they are. A section left as it was keeps the targets of each day.
     */
    fun updateSeries(rootId: Int, traits: SeriesEdit, range: DateRange, from: Task, to: Task) = db.transaction {
        val today = clock.today()
        requireValid(problems { plan(to.plan) })
        // First, so that a series that begins again has the days to edit.
        traits.recurrence?.let { reschedule(rootId, it) }
        traits.tempo?.let { tempo.configureTempo(TempoOwner(OwnerKind.recurrence, rootId), it.rule) }
        traits.skip?.let { s -> tasks.update(rootId) { it.copy(skipLevels = s.skipLevels, skipWindow = s.skipWindow, skipRunDays = s.skipRunDays) } }
        traits.order?.let { order ->
            val rank = to.plan.sectionIds().withIndex().associate { (index, section) -> section to index }
            tasks.update(rootId) { it.copy(subtaskOrder = order) }
            tasks.putAll(series(rootId).filter { it.date >= today }.map { t -> t.copy(subtaskOrder = order, plan = if (order == SubtaskOrder.custom) t.plan.sortedBy { rank[it.segmentId] ?: rank.size } else t.plan) })
        }
        val title = to.title != from.title; val notes = to.executionNotes != from.executionNotes; val importance = to.importance != from.importance; val sections = to.plan.toSet() != from.plan.toSet()
        if (!title && !notes && !importance && !sections) return@transaction
        val reached = untouched(rootId, today, emptySet()).filter { it.date in range }.ifEmpty { throw Refused("scope.empty") }
        if (sections && range.to == null) keepRepetitions(rootId, to.plan)
        tasks.putAll(reached.map { t -> t.copy(
            title = if (title) to.title else t.title, executionNotes = if (notes) to.executionNotes else t.executionNotes, importance = if (importance) to.importance else t.importance,
            plan = if (sections) to.plan.map { e -> t.plan.entryFor(e).takeIf { e == from.plan.entryFor(e) } ?: e } else t.plan,
        ) })
    }

    /** Later days still to be written follow the series. */
    private fun keepRepetitions(root: Int, plan: List<SegmentEntry>) = plan.map { SectionRepetitions(it.segmentId, it.repetitions, it.methods) }.also { config ->
        tasks.update(root) { owner -> owner.copy(seriesRepetitions = owner.seriesRepetitions.orEmpty().filter { config.entryFor(it) == null } + config) }
    }
    /** The edited sections of one occurrence become the series' sections: kept ones keep each occurrence's own targets, new ones take the edit. */
    private fun repeatPlan(current: Task, next: Task, root: Int) {
        fun Task.sameTarget() = subjectId == current.subjectId && itemId == current.itemId && collectionId == current.collectionId
        check(tasks[root]?.sameTarget() == true && next.sameTarget()) { "Series target changed" }
        val config = keepRepetitions(root, next.plan)
        val future = tasks.active("{recurrenceTaskId} = ?", root).filter { it.id != current.id && it.date >= clock.today() && it.date > current.date && !it.done && it.customized != true && it.sameTarget() }
        tasks.putAll(unstudied(future).map { t -> t.copy(plan = next.plan.map { t.plan.entryFor(it) ?: it }.repeating(config)) })
    }

    /** Open, unstudied tasks on the item of `task`: itself and those from its date on, not in the past. */
    private fun openFrom(task: Task): List<Task> = unstudied(tasks.active("{itemId} = ?", task.itemId).filter { !it.done && (it.id == task.id || it.date >= task.date && it.date >= clock.today()) })

    /** Whole-item practice instead of sections for `id` and the open tasks on its item from its date on; routines draw the whole item from now
     *  on. Returns the new plan of `id`, or null when `id` itself was left (already studied). */
    fun studyWhole(id: Int): List<SegmentEntry>? = db.transaction {
        val task = tasks[id]; val item = checkNotNull(library[task?.itemId]) { "Task has no library item" }
        val open = tasks.active("{itemId} = ?", item.id).filter { !it.done && it.plan.sectionIds().isNotEmpty() && (it.id == id || it.date >= task!!.date && it.date >= clock.today()) }
        // Sections of one item drawn on the same day of the same series or routine collapse into one whole-item task.
        val slots = unstudied(open.sortedWith(compareByDescending<Task> { it.id == id }.thenBy { it.date })).groupBy { Triple(it.date, it.seriesRootId, it.studyRoutineId) }.values
        val whole = slots.map { tempo.withTempoHistory(it[0].copy(plan = syncPlan(emptyList(), emptyList(), item))) }
        tasks.putAll(whole)
        removeTasks(slots.flatMap { it.drop(1) }.map { it.id })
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
        val merged = openFrom(task).filter { t -> t.studyRoutineId == null && keys.all { key -> t.plan.any { it.key == key } } }.map { t ->
            val parts = keys.map { key -> t.plan.first { it.key == key } }
            tempo.withTempoHistory(t.copy(plan = t.plan.flatMap { if (it === parts[0]) listOf(parts.reduce(::mergeEntries)) else if (it in parts) emptyList() else listOf(it) }))
        }
        tasks.putAll(merged)
        merged.find { it.id == id }?.plan
    }

    fun setDone(ids: List<Int>, done: Boolean) { tasks.updateAll(ids) { it.copy(done = done) } }
    fun setSkipped(ids: List<Int>, skipped: Boolean) { tasks.updateAll(ids) { it.copy(skipped = skipped) } }
    fun carryOver(ids: List<Int>, toDate: String) = db.transaction { ids.forEach { carryOver(it, toDate) } }
    /** A task of a routine counts as edited by hand from then on, or the next draw would erase it. */
    fun moveTasks(ids: List<Int>, date: String) = db.transaction { ids.forEach { id -> updateTask(id) { it.copy(date = date, customized = if (it.studyRoutineId != null) true else it.customized) } } }

    /** Copies a missed task to another day and marks it skipped on its own. */
    fun carryOver(id: Int, toDate: String): Int = db.transaction {
        val current = checkNotNull(tasks[id]) { "Task disappeared" }
        val source = if (current.customized == true) current else tempo.withTempoHistory(current)
        val copy = tasks.add(source.occurrence(toDate, source.seriesRootId, clock.now()).copy(skipLevels = source.skipLevels, skipWindow = source.skipWindow, skipRunDays = source.skipRunDays, materializedUntil = source.materializedUntil))
        setSkipped(listOf(id), true)
        copy
    }
    /** Completion follows the sections covered by all of the task's sessions. */
    internal fun syncDone(taskId: Int) { tasks.update(taskId) { it.copy(done = planCovered(it.plan, sessions.ofTask(taskId))) } }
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
        val open = tasks.active("{itemId} = ?", item.id).filter { t -> !t.done && t.date >= clock.today() && t.plan.sectionIds().any { it in segmentIds } }
        tasks.putAll(unstudied(open).map { t -> t.copy(plan = t.plan.mapNotNull { e ->
            // A group loses only the removed sections; what is left is another subtask, with a tempo progression of its own.
            val left = e.members.filter { it !in segmentIds }
            if (left == e.members) e else if (left.isEmpty()) null else e.copy(segmentId = left[0], with = left.drop(1).ifEmpty { null }, progression = null)
        }.ifEmpty { syncPlan(emptyList(), emptyList(), item) }) })
    }
    override fun forget(itemId: Int, segmentIds: Set<Int>): () -> Unit {
        fun StudyPoolEntry.here() = type == PoolType.item && id == itemId || type == PoolType.segment && id in segmentIds
        val drawing = routines.rows().filter { r -> r.groups.any { g -> g.pool.any { it.here() } } }
        routines.putAll(drawing.map { r -> r.copy(groups = r.groups.map { g -> g.copy(pool = g.pool.filterNot { it.here() }) }) })
        val planned = tasks.take("{itemId} = ?", itemId); val ladders = progressions.take("{context.itemId} = ?", itemId)
        return { planned(); ladders(); routines.putAll(drawing) }
    }
}
