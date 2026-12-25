package com.virtuoso.practicejournal.feature.settings

import android.app.Application
import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.BuildConfig
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.feature.settings.data.isNewer
import com.virtuoso.practicejournal.feature.settings.state.UpdatesModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class UpdatesTest {
    private val graph = Bench().graph
    private val storage = Storage(":memory:")
    private var asked = 0
    private var answer: () -> String? = { "v0.6.0" }
    /** The app started again: only what was stored is still known. */
    private fun started() = UpdatesModel(storage, graph.profiles, "0.5.1", { asked++; answer() }, graph.feedback, graph.texts)
    /** What a launch offers on an untouched Today. */
    private fun launch() = started().also { runBlocking { it.launch() }; it.settle(true) }.offered
    private fun checked(model: UpdatesModel = started()): String? { graph.feedback.clear(); runBlocking { model.check() }; assertFalse(model.checking); return model.offered }
    private fun told() = graph.feedback.toasts.singleOrNull()?.text
    private fun onboarded(yes: Boolean = true) = graph.profiles.start(Profile(name = "A", lang = Lang.default, onboarded = yes))

    @Test fun `versions are compared by number`() {
        assertTrue(isNewer("v0.10.0", "0.9.9")); assertTrue(isNewer("1.0", "0.9.9")); assertFalse(isNewer("v0.5.1", "0.5.1")); assertFalse(isNewer("0.5", "0.5.1"))
    }
    @Test fun `a launch offers only a newer release, and only after the first setup`() {
        onboarded(false); assertNull(launch()); assertEquals(0, asked)
        onboarded(); assertEquals("0.6.0", launch()); assertEquals("0.6.0", launch())
        for (none in listOf("v0.5.1", "v0.5.0", null)) { answer = { none }; assertNull(launch()) }
        answer = { error("Offline") }; assertNull(launch()); assertNull(told())
    }
    @Test fun `what a launch found waits for the next one when something was begun`() {
        onboarded(); val model = started(); runBlocking { model.launch() }; model.settle(false); assertNull(model.offered); assertNull(model.found); assertEquals("0.6.0", launch())
    }
    @Test fun `an ignored version is silent at launch, a later one is not`() {
        onboarded(); val model = started(); checked(model); model.ignore(); assertNull(model.offered)
        assertNull(launch()); assertEquals("0.6.0", checked()); answer = { "v0.6.1" }; assertEquals("0.6.1", launch()); assertEquals("0.6.1", checked())
    }
    @Test fun `switched off, a launch asks nothing and the button still does`() {
        onboarded(); started().atLaunch = false; assertFalse(started().atLaunch); assertNull(launch()); assertEquals(0, asked); assertEquals("0.6.0", checked()); assertEquals(1, asked)
        started().atLaunch = true; assertEquals("0.6.0", launch())
    }
    @Test fun `asked for, it tells no newer version from no answer`() {
        for (none in listOf("v0.5.1", null)) { answer = { none }; assertNull(checked()); assertEquals("You already have the latest version (0.5.1)", told()) }
        answer = { error("Offline") }; assertNull(checked()); assertEquals("Could not check for new versions. Check the connection and try again.", told())
    }
    @Test fun `only the app from GitHub looks for updates`() = assertEquals(BuildConfig.STORE, graph.settingsModels.updates == null)
}
