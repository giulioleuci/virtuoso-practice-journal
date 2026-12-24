package com.virtuoso.practicejournal

import android.Manifest
import android.provider.Settings
import android.util.Log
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.ui.Align
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.ExitGuard
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalBarHeight
import com.virtuoso.practicejournal.core.ui.LocalLeaving
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.MenuRow
import com.virtuoso.practicejournal.core.ui.Nav
import com.virtuoso.practicejournal.core.ui.Popover
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Theme
import com.virtuoso.practicejournal.core.ui.Toaster
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.Visit
import com.virtuoso.practicejournal.core.ui.alpha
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
import com.virtuoso.practicejournal.feature.reminders.arm
import com.virtuoso.practicejournal.feature.reminders.domain.Notice
import com.virtuoso.practicejournal.feature.reminders.mayNotify
import com.virtuoso.practicejournal.feature.settings.ui.Onboarding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Place(val screen: Screen, val icon: Char, val text: String, val short: String = text, val badge: Int = 0, val here: (Screen) -> Boolean)

private val lessonOpen: Screen.LiveLesson? @Composable get() = openLesson.takeIf { LocalNav.current.screen !is Screen.LiveLesson }

/** The whole app over `graph`. `nav`: made anew when the first launch ends. */
@Composable
fun Virtuoso(graph: AppGraph, nav: @Composable () -> Nav = { rememberNav() }) = Provide(graph) { Theme { if (graph.shell.isOnboarded) AppShell(graph.shell, nav()) else Onboarding() } }

@Composable
private fun AppShell(shell: ShellModel, nav: Nav) = CompositionLocalProvider(LocalNav provides nav) { CompositionLocalProvider(LocalBarHeight provides if (lessonOpen != null) 116.dp else 72.dp) {
    val teaching = LocalLessons.current
    val today = Place(Screen.Today(), Icons.CalendarDays, t("nav.today")) { it is Screen.Today || it is Screen.Log }
    val plan = Place(Screen.Plan(), Icons.ListChecks, t("nav.plan"), t("nav.planShort")) { it is Screen.Plan || it is Screen.NewTask || it is Screen.BulkTasks || it is Screen.EditTask || it is Screen.Routine }
    val library = Place(Screen.Library, Icons.BookMarked, t("nav.library")) { it is Screen.Library || it is Screen.Item || it is Screen.Section || it is Screen.Collections || it is Screen.OneCollection || it is Screen.Repertoire || it is Screen.Event || it is Screen.Readiness }
    val lessons = Place(Screen.Lessons, Icons.GraduationCap, t("nav.lessons"), badge = teaching.toPlan.size) { it is Screen.Lessons || it is Screen.LiveLesson || it is Screen.Homework }.takeIf { teaching.shown }
    val progress = Place(Screen.Progress, Icons.BarChart, t("nav.progress")) { it is Screen.Progress || it is Screen.History || it is Screen.OneSession }
    val more = listOf(
        Place(Screen.StudySetup(), Icons.Shapes, t("nav.studySetup")) { it is Screen.StudySetup }, Place(Screen.Print(), Icons.Printer, t("nav.weeklySummary")) { it is Screen.Print },
        Place(Screen.Settings(), Icons.Settings, t("nav.settings")) { it is Screen.Settings },
    )
    ExitGuard(nav.visits.size == 1)
    LaunchedEffect(shell.hiddenFeatures) { nav.forget(shell.hiddenFeatures) }
    LaunchedEffect(nav.visits.last()) { nav.barHidden = false }
    LaunchedEffect(Unit) { while (true) { delay(60_000); shell.follow() } }
    LaunchedEffect(shell.asked) { shell.asked?.let { nav.open(it); shell.asked = null } }
    LifecycleResumeEffect(Unit) { shell.resume(); onPauseOrDispose { } }
    Notices(shell.notices)

    Row(Modifier.fillMaxSize().background(C.background)) {
        if (wide) Sidebar(shell.name, listOfNotNull(today, plan, library, lessons, progress), more)
        Box(Modifier.weight(1f)) {
            NavDisplay(
                nav.visits, onBack = { nav.back() }, entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                transitionSpec = { turn(1) }, popTransitionSpec = { turn(-1) }, predictivePopTransitionSpec = { turn(-1) },
            ) { visit -> NavEntry(visit, (visit as Visit).key) {
                val leaving = visit != nav.visits.last()
                CompositionLocalProvider(LocalLeaving provides leaving) { Box(if (leaving) Modifier.deaf() else Modifier) { Show(visit.screen) } }
            } }
            if (!wide) BottomBar(listOfNotNull(plan, lessons, today, library), listOf(progress) + more)
            Toaster()
        }
    }
} }

