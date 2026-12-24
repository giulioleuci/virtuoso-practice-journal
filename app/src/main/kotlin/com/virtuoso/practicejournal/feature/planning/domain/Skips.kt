package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planCovered
import com.virtuoso.practicejournal.core.domain.remainingSegmentIds
import com.virtuoso.practicejournal.core.domain.sectionIds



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
)

private enum class Skip { full, partial }
typealias SessionsByTask = Map<Int, List<Session>>

/** Executed → null; otherwise whether it was skipped in whole or only in part (some section was studied but not all). */
private fun skipKind(occ: Task, byTask: SessionsByTask): Skip? {
    val sessions = byTask[occ.id].orEmpty()
    if (occ.done || planCovered(occ.plan, sessions)) return null
    return if (occ.plan.sectionIds().size > remainingSegmentIds(occ.plan, sessions).size) Skip.partial else Skip.full
}
private fun List<Skip>.run() = if (isEmpty()) null else SkipRun(size, count { it == Skip.partial })

/** Walks back from the latest earlier occurrence until one was executed, or one dated before `since`. */
fun skipStreak(earlier: List<Task>, byTask: SessionsByTask, since: String? = null): SkipRun? =
    earlier.asSequence().takeWhile { since == null || it.date >= since }.map { skipKind(it, byTask) }.takeWhile { it != null }.filterNotNull().toList().run()

/** Counts every unexecuted occurrence dated `since` or later, whatever was executed in between. */
fun recentSkips(earlier: List<Task>, byTask: SessionsByTask, since: String): SkipRun? = earlier.filter { it.date >= since }.mapNotNull { skipKind(it, byTask) }.run()

data class SubtaskSkips(val streak: Int = 0, val recent: Int = 0)

/**
 * Per planned section, the occurrences that left it out, whole occurrences skipped included. `streak`: the run right before
 * today, ended by an occurrence that studied the section and counting only occurrences dated `runSince` or later.
 * `recent`: every such skip dated `since` or later. Either null: that count is off.
 */
fun subtaskSkips(earlier: List<Task>, byTask: SessionsByTask, since: String?, runSince: String? = null): Map<Int, SubtaskSkips> {
    val out = sortedMapOf<Int, SubtaskSkips>(); val ended = mutableSetOf<Int>()
    for (occ in earlier) {
        val left = if (skipKind(occ, byTask) == null) emptyList() else remainingSegmentIds(occ.plan, byTask[occ.id].orEmpty())
        for (id in occ.plan.sectionIds()) {
            if (id !in left) { ended += id; continue }
            val row = out[id] ?: SubtaskSkips()
            out[id] = SubtaskSkips(row.streak + if (id !in ended && (runSince == null || occ.date >= runSince)) 1 else 0, row.recent + if (since != null && occ.date >= since) 1 else 0)
        }
    }
    return out
}

fun taskSkipAlert(task: Task, earlier: List<Task>, byTask: SessionsByTask, since: String?, runSince: String, days: Int, levels: List<Int>?): SkipAlert? {
    val streak = skipStreak(earlier, byTask, runSince)
    val recent = since?.let { recentSkips(earlier, byTask, it) }
    val subtasks = subtaskSkips(earlier, byTask, since, runSince).filterValues { it.streak > 0 || it.recent > 0 }
        .mapValues { (_, run) -> SkipAlert(run.streak, 0, if (run.recent > 0) SkipRun(run.recent, 0) else null, days, levels) }
    if (streak == null && recent == null && subtasks.isEmpty()) return null
    val planned = task.plan.sectionIds()
    return SkipAlert(streak?.count ?: 0, streak?.partial ?: 0, recent, days, levels, subtasks, subtasks.isNotEmpty() && subtasks.keys.none { it in planned })
}

/** The notice to show for several sections merged into one subtask: longest run first, then most recent skips. */
fun worstSkip(alerts: List<SkipAlert?>): SkipAlert? = alerts.filterNotNull().maxWithOrNull(compareBy({ it.count }, { it.recent?.count ?: 0 }))

/** 0 = no badge; 1..3 = reached that many thresholds. */
fun skipLevel(count: Int, levels: List<Int>?) = (levels ?: DEFAULT_SKIP_LEVELS).count { count >= it }

/** What the profile says of skipped tasks, else the usual. */
fun skipDefaults(p: Profile?) = SkipChoice(p?.skipLevels ?: DEFAULT_SKIP_LEVELS, p?.skipWindow ?: DEFAULT_SKIP_WINDOW, p?.skipRunDays ?: DEFAULT_SKIP_RUN_DAYS)
