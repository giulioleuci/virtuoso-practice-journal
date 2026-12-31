package com.virtuoso.practicejournal.core.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** The height of the navigation bar, when it is there. */
val LocalBarHeight = compositionLocalOf { 72.dp }
/** Forms, a lesson being taken and a rehearsal have the bottom of the screen for themselves. */
val navGone: Boolean @Composable get() = typing || LocalNav.current.let { nav -> nav.barHidden || nav.screen.let { it is Screen.Log || it is Screen.NewTask || it is Screen.EditTask || it is Screen.EditSeries || it is Screen.LiveLesson || it is Screen.EditItem || it is Screen.Suggested || it is Screen.EditEvent || it is Screen.EditTeacher || it is Screen.Rehearsal } }
private val typing: Boolean @Composable get() = WindowInsets.ime.getBottom(LocalDensity.current) > 0
/** What the navigation covers now. */
private val barHeight: Dp @Composable get() = if (wide || navGone) 0.dp else LocalBarHeight.current

/** What the phone lays over the edges of the window: its bars and the camera. */
val edges: WindowInsets @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
/** Pages go on under the status bar: the paper thickens there, so that its icons stay legible over what scrolls. */
@Composable
fun BoxScope.StatusGuard() = Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(edges.asPaddingValues().calculateTopPadding() * 1.2f).background(Brush.verticalGradient(0f to C.background, 0.75f to C.background.alpha(0.92f), 1f to C.background.alpha(0f))))

