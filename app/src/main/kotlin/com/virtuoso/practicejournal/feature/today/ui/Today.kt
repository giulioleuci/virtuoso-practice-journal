package com.virtuoso.practicejournal.feature.today.ui

import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.QuotePool
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.nearDate
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.pickQuote
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planTempoLabel
import com.virtuoso.practicejournal.core.domain.sessionLabel
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.domain.weekdayName
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Dot
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.FirstOf
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalFeedback
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.ProgressBar
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.StandingRow
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.floating
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberTouch
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.soft
import com.virtuoso.practicejournal.core.ui.success
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.tint
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.unfold
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.core.ui.week
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.lessons.ui.LocalLessons
import com.virtuoso.practicejournal.feature.lessons.ui.address
import com.virtuoso.practicejournal.feature.lessons.ui.openLesson
import com.virtuoso.practicejournal.feature.maestro.ui.MaestroButton
import com.virtuoso.practicejournal.feature.metronome.ui.TunerSheet
import com.virtuoso.practicejournal.feature.planning.domain.SkipNotice
import com.virtuoso.practicejournal.feature.planning.domain.SkipShape
import com.virtuoso.practicejournal.feature.planning.domain.SkipStand
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.ui.MethodsHint
import com.virtuoso.practicejournal.feature.planning.ui.struck
import com.virtuoso.practicejournal.feature.practice.ui.LocalPractice
import com.virtuoso.practicejournal.feature.practice.ui.PracticeMode
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import com.virtuoso.practicejournal.feature.today.domain.DiaryOrder
import com.virtuoso.practicejournal.feature.today.state.DayView
import com.virtuoso.practicejournal.feature.today.state.TaskActions
import com.virtuoso.practicejournal.feature.today.state.TodayModels
import kotlinx.coroutines.delay

val LocalToday = staticCompositionLocalOf<TodayModels> { error("No models of the day") }

