package com.virtuoso.practicejournal.feature.lessons.domain

import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonFrequency
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.domain.weekday
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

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
