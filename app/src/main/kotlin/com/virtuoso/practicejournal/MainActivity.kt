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
import com.virtuoso.practicejournal.core.ui.Theme
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.feature.settings.data.isNewer
import com.virtuoso.practicejournal.feature.settings.data.latestRelease
import com.virtuoso.practicejournal.feature.settings.ui.Onboarding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT).let { enableEdgeToEdge(it, it) }
        super.onCreate(savedInstanceState)
        setContent { Provide(graph) { Theme { if (live { profiles.profile?.onboarded } == true) AppShell() else Onboarding() } } }
        if (savedInstanceState == null) lifecycleScope.launch { offerUpdate() }
    }

    /** Once per launch: offers the latest release when it is newer than this build. Says nothing offline. */
    private suspend fun offerUpdate() {
        val latest = withContext(Dispatchers.IO) { latestRelease() } ?: return
        if (graph.profiles.profile?.onboarded == true && isNewer(latest, BuildConfig.VERSION_NAME)) toast(t("update.available", "version" to latest.removePrefix("v")), null, t("update.download")) {
            attempt { startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest/download/virtuoso.apk".toUri())) }
        }
    }
}
