package com.virtuoso.practicejournal

import android.app.ActivityManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.domain.ClickSettings
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.data.*
import java.util.zip.GZIPInputStream
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** What only a phone can show: the React Native app's journal opened in place, real sound and the service that keeps it going. Works on a copy: the journal on the phone is not touched. */
@RunWith(AndroidJUnit4::class)
class DeviceTest {
    @get:Rule val ui = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val folder = context.cacheDir.resolve("test")
    private val own by lazy { Triple(db, storage, liveLesson) }

    @Before fun open() {
        own; folder.deleteRecursively(); folder.mkdirs()
        val file = folder.resolve("virtuoso.db").apply { writeBytes(DeviceTest::class.java.getResourceAsStream("/react-native.db.gz")!!.let(::GZIPInputStream).readBytes()) }
        instrumentation.runOnMainSync { db = Db(file.path, folder.resolve("clips")); storage = Storage(folder.resolve("storage").path); liveLesson = LiveLesson(storage) }
        if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
    }
    @After fun close() { instrumentation.runOnMainSync { db = own.first; storage = own.second; liveLesson = own.third }; folder.deleteRecursively() }

    @Suppress("DEPRECATION") // Still answers for the app's own services.
    private fun playing() = context.getSystemService(ActivityManager::class.java).getRunningServices(10).any { it.foreground && it.service.className.endsWith("PlaybackService") }
    private fun until(what: String, seconds: Int = 10, met: () -> Boolean) { val end = System.currentTimeMillis() + seconds * 1000; while (!met()) { check(System.currentTimeMillis() < end) { "Never happened: $what" }; Thread.sleep(100) } }
    private fun tap(label: String) { ui.onAllNodes((hasText(label) or hasContentDescription(label)) and hasClickAction()).onFirst().performScrollTo().performClick() }

    @Test fun opensTheJournalOfTheReactNativeApp() {
        val sessions = db.sessions.count(); val texts = com.virtuoso.practicejournal.core.domain.I18n.of(db.profile!!.lang)
        ActivityScenario.launch(MainActivity::class.java).use {
            ui.onAllNodes(hasText(db.profile!!.name!!, substring = true)).onFirst().assertExists()
            ui.onAllNodes((hasText(texts("diary.logSession")) or hasContentDescription(texts("diary.logSession"))) and hasClickAction()).onFirst().performClick(); ui.waitForIdle()
        }
        assertTrue(sessions > 5); assertEquals(sessions, db.sessions.count())
        db.sessions.add(db.sessions[db.sessions.ids().first()]!!.copy(id = 0, date = today())); assertEquals(sessions + 1, db.sessions.count())
    }

    @Test fun theMetronomeKeepsTimeAndPlaysOnBehindOtherApps() {
        lateinit var metronome: Metronome
        instrumentation.runOnMainSync { metronome = Metronome().apply { settings = ClickSettings(120, 4); toggle() } }
        until("the first beat") { metronome.pulse > 0 }; val from = metronome.pulse; val at = System.nanoTime(); Thread.sleep(5000)
        val beats = (metronome.pulse - from) * 0.5; val seconds = (System.nanoTime() - at) / 1e9
        instrumentation.runOnMainSync { metronome.stop() }; assertTrue(kotlin.math.abs(beats - seconds) < 0.8, "$beats s of beats in $seconds s")

        val texts = com.virtuoso.practicejournal.core.domain.I18n.of(db.profile!!.lang)
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            tap(texts("practice.metronome")); ui.waitForIdle(); tap(texts("practice.start"))
            app.moveToState(Lifecycle.State.CREATED); until("the service starts") { playing() }
            app.moveToState(Lifecycle.State.RESUMED); until("the service stops") { !playing() }
            // Drawn anew (as after a change of language), the service is asked for and refused in one step: Android ends an app that gets this wrong.
            app.recreate(); Thread.sleep(3000); assertTrue(!playing()); ui.onAllNodes(hasText(texts("practice.start"))).onFirst().assertExists()
        }
    }
}
