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
import com.virtuoso.practicejournal.feature.reminders.data.ALERTS
import com.virtuoso.practicejournal.feature.reminders.data.LATER
import com.virtuoso.practicejournal.feature.reminders.data.MAX_ALERTS
import com.virtuoso.practicejournal.feature.reminders.data.REMINDER
import com.virtuoso.practicejournal.feature.reminders.domain.Notice
import com.virtuoso.practicejournal.feature.widget.awaitNewDay
import com.virtuoso.practicejournal.graph
import com.virtuoso.practicejournal.opening
import java.time.ZoneId

private const val CHANNEL = "practice"
private const val BLOCK_END = 3000
private const val POSTPONE = "postpone"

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
        val graph = context.graph; val id = intent.getIntExtra("id", 0); val profile = graph.profiles.profile
        val manager = context.getSystemService(NotificationManager::class.java); val reminder = id == REMINDER || id == LATER
        graph.calendar.follow(); context.awaitNewDay()
        if (intent.action == POSTPONE) { manager.cancel(REMINDER); return context.arm(LATER, graph.clock.now() + 3_600_000, "", "") }
        // Reminders switched off within the hour are off for the one put off too.
        if (id != 0 && context.mayNotify && !(id == LATER && profile?.reminderEnabled == false)) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Practice", NotificationManager.IMPORTANCE_DEFAULT))
            val (title, body) = if (reminder && profile != null) graph.reminders.reminderText(profile) else intent.getStringExtra("title") to intent.getStringExtra("body")
            val open = if (reminder) graph.todayModels.list.filter { !it.done } else emptyList()
            val notice = Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(title).setContentText(body).setAutoCancel(true)
                .setStyle(Notification.BigTextStyle().bigText((listOf(body) + open.map { "• ${it.title}" }).joinToString("\n"))).setContentIntent(context.opening())
            if (open.isNotEmpty()) {
                val later = PendingIntent.getBroadcast(context, 0, Intent(context, NoticeReceiver::class.java).setAction(POSTPONE), PendingIntent.FLAG_IMMUTABLE)
                notice.addAction(Notification.Action.Builder(null, graph.texts("practice.start"), context.opening(open.first().id)).build()).addAction(Notification.Action.Builder(null, graph.texts("reminder.later"), later).build())
            }
            manager.notify(if (reminder) REMINDER else id, notice.build())
        }
        if (id != BLOCK_END) context.arm(graph.reminders.notices())
    }
}

/** Its buttons do not take a reminder away by themselves. */
fun Context.dismissReminder() = getSystemService(NotificationManager::class.java).cancel(REMINDER)
