package com.virtuoso.practicejournal.feature.today.ui

import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityManager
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.address
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.QuotePool
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.nearDate
import com.virtuoso.practicejournal.core.domain.next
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
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Paged
import com.virtuoso.practicejournal.core.ui.ProgressBar
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.StarMeter
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.soft
import com.virtuoso.practicejournal.core.ui.success
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.tint
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.LiveLesson
import com.virtuoso.practicejournal.data.askQuestion
import com.virtuoso.practicejournal.data.carryOver
import com.virtuoso.practicejournal.data.dayProgress
import com.virtuoso.practicejournal.data.logSession
import com.virtuoso.practicejournal.data.methodHints
import com.virtuoso.practicejournal.data.missedTasks
import com.virtuoso.practicejournal.data.moveTasks
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.practiceDays
import com.virtuoso.practicejournal.data.removeTasks
import com.virtuoso.practicejournal.data.reopenTask
import com.virtuoso.practicejournal.data.sessionsByTask
import com.virtuoso.practicejournal.data.setDone
import com.virtuoso.practicejournal.data.setSkipped
import com.virtuoso.practicejournal.data.skipAlerts
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.lessons.domain.lessonsOn
import com.virtuoso.practicejournal.feature.metronome.ui.TunerSheet
import com.virtuoso.practicejournal.feature.planning.domain.SkipAlert
import com.virtuoso.practicejournal.feature.planning.domain.SkipRun
import com.virtuoso.practicejournal.feature.planning.domain.TaskProgress
import com.virtuoso.practicejournal.feature.planning.domain.skipLevel
import com.virtuoso.practicejournal.feature.planning.ui.MethodsHint
import com.virtuoso.practicejournal.feature.planning.ui.struck
import com.virtuoso.practicejournal.feature.practice.ui.PracticeMode
import com.virtuoso.practicejournal.feature.progress.domain.streakOf
import com.virtuoso.practicejournal.feature.questions.ui.AnswersSheet
import com.virtuoso.practicejournal.feature.questions.ui.LessonLinks
import com.virtuoso.practicejournal.feature.today.domain.DiaryOrder
import com.virtuoso.practicejournal.feature.today.domain.diaryTaskGroups
import com.virtuoso.practicejournal.floating
import com.virtuoso.practicejournal.liveLesson
import com.virtuoso.practicejournal.toPlan
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun TodayScreen(first: String?, startPractice: Int?) {
    val nav = LocalNav.current; val context = LocalContext.current; val lang = i18n.lang; val today = today(); val profile = live { profile }
    // A day chosen stays; today is not one, so that it follows the clock.
    var chosen by rememberSaveable { mutableStateOf(first) }; val date = chosen ?: today; val isToday = date == today; val pickDay = { day: String -> chosen = day.takeIf { it != today } }
    var practicing by rememberSaveable { mutableStateOf(startPractice) }; var tuning by remember { mutableStateOf(false) }; var answersFor by remember { mutableStateOf<Task?>(null) }; var reopening by remember { mutableStateOf<Task?>(null) }
    var completed by remember { mutableStateOf<Task?>(null) }; var selecting by rememberSaveable { mutableStateOf(false) }; var pickedIds by remember { mutableStateOf(emptySet<Int>()) }; var deleting by remember { mutableStateOf(false) }
    var subject by rememberSaveable { mutableStateOf<Int?>(null) }; var order by rememberSaveable { mutableStateOf(DiaryOrder.routine) }

    val tasks = live(date) { tasks.active("{date} = ?", date) }; val logged = live(tasks) { sessionsByTask(tasks) }
    val subjects = live { subjects.rows() }.associateBy { it.id }; val routines = live { studyRoutines.active() }; val sessionCount = live { sessions.count() }
    val answered = live { helpRequests.rows("{answer} IS NOT NULL AND {itemId} IS NOT NULL").mapNotNull { q -> q.itemId.takeIf { !q.answer.isNullOrEmpty() } }.toSet() }
    val shown = if (subject == null) tasks else tasks.filter { it.subjectId == subject }; val done = tasks.count { it.done }
    val picked = shown.filter { it.id in pickedIds }; val pickedOpen = picked.filter { !it.done }
    val bulk = { items: List<Task>, message: String, write: (List<Int>) -> Unit -> if (attempt(t("diary.batchError")) { write(items.map { it.id }) }) { toast(t(message, "count" to items.size)); pickedIds = emptySet() } }
    val setDone = { task: Task, on: Boolean -> attempt(t("rate.failed")) { db.setDone(listOf(task.id), on) }.also { if (it && !on) toast(t("toast.taskReopened")) } }

    Page(over = { place ->
        completed?.let { task -> key(task.id) { CompletionBar(task, place, { completed = null }, { completed = null; setDone(task, false) }) { completed = null; nav.go(Screen.Log(task.id)) } } }
        if (selecting) FlowRow(place.padding(horizontal = 8.dp).widthIn(max = 760.dp).fillMaxWidth().floating().label(t("diary.selectionBar")).padding(14.dp, 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Txt(t("diary.selectedCount", "count" to picked.size), T.sm.num.semibold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Btn(t("common.all"), look = Look.ghost, size = Size.sm) { pickedIds = shown.map { it.id }.toSet() }; Btn(t("common.none"), look = Look.ghost, size = Size.sm) { pickedIds = emptySet() } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Btn(t("diary.bulkComplete"), Icons.Check, size = Size.sm, enabled = pickedOpen.isNotEmpty()) { bulk(pickedOpen, "toast.tasksBulkDone") { db.setDone(it, true) } }
                Btn(t("diary.bulkTomorrow"), Icons.ArrowRightCircle, look = Look.outline, size = Size.sm, enabled = pickedOpen.isNotEmpty()) { bulk(pickedOpen, "diary.bulkMoved") { db.moveTasks(it, shiftDay(today, 1)) } }
                Btn(t("diary.bulkArchive"), Icons.EyeOff, look = Look.outline, size = Size.sm, enabled = picked.isNotEmpty()) { bulk(picked, "toast.ignored") { db.setSkipped(it, true) } }
                Btn({ deleting = true }, look = Look.outline, size = Size.sm, enabled = picked.isNotEmpty()) { Ic(Icons.Trash, color = C.destructive); Txt(t("common.delete"), LocalTextStyle.current.destructive) }
            }
        }
    }) {
        PageHeader(if (isToday) t("diary.hello", "name" to (profile?.name ?: "Musician")) else t("diary.dayTasks")) {
            if (tasks.isNotEmpty() || sessionCount > 0) Btn(t("diary.logSession"), Icons.BookPlus) { nav.go(Screen.Log()) }
            IconBtn(Icons.Metronome, t("practice.metronome"), look = Look.outline) { nav.go(Screen.Metronome) }
            IconBtn(Icons.AudioLines, t("tuner.title"), look = Look.outline) { tuning = true }
        }
        val lessons = live(today) { lessonsOn(recurrences.active(), today) }
        if (lessons.isNotEmpty()) Column(Modifier.padding(bottom = 24.dp), Arrangement.spacedBy(16.dp)) { lessons.forEach { (rec, slot) -> LessonBanner(rec, slot.startTime, subjects[rec.subjectId]?.takeIf { it.active }?.name) } }
        WeekStrip(date, Modifier.padding(bottom = 24.dp)) { pickDay(it) }

        val main = @Composable { modifier: Modifier -> Column(modifier, Arrangement.spacedBy(24.dp)) {
            if (isToday && sessionCount == 1 && profile?.reminderEnabled == false) Btn(t("diary.setupReminder"), look = Look.outline) { nav.go(Screen.Settings("preferences")) }
            val homework = toPlan.size
            if (homework > 0) Row(Modifier.fillMaxWidth().clip(R4.lg).background(C.warningSubtle).press { nav.go(Screen.Homework) }.padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Ic(Icons.ClipboardList, color = C.warning); Txt(t("diary.homework", "count" to homework), T.sm.num.medium.warning, Modifier.weight(1f)); Ic(Icons.ArrowRight, color = C.warning)
            }
            if (tasks.isNotEmpty() && done == tasks.size) FlowRow(Modifier.fillMaxWidth().clip(R4.lg).background(C.successSubtle).padding(16.dp, 12.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.BookPlus, 20.dp, C.success); Txt(t("toast.tasksBulkDone", "count" to tasks.size), T.sm.medium.success) }
                Btn({ nav.go(Screen.History()) }, look = Look.ghost, size = Size.sm) { Txt(t("diary.viewHistory"), LocalTextStyle.current.success); Ic(Icons.ArrowRight, 14.dp, C.success) }
            }
            Column {
                val lead = @Composable {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (tasks.isNotEmpty()) Txt(t("diary.doneSummary", "done" to done, "total" to tasks.size), T.of(13, 19.5).num.muted, Modifier.weight(1f)) else Box(Modifier.weight(1f))
                        if (!isToday) Btn(t("diary.backToToday"), look = Look.ghost, size = Size.sm) { pickDay(today) }
                        if (tasks.isNotEmpty()) Btn(t(if (selecting) "diary.selectDone" else "common.select"), if (selecting) Icons.Check else Icons.CheckSquare, Modifier.semantics { selected = selecting }, Look.ghost, Size.sm) { selecting = !selecting; pickedIds = emptySet() }
                    }
                }
                val present = subjects.values.filter { s -> s.active && tasks.any { it.subjectId == s.id } }
                if (tasks.isEmpty()) { if (!isToday) Box(Modifier.padding(bottom = 8.dp)) { lead() } } else FilterPanel(
                    lead = lead, active = listOfNotNull(subject?.let { ActiveFilter("${t("common.subject")}: ${subjects[it]?.name ?: it}") { subject = null } }), onReset = { subject = null }, results = shown.size,
                    sorting = { FilterSelect(t("diary.sortTasks"), order, listOf(DiaryOrder.routine to t("diary.sortRoutine"), DiaryOrder.title to t("diary.sortTitle"), DiaryOrder.created to t("diary.sortCreated"))) { order = it } },
                    filters = if (present.size < 2) null else { { FilterSelect(t("common.subject"), subject, listOf(null to "${t("diary.allSubjects")} (${tasks.size})") + present.map { s -> s.id to "${s.name} (${tasks.count { it.subjectId == s.id }})" }) { subject = it } } },
                )
                if (tasks.isNotEmpty()) ProgressBar(done.toFloat() / tasks.size, Modifier.padding(bottom = 12.dp).label(t("diary.doneSummary", "done" to done, "total" to tasks.size)), C.success, 6.dp)
                if (tasks.isEmpty() && sessionCount == 0) EmptyState(t("diary.firstTitle"), t("diary.firstHint"), action = t("diary.logSession"), actionIcon = Icons.BookPlus, onAction = { nav.go(Screen.Log()) }, secondary = t("diary.beginTask"), onSecondary = { nav.go(Screen.NewTask(date)) })
                else if (tasks.isEmpty()) EmptyState(hint = t("diary.empty"), quote = if (profile?.hideHeroQuote == true) remember(lang) { pickQuote(QuotePool.practice, lang) } else null, action = t("diary.beginTask"), onAction = { nav.go(Screen.NewTask(date)) })
                else if (shown.isEmpty()) Txt(t("common.noResults"), T.sm.muted.center, Modifier.fillMaxWidth().padding(vertical = 24.dp))
                else {
                    val skips = live(date) { skipAlerts(date) }; val hints = live(date) { methodHints(date) }; val progress = live(date) { dayProgress(date) }; val names = routines.associate { it.id to it.name }
                    val groups = diaryTaskGroups(shown, routines, order, lang.locale)
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) { groups.forEach { (subjectId, items) ->
                        Column {
                            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Dot(subjects[subjectId].tint); Heading(subjects[subjectId]?.name ?: t("diary.otherSubject"), T.xl.serif.semibold) }
                                if (groups.size > 1) Txt(t("diary.groupProgress", "done" to items.count { it.done }, "total" to items.size), T.xs.num.muted)
                            }
                            Ruled(items) { task -> key(task.id) {
                                val last = logged[task.id]?.lastOrNull()
                                TaskRow(task, selecting, task.id in pickedIds, { on -> pickedIds = if (on) pickedIds + task.id else pickedIds - task.id }, { practicing = task.id }, {
                                    if (!task.done) { if (setDone(task, true)) completed = task } else if (logged[task.id].orEmpty().any { it.date == task.date }) reopening = task else setDone(task, false)
                                }, last?.takeIf { task.done }?.let { { nav.go(Screen.OneSession(it.id)) } }, buildList {
                                    task.studyRoutineId?.let { names[it] }?.orNull()?.let { add { Txt("${t("diary.routine")}: $it", T.xs.muted) } }
                                    progress[task.id]?.takeIf { it.attained != null || it.confidence != null || it.relaxation != null }?.let { add { Standing(it) } }
                                    skips[task.id]?.takeIf { !task.done }?.let { add { SkipBadge(it, it.levels ?: profile?.skipLevels) } }
                                    hints[task.id]?.ifEmpty { null }?.let { add { MethodsHint(task, it) } }
                                    if (task.itemId in answered) add { TextLink(t("teacherAnswers.openLabel"), Icons.MessageSquareQuote, style = T.xs.medium.primary) { answersFor = task } }
                                })
                            } }
                        }
                    } }
                }
            }
            // Sessions logged without a task have no row of their own: listed so that a free session never vanishes from its day.
            val free = live(date) { sessions.rows("{date} = ? AND {taskId} IS NULL", date) }
            if (free.isNotEmpty()) Column { SectionHeader(t("diary.freeSessions")); Ruled(free) { s ->
                Row(Modifier.fillMaxWidth().press { nav.go(Screen.OneSession(s.id)) }.heightIn(min = 44.dp).padding(vertical = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Txt(s.snapshot?.taskTitle ?: t("logPage.free"), T.sm.medium, Modifier.weight(1f, false)); Txt(sessionLabel(s.marks), T.xs.num.primary, Modifier.padding(start = 12.dp)) }
            } }
            if (isToday) Missed(today, profile?.carryoverDays ?: 2, subjects)
        } }
        val aside = @Composable { modifier: Modifier -> Column(modifier, Arrangement.spacedBy(if (LocalWindow.current.width >= 900.dp) 32.dp else 24.dp)) {
            val run = live { streakOf(practiceDays()) }
            if (run.streak > 0) Column {
                Heading(t("diary.continuity"), T.sm.medium.muted, Modifier.padding(bottom = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Txt(t("common.daysShort", "count" to run.streak), T.xl.num.semibold, Modifier.alignByBaseline()); if (run.best > run.streak) Txt("· ${t("diary.bestStreak", "count" to run.best)}", T.xs.muted, Modifier.alignByBaseline()) }
                Row(Modifier.heightIn(min = 44.dp).press { nav.go(Screen.Progress) }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Txt(t("nav.progress"), T.of(13, 19.5).medium.primary); Ic(Icons.ArrowRight, 14.dp, C.primary) }
            }
            if (profile?.hideHeroQuote != true) { val quote = remember(lang, today) { pickQuote(QuotePool.practice, lang, today) }; Column(Modifier.fillMaxWidth().ruleTop().padding(top = 20.dp)) { Txt("«${quote.text}»", T.of(20, 27.5, Fonts.serif, C.foreground.alpha(0.8f)).italic); Txt(quote.author, T.xs.muted, Modifier.padding(top = 6.dp)) } }
        } }
        if (LocalWindow.current.width >= 1151.dp) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { main(Modifier.weight(1f)); aside(Modifier.width(300.dp)) } else { main(Modifier); aside(Modifier.padding(top = 32.dp)) }
    }

    live(practicing) { db.tasks[practicing] }?.let { task -> PracticeMode(task, { practicing = null }, { practicing = null; nav.go(Screen.Log(task.id, fromPractice = true)) }, if (task.itemId in answered) { { answersFor = task } } else null) }
    if (tuning) TunerSheet { tuning = false }
    answersFor?.let { task -> AnswersSheet(task.itemId!!, task.title) { answersFor = null } }
    if (deleting) ConfirmDialog(t("diary.bulkDeleteTitle"), t("diary.bulkDeleteDesc"), { deleting = false }) { bulk(picked, "diary.bulkRemoved") { db.removeTasks(it) } }
    reopening?.let { task -> ConfirmDialog(t("dialog.markNotDone"), t("dialog.markNotDoneDesc"), { reopening = null }, t("dialog.reopen")) { if (attempt { db.reopenTask(task.id) }) toast(t("toast.taskReopened")) } }
}

