package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.schoolYearEnd
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.weekday

private const val HORIZON_DAYS = 365

/** The pause that is not over yet. */
fun List<Pause>?.pending(today: String): Pause? = this?.find { it.to >= today }
/** With `next` in place of the pause not over yet, which leaves only its days gone by. */
fun List<Pause>?.replaced(next: Pause?, today: String): List<Pause>? = (orEmpty().map { it.copy(to = minOf(it.to, shiftDay(today, -1))) }.filter { it.from <= it.to } + listOfNotNull(next)).ifEmpty { null }
fun List<Pause>?.cover(date: String) = this?.any { date in it } == true

/** The last day a recurrence can reach. */
val TaskRecurrence.last get() = listOfNotNull(shiftDay(startDate, HORIZON_DAYS), endDate, finished).min()

/** The concrete days of a recurrence, a year ahead at most. `isOff`: the days off. */
fun expandTaskRecurrence(rec: TaskRecurrence, isOff: (String) -> Boolean = { false }): List<String> {
    val days = if (rec.kind == RecurrenceKind.weekdays) rec.days.orEmpty().ifEmpty { return emptyList() } else null
    val step = if (days != null) 1 else maxOf(1, rec.everyXDays ?: 1)
    val last = rec.last; val chosen = rec.included.orEmpty().filter { it <= last }
    // The days chosen by hand are all there; the pattern fills what is left of the `occurrences`.
    return (generateSequence(rec.startDate) { shiftDay(it, step) }.takeWhile { it <= last }.filter { days == null || weekday(it) in days }
        .filterNot { it in chosen || rec.pauses.cover(it) || it in rec.excluded.orEmpty() || rec.skipHolidays == true && isOff(it) }
        .take(maxOf((rec.occurrences ?: Int.MAX_VALUE) - chosen.size, 0)).toList() + chosen).sorted()
}
/** What a series goes on with once edited to `next`: another pattern starts tomorrow, and the times already gone by count among those asked for. */
fun TaskRecurrence.changedTo(next: TaskRecurrence, today: String, isOff: (String) -> Boolean): TaskRecurrence {
    // Not begun, or begun again after its end.
    if (startDate > today || next.startDate != startDate) return next
    // The days chosen from today on are still to come: they are counted by what goes on.
    val ahead = next.included?.filter { it >= today }
    fun TaskRecurrence.times(until: String) = expandTaskRecurrence(this, isOff).count { it <= until && it !in ahead.orEmpty() }
    val same = kind == next.kind && days?.toSet() == next.days?.toSet() && everyXDays == next.everyXDays; val left = copy(excluded = next.excluded, included = included?.filter { it <= today })
    // Days off gone by had their task: leaving them out from now on must not add another at the end.
    if (same) return shiftDay(today, -1).let { until -> next.copy(occurrences = next.occurrences?.let { maxOf(it + left.copy(skipHolidays = next.skipHolidays).times(until) - left.times(until), 0) }) }
    return next.copy(startDate = shiftDay(today, 1), included = ahead?.ifEmpty { null }, occurrences = next.occurrences?.let { maxOf(it - left.times(today), 0) })
}

/** Recurrence and routine occurrences are written only this far ahead; app open tops them up. */
private const val SCHEDULE_WINDOW_DAYS = 14

/** Last day (inclusive) written for a series starting at `startDate`, seen from `today`. */
fun scheduleWindowEnd(startDate: String, today: String): String = shiftDay(maxOf(startDate, today), SCHEDULE_WINDOW_DAYS)

/** Dates of `rec` after `after` inside the window, plus the next one after today so a sparse series always has it. */
fun windowedRecurrenceDates(rec: TaskRecurrence, after: String?, today: String, isOff: (String) -> Boolean = { false }): List<String> {
    val end = scheduleWindowEnd(rec.startDate, today)
    val rest = expandTaskRecurrence(rec, isOff).filter { after == null || it > after }
    val kept = rest.filter { it <= end }
    if (kept.any { it > today } || (after != null && after > today)) return kept
    return kept + listOfNotNull(rest.find { it > end })
}

// ---------- Choices of the task forms ----------

/** Runs until the end of the school year. Jul/Aug start dates fall after June 30: the end stays open (capped by the generator). */
internal fun openEnd(startDate: String) = schoolYearEnd(startDate).takeIf { it >= startDate }

/** Most tasks that several materials may make at once: two of them on every day of a year. */
const val MAX_BULK_TASKS = 800

/** One task per material, planned on its picked sections (`sectionIds`, in picking order); a "custom" series studies them in that order, else in library order. */
fun bulkTasks(items: List<LibraryItem>, segments: List<Segment>, sectionIds: List<Int>, date: String, order: SubtaskOrder?): List<Task> = items.map { item ->
    val picked = segments.filter { it.itemId == item.id && it.id in sectionIds }.let { all -> if (order == SubtaskOrder.custom) all.sortedBy { sectionIds.indexOf(it.id) } else all }
    Task(date = date, subjectId = item.subjectId, linkType = TaskLinkType.item, itemId = item.id, title = if (picked.size == 1) "${item.title} — ${picked[0].label}" else item.title,
        plan = syncPlan(emptyList(), picked, item), subtaskOrder = order)
}

/** From when an edit to a routine or a recurring series applies. */
enum class ApplyMode { next, current, only, custom }
data class ApplyScope(val mode: ApplyMode = ApplyMode.next, val from: String? = null, val to: String? = null) {
    /** Days an edit made on `day` reaches: the days after it (default), it and the days after, it alone, or a chosen range. */
    fun range(day: String) = when (mode) { ApplyMode.next -> DateRange(shiftDay(day, 1)); ApplyMode.current -> DateRange(day); ApplyMode.only -> DateRange(day, day); ApplyMode.custom -> DateRange(from ?: day, to) }
    /** What is wrong with a custom range, as an i18n key suffix. */
    val problem get() = if (mode != ApplyMode.custom) null else if (from == null) "missing" else if (to != null && to < from) "inverted" else null
}
/** Inclusive; an open `to` runs to the end of what is scheduled. */
data class DateRange(val from: String, val to: String? = null) { operator fun contains(date: String) = date >= from && (to == null || date <= to) }
