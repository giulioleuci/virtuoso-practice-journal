package com.virtuoso.practicejournal

import android.Manifest
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.ui.Align
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Glow
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalBarHeight
import com.virtuoso.practicejournal.core.ui.LocalLeaving
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalThinking
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.MenuRow
import com.virtuoso.practicejournal.core.ui.Nav
import com.virtuoso.practicejournal.core.ui.Popover
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.StatusGuard
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tab
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Theme
import com.virtuoso.practicejournal.core.ui.Toaster
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.Visit
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.edges
import com.virtuoso.practicejournal.core.ui.grown
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.navGone
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberNav
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.lessons.ui.LocalLessons
import com.virtuoso.practicejournal.feature.lessons.ui.openLesson
import com.virtuoso.practicejournal.feature.maestro.ui.CostlyDialog
import com.virtuoso.practicejournal.feature.maestro.ui.LocalMaestro
import com.virtuoso.practicejournal.feature.performances.ui.LocalPerformances
import com.virtuoso.practicejournal.feature.reminders.arm
import com.virtuoso.practicejournal.feature.reminders.mayNotify
import com.virtuoso.practicejournal.feature.settings.ui.LocalSettings
import com.virtuoso.practicejournal.feature.settings.ui.Onboarding
import com.virtuoso.practicejournal.feature.settings.ui.UpdateScreen
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Place(val tab: Tab, val icon: Char, val text: String, val short: String = text, val badge: Int = 0)

private val lessonOpen: Screen.LiveLesson? @Composable get() = openLesson.takeIf { LocalNav.current.screen !is Screen.LiveLesson }

/** The whole app over `graph`. `nav`: made anew when the first launch ends. */
@Composable
fun Virtuoso(graph: AppGraph, nav: @Composable () -> Nav = { rememberNav() }) = Provide(graph) { Theme { if (graph.shell.isOnboarded) AppShell(graph.shell, nav()) else Onboarding() } }

@Composable
private fun AppShell(shell: ShellModel, nav: Nav) = CompositionLocalProvider(LocalNav provides nav) { CompositionLocalProvider(LocalBarHeight provides if (lessonOpen != null) 116.dp else 72.dp, LocalThinking provides (shell.maestro.waiting?.byItself == false)) {
    val teaching = LocalLessons.current
    val today = Place(Tab.today, Icons.CalendarDays, t("nav.today")); val plan = Place(Tab.plan, Icons.ListChecks, t("nav.plan"), t("nav.planShort")); val library = Place(Tab.library, Icons.BookMarked, t("nav.library"))
    val lessons = Place(Tab.lessons, Icons.GraduationCap, t("nav.lessons"), badge = teaching.toPlan.size).takeIf { teaching.shown }
    val performances = Place(Tab.performances, Icons.Flag, t("nav.performances")).takeIf { LocalPerformances.current.showsEvents }; val progress = Place(Tab.progress, Icons.BarChart, t("nav.progress"))
    val maestro = LocalMaestro.current.let { m -> Place(Tab.maestro, Icons.Lightbulb, m.name).takeIf { m.shown } }
    val more = listOfNotNull(maestro, Place(Tab.studySetup, Icons.Shapes, t("nav.studySetup")), Place(Tab.print, Icons.Printer, t("nav.weeklySummary")), Place(Tab.settings, Icons.Settings, t("nav.settings")))
    LaunchedEffect(shell.hiddenFeatures) { nav.forget(shell.hiddenFeatures) }
    LaunchedEffect(nav.visits.last()) { nav.barHidden = false }
    LaunchedEffect(Unit) { while (true) { delay(60_000); shell.follow() } }
    LaunchedEffect(shell.maestro.waiting) { shell.maestro.work() }
    CostlyDialog()
    LaunchedEffect(shell.asked) { shell.asked?.let { nav.leave { nav.open(it) }; shell.asked = null } }
    LifecycleResumeEffect(Unit) { shell.resume(); onPauseOrDispose { } }
    KeepReminder(shell.reminder)
    // The answer about a new version comes seconds after the launch: it shows only over the first page as it was, with nothing open on it.
    LocalSettings.current.updates?.let { updates ->
        val free = nav.tab == Tab.today && nav.visits.singleOrNull() == Visit(Screen.Today()) && LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(updates.found) { if (updates.found != null) updates.settle(free) }
        UpdateScreen(updates)
    }
    val context = LocalContext.current; val words = i18n; LaunchedEffect(words) { context.offerShortcuts(words) }

    Box(Modifier.fillMaxSize().background(C.background)) { Row(Modifier.fillMaxSize()) {
        if (wide) Sidebar(shell.name, listOfNotNull(today, plan, library, lessons, performances, progress), more)
        // The sidebar already keeps clear of the edge it stands on.
        Box(Modifier.weight(1f).then(if (wide) Modifier.consumeWindowInsets(edges.only(WindowInsetsSides.Start)) else Modifier)) {
            NavDisplay(
                nav.entries { visit -> NavEntry(visit, (visit as Visit).key) {
                    val leaving = visit != nav.visits.last()
                    CompositionLocalProvider(LocalLeaving provides leaving) { Box(if (leaving) Modifier.deaf() else Modifier) { Show(visit.screen) } }
                } }, onBack = { nav.back() }, transitionSpec = { turn(1) }, popTransitionSpec = { turn(-1) }, predictivePopTransitionSpec = { turn(-1) },
            )
            if (!wide) BottomBar(listOfNotNull(plan, lessons, today, library), listOfNotNull(performances, progress) + more)
            Toaster()
        }
    }; StatusGuard(); Glow(Modifier.matchParentSize()) }
} }

