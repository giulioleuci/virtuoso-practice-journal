package com.virtuoso.practicejournal.feature.reminders.domain

import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.shiftDay

const val DEFAULT_MISSED_AFTER = 3
const val MISSED_LOOKBACK_DAYS = 60
/** The most tasks a reminder names. */
private const val MOST_TASKS = 5

/** What a reminder says. `start`: the first task to do, null when there is none. */
data class Reminder(val title: String, val body: String, val start: Int?)

/** Planned practice days gone by in a row without practice, days `off` left out; null when today was practiced. */
fun missedDays(tasks: List<Task>, practiceDays: Set<String>, today: String, off: (String) -> Boolean): Int? {
    val practiced = practiceDays + tasks.filter { it.done }.map { it.date }
    if (today in practiced) return null
    val planned = tasks.map { it.date }.toSet()
    return (1..MISSED_LOOKBACK_DAYS).map { shiftDay(today, -it) }.takeWhile { it !in practiced }.count { it in planned && !off(it) }
}

/**
 * What is true now of what the musician asked to be told; null when nothing is. `tasks`: all of today, in the order of the page; `rest`: practicing is not expected today; `missed`: the planned
 * days missed in a row; `last`: the last day practiced; `behind`: the tasks skipped the most times in a row, with how many; `streak`: the days of continuity.
 */
fun reminderOf(profile: Profile, tasks: List<Task>, rest: Boolean, missed: Int?, last: String?, behind: List<Pair<String, Int>>, streak: Int, t: I18n): Reminder? {
    val open = tasks.filter { !it.done && it.skipped != true }
    val lines = buildList {
        if (profile.reminderTasks != false && open.isNotEmpty()) { add(t("reminder.today")); open.take(MOST_TASKS).forEach { add("• ${it.title}") }; if (open.size > MOST_TASKS) add(t("reminder.more", "count" to open.size - MOST_TASKS)) }
        if (profile.reminderEmptyDays != false && tasks.isEmpty() && !rest) add(t("reminder.empty"))
        if (profile.missedAlertEnabled == true && missed != null && missed >= (profile.missedAlertAfter ?: DEFAULT_MISSED_AFTER)) {
            val names = behind.take(2).mapIndexed { i, (title, times) -> if (i == 0) t("reminder.times", "title" to title, "count" to times) else "$title ($times)" }
            add(listOfNotNull(last?.let { t("reminder.last", "date" to formatDate(it, t.lang, DateStyle.weekdayShort)) }, if (names.isEmpty()) null else t("reminder.behind", "names" to names.joinToString())).joinToString(" ").ifEmpty { t("reminder.missedDays", "count" to missed) })
        }
    }.ifEmpty { return null }
    val run = if (profile.reminderIncludeContext == true && streak > 0) t("profile.reminderContextStreak", "count" to streak) else null
    return Reminder(profile.reminderCustomTitle?.trim().orEmpty().ifEmpty { t("profile.reminderBody") }, (lines + listOfNotNull(run)).joinToString("\n"), open.firstOrNull()?.id)
}
