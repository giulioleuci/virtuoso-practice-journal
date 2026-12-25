package com.virtuoso.practicejournal

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.feature.reminders.dismissReminder
import kotlinx.coroutines.launch

private const val TASK = "task"
/** Opens the app from outside it on Today, or on the practice of `task`. */
fun Context.opening(task: Int = 0): PendingIntent = PendingIntent.getActivity(this, task, Intent(this, MainActivity::class.java).setAction("today").putExtra(TASK, task).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT).let { enableEdgeToEdge(it, it) }
        super.onCreate(savedInstanceState)
        setContent { Virtuoso(graph) }
        // Once per launch.
        if (savedInstanceState != null) return
        follow(intent)
        if (!BuildConfig.STORE) lifecycleScope.launch { graph.shell.offerUpdate { startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest/download/virtuoso.apk".toUri())) } }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); follow(intent) }
    /** Coming back from the list of recent apps repeats the last request: it was answered then. */
    private fun follow(intent: Intent) {
        if (!intent.hasExtra(TASK) || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        graph.shell.asked = Screen.Today(practice = intent.getIntExtra(TASK, 0).takeIf { it > 0 }); dismissReminder()
    }
}
