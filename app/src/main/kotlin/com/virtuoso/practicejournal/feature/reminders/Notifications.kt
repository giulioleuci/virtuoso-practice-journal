package com.virtuoso.practicejournal.feature.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.ReminderFreq
import com.virtuoso.practicejournal.core.domain.ReminderPreset
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.data.Db
import com.virtuoso.practicejournal.data.practiceDays
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.progress.domain.streakOf
import com.virtuoso.practicejournal.feature.reminders.domain.ALERT_AHEAD_DAYS
import com.virtuoso.practicejournal.feature.reminders.domain.ALERT_LOOKBACK_DAYS
import com.virtuoso.practicejournal.feature.reminders.domain.planAlerts
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/** A notification planned for later. The reminder has no words here: it finds them when it is shown. */
data class Notice(val id: Int, val at: LocalDateTime, val title: String = "", val body: String = "")

private const val CHANNEL = "practice"
private const val REMINDER = 1000
private const val ALERTS = 2000
private const val MAX_ALERTS = 100
private const val BLOCK_END = 3000

/** What the reminder says now: the musician's own words or one of the chosen tone's, and the day so far when asked for. */
fun Db.reminderText(profile: Profile): Pair<String, String> {
    val tone = profile.reminderPreset ?: ReminderPreset.gentle
    val body = if (tone == ReminderPreset.custom) profile.reminderCustomBody?.trim()?.ifEmpty { null } ?: t("profile.reminderBody") else t("profile.reminderPresets.$tone.${(0..5).random()}")
    val sofar = if (profile.reminderIncludeContext != true) emptyList() else {
        val open = tasks.active("{date} = ?", today()).count { !it.done }; val streak = streakOf(practiceDays()).streak
        listOfNotNull(if (open > 0) t("profile.reminderContextTasks", "count" to open) else null, if (streak > 0) t("profile.reminderContextStreak", "streak" to streak) else null)
    }
    return (profile.reminderCustomTitle?.trim()?.ifEmpty { null }?.takeIf { tone == ReminderPreset.custom } ?: t("app.name")) to (listOf(body) + sofar).joinToString(" · ")
}

/** The next reminder and the alerts on tasks, as the journal stands: planned again whenever it changes, so a practiced day takes back its alert. */
fun Db.notices(at: LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(now()), ZoneId.systemDefault())): List<Notice> {
    val profile = profile?.takeIf { it.onboarded == true } ?: return emptyList(); val day = at.toLocalDate()
    val days = when (profile.reminderFreq) { ReminderFreq.daily -> (0..6).toList(); ReminderFreq.weekdays -> (1..5).toList(); ReminderFreq.custom -> profile.reminderDays.ifEmpty { (0..6).toList() } }
    val time = try { LocalTime.parse(profile.reminderTime) } catch (_: DateTimeParseException) { null }
    val reminder = if (time == null || profile.reminderEnabled == false) null else (0L..7L).map { day.plusDays(it).atTime(time) }.first { it > at && weekday("${it.toLocalDate()}") in days }
    val from = shiftDay("$day", -ALERT_LOOKBACK_DAYS)
    val alerts = if (profile.recurringAlertEnabled != true && profile.missedAlertEnabled != true) emptyList()
    else planAlerts(profile, tasks.rows("{date} >= ? AND {date} <= ?", from, shiftDay("$day", ALERT_AHEAD_DAYS)), practiceDays(from).toSet(), at)
    return listOfNotNull(reminder?.let { Notice(REMINDER, it) }) +
        alerts.take(MAX_ALERTS).mapIndexed { i, a -> Notice(ALERTS + i, a.at, t("app.name"), t(if (a.recurring) "alerts.recurring" else "alerts.missed", "count" to a.count)) }
}

private fun Context.pending(id: Int, flags: Int, title: String = "", body: String = ""): PendingIntent? =
    PendingIntent.getBroadcast(this, id, Intent(this, NoticeReceiver::class.java).putExtra("id", id).putExtra("title", title).putExtra("body", body), flags or PendingIntent.FLAG_IMMUTABLE)
private fun Context.disarm(id: Int) { pending(id, PendingIntent.FLAG_NO_CREATE)?.let { getSystemService(AlarmManager::class.java).cancel(it); it.cancel() } }
private fun Context.arm(id: Int, at: Long, title: String, body: String) {
    val alarms = getSystemService(AlarmManager::class.java); val intent = pending(id, PendingIntent.FLAG_UPDATE_CURRENT, title, body)!!
    if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent) else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
}
/** Replaces every reminder and alert waiting with `notices`. */
fun Context.arm(notices: List<Notice>) {
    val ids = notices.map { it.id }.toSet()
    (listOf(REMINDER) + (ALERTS until ALERTS + MAX_ALERTS)).filter { it !in ids }.forEach(::disarm)
    notices.forEach { arm(it.id, it.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), it.title, it.body) }
}
/** The one notice of a timed block that ends while the app is hidden; without a time it is taken back. */
fun Context.noticeBlockEnd(at: Long?, title: String = "", body: String = "") = if (at == null) disarm(BLOCK_END) else arm(BLOCK_END, at, title, body)

val Context.mayNotify get() = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** Shows a notice when its time comes and plans the next ones; alarms do not outlive a restart, an update or a change of the clock, so it plans them again after those too. */
@SuppressLint("UnsafeProtectedBroadcastReceiver")
class NoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Not exported, so only the system and this app reach it: any other action just plans again.
        val id = intent.getIntExtra("id", 0); val profile = db.profile
        if (id != 0 && context.mayNotify) {
            val manager = context.getSystemService(NotificationManager::class.java); manager.createNotificationChannel(NotificationChannel(CHANNEL, "Practice", NotificationManager.IMPORTANCE_DEFAULT))
            val (title, body) = if (id == REMINDER && profile != null) db.reminderText(profile) else intent.getStringExtra("title") to intent.getStringExtra("body")
            manager.notify(id, Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(title).setContentText(body).setStyle(Notification.BigTextStyle().bigText(body)).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE)).build())
        }
        if (id != BLOCK_END) context.arm(db.notices())
    }
}
