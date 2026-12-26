package com.virtuoso.practicejournal.feature.reminders.data

import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.ReminderFreq
import com.virtuoso.practicejournal.core.domain.ReminderPreset
import com.virtuoso.practicejournal.core.domain.WEEK
import com.virtuoso.practicejournal.core.domain.WORKDAYS
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.progress.domain.streakOf
import com.virtuoso.practicejournal.feature.reminders.domain.ALERT_AHEAD_DAYS
import com.virtuoso.practicejournal.feature.reminders.domain.ALERT_LOOKBACK_DAYS
import com.virtuoso.practicejournal.feature.reminders.domain.Notice
import com.virtuoso.practicejournal.feature.reminders.domain.planAlerts
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

internal const val REMINDER = 1000
/** The reminder put off for an hour; planning the others again leaves it alone. */
internal const val LATER = 1001
internal const val ALERTS = 2000
internal const val MAX_ALERTS = 100

/** What the phone should remind of, as the journal stands. `texts`: in the language of the moment. */
class Reminders(private val profiles: ProfileRepository, private val tasks: TaskRepository, private val sessions: SessionRepository, private val texts: () -> I18n, private val clock: Clock) {
    /** What the reminder says now: the musician's own words or one of the chosen tone's, and the day so far when asked for. */
    fun reminderText(profile: Profile): Pair<String, String> {
        val tone = profile.reminderPreset ?: ReminderPreset.gentle
        val body = if (tone == ReminderPreset.custom) profile.reminderCustomBody?.trim()?.ifEmpty { null } ?: texts()("profile.reminderBody") else texts()("profile.reminderPresets.$tone.${(0..5).random()}")
        val sofar = if (profile.reminderIncludeContext != true) emptyList() else {
            val open = tasks.on(clock.today()).count { !it.done }; val rest = tasks.restDays(); val streak = streakOf(sessions.practiceDays(), clock.today(), profile.graceDay) { it in rest || profile.isOff(it) }.streak
            listOfNotNull(if (open > 0) texts()("profile.reminderContextTasks", "count" to open) else null, if (streak > 0) texts()("profile.reminderContextStreak", "streak" to streak) else null)
        }
        return (profile.reminderCustomTitle?.trim()?.ifEmpty { null }?.takeIf { tone == ReminderPreset.custom } ?: texts()("app.name")) to (listOf(body) + sofar).joinToString(" · ")
    }

    /** The next reminder and the alerts on tasks, as the journal stands: planned again whenever it changes, so a practiced day takes back its alert. */
    fun notices(at: LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(clock.now()), ZoneId.systemDefault())): List<Notice> {
        val profile = profiles.profile?.takeIf { it.onboarded } ?: return emptyList(); val day = at.toLocalDate()
        val days = when (profile.reminderFreq) { ReminderFreq.daily -> WEEK; ReminderFreq.weekdays -> WORKDAYS; ReminderFreq.custom -> profile.reminderDays.ifEmpty { WEEK } }
        val time = runCatching { LocalTime.parse(profile.reminderTime) }.getOrNull()
        val reminder = if (time == null || profile.reminderEnabled == false) null else (0L..7L).map { day.plusDays(it).atTime(time) }.firstOrNull { it > at && weekday("${it.toLocalDate()}") in days }
        val from = shiftDay("$day", -ALERT_LOOKBACK_DAYS)
        val alerts = if (profile.recurringAlertEnabled != true && profile.missedAlertEnabled != true) emptyList()
        else planAlerts(profile, tasks.between(from, shiftDay("$day", ALERT_AHEAD_DAYS + 1)), sessions.practiceDays(from).toSet(), at)
        return listOfNotNull(reminder?.let { Notice(REMINDER, it) }) +
            alerts.take(MAX_ALERTS).mapIndexed { i, a -> Notice(ALERTS + i, a.at, texts()("app.name"), texts()(if (a.recurring) "alerts.recurring" else "alerts.missed", "count" to a.count)) }
    }
}
