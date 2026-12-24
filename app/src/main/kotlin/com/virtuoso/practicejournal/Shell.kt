package com.virtuoso.practicejournal

import android.Manifest
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.ui.Align
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.MenuRow
import com.virtuoso.practicejournal.core.ui.Nav
import com.virtuoso.practicejournal.core.ui.Popover
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Toaster
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.Visit
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.followDay
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.raised
import com.virtuoso.practicejournal.core.ui.rememberNav
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.LiveLesson
import com.virtuoso.practicejournal.data.extendSchedule
import com.virtuoso.practicejournal.data.homeworkToPlan
import com.virtuoso.practicejournal.data.lessonAt
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.feature.reminders.arm
import com.virtuoso.practicejournal.feature.reminders.mayNotify
import com.virtuoso.practicejournal.feature.reminders.notices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Place(val screen: Screen, val icon: Char, val text: String, val short: String = text, val badge: Int = 0, val here: (Screen) -> Boolean)

val toPlan: List<Assignment> @Composable get() = live { homeworkToPlan() }

private var navHidden by mutableStateOf(false)
/** What the bottom navigation covers now. */
private val navHeight get() = @Composable { if (wide || navGone) 0.dp else if (lessonOpen != null) 116.dp else 72.dp }
private val navGone: Boolean @Composable get() = navHidden || typing || LocalNav.current.screen.let { it is Screen.Log || it is Screen.NewTask || it is Screen.EditTask || it is Screen.BulkTasks || it is Screen.LiveLesson }
private val typing: Boolean @Composable get() = WindowInsets.ime.getBottom(LocalDensity.current) > 0
/** The lesson being taken, to go back to it. One deleted since is dropped, never linked to. */
private val lessonOpen: Screen.LiveLesson? @Composable get() {
    val lesson = live { liveLesson.address?.let(::lessonAt)?.takeIf { (it.lesson == null || lessons[it.lesson] != null) && (it.recurrence == null || recurrences[it.recurrence]?.active == true) } }
    LaunchedEffect(lesson) { if (lesson == null && liveLesson.address != null) liveLesson.clear() }
    return lesson.takeIf { LocalNav.current.screen !is Screen.LiveLesson }
}
val Screen.LiveLesson.address get() = "/lessons/live?" + listOfNotNull(lesson?.let { "lesson=$it" }, recurrence?.let { "recurrence=$it" }, subject?.let { "subject=$it" }, date?.let { "date=$it" }).joinToString("&")
private fun lessonAt(address: String) = address.substringAfter('?', "").split('&').associate { it.substringBefore('=') to it.substringAfter('=', "") }.let { Screen.LiveLesson(it["lesson"]?.toIntOrNull(), it["recurrence"]?.toIntOrNull(), it["subject"]?.toIntOrNull(), it["date"]) }

/** Leaving the app takes a second press of the back button. */
@Composable
fun ExitGuard(on: Boolean) {
    var exiting by remember { mutableStateOf(false) }
    BackHandler(on && !exiting) { toast(t("toast.pressBackAgainToExit"), 2000); exiting = true }
    LaunchedEffect(exiting) { if (exiting) { delay(2000); exiting = false } }
}

