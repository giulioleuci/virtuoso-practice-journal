package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds

val DEFAULT_SKIP_LEVELS = listOf(1, 3, 5)
/** Days looked back for the notices of what was resumed or is not planned today. 0 turns it off. */
const val DEFAULT_SKIP_WINDOW = 7
/** Days a run of skips keeps counting for the notice: older occurrences no longer light it. */
const val DEFAULT_SKIP_RUN_DAYS = 60

/** Where a skip stands. */
enum class SkipStand {
    /** The last time was not completed. */ open,
    /** The last time was completed, but something skipped before is still owed: planned today… */ due,
    /** …or not. */ elsewhere,
    /** All made up for, after one run of skips… */ resumed,
    /** …or after several, with days completed between them. */ scattered,
}
/** What the skips were: all of whole days, all of parts of them, or both. */
enum class SkipShape { whole, partial, mixed }

/** The one notice of a task, or of a part of it. `count`: the skips it is about, `whole` of them of everything planned; `level`: thresholds reached by the skips in a row, 1 to 3; `also`: something else left out is not planned today. */
data class SkipNotice(val stand: SkipStand, val count: Int, val whole: Int, val level: Int, val days: Int, val also: Boolean = false) {
    val shape get() = if (whole == count) SkipShape.whole else if (whole == 0) SkipShape.partial else SkipShape.mixed
}

/** Days skipped: of everything planned, or of a part of it, which counts half. */
data class SkipCount(val whole: Int = 0, val partial: Int = 0) { val halves get() = 2 * whole + partial }

/** The parts of a piece: its sections, or the piece itself, as `-id`, when it has none. */
private fun partsOf(itemId: Int, sectionsOf: (Int) -> List<Int>) = sectionsOf(itemId).ifEmpty { listOf(-itemId) }
/** What an entry without a section stands for. In the task of a group only a piece without sections has one. */
fun Task.wholeParts(sectionsOf: (Int) -> List<Int>): Set<Int> =
    (itemId ?: drawn.orEmpty().filter { it.startsWith("item:") }.map { it.substringAfter(":").toInt() }.find { sectionsOf(it).isEmpty() })?.let { partsOf(it, sectionsOf) }.orEmpty().ifEmpty { listOf(0) }.toSet()
fun Task.parts(sectionsOf: (Int) -> List<Int>): Set<Int> = plan.sectionIds().toSet() + if (plan.isEmpty() || plan.any { it.segmentId == null }) wholeParts(sectionsOf) else emptySet()

/** One earlier day of a task: the parts planned and those left out. */
data class SkipDay(val date: String, val planned: Set<Int>, val left: Set<Int>) {
    val skipped get() = left.isNotEmpty()
    val whole get() = left.size == planned.size
}
/** The tasks of one day that are the same today: a copy moved there, or those of groups merged since. */
fun skipDay(tasks: List<Task>, byTask: Map<Int, List<Session>>, sectionsOf: (Int) -> List<Int>): SkipDay {
    val planned = tasks.flatMap { it.parts(sectionsOf) }.toSet()
    val studied = tasks.flatMap { task ->
        val marks = byTask[task.id].orEmpty().flatMap { it.marks }
        if (task.done) task.parts(sectionsOf) else marks.sectionIds() + if (marks.any { it.segmentId == null } || marks.isNotEmpty() && task.plan.sectionIds().isEmpty()) task.wholeParts(sectionsOf) else emptySet()
    }.toSet()
    return SkipDay(tasks[0].date, planned, planned - studied)
}
/** The last day each part was studied, in whatever session. */
fun lastStudied(sessions: List<Session>, sectionsOf: (Int) -> List<Int>): Map<Int, String> =
    sessions.flatMap { s -> (s.marks.sectionIds() + s.marks.filter { it.segmentId == null }.mapNotNull { it.itemId ?: s.itemId }.distinct().flatMap { partsOf(it, sectionsOf) }).map { it to s.date } }.groupBy({ it.first }, { it.second }).mapValues { it.value.max() }

