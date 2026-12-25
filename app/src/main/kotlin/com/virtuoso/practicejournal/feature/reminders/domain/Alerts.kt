package com.virtuoso.practicejournal.feature.reminders.domain

import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekday
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// ---------- Notifications ----------

const val DEFAULT_ALERT_TIME = "09:00"
const val DEFAULT_MISSED_AFTER = 3
const val ALERT_AHEAD_DAYS = 14
const val ALERT_LOOKBACK_DAYS = 60

data class PlannedAlert(val at: LocalDateTime, /** An open recurring task that day, or planned days missed in a row. */ val recurring: Boolean, val count: Int)

private fun missedDays(tasks: List<Task>, practiceDays: Set<String>, today: String, off: (String) -> Boolean): Int? {
    val practiced = practiceDays + tasks.filter { it.done }.map { it.date }
    if (today in practiced) return null
    val planned = tasks.map { it.date }.toSet()
    return (1..ALERT_LOOKBACK_DAYS).map { shiftDay(today, -it) }.takeWhile { it !in practiced }.count { it in planned && !off(it) }
}

/**
 * Recurring: one alert per upcoming day (next 14) that still has an open recurring task, on the chosen weekdays.
 * Missed: one alert at the next alert time when the last `missedAlertAfter` planned days in a row had no practice.
 * Days off, and days with no plan and no session, are neutral. Callers re-plan on every data change, so a session cancels a pending alert.
 */
fun planAlerts(profile: Profile, tasks: List<Task>, practiceDays: Set<String>, now: LocalDateTime): List<PlannedAlert> {
    val time = runCatching { LocalTime.parse(profile.alertTime ?: DEFAULT_ALERT_TIME) }.getOrNull() ?: return emptyList()
    val live = tasks.filter { it.active }; val today: LocalDate = now.toLocalDate(); val days = profile.recurringAlertDays.orEmpty()
    val open = live.filter { !it.done && it.skipped != true && it.seriesRootId != null }.groupingBy { it.date }.eachCount()
    val recurring = if (profile.recurringAlertEnabled != true) emptyList() else (0L until ALERT_AHEAD_DAYS).mapNotNull { ahead ->
        val date = today.plusDays(ahead); val at = date.atTime(time)
        open[date.toString()]?.takeIf { at > now && (days.isEmpty() || weekday(date.toString()) in days) }?.let { PlannedAlert(at, true, it) }
    }
    val missed = if (profile.missedAlertEnabled == true) missedDays(live, practiceDays, today.toString(), profile::isOff)?.takeIf { it >= (profile.missedAlertAfter ?: DEFAULT_MISSED_AFTER) } else null
    return recurring + listOfNotNull(missed?.let { PlannedAlert(today.atTime(time).let { at -> if (at > now) at else at.plusDays(1) }, false, it) })
}
