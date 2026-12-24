package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.addedMethods
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.isNewestOfMaterial
import com.virtuoso.practicejournal.core.domain.latestMarks
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.feature.library.domain.PieceEvidence
import com.virtuoso.practicejournal.feature.library.domain.pieceEvidence
import com.virtuoso.practicejournal.feature.planning.domain.DEFAULT_SKIP_RUN_DAYS
import com.virtuoso.practicejournal.feature.planning.domain.DEFAULT_SKIP_WINDOW
import com.virtuoso.practicejournal.feature.planning.domain.SessionsByTask
import com.virtuoso.practicejournal.feature.planning.domain.SkipAlert
import com.virtuoso.practicejournal.feature.planning.domain.TaskProgress
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.taskProgress
import com.virtuoso.practicejournal.feature.planning.domain.taskSkipAlert
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.progress.domain.ProgressFilter
import com.virtuoso.practicejournal.feature.progress.domain.ProgressWeek
import com.virtuoso.practicejournal.feature.progress.domain.weeklyProgress

/** How far back a method hint looks for the last studied occurrence. */
private const val HINT_DAYS = 90

/** The series or routine a task repeats in, with its title; null for a one-off. */
private val Task.repeats: Pair<TempoOwner, String>? get() = tempoOwner?.let { it to title }

/** Earlier occurrences by series, dated from `from` up to `date`, newest first: one read by date, however old the series are. */
private fun Db.earlierOccurrences(from: String, date: String) = tasks.active("{date} >= ? AND {date} < ?", from, date, order = "{date} DESC, id DESC").filter { it.repeats != null }.groupBy { it.repeats }
private fun Db.openTasksOn(date: String) = tasks.active("{date} = ?", date).filter { !it.done && it.repeats != null }
fun Db.sessionsByTask(tasks: List<Task>): SessionsByTask = if (tasks.isEmpty()) emptyMap() else sessions.rows("{taskId} IN ?", tasks.map { it.id }).groupBy { it.taskId!! }

/** The plan page: every series (dated at its start, however old) and the tasks from `from` on, or all of them. */
fun Db.plannedTasks(seriesOnly: Boolean, from: String?): List<Task> =
    if (seriesOnly) tasks.active("{recurrence.kind} IS NOT NULL") else if (from == null) tasks.active() else tasks.active("{recurrence.kind} IS NOT NULL OR {date} >= ?", from)

/** Missed days between `from` and `to` (excluded): the open tasks left behind, or the ones set aside. */
fun Db.missedTasks(from: String, to: String, skipped: Boolean): List<Task> = tasks.active("{date} >= ? AND {date} < ?", from, to, order = "{date}, id").filter { !it.done && (it.skipped == true) == skipped }

/** Where each task of `date` stands. */
fun Db.dayProgress(date: String): Map<Int, TaskProgress> = tasks.active("{date} = ?", date).associate { task ->
    val logged = if (task.itemId != null) newestSessions(OF_ITEM, task.itemId) else newestSessions(OF_TASK, task.id)
    task.id to taskProgress(task, logged, library[task.itemId]?.takeIf { it.active }, if (task.itemId == null) emptyList() else segments.active("{itemId} = ?", task.itemId))
}

/** Per task of `date`: earlier occurrences of its series (same title) that went unexecuted: the run right before today, and those within the look-back window. */
fun Db.skipAlerts(date: String): Map<Int, SkipAlert> {
    class Row(val task: Task, val since: String?, val runSince: String, val days: Int, val levels: List<Int>?) { val from = minOf(since ?: runSince, runSince) }
    val settings = profile
    val open = openTasksOn(date).map { task ->
        val own: SkipSettings? = if (task.studyRoutineId != null) studyRoutines[task.studyRoutineId] else tasks[task.seriesRootId]
        val days = own?.skipWindow ?: settings?.skipWindow ?: DEFAULT_SKIP_WINDOW
        Row(task, if (days > 0) shiftDay(date, -days) else null, shiftDay(date, -(own?.skipRunDays ?: settings?.skipRunDays ?: DEFAULT_SKIP_RUN_DAYS)), days, own?.skipLevels)
    }.ifEmpty { return emptyMap() }
    // Older occurrences never change the notice (streaks and counts stop at runSince/since).
    val bySeries = earlierOccurrences(open.minOf { it.from }, date)
    val earlier = open.associateWith { row -> bySeries[row.task.repeats].orEmpty().filter { it.date >= row.from } }
    val byTask = sessionsByTask(earlier.values.flatten())
    return earlier.mapNotNull { (row, occurrences) -> taskSkipAlert(row.task, occurrences, byTask, row.since, row.runSince, row.days, row.levels)?.let { row.task.id to it } }.toMap()
}