/** A page gives way to another: the old one fades, then the new one comes in from the side it lies on (1 ahead, -1 behind). The phone's "Remove animations" leaves only the change. Short, as the page left lies deaf over the next one until all of it has ended. */
private fun turn(side: Int) = slideInHorizontally(tween(200)) { side * it / 12 } + fadeIn(tween(160, 40)) togetherWith slideOutHorizontally(tween(200)) { -side * it / 12 } + fadeOut(tween(90))
/** Takes no more taps: a second one on a page already left would save or go back twice. */
private fun Modifier.deaf() = pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } }

/** Keeps the phone's reminders and alerts in step with the journal; asks to show them once there is one to show. */
@Composable
private fun Notices(notices: List<Notice>) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(notices) { withContext(Dispatchers.Default) { context.arm(notices) } }
    LaunchedEffect(notices.isEmpty()) { if (notices.isNotEmpty() && !context.mayNotify) ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
}

@Composable
private fun Sidebar(name: String, main: List<Place>, more: List<Place>) {
    val nav = LocalNav.current; val roomy = LocalWindow.current.width >= 1151.dp
    val words = if (roomy) T.sm.medium else T.of(13, 19.5).medium
    val link = @Composable { place: Place ->
        val on = place.here(nav.screen)
        Row(Modifier.fillMaxWidth().clip(R4.lg).background(if (on) C.primary.alpha(0.1f) else Color.Transparent).press { nav.go(place.screen) }.semantics { selected = on }.heightIn(min = 46.dp).padding(horizontal = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            ProvideTextStyle(if (on) words.primary else words.muted) {
                Ic(place.icon, 20.dp); Txt(place.text, modifier = Modifier.weight(1f))
                if (place.badge > 0) Box(Modifier.background(C.primary, R4.sm).widthIn(min = 20.dp).padding(6.dp, 1.dp).label(t("diary.homework", "count" to place.badge)), Alignment.Center) { Txt("${place.badge}", T.xs.num.semibold.copy(color = C.onPrimary)) }
            }
        }
    }
    val lineEnd = Modifier.drawBehind { drawLine(C.border, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx()) }
    Column(
        Modifier.width(if (LocalWindow.current.width >= 1600.dp) 250.dp else if (roomy) 208.dp else 195.dp).fillMaxHeight().then(lineEnd).verticalScroll(rememberScrollState()).heightIn(min = LocalWindow.current.height)
            .systemBarsPadding().padding(if (roomy) 20.dp else 12.dp, 28.dp, if (roomy) 20.dp else 12.dp, 20.dp).semantics { isTraversalGroup = true },
        Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.padding(start = 10.dp, bottom = 30.dp).heightIn(min = 44.dp).press { nav.go(Screen.Today()) }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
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
private fun BackToLesson(lesson: Screen, modifier: Modifier) { val nav = LocalNav.current; TextLink(t("lessonLive.backToLesson"), Icons.NotebookPen, modifier.fillMaxWidth()) { nav.go(lesson) } }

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
    Column(Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, slide.roundToPx()) }.fillMaxWidth().background(C.card).ruleTop().navigationBarsPadding().padding(horizontal = 8.dp).semantics { isTraversalGroup = true; contentDescription = main }) {
        lessonOpen?.let { BackToLesson(it, Modifier.padding(horizontal = 12.dp)) }
        Row(Modifier.height(72.dp)) {
            places.forEach { place -> Box(Modifier.weight(1f)) { spot(place, place.here(nav.screen)) { nav.go(place.screen) } } }
            var open by remember { mutableStateOf(false) }
            Box(Modifier.weight(1f)) {
                spot(Place(nav.screen, Icons.MoreHorizontal, t("nav.more")) { false }, more.any { it.here(nav.screen) }) { open = true }
                if (open) Popover({ open = false }, Align.end, up = true, width = 208.dp, pad = 4.dp, title = t("nav.more")) {
                    more.forEach { place ->
                        val on = place.here(nav.screen)
                        MenuRow({ open = false; nav.go(place.screen) }, Modifier.clip(R4.md).background(if (on) C.primary.alpha(0.1f) else Color.Transparent).semantics { selected = on }) { ProvideTextStyle(if (on) T.sm.primary else T.sm) { Ic(place.icon); Txt(place.text) } }
                    }
                }
            }
        }
    }
}