/** The skips of a task of today. `past`: its earlier days, newest first; `since`: how far back what is not a run still open is told, null = never; `runSince`: how far back a run counts; `off`: days on which nothing is skipped. */
class TaskSkips(
    private val today: Set<Int>, private val past: List<SkipDay>, private val studied: Map<Int, String>, private val since: String?, private val runSince: String, private val days: Int, private val levels: List<Int>, private val off: (String) -> Boolean,
) {
    val notice = noticeOf(today, past)
    /** How often it was skipped lately, made up for or not. */
    val often get() = past.filter { it.skipped && it.date >= runSince && !off(it.date) }.let { days -> SkipCount(days.count { it.whole }, days.count { !it.whole }) }

    /** The same for some of its parts alone. Studied anywhere, they are made up for. */
    fun of(parts: Set<Int>): SkipNotice? {
        val own = past.mapNotNull { day -> (day.planned intersect parts).ifEmpty { null }?.let { SkipDay(day.date, it, day.left intersect parts) } }
        val made = parts.map { studied[it] ?: return noticeOf(parts, own) }.min()
        return noticeOf(parts, (listOf(SkipDay(made, parts, emptySet())) + own).sortedByDescending { it.date })
    }

    private fun noticeOf(parts: Set<Int>, days: List<SkipDay>): SkipNotice? {
        val counted = days.filterNot { it.skipped && off(it.date) }; val open = counted.takeWhile { it.skipped && it.date >= runSince }
        open.firstOrNull()?.let { last -> if (last.whole || last.left.any { it in parts }) return told(SkipStand.open, open, open.size, !last.whole && !parts.containsAll(last.left)) }
        if (since == null) return null
        val owed = days.flatMap { it.left }.distinct().associateWith { owed(it, days, since) }.filterValues { it > 0 }
        if (owed.isNotEmpty()) return owed.filterKeys { it in parts }.let { due -> told(if (due.isEmpty()) SkipStand.elsewhere else SkipStand.due, due.ifEmpty { owed }.values.max()) }
        val runs = counted.fold(mutableListOf(mutableListOf<SkipDay>())) { all, day -> if (day.skipped) all.last().add(day) else all.add(mutableListOf()); all }.filter { run -> run.isNotEmpty() && run[0].date >= since }
        return if (runs.isEmpty()) null else if (runs.size == 1) told(SkipStand.resumed, runs[0], runs[0].size) else told(SkipStand.scattered, runs.flatten().filter { it.date >= since }, runs.maxOf { it.size })
    }
    /** How many times in a row a part was left out, when it still is: 0 once studied, or too long ago to be told. */
    private fun owed(part: Int, days: List<SkipDay>, since: String): Int =
        days.filter { part in it.planned && !(part in it.left && off(it.date)) }.takeWhile { part in it.left }.let { run -> if (run.isEmpty() || run[0].date < since || studied[part].orEmpty() >= run[0].date) 0 else run.size }

    private fun told(stand: SkipStand, run: Int) = levelOf(run)?.let { SkipNotice(stand, run, 0, it, days) }
    private fun told(stand: SkipStand, skips: List<SkipDay>, run: Int, also: Boolean = false) = levelOf(run)?.let { SkipNotice(stand, skips.size, skips.count { d -> d.whole }, it, days, also) }
    /** Null below the first threshold: nothing is told. */
    private fun levelOf(run: Int) = levels.count { run >= it }.takeIf { it > 0 }
}

/** What the profile says of skipped tasks, else the usual. */
fun skipDefaults(p: Profile?) = SkipChoice(p?.skipLevels ?: DEFAULT_SKIP_LEVELS, p?.skipWindow ?: DEFAULT_SKIP_WINDOW, p?.skipRunDays ?: DEFAULT_SKIP_RUN_DAYS)
