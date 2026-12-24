package com.virtuoso.practicejournal.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private const val MAX_GENERATED = 200
private const val HORIZON_DAYS = 365

/** The concrete days of a recurrence, a year ahead at most. */
fun expandTaskRecurrence(rec: TaskRecurrence): List<String> {
    val days = if (rec.kind == RecurrenceKind.weekdays) rec.days.orEmpty().ifEmpty { return emptyList() } else null
    val step = if (days != null) 1 else maxOf(1, rec.everyXDays ?: 1)
    val last = shiftDay(rec.startDate, HORIZON_DAYS).let { if (rec.endDate != null && rec.endDate < it) rec.endDate else it }
    return generateSequence(rec.startDate) { shiftDay(it, step) }.takeWhile { it <= last }.filter { days == null || weekday(it) in days }.take(minOf(rec.occurrences ?: MAX_GENERATED, MAX_GENERATED)).toList()
}

/** Recurrence and routine occurrences are written only this far ahead; app open tops them up. */
private const val SCHEDULE_WINDOW_DAYS = 14

/** Last day (inclusive) written for a series starting at `startDate`, seen from `today`. */
fun scheduleWindowEnd(startDate: String, today: String): String = shiftDay(maxOf(startDate, today), SCHEDULE_WINDOW_DAYS)

/** Dates of `rec` after `after` inside the window, plus the next one after today so a sparse series always has it. */
fun windowedRecurrenceDates(rec: TaskRecurrence, after: String?, today: String): List<String> {
    val end = scheduleWindowEnd(rec.startDate, today)
    val rest = expandTaskRecurrence(rec).filter { after == null || it > after }
    val kept = rest.filter { it <= end }
    if (kept.any { it > today } || (after != null && after > today)) return kept
    return kept + listOfNotNull(rest.find { it > end })
}

// ---------- Lessons ----------

/** Whether a slot of a teacher starting on `startDate` falls on `date`, its weekday already right. */
private fun LessonScheduleSlot.fallsOn(startDate: String, date: String): Boolean = Math.round(daysBetween(startDate, date) / 7.0).let { weeks ->
    when (frequency) { LessonFrequency.weekly -> true; LessonFrequency.biweekly -> weeks % 2 == 0L; LessonFrequency.monthly -> weeks % 4 == 0L }
}

private fun upcomingForSlot(slot: LessonScheduleSlot, rec: LessonRecurrence, count: Int, from: String): List<String> {
    val first = generateSequence(maxOf(rec.startDate, from)) { shiftDay(it, 1) }.first { weekday(it) == slot.dayOfWeek }
    val step = if (slot.frequency == LessonFrequency.monthly) 28 else 7
    return generateSequence(first) { shiftDay(it, step) }.take(400).takeWhile { rec.endDate == null || it <= rec.endDate }
        .filter { slot.frequency != LessonFrequency.biweekly || slot.fallsOn(rec.startDate, it) }.take(count).toList()
}

/** Next `count` lesson dates across all schedule slots, `from` included. */
fun upcomingLessonDates(rec: LessonRecurrence, count: Int, from: String = today()): List<String> = rec.schedules.flatMap { upcomingForSlot(it, rec, count, from) }.distinct().sorted().take(count)

/** The schedule slot active on a given date, if any. */
fun slotForDate(rec: LessonRecurrence, date: String): LessonScheduleSlot? =
    if (date < rec.startDate || (rec.endDate != null && date > rec.endDate)) null else rec.schedules.find { it.dayOfWeek == weekday(date) && it.fallsOn(rec.startDate, date) }

/** Lessons falling on a date, each with its slot. */
fun lessonsOn(recurrences: List<LessonRecurrence>, date: String): List<Pair<LessonRecurrence, LessonScheduleSlot>> = recurrences.mapNotNull { rec -> slotForDate(rec, date)?.let { rec to it } }

/** The earliest lesson of a subject after the day `after` (or from today on), logged or planned; null when none falls within a year. */
fun nextLessonDate(recurrences: List<LessonRecurrence>, subjectId: Int, after: String? = null, lessons: List<Lesson> = emptyList()): String? {
    val from = after?.let { shiftDay(it, 1) } ?: today()
    val limit = shiftDay(after ?: today(), 365)
    val planned = recurrences.filter { it.subjectId == subjectId && it.active }.flatMap { r -> upcomingLessonDates(r, 8, from).takeWhile { it <= limit } }
    return (lessons.filter { it.subjectId == subjectId && (after == null || it.date > after) }.map { it.date } + planned).minOrNull()
}