/** Per open task of `date` in a series or routine: the methods its last studied occurrence added on the fly that its plan still lacks, per subtask. */
fun Db.methodHints(date: String): Map<Int, List<MethodHint>> {
    val open = openTasksOn(date).ifEmpty { return emptyMap() }
    val bySeries = earlierOccurrences(shiftDay(date, -HINT_DAYS), date)
    val byTask = sessionsByTask(open.flatMap { bySeries[it.repeats].orEmpty() }.distinct())
    return open.associate { task ->
        val runs = bySeries[task.repeats].orEmpty().flatMap { t -> byTask[t.id].orEmpty().map { t.plan to it } }.sortedWith(compareByDescending<Pair<List<SegmentEntry>, Session>> { it.second.date }.thenByDescending { it.second.id }).map { it.first to it.second.marks }
        task.id to task.plan.ifEmpty { listOf(SegmentEntry()) }.mapNotNull { e -> addedMethods(e, runs).ifEmpty { null }?.let { MethodHint(e.segmentId, e.with, it) } }
    }.filterValues { it.isNotEmpty() }
}

/** Whether nothing newer was logged on the material of a session. */
fun Db.isLatest(session: Session) = isNewestOfMaterial(session, if (session.itemId != null) sessions.rows("{itemId} = ?", session.itemId) else sessions.rows("{taskId} = ?", session.taskId ?: -1))
fun Db.sessionsBetween(from: String?, to: String?): List<Session> = sessions.rows("{date} >= ? AND {date} <= ?", from.orEmpty(), to ?: "\uffff", order = "{date}, id")
/** The days practiced, oldest first, read from the index alone. */
fun Db.practiceDays(from: String? = null, to: String? = null): List<String> = sessions.texts("date", "{date} >= ? AND {date} <= ?", from.orEmpty(), to ?: "\uffff")

/** `weeks` weeks of progress ending at `end`, from the sessions of those weeks alone. */
fun Db.progressWeeks(filter: ProgressFilter, weeks: Int, end: String): List<ProgressWeek> {
    // weeklyProgress counts whole Monday weeks, the one of `end` included to its Sunday.
    val logged = sessionsBetween(shiftDay(end, -7 * weeks), shiftDay(end, 6))
    return weeklyProgress(logged, tasks[logged.mapNotNull { it.taskId }], filter, weeks, end)
}

/** The last session before a day on the same material, or of the same task without one. */
fun Db.lastSession(taskId: Int?, itemId: Int?, before: String): Session? =
    sessions.rows("{${if (itemId != null) "itemId" else "taskId"}} = ? AND {date} < ?", itemId ?: taskId, before, order = "{date} DESC, id DESC LIMIT 1").firstOrNull()

/** Newest earlier mark per section across every session that touched it: routines draw different sections each day, so the last session of an item rarely holds them all. */
fun Db.lastMarks(taskId: Int?, itemId: Int?, segmentIds: List<Int>, before: String): List<SegmentMark> = latestMarks((
    (if (taskId != null) newestSessions(OF_TASK, taskId, before = before) else emptyList()) + (if (itemId != null) newestSessions(OF_ITEM, itemId, before = before) else emptyList()) +
        if (segmentIds.isNotEmpty()) newestSessions(OF_SECTIONS, segmentIds, before = before) else emptyList()).distinctBy { it.id }).values.toList()

/** Every saved session that studied one of `segmentIds` (alone or in a group), or the whole `itemId`. */
fun Db.sessionsStudying(itemId: Int?, segmentIds: List<Int>): List<Session> =
    if (segmentIds.isNotEmpty()) sessions.holding("tempoSegmentIds", segmentIds) else if (itemId != null) sessions.rows("{itemId} = ?", itemId) else emptyList()

fun Db.recordingsOf(itemId: Int): List<Recording> = recordings.rows("{sessionId} IN (SELECT id FROM sessions WHERE {itemId} = ?)", itemId)

// ---------- Library ----------

fun Db.sectionsOf(itemId: Int): List<Segment> = segments.active("{itemId} = ?", itemId, order = "{position}, id")
/** Every session on a material, newest first. */
fun Db.sessionsOf(itemId: Int): List<Session> = sessions.rows("{itemId} = ?", itemId, order = "{date} DESC, {createdAt} DESC")
fun Db.evidenceOf(item: LibraryItem): PieceEvidence = pieceEvidence(item.targetBpm, sectionsOf(item.id), sessionsOf(item.id))
/** Best tempo of each of the last 8 weeks by material, in quarters; a week without one repeats the week before, 0 before the first. */
fun Db.weeklyBest(): Map<Int, List<Double>> = today().let { today ->
    sessionsBetween(shiftDay(today, -55), today).filter { it.itemId != null }.groupBy { it.itemId!! }.mapValues { (_, all) ->
        val best = all.groupBy { 7 - daysBetween(it.date, today) / 7 }.mapValues { (_, week) -> week.mapNotNull { topMark(it.marks)?.tempo?.inUnits(NoteVal.quarter) }.maxOrNull() }
        (0..7).runningFold(0.0) { last, week -> best[week] ?: last }.drop(1)
    }.filterValues { it.last() > 0 }
}
