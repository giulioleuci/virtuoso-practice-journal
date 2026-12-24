package com.virtuoso.practicejournal.feature.metronome

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.compose.runtime.snapshotFlow
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.state.ClickNotice
import com.virtuoso.practicejournal.core.state.MetronomeDesk
import com.virtuoso.practicejournal.graph
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val CHANNEL = "metronome"

/** The sign of a note outside the app, where the phone's own font may lack it: its name then. */
fun I18n.sign(note: NoteVal) = note.glyph.takeIf { Paint().hasGlyph(it.removeSuffix(".")) } ?: this("note.${note.key}")
fun I18n.tempo(note: NoteVal?, bpm: Int) = if (note == null) "$bpm BPM" else "${sign(note)} = $bpm"

/** Shows what the metronome does and takes its buttons, as long as the desk has a notice; it also tells the system that a click going on behind other apps is wanted, or the phone soon freezes it. */
class PlaybackService : Service() {
    private val scope = MainScope()
    private val desk get() = graph.desk
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, graph.texts("practice.metronome"), NotificationManager.IMPORTANCE_LOW))
        // At once, whatever has changed since it was asked for: Android ends an app whose service does not come to the foreground.
        show(desk.notice)
        scope.launch { snapshotFlow { desk.notice to graph.texts.current }.collect { (notice) -> if (notice != null) show(notice) else { desk.served = false; stopSelf() } } }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) { "slower" -> desk.step(-1); "faster" -> desk.step(1); "toggle" -> desk.toggle() }
        return START_NOT_STICKY
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    private fun show(notice: ClickNotice?) {
        val t = graph.texts.current; val name = t("practice.metronome")
        val builder = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_stat_icon).setVisibility(Notification.VISIBILITY_PUBLIC).setOnlyAlertOnce(true).setShowWhen(false)
            .setContentIntent(PendingIntent.getActivity(this, 0, packageManager.getLaunchIntentForPackage(packageName), PendingIntent.FLAG_IMMUTABLE))
        if (notice?.controls != true) builder.setContentTitle(name) else {
            fun button(action: String, icon: Int, label: String) = builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, icon), label, PendingIntent.getService(this, 0, Intent(this, PlaybackService::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE)).build())
            button("slower", R.drawable.ic_minus, t("practice.bpmDecrease", "step" to 1))
            if (notice.on) button("toggle", R.drawable.ic_stop, t("practice.stop")) else button("toggle", R.drawable.ic_play, t("practice.start"))
            button("faster", R.drawable.ic_plus, t("practice.bpmIncrease", "step" to 1))
            builder.setContentTitle(t.tempo(notice.note, notice.bpm)).setContentText(notice.section ?: name).setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1, 2))
        }
        if (Build.VERSION.SDK_INT >= 31) builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, builder.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(1, builder.build())
    }
}

/** Starts the service when the desk has a notice; Android allows it only to an app in view, leaving it, or whose widget was just tapped. It ends by itself. */
fun Context.serve(desk: MetronomeDesk) {
    if (desk.notice == null || desk.served) return
    try { desk.served = true; startForegroundService(Intent(this, PlaybackService::class.java)) } catch (e: IllegalStateException) { desk.served = false; Log.w("Virtuoso", e) }
}