@Composable
fun TodayScreen(first: String?, startPractice: Int?) {
    val nav = LocalNav.current; val lang = i18n.lang; val models = LocalToday.current; val practice = LocalPractice.current; val actions = remember { models.actions() }; val day = rememberSerializable { mutableStateOf(DayView(first)) }.let { view -> remember { models.day(view) } }
    val profile = day.profile; val isToday = day.isToday; val tasks = day.all; val done = day.done; val shown = day.shown; val picked = day.picked; val pickedOpen = day.pickedOpen; val selecting = day.view.selecting; val sessionCount = day.sessionCount
    var practicing by rememberSaveable { mutableStateOf(startPractice) }; var tuning by remember { mutableStateOf(false) }; var deleting by remember { mutableStateOf(false) }
    SideEffect { models.order = day.view.order }
    LaunchedEffect(practice.resuming) { practice.resuming?.let { practicing = it; practice.resuming = null } }
    LaunchedEffect(models.start) { models.start?.let { practicing = it; models.start = null } }
    LaunchedEffect(practicing) { if (practicing != null) models.offering = false }
    val upNext = models.offered
    Page(over = { place ->
        if (upNext != null && day.completed == null && !selecting) NextBar(upNext, place, { models.offering = false }) { practicing = upNext.id }
        day.completed?.let { task -> key(task.id) { CompletionBar(task, place, { day.completed = null }, day::undoCompletion) { day.completed = null; nav.go(Screen.Log(task.id)) } } }
        if (selecting) FlowRow(place.padding(horizontal = 8.dp).widthIn(max = 760.dp).fillMaxWidth().floating().label(t("diary.selectionBar")).padding(14.dp, 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Txt(t("diary.selectedCount", "count" to picked.size), T.sm.num.semibold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Btn(t("common.all"), look = Look.ghost, size = Size.sm) { day.pickAll(true) }; Btn(t("common.none"), look = Look.ghost, size = Size.sm) { day.pickAll(false) } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Btn(t("diary.bulkComplete"), Icons.Check, size = Size.sm, enabled = pickedOpen.isNotEmpty()) { day.completePicked() }
                Btn(t("diary.bulkTomorrow"), Icons.ArrowRightCircle, look = Look.outline, size = Size.sm, enabled = pickedOpen.isNotEmpty()) { day.movePicked() }
                Btn({ deleting = true }, look = Look.outline, size = Size.sm, enabled = picked.isNotEmpty()) { Ic(Icons.Trash, color = C.destructive); Txt(t("common.delete"), LocalTextStyle.current.destructive) }
            }
        }
    }) {
        PageHeader(if (isToday) t("diary.hello", "name" to profile?.name.orEmpty()) else t("diary.dayTasks")) {
            if (tasks.isNotEmpty() || sessionCount > 0) Btn(t("diary.logSession"), Icons.BookPlus) { nav.go(Screen.Log()) }
            IconBtn(Icons.Metronome, t("practice.metronome"), look = Look.outline) { nav.go(Screen.Metronome) }
            IconBtn(Icons.AudioLines, t("tuner.title"), look = Look.outline) { tuning = true }
            if (isToday) MaestroButton { actions.advice = it }
        }
        if (day.lessonsToday.isNotEmpty()) Column(Modifier.padding(bottom = 24.dp), Arrangement.spacedBy(16.dp)) { day.lessonsToday.forEach { (rec, time, subject) -> LessonBanner(rec, time, subject) } }
        WeekStrip(day.date, Modifier.padding(bottom = 24.dp), day::pickDay)
        val main = @Composable { modifier: Modifier -> Column(modifier, Arrangement.spacedBy(24.dp)) {
            if (isToday && sessionCount == 1 && profile?.reminderEnabled == false) Btn(t("diary.setupReminder"), look = Look.outline) { nav.go(Screen.Settings("preferences")) }
            val homework = LocalLessons.current.toPlan.size
            if (homework > 0) Row(Modifier.fillMaxWidth().clip(R4.lg).background(C.warningSubtle).press { nav.go(Screen.Homework) }.padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Ic(Icons.ClipboardList, color = C.warning); Txt(t("diary.homework", "count" to homework), T.sm.num.medium.warning, Modifier.weight(1f)); Ic(Icons.ArrowRight, color = C.warning)
            }
            if (tasks.isNotEmpty() && done == tasks.size) FlowRow(Modifier.fillMaxWidth().clip(R4.lg).background(C.successSubtle).padding(16.dp, 12.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.BookPlus, 20.dp, C.success); Txt(t("toast.tasksBulkDone", "count" to tasks.size), T.sm.medium.success) }
                Btn({ nav.go(Screen.History()) }, look = Look.ghost, size = Size.sm) { Txt(t("diary.viewHistory"), LocalTextStyle.current.success); Ic(Icons.ArrowRight, 14.dp, C.success) }
            }
            Column {
                val lead = @Composable {
                    FlowRow(Modifier.fillMaxWidth(), if (tasks.isEmpty()) Arrangement.End else Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                        if (tasks.isNotEmpty()) Txt(t("diary.doneSummary", "done" to done, "total" to tasks.size), T.of(13, 19.5).num.muted)
                        if (!isToday) Btn(t("diary.backToToday"), look = Look.ghost, size = Size.sm) { day.pickDay(day.today) }
                        if (tasks.isNotEmpty()) Btn(t(if (selecting) "diary.selectDone" else "common.select"), if (selecting) Icons.Check else Icons.CheckSquare, Modifier.semantics { selected = selecting }, Look.ghost, Size.sm) { day.select(!selecting) }
                    }
                }
                val subject = day.view.subjectId; val filter = { id: Int? -> day.view = day.view.copy(subjectId = id) }
                if (tasks.isEmpty()) { if (!isToday) Box(Modifier.padding(bottom = 8.dp)) { lead() } } else FilterPanel(
                    lead = lead, active = listOfNotNull(subject?.let { ActiveFilter("${t("common.subject")}: ${day.subjectName(it)}") { filter(null) } }), onReset = { filter(null) }, results = shown.size,
                    sorting = { FilterSelect(t("diary.sortTasks"), day.view.order, listOf(DiaryOrder.routine to t("diary.sortRoutine"), DiaryOrder.skipped to t("diary.sortSkipped"), DiaryOrder.title to t("diary.sortTitle"), DiaryOrder.created to t("diary.sortCreated"))) { day.view = day.view.copy(order = it) } },
                    filters = if (day.present.size < 2) null else { { FilterSelect(t("common.subject"), subject, listOf(null to "${t("diary.allSubjects")} (${tasks.size})") + day.present.map { (s, count) -> s.id to "${s.name} ($count)" }, onChange = filter) } },
                )
                if (tasks.isNotEmpty()) ProgressBar(done.toFloat() / tasks.size, Modifier.padding(bottom = 12.dp).label(t("diary.doneSummary", "done" to done, "total" to tasks.size)), C.success, 6.dp)
                if (tasks.isEmpty() && sessionCount == 0) EmptyState(t("diary.firstTitle"), t("diary.firstHint"), action = t("diary.logSession"), actionIcon = Icons.BookPlus, onAction = { nav.go(Screen.Log()) }, secondary = t("diary.beginTask"), onSecondary = { nav.go(Screen.NewTask(day.date)) })
                else if (tasks.isEmpty()) EmptyState(hint = t("diary.empty"), action = t("diary.beginTask"), onAction = { nav.go(Screen.NewTask(day.date)) })
                else if (shown.isEmpty()) Txt(t("common.noResults"), T.sm.muted.center, Modifier.fillMaxWidth().padding(vertical = 24.dp))
                else {
                    val groups = day.groups
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) { groups.forEach { (of, items) ->
                        Column {
                            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Dot(of.tint); Heading(of?.name ?: t("diary.otherSubject"), T.xl.serif.semibold) }
                                if (groups.size > 1) Txt(t("diary.groupProgress", "done" to items.count { it.done }, "total" to items.size), T.xs.num.muted)
                            }
                            Ruled(items) { task -> key(task.id) {
                                TaskRow(task, actions, selecting, task in picked, { day.pick(task, it) }, { practicing = task.id }, { day.toggle(task) }, day.routineOf(task)) {
                                    day.progressOf(task)?.let { StandingRow(it) }
                                    val skip = day.skipOf(task); val answers = day.hasAnswers(task)
                                    if (skip != null || answers) FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically, maxItemsInEachRow = if (wide) 2 else 1) {
                                        skip?.let { SkipBadge(it) }
                                        if (answers) TextLink(t("teacherAnswers.openLabel"), Icons.MessageSquareQuote, style = T.xs.medium.primary) { actions.answers = task }
                                    }
                                    day.hintsFor(task)?.let { MethodsHint(task, it) }
                                }
                            } }
                        }
                    } }
                }
            }
            val free = day.free
            if (free.isNotEmpty()) Column { SectionHeader(t("diary.freeSessions")); Ruled(free) { s ->
                Row(Modifier.fillMaxWidth().press { nav.go(Screen.OneSession(s.id)) }.heightIn(min = 44.dp).padding(vertical = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Txt(s.snapshot?.taskTitle ?: t("logPage.free"), T.sm.medium, Modifier.weight(1f, false)); Txt(sessionLabel(s.marks, i18n.lang), T.xs.num.primary, Modifier.padding(start = 12.dp)) }
            } }
            if (isToday) Missed(actions)
        } }
        val aside = @Composable { modifier: Modifier -> Column(modifier, Arrangement.spacedBy(if (LocalWindow.current.width >= 900.dp) 32.dp else 24.dp)) {
            val run = day.streak
            if (run.streak > 0) Column {
                Heading(t("diary.continuity"), T.sm.medium.muted, Modifier.padding(bottom = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Txt(t("common.daysShort", "count" to run.streak), T.xl.num.semibold, Modifier.alignByBaseline()); if (run.best > run.streak) Txt("· ${t("diary.bestStreak", "count" to run.best)}", T.xs.muted, Modifier.alignByBaseline()) }
                Row(Modifier.heightIn(min = 44.dp).press { nav.go(Screen.Progress) }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Txt(t("nav.progress"), T.of(13, 19.5).medium.primary); Ic(Icons.ArrowRight, 14.dp, C.primary) }
            }
            if (profile?.hideHeroQuote != true) { val quote = remember(lang, day.today) { pickQuote(QuotePool.practice, lang, day.today) }; Column(Modifier.fillMaxWidth().ruleTop().padding(top = 20.dp)) { Txt("“${quote.text}”", T.of(20, 27.5, Fonts.serif, C.foreground.alpha(0.8f)).italic); Txt(quote.author, T.xs.muted, Modifier.padding(top = 6.dp)) } }
        } }
        if (LocalWindow.current.width >= 1151.dp) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { main(Modifier.weight(1f)); aside(Modifier.width(300.dp)) } else { main(Modifier); aside(Modifier.padding(top = 32.dp)) }
    }

    val practiced by remember(practicing) { day.task(practicing) }
    practiced?.let { task -> PracticeMode(task, { practicing = null }, { practicing = null; nav.go(Screen.Log(task.id, fromPractice = true)) }, if (day.hasAnswers(task)) { { actions.answers = task } } else null) }
    if (tuning) TunerSheet { tuning = false }
    TaskDialogs(actions) { practicing = it }
    if (deleting) ConfirmDialog(t("diary.bulkDeleteTitle"), t("diary.bulkDeleteDesc"), { deleting = false }) { day.removePicked() }
    day.reopening?.let { task -> ConfirmDialog(t("dialog.markNotDone"), t("dialog.markNotDoneDesc"), { day.reopening = null }, t("dialog.reopen")) { day.reopen(task) } }
}

