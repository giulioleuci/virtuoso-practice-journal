package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planCovered
import com.virtuoso.practicejournal.core.domain.remainingSegmentIds
import com.virtuoso.practicejournal.core.domain.sectionIds
import kotlin.math.roundToInt

val DEFAULT_SKIP_LEVELS = listOf(1, 3, 5)
/** Days looked back for the soft "sometimes skipped" notice. 0 turns it off. */
const val DEFAULT_SKIP_WINDOW = 7
/** Days a run of skips keeps counting for the notice: older occurrences no longer light it. */
const val DEFAULT_SKIP_RUN_DAYS = 60

/** Unexecuted occurrences and how many of them were only partly skipped. */
data class SkipRun(val count: Int, val partial: Int)

/**
 * Notice for today's task. `count`/`partial`: the run of occurrences, newest first, that went unexecuted right before today's (0 if none).
 * `recent`: every unexecuted occurrence within the last `days` days, even before an executed one.
 */
data class SkipAlert(
    val count: Int, val partial: Int, val recent: SkipRun?, val days: Int, val levels: List<Int>?,
    /** Per section: the same notice for a subtask left out, alone or with its whole occurrence. Never partial. */
    val subtasks: Map<Int, SkipAlert> = emptyMap(),
    /** Every subtask left out of the earlier occurrences is one today's task no longer plans: the notice then says so, quietly. */
    val unplanned: Boolean = false,
    /** How much of the occurrences of the run was left out, on average: 1 when all were skipped whole. */
    val share: Double = 1.0,
) {
    /** 0 = no badge; 1..3 = as many thresholds as the run reached, in proportion to `share`: a part always skipped beside one always studied is never the worst case. `usual`: the thresholds of the profile. */
    fun level(usual: List<Int>?): Int = (levels ?: usual ?: DEFAULT_SKIP_LEVELS).count { count >= it }.let { if (it == 0) 0 else (it * share).roundToInt().coerceAtLeast(1) }
}

typealias SessionsByTask = Map<Int, List<Session>>

/** An earlier occurrence: one task, or those of a day that were merged into one since. */
private class Past(tasks: List<Task>, byTask: SessionsByTask) {
    val date = tasks.first().date
    val planned = tasks.flatMap { it.plan.sectionIds() }.distinct()
    private val open = tasks.filter { !it.done && !planCovered(it.plan, byTask[it.id].orEmpty()) }.associateWith { remainingSegmentIds(it.plan, byTask[it.id].orEmpty()) }
    /** Planned sections not studied. */
    val left = open.values.flatten()
    /** 0 = executed, 1 = skipped whole; a task without sections counts as one part. */
    val share = open.values.sumOf { maxOf(it.size, 1) }.toDouble() / tasks.sumOf { maxOf(it.plan.sectionIds().size, 1) }
    val skipped get() = share > 0
}
private fun List<Past>.run() = if (isEmpty()) null else SkipRun(size, count { it.share < 1 })

private data class SubtaskSkips(val streak: Int = 0, val recent: Int = 0)

/**
 * Per planned section, the occurrences that left it out, whole occurrences skipped included. `streak`: the run right before
 * today, ended by an occurrence that studied the section and counting only occurrences dated `runSince` or later.
 * `recent`: every such skip dated `since` or later; null = off.
 */
private fun subtaskSkips(earlier: List<Past>, since: String?, runSince: String, off: (String) -> Boolean): Map<Int, SubtaskSkips> {
    val out = sortedMapOf<Int, SubtaskSkips>(); val ended = mutableSetOf<Int>()
    for (past in earlier) for (id in past.planned) {
        if (id !in past.left) { ended += id; continue }
        if (off(past.date)) continue
        val row = out[id] ?: SubtaskSkips()
        out[id] = SubtaskSkips(row.streak + if (id !in ended && past.date >= runSince) 1 else 0, row.recent + if (since != null && past.date >= since) 1 else 0)
    }
    return out
}

/** `earlier`: the occurrences before today's, newest first, each with its tasks. On a day that is `off` nothing counts as skipped, while what was studied still ends a run. */
fun taskSkipAlert(task: Task, earlier: List<List<Task>>, byTask: SessionsByTask, since: String?, runSince: String, days: Int, levels: List<Int>?, off: (String) -> Boolean): SkipAlert? {
    val past = earlier.map { Past(it, byTask) }; val counted = past.filterNot { it.skipped && off(it.date) }
    val streak = counted.takeWhile { it.date >= runSince && it.skipped }
    val recent = since?.let { from -> counted.filter { it.date >= from && it.skipped }.run() }
    val subtasks = subtaskSkips(past, since, runSince, off).filterValues { it.streak > 0 || it.recent > 0 }
        .mapValues { (_, run) -> SkipAlert(run.streak, 0, if (run.recent > 0) SkipRun(run.recent, 0) else null, days, levels) }
    if (streak.isEmpty() && recent == null && subtasks.isEmpty()) return null
    val planned = task.plan.sectionIds()
    return SkipAlert(streak.size, streak.count { it.share < 1 }, recent, days, levels, subtasks, subtasks.isNotEmpty() && subtasks.keys.none { it in planned }, if (streak.isEmpty()) 1.0 else streak.map { it.share }.average())
}

/** The notice to show for several sections merged into one subtask: longest run first, then most recent skips. */
fun worstSkip(alerts: List<SkipAlert?>): SkipAlert? = alerts.filterNotNull().maxWithOrNull(compareBy({ it.count }, { it.recent?.count ?: 0 }))

/** What the profile says of skipped tasks, else the usual. */
fun skipDefaults(p: Profile?) = SkipChoice(p?.skipLevels ?: DEFAULT_SKIP_LEVELS, p?.skipWindow ?: DEFAULT_SKIP_WINDOW, p?.skipRunDays ?: DEFAULT_SKIP_RUN_DAYS)