/** What [Page] and [LazyPage] share: the width and the room around the content (`body` gets both), the bar at the bottom that hides while `position` grows, what is pinned over the page. */
@Composable
private fun Frame(narrow: Boolean, bar: (@Composable RowScope.() -> Unit)?, over: (@Composable (Modifier) -> Unit)?, position: () -> Long, body: @Composable (Modifier, PaddingValues) -> Unit) = Box(Modifier.fillMaxSize()) {
    val nav = LocalNav.current; val window = LocalWindow.current; val density = LocalDensity.current
    LaunchedEffect(Unit) {
        var last = position(); val step = with(density) { 6.dp.roundToPx() }; val top = with(density) { 80.dp.roundToPx() }
        snapshotFlow(position).collect { y -> if (y < top || y - last < -step) nav.barHidden = false else if (y - last > step) nav.barHidden = true; last = y }
    }
    val side = if (window.width >= 1151.dp) 36.dp else if (wide) 28.dp else 14.dp; val edge = if (wide) 28.dp else 16.dp
    val below = if (typing) 80.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (wide) (if (bar == null) 36.dp else 84.dp) else LocalBarHeight.current + 24.dp + if (bar == null) 0.dp else 56.dp
    val above = edges.asPaddingValues().calculateTopPadding(); val head = with(density) { above.toPx() }
    // What gets the focus scrolls to between the status bar and the pinned bar, not behind them.
    val covered = with(density) { if (bar == null && over == null) 0f else (88.dp + if (typing) 0.dp else barHeight).toPx() }; val usual = LocalBringIntoViewSpec.current
    val clear = remember(covered, head) { object : BringIntoViewSpec { override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = usual.calculateScrollDistance(offset - head, size, containerSize - covered - head) } }
    CompositionLocalProvider(LocalBringIntoViewSpec provides clear) {
        Box(Modifier.fillMaxSize().imePadding().windowInsetsPadding(edges.only(WindowInsetsSides.Horizontal)), Alignment.TopCenter) { body(Modifier.widthIn(max = (if (narrow) 768.dp else 1200.dp) + side * 2).fillMaxWidth(), PaddingValues(side, edge + above, side, edge + below)) }
    }
    // Android draws its three buttons on nothing; with gestures there is nothing to cover.
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.tappableElement).background(C.background.alpha(0.9f)))
    // It goes up and down with the navigation, as long as that slides.
    val lift = animateDpAsState(barHeight, tween(300))
    val place = Modifier.align(Alignment.BottomCenter).then(if (typing) Modifier.imePadding().windowInsetsPadding(edges.only(WindowInsetsSides.Horizontal)).padding(bottom = 8.dp) else Modifier.windowInsetsPadding(edges.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).padding(bottom = 12.dp).offset { IntOffset(0, -lift.value.roundToPx()) })
    over?.invoke(place); if (bar != null) ActionBar(place, bar)
}
/** A screen's content in its column, scrolled as one, and the bar with its main actions pinned over it (`over`: another strip, given its place). `narrow`: for screens read as a text or filled as a form. */
@Composable
fun Page(narrow: Boolean = false, bar: (@Composable RowScope.() -> Unit)? = null, over: (@Composable (Modifier) -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState(); val usual = LocalBringIntoViewSpec.current
    Frame(narrow, bar, over, { scroll.value.toLong() }) { width, room -> Box(Modifier.fillMaxSize().verticalScroll(scroll), Alignment.TopCenter) { CompositionLocalProvider(LocalBringIntoViewSpec provides usual) { Column(width.padding(room), content = content) } } }
}
/** Where a list is; a change of what is `asked` of it goes back to the top. */
@Composable
fun rememberListState(vararg asked: Any?): LazyListState {
    val list = rememberLazyListState(); val now = asked.toList(); var last by remember { mutableStateOf(now) }
    LaunchedEffect(now) { if (now != last) { last = now; list.scrollToItem(0) } }
    return list
}
/**
 * A [Page] around a list that grows for years: only the rows on screen are drawn. What stands above the list is its first items. A row off screen is forgotten, except for its `rememberSaveable`s.
 * A change of what is `asked` of the list, as its search and filters, goes back to the top. `aside`: a column beside the list that does not scroll with it, both under `head`.
 */
@Composable
fun LazyPage(vararg asked: Any?, narrow: Boolean = false, bar: (@Composable RowScope.() -> Unit)? = null, head: @Composable ColumnScope.() -> Unit = {}, aside: (@Composable ColumnScope.() -> Unit)? = null, content: LazyListScope.() -> Unit) {
    val list = rememberListState(*asked)
    // The rows above are not measured: a step to another row counts as a long way.
    Frame(narrow, bar, null, { list.firstVisibleItemIndex * 1_000_000L + list.firstVisibleItemScrollOffset }) { width, room ->
        if (aside == null) LazyColumn(width.fillMaxHeight(), list, room, content = content)
        else Column(width.fillMaxHeight().padding(room.calculateStartPadding(LayoutDirection.Ltr), room.calculateTopPadding(), room.calculateEndPadding(LayoutDirection.Ltr))) {
            head()
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { Column(Modifier.width(312.dp).verticalScroll(rememberScrollState()), content = aside); LazyColumn(Modifier.weight(1f).fillMaxHeight(), list, PaddingValues(bottom = room.calculateBottomPadding()), content = content) }
        }
    }
}
/** The rows of a [LazyPage], between rules. `type`: the rows drawn alike, which take each other's place while scrolling. */
fun <X> LazyListScope.rows(items: List<X>, type: String, key: (X) -> Any, row: @Composable (X) -> Unit) =
    itemsIndexed(items, { _, x -> key(x) }, { _, _ -> type }) { i, x -> Column(Modifier.fillMaxWidth().then(if (i == 0) Modifier.ruleTop() else Modifier).ruleBottom()) { row(x) } }
/** [rememberLeave] for a form that is a page: the back button (to `onBack`) and the sidebar ask too. */
@Composable
fun rememberPageLeave(changed: Boolean, why: String = t("form.discardDesc"), onBack: () -> Unit): (leave: () -> Unit) -> Unit {
    val nav = LocalNav.current; val leave = rememberLeave(changed, why); val here = changed && !LocalLeaving.current
    BackHandler(here) { leave(onBack) }
    DisposableEffect(here) { if (here) nav.guard = leave; onDispose { if (nav.guard === leave) nav.guard = null } }
    return leave
}
/** Instead of a page whose record is gone; nothing while it is being left, as after deleting it. */
@Composable
fun Missing(words: String, back: String, to: Screen) { val nav = LocalNav.current; if (!LocalLeaving.current) EmptyState(words, action = back, actionIcon = Icons.ChevronLeft, onAction = { nav.up(to) }) }
/** A strip of paper lying over the page. */
@Composable
fun Modifier.floating(fill: Color = C.card, line: Color = C.mutedForeground.alpha(0.4f)) = raised().clip(R4.lg).background(fill).border(1.dp, line, R4.lg)
/** The save and cancel bar that stays on screen. */
@Composable
fun ActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier.padding(horizontal = if (wide) 32.dp else 8.dp).fillMaxWidth().floating().padding(if (wide) 12.dp else 8.dp),
    Arrangement.spacedBy(8.dp, Alignment.End), Alignment.CenterVertically, content,
)