/** After a log with no summary: the next task in line, or back to the day. */
@Composable
private fun NextBar(task: Task, modifier: Modifier, onClose: () -> Unit, onStart: () -> Unit) {
    // The messages move up, so that the one about the saved session does not cover the bar.
    val feedback = LocalFeedback.current; DisposableEffect(feedback) { feedback.lifted = true; onDispose { feedback.lifted = false } }
    Row(modifier.padding(horizontal = 8.dp).widthIn(max = 560.dp).fillMaxWidth().floating().padding(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Btn(t("queue.next", "task" to task.title), Icons.Play, Modifier.weight(1f), onClick = onStart)
        Btn(t("common.close"), look = Look.ghost, onClick = onClose)
    }
}

/** One task: start and done, its name, which opens the detail, and the menu with all the rest. Phones start it from the left, under the thumb; wide screens from the right. */
@Composable
private fun TaskRow(task: Task, actions: TaskActions, selecting: Boolean, picked: Boolean, onPick: (Boolean) -> Unit, onPractice: () -> Unit, onDone: () -> Unit, routine: String?, notes: @Composable () -> Unit) {
    val wide = wide
    val touch = rememberTouch(); val done = { if (!task.done) touch(HapticFeedbackType.Confirm); onDone() }
    val tick = @Composable {
        if (selecting) CheckBox(picked, onPick, label = t("diary.selectTask", "title" to task.title))
        else Box(Modifier.size(if (wide) 24.dp else 32.dp).background(if (task.done) C.success else Color.Transparent, R4.full).border(2.dp, if (task.done) C.success else C.mutedForeground, R4.full).press(t(if (task.done) "diary.markNotDone" else "tasks.markDone"), round = true, onClick = done), Alignment.Center) { if (task.done) Ic(Icons.Check, 14.dp, C.onPrimary) }
    }
    val start = @Composable { if (!selecting && !task.done) "${t("diary.startPractice")}: ${task.title}".let { label ->
        if (wide) IconBtn(Icons.Play, label, look = Look.outline, onClick = onPractice) else Box(Modifier.size(32.dp).background(C.primary, R4.full).press(label, round = true, onClick = onPractice), Alignment.Center) { Ic(Icons.Play, color = C.onPrimary) }
    } }
    // The buttons are taller than the line they stand on.
    val beside = Modifier.height(24.dp).wrapContentHeight(unbounded = true)
    val title = @Composable { Txt(task.title, T.of(16, 22).medium.struck(task.done), Modifier.press { if (selecting) onPick(!picked) else actions.reading = task.id }) }; val from = @Composable { if (routine != null) Txt("${t("diary.routine")}: $routine", T.xs.muted) }
    Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 14.dp else 12.dp), Arrangement.spacedBy(12.dp)) {
        if (!wide) Column(Modifier.widthIn(min = 32.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { start(); tick() } else Box(Modifier.width(24.dp)) { tick() }
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            if (wide) Names(title, from) else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { title(); from() }; if (!selecting) Box(beside) { TaskMenu(task, actions) } }
            notes()
        }
        if (wide && !selecting) Row(beside, Arrangement.spacedBy(4.dp)) { start(); TaskMenu(task, actions) }
    }
}
/** A title and, at the end of its row, where it comes from: each as wide as its words, and only what does not fit goes on a second line. */
@Composable
private fun Names(title: @Composable () -> Unit, from: @Composable () -> Unit) = Layout({ Box { title() }; Box { from() } }, Modifier.fillMaxWidth()) { (name, origin), limits ->
    val room = limits.maxWidth - 12.dp.roundToPx(); val end = origin.measure(Constraints(maxWidth = maxOf(room - name.maxIntrinsicWidth(Constraints.Infinity), room * 2 / 5)))
    val start = name.measure(Constraints(maxWidth = if (end.width == 0) limits.maxWidth else room - end.width)); val drop = if (end.width == 0) 0 else start[FirstBaseline] - end[FirstBaseline]
    layout(limits.maxWidth, maxOf(start.height, drop + end.height)) { start.place(0, 0); end.place(limits.maxWidth - end.width, drop) }
}
@Composable
private fun LessonBanner(rec: LessonRecurrence, time: String, subject: String?) = Column(Modifier.fillMaxWidth().soft().clip(R4.lg).background(C.infoSubtle).padding(if (wide) 24.dp else 16.dp)) {
    val nav = LocalNav.current; val lesson = Screen.LiveLesson(recurrence = rec.id, date = today())
    Heading(rec.teacher.orNull()?.let { t("diary.lessonTodayWith", "teacher" to it) } ?: t("diary.lessonToday"), T.sm.semibold.copy(color = C.info))
    Txt(listOfNotNull(subject, time).joinToString(" · "), T.sm.copy(color = C.info), Modifier.padding(top = 4.dp))
    // Resumes only this slot's lesson; any other lesson in progress is reached through the shell.
    FlowRow(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        Btn({ nav.go(lesson) }) { Txt(t(if (openLesson?.address == lesson.address) "lessonLive.resume" else "lessonLive.start")); Ic(Icons.ArrowRight, 14.dp) }
        Btn(t("lessons.prepare"), Icons.ListChecks, look = Look.outline) { nav.go(Screen.PrepareLesson(rec.id, lesson.date!!)) }
    }
}