/** One task. Phones: one rail left of the text holds start, done and log (done tasks: done, edit, log); wide screens keep the buttons on the right. */
@Composable
private fun TaskRow(task: Task, selecting: Boolean, picked: Boolean, onPick: (Boolean) -> Unit, onPractice: () -> Unit, onDone: () -> Unit, onEdit: (() -> Unit)?, notes: List<@Composable () -> Unit>) {
    val nav = LocalNav.current; val wide = wide
    @Composable fun button(icon: Char, label: String, main: Boolean, onClick: () -> Unit) =
        if (wide) IconBtn(icon, "$label: ${task.title}", look = if (main) Look.outline else Look.ghost, onClick = onClick)
        else Box(Modifier.size(32.dp).background(if (main) C.primary else C.secondary, R4.full).press("$label: ${task.title}", onClick = onClick), Alignment.Center) { Ic(icon, color = if (main) C.onPrimary else C.foreground) }
    val tick = @Composable {
        if (selecting) CheckBox(picked, onPick, label = t("diary.selectTask", "title" to task.title))
        else Box(Modifier.size(if (wide) 24.dp else 32.dp).background(if (task.done) C.success else Color.Transparent, R4.full).border(2.dp, if (task.done) C.success else C.mutedForeground, R4.full).press(t(if (task.done) "diary.markNotDone" else "tasks.markDone"), onClick = onDone), Alignment.Center) { if (task.done) Ic(Icons.Check, 14.dp, C.onPrimary) }
    }
    val start = @Composable { if (!selecting && !task.done) button(Icons.Play, t("diary.startPractice"), true, onPractice) }
    val tools = @Composable { if (!selecting) { onEdit?.let { button(Icons.Pencil, t("common.edit"), false, it) }; button(Icons.BookPlus, t("diary.logResults"), false) { nav.go(Screen.Log(task.id)) } } }
    val title = @Composable { Txt(task.title, T.of(16, 22).medium.struck(task.done)) }
    Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 16.dp else 12.dp), Arrangement.spacedBy(12.dp)) {
        if (!wide) Column(Modifier.widthIn(min = 32.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { start(); tick(); tools() } else Box(Modifier.width(24.dp)) { tick() }
        Column(Modifier.weight(1f), Arrangement.spacedBy(if (wide) 8.dp else 4.dp)) {
            if (wide) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.weight(1f)) { title() }; Box(Modifier.weight(0.45f)) { notes.firstOrNull()?.invoke() } }; notes.drop(1).forEach { it() } } else { title(); notes.forEach { it() } }
        }
        if (wide) Row(Modifier.height(24.dp).wrapContentHeight(unbounded = true), Arrangement.spacedBy(4.dp)) { start(); tools() }
    }
}
/** How far the task's material has come: share of the target tempo, confidence and relaxation. */
@Composable
private fun Standing(p: TaskProgress) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Box(Modifier.weight(1f)) { p.attained?.let { ProgressBar(it.coerceAtMost(1.0).toFloat(), Modifier.widthIn(max = 96.dp).label(t("diary.tempoReached", "pct" to (it * 100).roundToInt())), if (it > 1) C.info else if (it == 1.0) C.success else C.primary) } }
    fun one(v: Double) = "%.1f".format(Locale.ROOT, v)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        p.confidence?.let { StarMeter(it, t("diary.confidenceAvg", "value" to one(it))) }; p.relaxation?.let { StarMeter(it, t("diary.relaxationAvg", "value" to one(it)), hearts = true) }
    }
}