/** A page gives way to another: the old one fades, then the new one comes in from the side it lies on (1 ahead, -1 behind). The phone's "Remove animations" leaves only the change. Short, as the page left lies deaf over the next one until all of it has ended. */
private fun turn(side: Int) = slideInHorizontally(tween(200)) { side * it / 12 } + fadeIn(tween(160, 40)) togetherWith slideOutHorizontally(tween(200)) { -side * it / 12 } + fadeOut(tween(90))
/** Takes no more taps: a second one on a page already left would save or go back twice. */
private fun Modifier.deaf() = pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } }

/** Keeps the phone's reminder in step with the settings; asks to show it once there is one to show. */
@Composable
private fun KeepReminder(next: LocalDateTime?) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(next) { withContext(Dispatchers.Default) { context.arm(next) } }
    LaunchedEffect(next == null) { if (next != null && !context.mayNotify) ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
}

@Composable
private fun Sidebar(name: String, main: List<Place>, more: List<Place>) {
    val nav = LocalNav.current; val roomy = LocalWindow.current.width >= 1151.dp
    val words = if (roomy) T.sm.medium else T.of(13, 19.5).medium
    val link = @Composable { place: Place ->
        val on = place.tab == nav.tab
        Row(Modifier.fillMaxWidth().clip(R4.lg).background(if (on) C.primary.alpha(0.1f) else Color.Transparent).press { nav.show(place.tab) }.semantics { selected = on }.heightIn(min = 46.dp).padding(horizontal = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            ProvideTextStyle(if (on) words.primary else words.muted) {
                Ic(place.icon, 20.dp); Txt(place.text, modifier = Modifier.weight(1f))
                if (place.badge > 0) Box(Modifier.background(C.primary, R4.sm).widthIn(min = 20.dp).padding(6.dp, 1.dp).label(t("diary.homework", "count" to place.badge)), Alignment.Center) { Txt("${place.badge}", T.xs.num.semibold.copy(color = C.onPrimary)) }
            }
        }
    }
    val line = C.border; val lineEnd = Modifier.drawBehind { drawLine(line, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx()) }
    Column(
        Modifier.fillMaxHeight().then(lineEnd).windowInsetsPadding(edges.only(WindowInsetsSides.Start)).width(if (LocalWindow.current.width >= 1600.dp) 250.dp else if (roomy) 208.dp.grown else 195.dp.grown).verticalScroll(rememberScrollState()).heightIn(min = LocalWindow.current.height)
            .windowInsetsPadding(edges.only(WindowInsetsSides.Vertical)).padding(if (roomy) 20.dp else 12.dp, 28.dp, if (roomy) 20.dp else 12.dp, 20.dp).semantics { isTraversalGroup = true },
        Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.padding(start = 10.dp, bottom = 30.dp).heightIn(min = 44.dp).press { nav.show(Tab.today) }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(32.dp).clip(R4.lg)); Txt("Virtuoso", T.of(if (roomy) 32 else 28, if (roomy) 48 else 42, Fonts.serif).semibold.copy(letterSpacing = (-0.025).em))
            }
            main.forEach { link(it) }
            lessonOpen?.let { BackToLesson(it, Modifier.padding(top = 10.dp).clip(R4.lg).background(C.primary.alpha(0.1f)).padding(horizontal = 10.dp)) }
        }
        Column(Modifier.padding(top = 24.dp), Arrangement.spacedBy(6.dp)) {
            more.forEach { link(it) }
            Row(Modifier.padding(10.dp, 28.dp, 10.dp, 0.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(C.primary.alpha(0.1f), R4.full), Alignment.Center) { Txt(name.take(1).uppercase(), T.xs.semibold.primary) }; Txt(name, T.of(13, 19.5).semibold, lines = 1)
            }
        }
    }
}
@Composable
private fun BackToLesson(lesson: Screen, modifier: Modifier) { val nav = LocalNav.current; TextLink(t("lessonLive.backToLesson"), Icons.NotebookPen, modifier.fillMaxWidth()) { nav.leave { nav.go(lesson) } } }

