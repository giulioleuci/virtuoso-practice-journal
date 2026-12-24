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
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT).let { enableEdgeToEdge(it, it) }
        super.onCreate(savedInstanceState)
        setContent { Virtuoso(graph) }
        // Once per launch.
        if (savedInstanceState == null) lifecycleScope.launch { graph.shell.offerUpdate { startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest/download/virtuoso.apk".toUri())) } }
    }
}