data class PlannedLesson(val rec: LessonRecurrence, val date: String) { val slot get() = slotForDate(rec, date) }

/** Coming lessons by day and hour: the next one of each teacher, then the ones after. */
fun lessonAgenda(recurrences: List<LessonRecurrence>, from: String = today()): Pair<List<PlannedLesson>, List<PlannedLesson>> {
    val all = recurrences.flatMap { rec -> upcomingLessonDates(rec, 3, from).map { PlannedLesson(rec, it) } }.sortedWith(compareBy({ it.date }, { it.slot?.startTime.orEmpty() }))
    val next = all.distinctBy { it.rec.id }
    return next to all.filter { l -> next.none { it === l } }
}

// ---------- Choices of the task forms ----------

/** Shared "how often" choices for quick add, bulk add and the full editor. */
enum class RepeatPreset(private val rule: TaskRecurrence? = null) {
    none, daily(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = "")), weekdays(TaskRecurrence(RecurrenceKind.weekdays, listOf(1, 2, 3, 4, 5), startDate = "")),
    mwf(TaskRecurrence(RecurrenceKind.weekdays, listOf(1, 3, 5), startDate = "")), every2(TaskRecurrence(RecurrenceKind.interval, everyXDays = 2, startDate = ""));

    /** Runs until the end of the school year. Jul/Aug start dates fall after June 30: the end stays open (capped by the generator). */
    fun from(startDate: String): TaskRecurrence? = rule?.copy(startDate = startDate, endDate = schoolYearEnd(startDate).takeIf { it >= startDate })
}
enum class When { today, tomorrow, custom;
    fun day(custom: String): String = when (this) { today -> today(); tomorrow -> shiftDay(today(), 1); When.custom -> custom.ifEmpty { today() } }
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

// ---------- Notifications ----------

const val DEFAULT_ALERT_TIME = "09:00"
const val DEFAULT_MISSED_AFTER = 3
const val ALERT_AHEAD_DAYS = 14
const val ALERT_LOOKBACK_DAYS = 60

data class PlannedAlert(val at: LocalDateTime, /** An open recurring task that day, or planned days missed in a row. */ val recurring: Boolean, val count: Int)

private fun missedDays(tasks: List<Task>, practiceDays: Set<String>, today: String): Int? {
    val practiced = practiceDays + tasks.filter { it.done }.map { it.date }
    if (today in practiced) return null
    val planned = tasks.map { it.date }.toSet()
    return (1..ALERT_LOOKBACK_DAYS).map { shiftDay(today, -it) }.takeWhile { it !in practiced }.count { it in planned }
}

/**
 * Recurring: one alert per upcoming day (next 14) that still has an open recurring task, on the chosen weekdays.
 * Missed: one alert at the next alert time when the last `missedAlertAfter` planned days in a row had no practice.
 * Days with no plan and no session are neutral. Callers re-plan on every data change, so a session cancels a pending alert.
 */
fun planAlerts(profile: Profile, tasks: List<Task>, practiceDays: Set<String>, now: LocalDateTime): List<PlannedAlert> {
    val time = runCatching { LocalTime.parse(profile.alertTime ?: DEFAULT_ALERT_TIME) }.getOrNull() ?: return emptyList()
    val live = tasks.filter { it.active }; val today: LocalDate = now.toLocalDate(); val days = profile.recurringAlertDays.orEmpty()
    val open = live.filter { !it.done && it.skipped != true && it.seriesRootId != null }.groupingBy { it.date }.eachCount()
    val recurring = if (profile.recurringAlertEnabled != true) emptyList() else (0L until ALERT_AHEAD_DAYS).mapNotNull { ahead ->
        val date = today.plusDays(ahead); val at = date.atTime(time)
        open[date.toString()]?.takeIf { at > now && (days.isEmpty() || weekday(date.toString()) in days) }?.let { PlannedAlert(at, true, it) }
    }
    val missed = if (profile.missedAlertEnabled == true) missedDays(live, practiceDays, today.toString())?.takeIf { it >= (profile.missedAlertAfter ?: DEFAULT_MISSED_AFTER) } else null
    return recurring + listOfNotNull(missed?.let { PlannedAlert(today.atTime(time).let { at -> if (at > now) at else at.plusDays(1) }, false, it) })
}
