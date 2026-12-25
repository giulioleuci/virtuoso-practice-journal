package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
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

private const val MAX_GENERATED = 200
private const val HORIZON_DAYS = 365

/** The concrete days of a recurrence, a year ahead at most. `isOff`: the days off. */
fun expandTaskRecurrence(rec: TaskRecurrence, isOff: (String) -> Boolean = { false }): List<String> {
    val days = if (rec.kind == RecurrenceKind.weekdays) rec.days.orEmpty().ifEmpty { return emptyList() } else null
    val step = if (days != null) 1 else maxOf(1, rec.everyXDays ?: 1)
    val last = shiftDay(rec.startDate, HORIZON_DAYS).let { if (rec.endDate != null && rec.endDate < it) rec.endDate else it }
    return generateSequence(rec.startDate) { shiftDay(it, step) }.takeWhile { it <= last }.filter { days == null || weekday(it) in days }
        .filterNot { it in rec.excluded.orEmpty() || rec.skipHolidays == true && isOff(it) }.take(minOf(rec.occurrences ?: MAX_GENERATED, MAX_GENERATED)).toList()
}
/** What a series goes on with once edited to `next`: another pattern starts tomorrow, and the times already gone by count among those asked for. */
fun TaskRecurrence.changedTo(next: TaskRecurrence, today: String, isOff: (String) -> Boolean): TaskRecurrence {
    if (startDate > today) return next
    fun TaskRecurrence.times(until: String) = expandTaskRecurrence(this, isOff).count { it <= until }
    val same = kind == next.kind && days?.toSet() == next.days?.toSet() && everyXDays == next.everyXDays; val left = copy(excluded = next.excluded)
    // Days off gone by had their task: leaving them out from now on must not add another at the end.
    if (same) return shiftDay(today, -1).let { until -> next.copy(occurrences = next.occurrences?.let { maxOf(it + left.copy(skipHolidays = next.skipHolidays).times(until) - left.times(until), 0) }) }
    return next.copy(startDate = shiftDay(today, 1), occurrences = next.occurrences?.let { maxOf(it - left.times(today), 0) })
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

/** Shared "how often" choices for quick add, bulk add and the full editor. */
enum class RepeatPreset(private val rule: TaskRecurrence? = null) {
    none, daily(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = "")), weekdays(TaskRecurrence(RecurrenceKind.weekdays, listOf(1, 2, 3, 4, 5), startDate = "")),
    mwf(TaskRecurrence(RecurrenceKind.weekdays, listOf(1, 3, 5), startDate = "")), every2(TaskRecurrence(RecurrenceKind.interval, everyXDays = 2, startDate = ""));

    fun from(startDate: String): TaskRecurrence? = rule?.copy(startDate = startDate, endDate = openEnd(startDate))
}
enum class When { today, tomorrow, custom;
    /** `day`: today. */
    fun day(custom: String, day: String): String = when (this) { today -> day; tomorrow -> shiftDay(day, 1); When.custom -> custom.ifEmpty { day } }
}
/** Every day a "when + repeat" choice creates a task on. */
fun presetDates(date: String, repeat: RepeatPreset): List<String> = repeat.from(date)?.let(::expandTaskRecurrence) ?: listOf(date)

/** Most tasks one bulk add may create. */
const val MAX_BULK_TASKS = 400

/** One task per material, planned on its picked sections (`sectionIds`, in picking order); a "custom" series studies them in that order, else in library order. */
fun bulkTasks(items: List<LibraryItem>, segments: List<Segment>, sectionIds: List<Int>, date: String, recurrence: TaskRecurrence?, order: SubtaskOrder): List<Task> = items.map { item ->
    val picked = segments.filter { it.itemId == item.id && it.id in sectionIds }.let { all -> if (recurrence != null && order == SubtaskOrder.custom) all.sortedBy { sectionIds.indexOf(it.id) } else all }
    Task(date = date, subjectId = item.subjectId, linkType = TaskLinkType.item, itemId = item.id, title = if (picked.size == 1) "${item.title} — ${picked[0].label}" else item.title,
        plan = syncPlan(emptyList(), picked, item), recurrence = recurrence, subtaskOrder = order.takeIf { recurrence != null })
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
