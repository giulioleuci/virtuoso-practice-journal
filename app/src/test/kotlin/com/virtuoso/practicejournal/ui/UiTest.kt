package com.virtuoso.practicejournal.ui

import android.app.Application
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.virtuoso.practicejournal.*
import com.virtuoso.practicejournal.core.ui.Nav
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.rememberNav
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer

/** The app drawn over the README's journal, on a phone. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w412dp-h915dp-xhdpi", sdk = [36])
abstract class UiTest {
    @get:Rule val ui = createComposeRule()
    @get:Rule val folder = TemporaryFolder()
    lateinit var nav: Nav
    private lateinit var buttons: OnBackPressedDispatcher
    lateinit var app: Bench
    val journal get() = app.journal
    val graph get() = app.graph
    fun today() = graph.clock.today()
    fun now() = graph.clock.now()

    @Before fun open() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        org.robolectric.Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        app = Bench(folder.root.resolve("journal.db").path, folder.root.resolve("clips"), folder.root.resolve("storage").path)
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(1000, 0) }
    }

    fun start(screen: Screen = Screen.Today(), journal: String? = fixture()) {
        journal?.let(graph.backup::import)
        ui.setContent { buttons = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher; Virtuoso(graph) { rememberNav(screen).also { nav = it } } }
    }
    /** The phone's back button. */
    fun back() { ui.runOnIdle { buttons.onBackPressed() }; ui.waitForIdle() }
    /** Whether Back still leads somewhere in the app. */
    fun stays() = buttons.hasEnabledCallbacks()
    fun go(screen: Screen) { ui.runOnIdle { nav.go(screen) }; ui.waitForIdle() }

    /** The first thing on screen that carries these words, as text or as a label. */
    fun find(words: String, exact: Boolean = true) = ui.onAllNodes(hasText(words, !exact) or hasContentDescription(words, !exact)).onFirst()
    fun shows(words: String, exact: Boolean = true) = ui.onAllNodes(hasText(words, !exact) or hasContentDescription(words, !exact)).fetchSemanticsNodes().isNotEmpty()
    fun tap(words: String, exact: Boolean = true) {
        val match = (hasText(words, !exact) or hasContentDescription(words, !exact))
        val target = ui.onAllNodes((match or hasAnyDescendant(match)) and hasClickAction() and isEnabled())
        val nodes = target.fetchSemanticsNodes(); check(nodes.isNotEmpty()) { "Nothing to tap: $words, among ${texts()}" }
        // The innermost: a card holding the button also has it as a descendant.
        val inner = nodes.indices.minBy { nodes[it].size.width.toLong() * nodes[it].size.height }
        target[inner].performSemanticsAction(SemanticsActions.OnClick); ui.waitForIdle()
    }
    fun write(label: String, words: String) { ui.onAllNodes(hasSetTextAction() and hasContentDescription(label)).onFirst().performTextReplacement(words); ui.waitForIdle() }
    fun choose(label: String, option: String) { tap(label); tap(option) }
    /** Whether a screen reader is told that something is wrong. */
    fun wrong(words: String) = ui.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Error, words)).fetchSemanticsNodes().isNotEmpty()
    fun texts() = ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes().flatMap { it.config[SemanticsProperties.Text] }.map { it.text }
}