@Composable
private fun LessonBanner(rec: LessonRecurrence, time: String, subject: String?) = Column(Modifier.fillMaxWidth().soft().clip(R4.lg).background(C.infoSubtle).padding(if (wide) 24.dp else 16.dp)) {
    val nav = LocalNav.current; val lesson = Screen.LiveLesson(recurrence = rec.id, date = today())
    Heading(rec.teacher.orNull()?.let { t("diary.lessonTodayWith", "teacher" to it) } ?: t("diary.lessonToday"), T.sm.semibold.copy(color = C.info))
    Txt(listOfNotNull(subject, time).joinToString(" · "), T.sm.copy(color = C.info), Modifier.padding(top = 4.dp))
    // Resumes only this slot's lesson; any other lesson in progress is reached through the shell.
    Btn({ nav.go(lesson) }, Modifier.padding(top = 12.dp)) { Txt(t(if (liveLesson.address == lesson.address) "lessonLive.resume" else "lessonLive.title")); Ic(Icons.ArrowRight, 14.dp) }
    LessonLinks(rec.subjectId)
}

/** The last days' tasks left behind, to move to today or set aside, and the ones set aside. */
@Composable
private fun Missed(today: String, days: Int, subjects: Map<Int, Subject>) {
    val lang = i18n.lang; val from = shiftDay(today, -days); val missed = live(from, today) { missedTasks(from, today, false) }.sortedByDescending { it.date }; val ignored = live(from, today) { missedTasks(from, today, true) }
    var ids by remember { mutableStateOf(emptySet<Int>()) }; val picked = missed.filter { it.id in ids }
    if (missed.isNotEmpty()) Column {
        SectionHeader(t("diary.unfinished")) { Txt(t("diary.fromLastDays", "count" to days), T.xs.num.muted) }
        if (missed.size > 1) Column(Modifier.padding(bottom = 12.dp).fillMaxWidth().ruleTop().ruleBottom().padding(vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
            CheckBox(picked.size == missed.size, { ids = if (picked.size == missed.size) emptySet() else missed.map { it.id }.toSet() }, text = t("diary.selectAll", "count" to missed.size), partial = picked.isNotEmpty() && picked.size < missed.size)
            if (picked.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val run = { message: String, write: () -> Unit -> if (attempt(t("diary.batchError")) { db.transaction(write) }) { ids = emptySet(); toast(t(message)) } }
                Btn(t("diary.moveSelected", "count" to picked.size), Icons.ArrowRightCircle, size = Size.sm) { run("toast.movedToToday") { picked.forEach { db.carryOver(it.id, today) } } }
                Btn(t("diary.archiveSelected"), Icons.EyeOff, look = Look.outline, size = Size.sm) { run("toast.ignored") { db.setSkipped(picked.map { it.id }, true) } }
            }
        }
        Paged(missed, 4) { page -> Ruled(page) { task -> key(task.id) {
            Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 14.dp else 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                CheckBox(task.id in ids, { ids = if (it) ids + task.id else ids - task.id }, label = t("diary.selectTask", "title" to task.title))
                Column(Modifier.weight(1f)) {
                    Txt(task.title, T.sm.medium)
                    FlowRow(Modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) { SubjectDot(subjects[task.subjectId]); Txt(nearDate(task.date, lang), T.xs.num.muted); planTempoLabel(task.plan)?.let { Txt(it, T.xs.num.muted) } }
                }
                Btn(t("common.today"), Icons.ArrowRightCircle, look = Look.outline, size = Size.sm, label = t("diary.moveToToday")) { if (attempt { db.carryOver(task.id, today) }) toast(t("toast.movedToToday")) }
                IconBtn(Icons.EyeOff, t("common.ignore")) { if (attempt { db.setSkipped(listOf(task.id), true) }) toast(t("toast.ignored")) }
            }
        } } }
    }
    if (ignored.isNotEmpty()) Column(Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp)) {
        var open by remember { mutableStateOf(false) }
        Row(Modifier.heightIn(min = 44.dp).press { open = !open }.expandable(open) { open = !open }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ic(Icons.EyeOff, color = C.mutedForeground); Txt(t("diary.ignored", "count" to ignored.size), T.sm.muted) }
        if (open) Paged(ignored, 5) { page -> Ruled(page, Modifier.padding(top = 12.dp)) { task ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Txt(task.title, T.sm.medium); Txt(listOfNotNull(nearDate(task.date, lang), planTempoLabel(task.plan)).joinToString(" · "), T.xs.num.muted) }
                Btn(t("diary.unignore"), Icons.RotateCcw, size = Size.sm) { if (attempt { db.setSkipped(listOf(task.id), false) }) toast(t("toast.restored")) }
            }
        } }
    }
}

