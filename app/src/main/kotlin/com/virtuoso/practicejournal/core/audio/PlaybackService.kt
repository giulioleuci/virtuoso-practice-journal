package com.virtuoso.practicejournal.core.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.ui.t

private const val CHANNEL = "metronome"

/** Only tells the system that the metronome is still wanted while the app is out of view: without it the phone soon freezes the click. */
class PlaybackService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, t("practice.metronome"), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, packageManager.getLaunchIntentForPackage(packageName), PendingIntent.FLAG_IMMUTABLE)
        val notice = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(t("practice.metronome")).setContentIntent(open).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(1, notice)
        running = this; if (!wanted) stopSelf()
        return START_NOT_STICKY
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onTaskRemoved(rootIntent: Intent?) = stopSelf()
    override fun onDestroy() { if (running === this) running = null }
}
private var wanted = false
private var running: PlaybackService? = null
/** Keeps the process running (or lets it go) as the app leaves the screen; it may be started only at that moment. */
fun Context.keepPlaying(on: Boolean) {
    wanted = on
    // Stopped before it is in the foreground, Android kills the app: one still starting stops itself as soon as it may.
    try { if (on) startForegroundService(Intent(this, PlaybackService::class.java)) else running?.stopSelf() } catch (e: IllegalStateException) { Log.w("Virtuoso", e) }
}
