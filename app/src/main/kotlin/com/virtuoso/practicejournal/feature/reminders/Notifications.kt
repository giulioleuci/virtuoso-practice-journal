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
import com.virtuoso.practicejournal.core.ui.Notice
import com.virtuoso.practicejournal.feature.reminders.data.ALERTS
import com.virtuoso.practicejournal.feature.reminders.data.MAX_ALERTS
import com.virtuoso.practicejournal.feature.reminders.data.Notice
import com.virtuoso.practicejournal.feature.reminders.data.REMINDER
import com.virtuoso.practicejournal.graph
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

private const val CHANNEL = "practice"
private const val BLOCK_END = 3000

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
        val id = intent.getIntExtra("id", 0); val profile = graph.profiles.profile
        if (id != 0 && context.mayNotify) {
            val manager = context.getSystemService(NotificationManager::class.java); manager.createNotificationChannel(NotificationChannel(CHANNEL, "Practice", NotificationManager.IMPORTANCE_DEFAULT))
            val (title, body) = if (id == REMINDER && profile != null) graph.reminders.reminderText(profile) else intent.getStringExtra("title") to intent.getStringExtra("body")
            manager.notify(id, Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(title).setContentText(body).setStyle(Notification.BigTextStyle().bigText(body)).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(context, 0, context.packageManager.getLaunchIntentForPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE)).build())
        }
        if (id != BLOCK_END) context.arm(graph.reminders.notices())
    }
}