/** The week of the chosen date, full width; a dot marks the days that have tasks. */
@Composable
private fun WeekStrip(date: String, modifier: Modifier, onSelect: (String) -> Unit) {
    val lang = i18n.lang; val start = weekKey(date, lang.weekStartsOn); val busy = live(start) { tasks.active("{date} >= ? AND {date} < ?", start, shiftDay(start, 7)).map { it.date }.toSet() }
    @Composable fun arrow(icon: Char, label: String, days: Int) = Box(Modifier.size(32.dp, 48.dp).clip(R4.lg).press(label) { onSelect(shiftDay(date, days)) }, Alignment.Center) { Ic(icon, color = C.mutedForeground) }
    Row(modifier.fillMaxWidth().label(t("week.label")), verticalAlignment = Alignment.CenterVertically) {
        arrow(Icons.ChevronLeft, t("week.prev"), -7)
        Cells((0..6).map { shiftDay(start, it) }, 7, Modifier.weight(1f), 4.dp) { d ->
            val on = d == date
            Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(R4.lg).background(if (on) C.primary else Color.Transparent).press(formatDate(d, lang, DateStyle.weekdayLong) + if (d in busy) ", ${t("week.hasTasks")}" else "") { onSelect(d) }.semantics { selected = on }.padding(vertical = 4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Txt(weekdayName(weekday(d), lang).replaceFirstChar(Char::uppercase), T.xs.center.copy(color = if (on) C.onPrimary else C.mutedForeground), lines = 1)
                Txt("${day(d).dayOfMonth}", T.of(16, 20).num.medium.copy(color = if (on) C.onPrimary else C.foreground)); Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (d !in busy) Color.Transparent else if (on) C.onPrimary else C.primary, R4.full))
            }
        }
        arrow(Icons.ChevronRight, t("week.next"), 7)
    }
}

