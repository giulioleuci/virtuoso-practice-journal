package com.virtuoso.practicejournal.feature.reminders.data

import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.progress.domain.streakOf
import com.virtuoso.practicejournal.feature.reminders.domain.MISSED_LOOKBACK_DAYS
import com.virtuoso.practicejournal.feature.reminders.domain.Reminder
import com.virtuoso.practicejournal.feature.reminders.domain.missedDays
import com.virtuoso.practicejournal.feature.reminders.domain.reminderOf
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** The one reminder of a day: when it is due, and what it says once it rings. `texts`: in the language of the moment. */
class Reminders(private val profiles: ProfileRepository, private val tasks: TaskRepository, private val sessions: SessionRepository, private val texts: () -> I18n, private val clock: Clock) {
    /** What there is to say now, null when nothing. `list`: the tasks of today as the page shows them. */
    fun message(list: List<Task>): Reminder? {
        val profile = profiles.profile ?: return null; val today = clock.today(); val practiced = sessions.practiceDays(to = today); val rest = tasks.restDays()
        val last = practiced.lastOrNull(); val from = shiftDay(today, -MISSED_LOOKBACK_DAYS)
        // Whoever suspended everything has already said why.
        val missed = if (profile.missedAlertEnabled == true && today !in rest) missedDays(tasks.between(from, shiftDay(today, 1)), practiced.toSet(), today) { it in rest || profile.isOff(it) } else null
        return reminderOf(profile, list, today in rest || profile.isOff(today), missed, last, if (missed == null) emptyList() else tasks.behind(maxOf(last.orEmpty(), from)), streakOf(practiced, today, profile.graceDay) { it in rest || profile.isOff(it) }.streak, texts())
    }
    /** When it rings next, null when it does not. */
    fun next(at: LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(clock.now()), ZoneId.systemDefault())): LocalDateTime? {
        val profile = profiles.profile?.takeIf { it.onboarded && it.reminderEnabled != false } ?: return null; val time = runCatching { LocalTime.parse(profile.reminderTime) }.getOrNull() ?: return null
        return (0L..7L).map { at.toLocalDate().plusDays(it).atTime(time) }.firstOrNull { it > at && weekday("${it.toLocalDate()}") in profile.reminderWeek }
    }
}
