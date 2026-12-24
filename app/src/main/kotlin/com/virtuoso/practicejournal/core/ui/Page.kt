package com.virtuoso.practicejournal.core.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** The height of the navigation bar, when it is there. */
val LocalBarHeight = compositionLocalOf { 72.dp }
/** Forms and a lesson being taken have the bottom of the screen for themselves. */
val navGone: Boolean @Composable get() = typing || LocalNav.current.let { nav -> nav.barHidden || nav.screen.let { it is Screen.Log || it is Screen.NewTask || it is Screen.EditTask || it is Screen.BulkTasks || it is Screen.LiveLesson } }
private val typing: Boolean @Composable get() = WindowInsets.ime.getBottom(LocalDensity.current) > 0
/** What the navigation covers now. */
private val barHeight: Dp @Composable get() = if (wide || navGone) 0.dp else LocalBarHeight.current

/** Leaving the app takes a second press of the back button. */
@Composable
fun ExitGuard(on: Boolean) {
    var exiting by remember { mutableStateOf(false) }; val feedback = LocalFeedback.current; val words = t("toast.pressBackAgainToExit")
    BackHandler(on && !exiting) { feedback.toast(words, 2000); exiting = true }
    LaunchedEffect(exiting) { if (exiting) { delay(2000); exiting = false } }
}

/** A screen's content in its column, scrolled as one, and the bar with its main actions pinned over it (`over`: another strip, given its place). `narrow`: for screens read as a text or filled as a form. */
@Composable
fun Page(narrow: Boolean = false, bar: (@Composable RowScope.() -> Unit)? = null, over: (@Composable (Modifier) -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    val nav = LocalNav.current; val scroll = rememberScrollState(); val window = LocalWindow.current; val density = LocalDensity.current
    LaunchedEffect(scroll) {
        var last = scroll.value; val step = with(density) { 6.dp.roundToPx() }; val top = with(density) { 80.dp.roundToPx() }
        snapshotFlow { scroll.value }.collect { y -> if (y < top || y - last < -step) nav.barHidden = false else if (y - last > step) nav.barHidden = true; last = y }
    }
    val side = if (window.width >= 1151.dp) 36.dp else if (wide) 28.dp else 14.dp
    // What gets the focus scrolls to above the pinned bar, not behind it.
    val covered = with(density) { if (bar == null && over == null) 0f else (88.dp + if (typing) 0.dp else barHeight).toPx() }; val usual = LocalBringIntoViewSpec.current
    val clear = remember(covered) { object : BringIntoViewSpec { override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = usual.calculateScrollDistance(offset, size, containerSize - covered) } }
    CompositionLocalProvider(LocalBringIntoViewSpec provides clear) { Box(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(scroll), Alignment.TopCenter) { CompositionLocalProvider(LocalBringIntoViewSpec provides usual) {
        Column(
            Modifier.widthIn(max = (if (narrow) 768.dp else 1200.dp) + side * 2).fillMaxWidth().padding(side, if (wide) 28.dp else 16.dp).then(if (typing) Modifier.padding(bottom = 80.dp) else Modifier.navigationBarsPadding().padding(bottom = if (wide) (if (bar == null) 36.dp else 84.dp) else LocalBarHeight.current + 24.dp + if (bar == null) 0.dp else 56.dp)),
            content = content,
        )
    } } }
    val place = Modifier.align(Alignment.BottomCenter).then(if (typing) Modifier.imePadding().padding(bottom = 8.dp) else Modifier.navigationBarsPadding().padding(bottom = 12.dp + barHeight))
    over?.invoke(place); if (bar != null) ActionBar(place, bar)
}
/** Instead of a page whose record is gone; nothing while it is being left, as after deleting it. */
@Composable
fun Missing(words: String, back: String, to: Screen) { val nav = LocalNav.current; if (!LocalLeaving.current) EmptyState(words, action = back, actionIcon = Icons.ChevronLeft, onAction = { nav.up(to) }) }
/** A strip of paper lying over the page. */
fun Modifier.floating(fill: Color = C.card, line: Color = C.mutedForeground.alpha(0.4f)) = raised().clip(R4.lg).background(fill).border(1.dp, line, R4.lg)
/** The save and cancel bar that stays on screen. */
@Composable
fun ActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier.padding(horizontal = if (wide) 32.dp else 8.dp).fillMaxWidth().floating().padding(if (wide) 12.dp else 8.dp),
    Arrangement.spacedBy(8.dp, Alignment.End), Alignment.CenterVertically, content,
)