/** The last days' tasks left behind, to move to today or set aside, and the ones set aside. */
@Composable
private fun Missed(actions: TaskActions) {
    val models = LocalToday.current; val model = remember { models.missed() }; val lang = i18n.lang; val today = today(); val missed = model.missed; val picked = model.picked; val ignored = model.ignored
    if (missed.isNotEmpty()) Column {
        SectionHeader(t("diary.unfinished")) { Txt(t("diary.fromLastDays", "count" to model.days), T.xs.num.muted) }
        if (missed.size > 1) Column(Modifier.padding(bottom = 12.dp).fillMaxWidth().ruleTop().ruleBottom().padding(vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
            CheckBox(picked.size == missed.size, { model.pickAll(picked.size < missed.size) }, text = t("diary.selectAll", "count" to missed.size), partial = picked.isNotEmpty() && picked.size < missed.size)
            if (picked.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(t("diary.moveSelected", "count" to picked.size), Icons.ArrowRightCircle, size = Size.sm) { model.movePicked() }
                Btn(t("diary.archiveSelected"), Icons.EyeOff, look = Look.outline, size = Size.sm) { model.ignorePicked() }
            }
        }
        FirstOf(missed, 4) { page -> Ruled(page) { task -> key(task.id) {
            Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 14.dp else 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                CheckBox(task in picked, { model.pick(task, it) }, label = t("diary.selectTask", "title" to task.title))
                Column(Modifier.weight(1f)) {
                    Txt(task.title, T.sm.medium, Modifier.press { actions.reading = task.id })
                    FlowRow(Modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) { SubjectDot(model.subjectOf(task)); Txt(nearDate(task.date, lang, today), T.xs.num.muted); planTempoLabel(task.plan)?.let { Txt(it, T.xs.num.muted) } }
                }
                Btn(t("common.today"), Icons.ArrowRightCircle, look = Look.outline, size = Size.sm, label = t("diary.moveToToday")) { model.move(task) }
                IconBtn(Icons.EyeOff, t("common.ignore")) { actions.ignore(task) }
            }
        } } }
    }
    if (ignored.isNotEmpty()) Column(Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp)) {
        var open by remember { mutableStateOf(false) }
        Row(Modifier.heightIn(min = 44.dp).unfold(open) { open = !open }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ic(Icons.EyeOff, color = C.mutedForeground); Txt(t("diary.ignored", "count" to ignored.size), T.sm.muted) }
        if (open) FirstOf(ignored, 5) { page -> Ruled(page, Modifier.padding(top = 12.dp)) { task ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Txt(task.title, T.sm.medium); Txt(listOfNotNull(nearDate(task.date, lang, today), planTempoLabel(task.plan)).joinToString(" · "), T.xs.num.muted) }
                Btn(t("diary.unignore"), Icons.RotateCcw, size = Size.sm) { model.restore(task) }
            }
        } }
    }
}

