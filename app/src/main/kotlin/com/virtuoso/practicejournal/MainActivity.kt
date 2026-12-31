package com.virtuoso.practicejournal

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_WRITTEN
import com.virtuoso.practicejournal.feature.reminders.dismissReminder
import kotlinx.coroutines.launch

private const val TASK = "task"
/** Opens the app from outside it on Today, or on the practice of `task`. */
fun Context.opening(task: Int = 0): PendingIntent = PendingIntent.getActivity(this, task, Intent(this, MainActivity::class.java).setAction("today").putExtra(TASK, task).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

/** What a press on the app's icon offers, in the language of the app: what the shortcut asks for, and its words. */
private val SHORTCUTS = listOf("today" to "nav.today", "metronome" to "practice.metronome", "log" to "diary.logSession")
fun Context.offerShortcuts(t: I18n) {
    getSystemService(ShortcutManager::class.java).dynamicShortcuts = SHORTCUTS.map { (action, words) ->
        ShortcutInfo.Builder(this, action).setShortLabel(t(words)).setIntent(Intent(this, MainActivity::class.java).setAction(action)).build()
    }
}

/** Whether the app is among those a text can be shared with: only while Maestro AI is there to read it. */
private fun Context.offerText(on: Boolean) = packageManager.setComponentEnabledSetting(ComponentName(this, "com.virtuoso.practicejournal.ShareText"), if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        dress(graph.appearance.dark)
        setContent { val dark = graph.appearance.dark; LaunchedEffect(dark) { dress(dark) }; val takesText = graph.maestroModels.shown; LaunchedEffect(takesText) { offerText(takesText) }; Virtuoso(graph) }
        // Once per launch.
        if (savedInstanceState != null) return
        follow(intent)
        // Whoever comes for something, from a widget, a notification or a shortcut, is not stopped by a new version.
        graph.settingsModels.updates?.close(); unasked = graph.shell.asked == null
    }
    /** Opened by itself, and not yet looked for a new version. */
    private var unasked = false
    /** Asked only once the window has the focus: before, an answer would look as if something were open over the page. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && unasked) { unasked = false; graph.settingsModels.updates?.let { lifecycleScope.launch { it.launch() } } }
    }
    /** What Android draws around the app follows its theme: the bars, the window before the first frame and, from Android 12, the next launch. */
    private fun dress(dark: Boolean) {
        (if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)).let { enableEdgeToEdge(it, it) }
        window.setBackgroundDrawableResource(if (dark) R.color.paper_dark else R.color.paper)
        if (Build.VERSION.SDK_INT >= 31) splashScreen.setSplashScreenTheme(if (dark) R.style.AppTheme_Splash_Dark else R.style.AppTheme_Splash)
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); follow(intent) }
    /** Coming back from the list of recent apps repeats the last request: it was answered then. */
    private fun follow(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        // Any app may start this one: only these requests are answered.
        graph.shell.asked = when (intent.action) {
            "today" -> Screen.Today(practice = intent.getIntExtra(TASK, 0).takeIf { it > 0 }).also { dismissReminder() }
            "metronome" -> Screen.Metronome
            "log" -> Screen.Log()
            // Words shared by another app: shown in the page, and sent nowhere before a tap.
            Intent.ACTION_SEND -> Screen.FromText(text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()?.take(MOST_WRITTEN)?.takeIf { it.isNotEmpty() && graph.maestroModels.shown } ?: return)
            else -> return
        }
    }
}