@Composable
fun AppShell(nav: Nav = rememberNav()) = androidx.compose.runtime.CompositionLocalProvider(LocalNav provides nav) {
    val homework = toPlan.size
    val today = Place(Screen.Today(), Icons.CalendarDays, t("nav.today")) { it is Screen.Today || it is Screen.Log }
    val plan = Place(Screen.Plan(), Icons.ListChecks, t("nav.plan"), t("nav.planShort")) { it is Screen.Plan || it is Screen.NewTask || it is Screen.BulkTasks || it is Screen.EditTask || it is Screen.Routine }
    val library = Place(Screen.Library, Icons.BookMarked, t("nav.library")) { it is Screen.Library || it is Screen.Item || it is Screen.Section || it is Screen.Collections || it is Screen.OneCollection || it is Screen.Repertoire || it is Screen.Event || it is Screen.Readiness }
    val lessons = Place(Screen.Lessons, Icons.GraduationCap, t("nav.lessons"), badge = homework) { it is Screen.Lessons || it is Screen.LiveLesson || it is Screen.Homework }
    val progress = Place(Screen.Progress, Icons.BarChart, t("nav.progress")) { it is Screen.Progress || it is Screen.History || it is Screen.OneSession }
    val more = listOf(
        Place(Screen.StudySetup(), Icons.Shapes, t("nav.studySetup")) { it is Screen.StudySetup }, Place(Screen.Print(), Icons.Printer, t("nav.weeklySummary")) { it is Screen.Print },
        Place(Screen.Settings(), Icons.Settings, t("nav.settings")) { it is Screen.Settings },
    )
    ExitGuard(nav.visits.size == 1)
    LaunchedEffect(nav.visits.last()) { navHidden = false }
    LaunchedEffect(Unit) { while (true) { delay(60_000); followDay() } }
    LifecycleResumeEffect(Unit) { followDay(); try { db.extendSchedule() } catch (e: Exception) { android.util.Log.w("Virtuoso", e) }; onPauseOrDispose { } }
    Notices()

    Row(Modifier.fillMaxSize().background(C.background)) {
        if (wide) Sidebar(listOf(today, plan, library, lessons, progress), more)
        Box(Modifier.weight(1f)) {
            NavDisplay(
                nav.visits, onBack = { nav.back() }, entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                transitionSpec = { EnterTransition.None togetherWith ExitTransition.None }, popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None }, predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            ) { visit -> NavEntry(visit, (visit as Visit).key) { Show(visit.screen) } }
            if (!wide) BottomBar(listOf(plan, lessons, today, library), listOf(progress) + more)
            Toaster()
        }
    }
}

/** Keeps the phone's reminders and alerts in step with the journal; asks to show them once there is one to show. */
@Composable
private fun Notices() {
    val context = LocalContext.current; val notices = live { notices() }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(notices) { withContext(Dispatchers.Default) { context.arm(notices) } }
    LaunchedEffect(notices.isEmpty()) { if (notices.isNotEmpty() && !context.mayNotify) ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
}

@Composable
private fun Sidebar(main: List<Place>, more: List<Place>) {
    val nav = LocalNav.current; val roomy = LocalWindow.current.width >= 1151.dp
    val words = if (roomy) T.sm.medium else T.of(13, 19.5).medium
    val link = @Composable { place: Place ->
        val on = place.here(nav.screen)
        Row(Modifier.fillMaxWidth().clip(R4.lg).background(if (on) C.primary.alpha(0.1f) else androidx.compose.ui.graphics.Color.Transparent).press { nav.go(place.screen) }.semantics { selected = on }.heightIn(min = 46.dp).padding(horizontal = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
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
            val name = live { profile?.name }.orEmpty()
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
    val spot = @Composable { place: Place, on: Boolean, press: () -> Unit ->
        Box(Modifier.fillMaxSize().press(onClick = press).semantics { selected = on }, Alignment.Center) {
            if (on) Box(Modifier.align(Alignment.TopCenter).size(34.dp, 3.dp).background(C.primary, RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)))
            ProvideTextStyle(if (on) T.xs.semibold.primary else T.xs.muted) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box { Ic(place.icon, 21.dp); if (place.badge > 0) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-2).dp).size(12.dp).background(C.card, R4.full).padding(2.dp).background(C.primary, R4.full).label(t("diary.homework", "count" to place.badge))) }
                    Txt(place.short, lines = 1)
                }
            }
        }
    }
    Column(Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, slide.roundToPx()) }.fillMaxWidth().background(C.card).ruleTop().navigationBarsPadding().padding(horizontal = 8.dp).semantics { isTraversalGroup = true; contentDescription = t("nav.main") }) {
        lessonOpen?.let { BackToLesson(it, Modifier.padding(horizontal = 12.dp)) }
        Row(Modifier.height(72.dp)) {
            places.forEach { place -> Box(Modifier.weight(1f)) { spot(place, place.here(nav.screen)) { nav.go(place.screen) } } }
            var open by remember { mutableStateOf(false) }
            Box(Modifier.weight(1f)) {
                spot(Place(nav.screen, Icons.MoreHorizontal, t("nav.more")) { false }, more.any { it.here(nav.screen) }) { open = true }
                if (open) Popover({ open = false }, Align.end, up = true, width = 208.dp, pad = 4.dp, title = t("nav.more")) {
                    more.forEach { place ->
                        val on = place.here(nav.screen)
                        MenuRow({ open = false; nav.go(place.screen) }, Modifier.clip(R4.md).background(if (on) C.primary.alpha(0.1f) else androidx.compose.ui.graphics.Color.Transparent).semantics { selected = on }) { ProvideTextStyle(if (on) T.sm.primary else T.sm) { Ic(place.icon); Txt(place.text) } }
                    }
                }
            }
        }
    }
}