private val SKIP_TONES = listOf(C.mutedForeground, C.info, C.warning, C.destructive)
private val SkipRun.kind get() = if (partial == 0) "Full" else if (partial == count) "Partial" else "Mixed"
/**
 * A note on today's card: earlier occurrences went unexecuted, whole or in part. A run right before today gets the loud badge (icon = kind, pips = severity);
 * skips further back, or of parts no longer planned, a quiet line in italics, so that a past slip never reads like a current one. `section`: the name of the subtask it is about.
 */
@Composable
fun SkipBadge(alert: SkipAlert, levels: List<Int>?, section: String? = null) {
    val level = if (alert.unplanned) 0 else skipLevel(alert.count, levels); val recent = alert.recent
    if (level > 0) Row(Modifier.padding(vertical = 2.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        val kind = if (section != null) "Full" else SkipRun(alert.count, alert.partial).kind; val ink = SKIP_TONES[level]
        Ic(when (kind) { "Full" -> Icons.CircleSlash; "Partial" -> Icons.CircleDashed; else -> Icons.CircleDotDashed }, 14.dp, ink)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { repeat(3) { Box(Modifier.size(6.dp).background(if (it < level) ink else ink.alpha(0.25f), R4.full)) } }
        Txt(if (section != null) t("diary.skipSection", "count" to alert.count, "label" to section) else t("diary.skip$kind", "count" to alert.count, "partial" to alert.partial), T.xs.num.medium.copy(color = ink))
    } else {
        val words = if (alert.unplanned) (if (alert.count > 0) t("diary.skipOff", "count" to alert.count) else recent?.let { t("diary.skipOffRecent", "count" to it.count) })
        else recent?.let { if (section != null) t("diary.skipSectionRecent", "count" to it.count, "label" to section) else t("diary.skipRecent${it.kind}", "count" to it.count, "partial" to it.partial) }
        if (words != null) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic(if (alert.unplanned) Icons.CalendarOff else Icons.History, 12.dp, C.mutedForeground); Txt(words, T.xs.muted.italic) }
    }
}
/** The same for a subtask's tab: only the icon, coloured by level or grey. */
@Composable
fun SkipMark(alert: SkipAlert, levels: List<Int>?, section: String) {
    val level = skipLevel(alert.count, levels); val count = if (level > 0) alert.count else alert.recent?.count ?: return
    Ic(if (level > 0) Icons.CircleSlash else Icons.History, 12.dp, SKIP_TONES[level], modifier = Modifier.label(t(if (level > 0) "diary.skipSection" else "diary.skipSectionRecent", "count" to count, "label" to section)))
}

