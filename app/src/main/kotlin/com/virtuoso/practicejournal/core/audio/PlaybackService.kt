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

private const val CHANNEL = "metronome"
private const val TITLE = "title"

/** Only tells the system that the metronome is still wanted while the app is out of view: without it the phone soon freezes the click. Started with the title of its notification; without one it ends. */
class PlaybackService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = intent?.getStringExtra(TITLE)
        if (title == null) { stopSelf(); return START_NOT_STICKY }
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, title, NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, packageManager.getLaunchIntentForPackage(packageName), PendingIntent.FLAG_IMMUTABLE)
        val notice = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(title).setContentIntent(open).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(1, notice)
        return START_NOT_STICKY
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onTaskRemoved(rootIntent: Intent?) = stopSelf()
}

/** Keeps the process running (or lets it go) as the app leaves the screen; it may be started only at that moment. */
class PlayingBehind(private val context: Context) {
    private var started = false
    private val service get() = Intent(context, PlaybackService::class.java)
    fun start(title: String) = safely { context.startForegroundService(service.putExtra(TITLE, title)); started = true }
    /** Stopped before it is in the foreground, Android kills the app: the service is told to stop itself, which it reads after its start. */
    fun stop() { if (started) safely { started = false; context.startService(service) } }
    private fun safely(call: () -> Unit) = try { call() } catch (e: IllegalStateException) { Log.w("Virtuoso", e); Unit }
}
