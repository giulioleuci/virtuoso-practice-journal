package com.virtuoso.practicejournal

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
import com.virtuoso.practicejournal.data.isNewer
import com.virtuoso.practicejournal.data.latestRelease
import com.virtuoso.practicejournal.ui.attempt
import com.virtuoso.practicejournal.ui.AppShell
import com.virtuoso.practicejournal.ui.Onboarding
import com.virtuoso.practicejournal.ui.Theme
import com.virtuoso.practicejournal.ui.live
import com.virtuoso.practicejournal.ui.t
import com.virtuoso.practicejournal.ui.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT).let { enableEdgeToEdge(it, it) }
        super.onCreate(savedInstanceState)
        setContent { Theme { if (live { profile?.onboarded } == true) AppShell() else Onboarding() } }
        if (savedInstanceState == null) lifecycleScope.launch { offerUpdate() }
    }

    /** Once per launch: offers the latest release when it is newer than this build. Says nothing offline. */
    private suspend fun offerUpdate() {
        val latest = withContext(Dispatchers.IO) { latestRelease() } ?: return
        if (db.profile?.onboarded == true && isNewer(latest, BuildConfig.VERSION_NAME)) toast(t("update.available", "version" to latest.removePrefix("v")), null, t("update.download")) {
            attempt { startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest/download/virtuoso.apk".toUri())) }
        }
    }
}