/** Shown for a few seconds after a one-tap completion. The task is only marked done: results are logged on their page, never invented here. */
@Composable
private fun CompletionBar(task: Task, modifier: Modifier, onClose: () -> Unit, onUndo: () -> Unit, onLog: () -> Unit) {
    val total = 5000; var left by remember { mutableIntStateOf(total) }; var asking by remember { mutableStateOf(false) }; var question by remember { mutableStateOf("") }; val undo = remember { FocusRequester() }
    // The countdown waits while a question is being written.
    LaunchedEffect(asking) { while (!asking && left > 0) { delay(100); left -= 100 }; if (left <= 0) onClose() }
    val reader = LocalContext.current.getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled
    LaunchedEffect(Unit) { if (reader) undo.requestFocus() }
    val ask = { if (question.isNotBlank() && attempt { db.askQuestion(task.itemId!!, question.trim()) }) { question = ""; asking = false; left += 3000; toast(t("rate.asked")) } }
    Column(modifier.padding(horizontal = 8.dp).widthIn(max = if (wide) 560.dp else Dp.Infinity).fillMaxWidth().floating().label(t("rate.region"))) {
        ProgressBar(left.toFloat() / maxOf(total, left), Modifier.clearAndSetSemantics { }, C.success, 2.dp)
        Column(Modifier.padding(12.dp), Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(Icons.Check, 16.dp, C.success); Txt(t("rate.completed", "title" to task.title), T.of(14, 19.25).semibold.success, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, 2)
                Btn(t("common.undo"), null, Modifier.focusRequester(undo), Look.outline, Size.sm, onClick = onUndo); IconBtn(Icons.Close, t("common.close"), onClick = onClose)
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(Modifier.heightIn(min = 44.dp).press(onClick = onLog), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Txt(t("rate.logResults"), T.of(13, 19.5).medium.primary); Ic(Icons.ChevronRight, color = C.primary) }
                if (task.itemId != null) IconBtn(Icons.MessageCircleQuestion, t("rate.question"), Modifier.expandable(asking) { asking = !asking }) { asking = !asking }
            }
            if (asking) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Input(question, { question = it }, t("rate.question"), Modifier.weight(1f), t("rate.question"), max = 1000, autoFocus = true, onSubmit = { ask() }); Btn(t("rate.ask"), look = Look.outline, size = Size.sm, enabled = question.isNotBlank()) { ask() }
            }
        }
    }
}