/** A screen's content in its column, scrolled as one, and the bar with its main actions pinned over it (`over`: another strip, given its place). `narrow`: for screens read as a text or filled as a form. */
@Composable
fun Page(narrow: Boolean = false, bar: (@Composable RowScope.() -> Unit)? = null, over: (@Composable (Modifier) -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    val scroll = rememberScrollState(); val window = LocalWindow.current; val density = LocalDensity.current
    LaunchedEffect(scroll) {
        var last = scroll.value; val step = with(density) { 6.dp.roundToPx() }; val top = with(density) { 80.dp.roundToPx() }
        snapshotFlow { scroll.value }.collect { y -> if (y < top || y - last < -step) navHidden = false else if (y - last > step) navHidden = true; last = y }
    }
    val side = if (window.width >= 1151.dp) 36.dp else if (wide) 28.dp else 14.dp
    // What gets the focus scrolls to above the pinned bar, not behind it.
    val covered = with(density) { if (bar == null && over == null) 0f else (88.dp + if (typing) 0.dp else navHeight()).toPx() }; val usual = LocalBringIntoViewSpec.current
    val clear = remember(covered) { object : BringIntoViewSpec { override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = usual.calculateScrollDistance(offset, size, containerSize - covered) } }
    CompositionLocalProvider(LocalBringIntoViewSpec provides clear) { Box(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(scroll), Alignment.TopCenter) { CompositionLocalProvider(LocalBringIntoViewSpec provides usual) {
        Column(
            Modifier.widthIn(max = (if (narrow) 768.dp else 1200.dp) + side * 2).fillMaxWidth().padding(side, if (wide) 28.dp else 16.dp).then(if (typing) Modifier.padding(bottom = 80.dp) else Modifier.navigationBarsPadding().padding(bottom = if (wide) (if (bar == null) 36.dp else 84.dp) else (if (lessonOpen != null) 140.dp else 96.dp) + if (bar == null) 0.dp else 56.dp)),
            content = content,
        )
    } } }
    val place = Modifier.align(Alignment.BottomCenter).then(if (typing) Modifier.imePadding().padding(bottom = 8.dp) else Modifier.navigationBarsPadding().padding(bottom = 12.dp + navHeight()))
    over?.invoke(place); if (bar != null) ActionBar(place, bar)
}
/** A strip of paper lying over the page. */
@Composable
fun Modifier.floating() = raised().clip(R4.lg).background(C.card).border(1.dp, C.mutedForeground.alpha(0.4f), R4.lg)
/** The save and cancel bar that stays on screen. */
@Composable
fun ActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier.padding(horizontal = if (wide) 32.dp else 8.dp).fillMaxWidth().floating().padding(if (wide) 12.dp else 8.dp),
    Arrangement.spacedBy(8.dp, Alignment.End), Alignment.CenterVertically, content,
)