/** The week of the chosen date, full width; a dot marks the days that have tasks. */
@Composable
private fun WeekStrip(date: String, modifier: Modifier, onSelect: (String) -> Unit) {
    val lang = i18n.lang; val start = weekKey(date, week()[0]); val models = LocalToday.current; val busy by remember(start) { models.busyDays(start) }
    @Composable fun arrow(icon: Char, label: String, days: Int) = Box(Modifier.size(32.dp, 48.dp).clip(R4.lg).press(label) { onSelect(shiftDay(date, days)) }, Alignment.Center) { Ic(icon, color = C.mutedForeground) }
    Row(modifier.fillMaxWidth().label(t("week.label")), verticalAlignment = Alignment.CenterVertically) {
        arrow(Icons.ChevronLeft, t("week.prev"), -7)
        Cells((0..6).map { shiftDay(start, it) }, 7, Modifier.weight(1f), 4.dp) { d ->
            val on = d == date
            Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(R4.lg).background(if (on) C.primary else Color.Transparent).press(formatDate(d, lang, DateStyle.weekdayLong) + if (d in busy) ", ${t("week.hasTasks")}" else "") { onSelect(d) }.semantics { selected = on }.padding(vertical = 4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Txt(weekdayName(weekday(d), lang).replaceFirstChar(Char::uppercase), T.xs.center.copy(color = if (on) C.onPrimary else C.mutedForeground), shrink = true)
                Txt("${day(d).dayOfMonth}", T.of(16, 20).num.medium.copy(color = if (on) C.onPrimary else C.foreground)); Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (d !in busy) Color.Transparent else if (on) C.onPrimary else C.primary, R4.full))
            }
        }
        arrow(Icons.ChevronRight, t("week.next"), 7)
    }
}

