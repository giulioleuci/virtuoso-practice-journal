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
import com.virtuoso.practicejournal.feature.reminders.domain.Reminder
import com.virtuoso.practicejournal.feature.widget.awaitNewDay
import com.virtuoso.practicejournal.graph
import com.virtuoso.practicejournal.opening
import java.time.LocalDateTime
import java.time.ZoneId

private const val CHANNEL = "practice"
private const val REMINDER = 1000
/** The reminder put off for an hour; planning the next one leaves it alone. */
private const val LATER = 1001
private const val BLOCK_END = 3000
/** The alerts on tasks of the versions before 0.7, still waiting in a phone just updated. */
private val OLD_ALERTS = 2000 until 2100
private const val POSTPONE = "postpone"

private fun Context.pending(id: Int, flags: Int, title: String = "", body: String = ""): PendingIntent? =
    PendingIntent.getBroadcast(this, id, Intent(this, NoticeReceiver::class.java).putExtra("id", id).putExtra("title", title).putExtra("body", body), flags or PendingIntent.FLAG_IMMUTABLE)
private fun Context.disarm(id: Int) { pending(id, PendingIntent.FLAG_NO_CREATE)?.let { getSystemService(AlarmManager::class.java).cancel(it); it.cancel() } }
private fun Context.arm(id: Int, at: Long, title: String, body: String) {
    val alarms = getSystemService(AlarmManager::class.java); val intent = pending(id, PendingIntent.FLAG_UPDATE_CURRENT, title, body)!!
    if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent) else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
}
/** Sets the next reminder in place of the one waiting; null: none. What it says is found when it rings. */
fun Context.arm(next: LocalDateTime?) {
    OLD_ALERTS.forEach(::disarm)
    if (next == null) disarm(REMINDER) else arm(REMINDER, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), "", "")
}
/** The one notice of a timed block that ends while the app is hidden; without a time it is taken back. */
fun Context.noticeBlockEnd(at: Long?, title: String = "", body: String = "") = if (at == null) disarm(BLOCK_END) else arm(BLOCK_END, at, title, body)

val Context.mayNotify get() = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** Shows a notice when its time comes, if there still is something to say, and plans the next one; alarms do not outlive a restart, an update or a change of the clock, so it plans them again after those too. */
@SuppressLint("UnsafeProtectedBroadcastReceiver")
class NoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Not exported, so only the system and this app reach it: any other action just plans again.
        val graph = context.graph; val id = intent.getIntExtra("id", 0); val profile = graph.profiles.profile
        val manager = context.getSystemService(NotificationManager::class.java); val reminder = id == REMINDER || id == LATER
        graph.calendar.follow(); context.awaitNewDay()
        if (intent.action == POSTPONE) { manager.cancel(REMINDER); return context.arm(LATER, graph.clock.now() + 3_600_000, "", "") }
        // Reminders switched off within the hour are off for the one put off too.
        val said = if (reminder && profile?.reminderEnabled != false) graph.reminders.message(graph.todayModels.list) else if (id == BLOCK_END) Reminder(intent.getStringExtra("title").orEmpty(), intent.getStringExtra("body").orEmpty(), null) else null
        if (said != null && context.mayNotify) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, graph.texts("profile.reminder"), NotificationManager.IMPORTANCE_DEFAULT))
            val notice = Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(said.title).setContentText(said.body).setAutoCancel(true)
                .setStyle(Notification.BigTextStyle().bigText(said.body)).setContentIntent(context.opening())
            if (said.start != null) {
                val later = PendingIntent.getBroadcast(context, 0, Intent(context, NoticeReceiver::class.java).setAction(POSTPONE), PendingIntent.FLAG_IMMUTABLE)
                notice.addAction(Notification.Action.Builder(null, graph.texts("practice.start"), context.opening(said.start)).build()).addAction(Notification.Action.Builder(null, graph.texts("reminder.later"), later).build())
            }
            manager.notify(if (reminder) REMINDER else id, notice.build())
        }
        if (id != BLOCK_END) context.arm(graph.reminders.next())
    }
}

/** Its buttons do not take a reminder away by themselves. */
fun Context.dismissReminder() = getSystemService(NotificationManager::class.java).cancel(REMINDER)