@Composable
private fun BoxScope.BottomBar(places: List<Place>, more: List<Place>) {
    val nav = LocalNav.current; val gone = navGone
    val slide by animateDpAsState(if (gone) 200.dp else 0.dp, tween(300))
    if (gone && slide == 200.dp) return
    val main = t("nav.main")
    val spot = @Composable { place: Place, on: Boolean, press: () -> Unit ->
        Box(Modifier.fillMaxSize().press(onClick = press).semantics { selected = on }, Alignment.Center) {
            if (on) Box(Modifier.align(Alignment.TopCenter).size(34.dp, 3.dp).background(C.primary, RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)))
            ProvideTextStyle(if (on) T.xs.semibold.primary else T.xs.muted) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box { Ic(place.icon, 21.dp); if (place.badge > 0) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-2).dp).size(12.dp).background(C.card, R4.full).padding(2.dp).background(C.primary, R4.full).label(t("diary.homework", "count" to place.badge))) }
                    Txt(place.short, shrink = true)
                }
            }
        }
    }
    Column(Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, slide.roundToPx()) }.fillMaxWidth().background(C.card).ruleTop().windowInsetsPadding(edges.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).padding(horizontal = 8.dp).semantics { isTraversalGroup = true; contentDescription = main }) {
        lessonOpen?.let { BackToLesson(it, Modifier.padding(horizontal = 12.dp)) }
        Row(Modifier.height(72.dp)) {
            places.forEach { place -> Box(Modifier.weight(1f)) { spot(place, place.tab == nav.tab) { nav.show(place.tab) } } }
            var open by remember { mutableStateOf(false) }
            Box(Modifier.weight(1f)) {
                spot(Place(nav.tab, Icons.MoreHorizontal, t("nav.more")), more.any { it.tab == nav.tab }) { open = true }
                if (open) Popover({ open = false }, Align.end, up = true, width = 208.dp, pad = 4.dp, title = t("nav.more")) {
                    more.forEach { place ->
                        val on = place.tab == nav.tab
                        MenuRow({ open = false; nav.show(place.tab) }, Modifier.clip(R4.md).background(if (on) C.primary.alpha(0.1f) else Color.Transparent).semantics { selected = on }) { ProvideTextStyle(if (on) T.sm.primary else T.sm) { Ic(place.icon); Txt(place.text) } }
                    }
                }
            }
        }
    }
}
