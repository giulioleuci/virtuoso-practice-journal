package com.virtuoso.practicejournal

import android.app.ActivityManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Journal
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.ClickSettings
import com.virtuoso.practicejournal.core.ui.exports
import com.virtuoso.practicejournal.core.ui.pagesOf
import com.virtuoso.practicejournal.feature.maestro.data.KEYSTORE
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
    private val app = context.applicationContext as App
    private val own by lazy { app.graph }

    private lateinit var journal: Journal

    @Before fun open() {
        own; folder.deleteRecursively(); folder.mkdirs()
        val file = folder.resolve("virtuoso.db").apply { writeBytes(DeviceTest::class.java.getResourceAsStream("/react-native.db.gz")!!.let(::GZIPInputStream).readBytes()) }
        instrumentation.runOnMainSync { journal = Journal(file.path); app.graph = AppGraph(journal, ClipStore(folder.resolve("clips")), Storage(folder.resolve("storage").path), maestroStorage = Storage(folder.resolve("maestro").path)) }
        if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
    }
    @After fun close() { instrumentation.runOnMainSync { app.graph = own }; folder.deleteRecursively() }

    @Suppress("DEPRECATION") // Still answers for the app's own services.
    private fun playing() = context.getSystemService(ActivityManager::class.java).getRunningServices(10).any { it.foreground && it.service.className.endsWith("PlaybackService") }
    private fun until(what: String, seconds: Int = 10, met: () -> Boolean) { val end = System.currentTimeMillis() + seconds * 1000; while (!met()) { check(System.currentTimeMillis() < end) { "Never happened: $what" }; Thread.sleep(100) } }
    private fun tap(label: String) { ui.onAllNodes((hasText(label) or hasContentDescription(label)) and hasClickAction()).onFirst().performScrollTo().performClick() }

    @Test fun opensTheJournalOfTheReactNativeApp() {
        val sessions = journal.sessions.count(); val texts = com.virtuoso.practicejournal.core.domain.I18n.of(journal.profile.value!!.lang)
        ActivityScenario.launch(MainActivity::class.java).use {
            ui.onAllNodes(hasText(journal.profile.value!!.name, substring = true)).onFirst().assertExists()
            ui.onAllNodes((hasText(texts("diary.logSession")) or hasContentDescription(texts("diary.logSession"))) and hasClickAction()).onFirst().performClick(); ui.waitForIdle()
        }
        assertTrue(sessions > 5); assertEquals(sessions, journal.sessions.count())
        journal.sessions.add(journal.sessions[journal.sessions.ids().first()]!!.copy(id = 0, date = app.graph.clock.today())); assertEquals(sessions + 1, journal.sessions.count())
    }

    @Test fun thePagesOfAScoreAreOpenedUpright() {
        fun size(page: ByteArray) = android.graphics.BitmapFactory.decodeByteArray(page, 0, page.size).let { it.width to it.height }
        val pdf = context.exports.apply { mkdirs() }.resolve("score.pdf"); android.graphics.pdf.PdfDocument().apply { repeat(3) { i -> finishPage(startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, i + 1).create()).apply { canvas.drawText("${i + 1}", 50f, 50f, android.graphics.Paint()) }) }; pdf.outputStream().use(::writeTo); close() }
        val photo = context.exports.resolve("photo.jpg"); photo.outputStream().use { android.graphics.Bitmap.createBitmap(4000, 3000, android.graphics.Bitmap.Config.ARGB_8888).compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it) }
        android.media.ExifInterface(photo.path).apply { setAttribute(android.media.ExifInterface.TAG_ORIENTATION, "6"); setAttribute(android.media.ExifInterface.TAG_MODEL, "MyPhone"); saveAttributes() }
        fun open(file: java.io.File) = context.pagesOf(androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.files", file), 2)
        assertEquals(listOf(1271 to 1800, 1271 to 1800), open(pdf).map(::size)); open(photo).single().let { page -> assertEquals(1350 to 1800, size(page)); assertTrue("MyPhone" !in String(page, Charsets.ISO_8859_1)) }
        assertTrue(runCatching { open(folder.resolve("../exports/none.jpg")) }.isFailure)
    }

    @Test fun theMetronomeKeepsTimeAndPlaysOnBehindOtherApps() {
        lateinit var metronome: Metronome
        instrumentation.runOnMainSync { metronome = Metronome().apply { settings = ClickSettings(120, 4); toggle() } }
        until("the first beat") { metronome.pulse > 0 }; val from = metronome.pulse; val at = System.nanoTime(); Thread.sleep(5000)
        val beats = (metronome.pulse - from) * 0.5; val seconds = (System.nanoTime() - at) / 1e9
        instrumentation.runOnMainSync { metronome.stop() }; assertTrue(kotlin.math.abs(beats - seconds) < 0.8, "$beats s of beats in $seconds s")

        val texts = com.virtuoso.practicejournal.core.domain.I18n.of(journal.profile.value!!.lang)
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            tap(texts("practice.metronome")); ui.waitForIdle(); until("its controls are shown") { playing() }; tap(texts("practice.start"))
            val desk = context.graph.desk; app.moveToState(Lifecycle.State.CREATED); Thread.sleep(1000); assertTrue(playing()); assertTrue(desk.metronome.on)
            app.moveToState(Lifecycle.State.RESUMED); app.onActivity { it.onBackPressedDispatcher.onBackPressed() }; ui.waitForIdle(); until("the page is left, and the service stops") { !playing() }; assertTrue(!desk.metronome.on)
            // Without the controls only a click behind other apps has a notification.
            instrumentation.runOnMainSync { context.graph.profiles.update { it.copy(metronomeControls = false) } }
            tap(texts("practice.metronome")); ui.waitForIdle(); tap(texts("practice.start")); Thread.sleep(1000); assertTrue(!playing())
            app.moveToState(Lifecycle.State.CREATED); until("the service starts") { playing() }
            app.moveToState(Lifecycle.State.RESUMED); until("the service stops") { !playing() }
            // Drawn anew (as after a change of language), the service is asked for and refused in one step: Android ends an app that gets this wrong.
            app.recreate(); Thread.sleep(3000); assertTrue(!playing()); ui.onAllNodes(hasText(texts("practice.start"))).onFirst().assertExists()
        }
    }

    @Test fun theKeyOfTheProviderIsSealedByThePhone() {
        KEYSTORE.forget(); val sealed = KEYSTORE.seal("made-up-key-4f2a"); assertTrue("made-up" !in sealed); assertTrue(sealed != KEYSTORE.seal("made-up-key-4f2a"))
        assertEquals("made-up-key-4f2a", KEYSTORE.unseal(sealed)); assertEquals(null, KEYSTORE.unseal("nonsense")); KEYSTORE.forget(); assertEquals(null, KEYSTORE.unseal(sealed))
    }
}