/** Symbol, dots and colour of a notice each say one thing: what was skipped (all, a part, or both over the days), how many times in a row, and whether it is planned today, is not, or was made up for. */
@Composable
private fun SkipSign(notice: SkipNotice, ink: Color) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    Canvas(Modifier.size(12.dp)) {
        val line = 1.5.dp.toPx(); val r = (size.minDimension - line) / 2; drawCircle(ink, r, style = Stroke(line))
        if (notice.shape == SkipShape.whole) (r * 0.7f).let { drawLine(ink, center - Offset(it, it), center + Offset(it, it), line) } else drawArc(ink, -90f, if (notice.shape == SkipShape.partial) 180f else 270f, true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { repeat(3) { Box(Modifier.size(6.dp).background(if (it < notice.level) ink else ink.alpha(0.25f), R4.full)) } }
}
private val SkipNotice.ink @Composable get() = when (stand) { SkipStand.open, SkipStand.due -> C.warning; SkipStand.elsewhere -> C.info; else -> C.mutedForeground }
@Composable
private fun SkipNotice.words() = when (stand) {
    SkipStand.due -> t("diary.skipDue"); SkipStand.elsewhere -> t("diary.skipElsewhere")
    else -> t("diary.skip.$stand.$shape", "count" to count, "whole" to whole, "days" to days).let { if (also) t("diary.skipAlso", "notice" to it) else it }
}
/** The notice on the card of a task: what its earlier days left out. */
@Composable
fun SkipBadge(notice: SkipNotice) = Row(Modifier.padding(vertical = 2.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { SkipSign(notice, notice.ink); Txt(notice.words(), T.xs.num.medium.copy(color = notice.ink)) }
/** The same for a subtask in practice, without words: a screen reader says them. */
@Composable
fun SkipMark(notice: SkipNotice) = Box(Modifier.label(notice.words())) { SkipSign(notice, notice.ink) }

/** Shown for a few seconds after a one-tap completion. The task is only marked done: results are logged on their page, never invented here. */
@Composable
private fun CompletionBar(task: Task, modifier: Modifier, onClose: () -> Unit, onUndo: () -> Unit, onLog: () -> Unit) {
    val total = 5000; var left by remember { mutableIntStateOf(total) }; var asking by remember { mutableStateOf(false) }; var question by remember { mutableStateOf("") }; val said = remember { FocusRequester() }
    val reader = LocalContext.current.getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled
    // The countdown waits while a question is being written, and does not start for a screen reader.
    LaunchedEffect(asking) { while (!reader && !asking && left > 0) { delay(100); left -= 100 }; if (left <= 0) onClose() }
    // The row that was tapped is gone, and the next one is in its place: another double tap would complete that.
    LaunchedEffect(Unit) { if (reader) said.requestFocus() }
    val questions = LocalQuestions.current; val asked = t("rate.asked")
    val ask = { if (question.isNotBlank() && questions.ask(task.itemId!!, question.trim(), null, asked)) { question = ""; asking = false; left += 3000 } }
    Column(modifier.padding(horizontal = 8.dp).widthIn(max = if (wide) 560.dp else Dp.Infinity).fillMaxWidth().floating().label(t("rate.region"))) {
        ProgressBar(left.toFloat() / maxOf(total, left), Modifier.clearAndSetSemantics { }, C.success, 2.dp)
        Column(Modifier.padding(12.dp), Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(Icons.Check, 16.dp, C.success); Txt(t("rate.completed", "title" to task.title), T.of(14, 19.25).semibold.success, Modifier.weight(1f).focusTarget(said).semantics { liveRegion = LiveRegionMode.Polite }, 2)
                Btn(t("common.undo"), look = Look.outline, size = Size.sm, onClick = onUndo); IconBtn(Icons.Close, t("common.close"), onClick = onClose)
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(Modifier.heightIn(min = 44.dp).press(onClick = onLog), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Txt(t("rate.logResults"), T.of(13, 19.5).medium.primary); Ic(Icons.ChevronRight, color = C.primary) }
                if (task.itemId != null && questions.shown) IconBtn(Icons.MessageCircleQuestion, t("rate.question"), Modifier.expandable(asking) { asking = !asking }) { asking = !asking }
            }
            if (asking) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Input(question, { question = it }, t("rate.question"), Modifier.weight(1f), t("rate.question"), max = 1000, autoFocus = true, onSubmit = { ask() }); Btn(t("rate.ask"), look = Look.outline, size = Size.sm, enabled = question.isNotBlank()) { ask() }
            }
        }
    }
}
