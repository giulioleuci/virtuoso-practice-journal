package com.virtuoso.practicejournal.feature.practice.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.SESSION_NOTES
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SummaryRow
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.daysAgoLabel
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.loggedSections
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.named
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.restartFrom
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalListening
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TempoBar
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.success
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.ui.TellButton
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.ui.EditSection
import com.virtuoso.practicejournal.feature.planning.ui.PieceHints
import com.virtuoso.practicejournal.feature.planning.ui.TempoSuggestions
import com.virtuoso.practicejournal.feature.practice.state.Draft
import com.virtuoso.practicejournal.feature.practice.state.FreeLogForm
import com.virtuoso.practicejournal.feature.practice.state.LogForm
import com.virtuoso.practicejournal.feature.practice.state.TaskLogForm
import com.virtuoso.practicejournal.feature.questions.ui.AnswersSheet
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import com.virtuoso.practicejournal.feature.questions.ui.QuestionSection
import kotlin.math.roundToInt

/** What comes after logging a practice, on Today: the task `next` in line, to `start` at once, or to `offer` there later. */
class Queue(val next: () -> Task?, val start: (Int) -> Unit, val offer: () -> Unit)

/** Logs a session: of the planned task `taskId`, or a free one. */
@Composable
fun LogScreen(taskId: Int?, fromPractice: Boolean, queue: Queue) {
    val models = LocalPractice.current
    if (taskId == null) return FreeLog(remember { models.logFree() })
    val form = remember(taskId) { models.logTask(taskId) }
    if (form == null) Page { Missing(t("logPage.taskNotFound"), t("nav.today"), Screen.Today()) } else TaskLog(form, fromPractice, queue.takeIf { fromPractice })
}

@Composable
private fun TaskLog(form: TaskLogForm, fromPractice: Boolean, queue: Queue?) {
    val nav = LocalNav.current; val models = LocalPractice.current; val task = form.task; val item = form.item; var reading by remember { mutableStateOf(false) }
    LogPage(form, t("rate.logResults"), { if (fromPractice) { models.resuming = task.id; nav.back() } else it() }, fromPractice, queue, head = {
        Column(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(4.dp)) {
            Txt(task.title, T.base.semibold); if (item != null && item.title != task.title) Txt(item.title, T.sm.muted); task.executionNotes?.let { Txt(it, T.sm.muted) }
        }
        if (form.answers > 0) TextLink("${t("teacherAnswers.openLabel")} · ${form.answers}", Icons.MessageSquareQuote, Modifier.padding(bottom = 16.dp), T.of(13, 19.5).medium.primary) { reading = true }
    }) { problem ->
        PieceHints(task.id, Modifier.padding(bottom = 20.dp))
        val last = form.last; val tempo = form.options.tempo && task.tempoOwner != null; var sheet by remember { mutableStateOf<String?>(null) }; val today = today()
        if (last != null || tempo) Column(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(8.dp)) {
            last?.nextFocus?.let { Txt("${t("reflection.lastNextFocus")}: $it", T.sm) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val chip = @Composable { words: String, onClick: () -> Unit -> Row(Modifier.heightIn(min = 44.dp).clip(R4.full).background(C.background).border(1.dp, C.input, R4.full).press(round = true, onClick = onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Txt(words, T.sm.medium) } }
                last?.let { s -> chip(listOfNotNull(t("session.lastSession"), topMark(s.marks)?.tempo?.label, daysAgoLabel(s.date, today, i18n)).joinToString(" · ")) { sheet = "last" } }
                if (tempo) chip(t("tempo.title")) { sheet = "tempo" }
            }
        }
        val close = @Composable { Btn(t("schedule.done"), null, Modifier.fillMaxWidth()) { sheet = null } }
        if (sheet == "last" && last != null) Sheet(t("session.lastSession"), { sheet = null }, footer = { close() }) { LastSession(last, task.itemId) { form.restartFrom(last); sheet = null } }
        if (sheet == "tempo") Sheet(t("tempo.title"), { sheet = null }, footer = { close() }) { TempoSuggestions(task, onStart = form::follow) }
        LogMarks(form.marks, form::rate, form.sections, form.options, form.attempts > 0, form.blank, problem, form.recall::of, form::seed)
    }
    if (reading) AnswersSheet(task.itemId!!, item?.title ?: task.title) { reading = false }
}
/** The last session on the same material: what it reached, and a start from there. */
@Composable
private fun LastSession(last: Session, itemId: Int?, onRestart: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val nav = LocalNav.current; meanConfidence(last.marks)?.let { Txt(confidenceLabel(it, i18n.lang), T.sm.num.muted) }
    TextLink(t("logPage.restartFrom"), style = T.of(13, 19.5).medium.primary, onClick = onRestart)
    val words = i18n; val rows = loggedSections(last) { it.named(words) }.mapNotNull { (id, name) -> last.marks.find { it.segmentId == id }?.let { name to it } }
    if (rows.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 4.dp).ruleTop(C.border.alpha(0.4f)).padding(top = 8.dp), Arrangement.spacedBy(4.dp)) {
        rows.forEach { (name, m) ->
            Row(Modifier.fillMaxWidth().press(t("session.segmentHistory"), itemId != null) { nav.go(Screen.Section(itemId!!, m.segmentId!!)) }.heightIn(min = 44.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Txt(name, T.xs, Modifier.weight(1f), 1); Txt(listOfNotNull(m.bpm?.let { tempoLabel(m.noteVal, it) }, m.confidence?.let { confidenceLabel(it.toDouble(), i18n.lang) }).joinToString(" "), T.xs.num.muted)
            }
        }
    }
}

@Composable
private fun FreeLog(form: FreeLogForm) = LogPage(form, t("logPage.free"), { it() }) { problem ->
    val d = form.draft.value; val item = form.item; val today = today()
    val fields = listOfNotNull<@Composable () -> Unit>(
        { Labeled(t("logPage.dateLabel")) { DateField(form.date, { next -> form.draft.update { it.copy(date = next) } }, t("logPage.dateLabel"), min = form.earliest, max = today) } },
        if (form.subjects.size < 2) null else ({ Labeled(t("common.subject")) { SubjectSelect(form.subjects, form.subject?.id, form::pickSubject, t("common.subject")) } }),
        { Labeled(t("logPage.itemOptional")) { Select(item?.id, listOf(null to t("common.none")) + form.pieces.map { it.id to it.title }, form::pickPiece, t("logPage.itemOptional")) } },
        if (item != null) null else ({ Labeled(t("logPage.titleLabel")) { Input(d.title.orEmpty(), { next -> form.draft.update { it.copy(title = next) } }, t("logPage.titleLabel"), placeholder = t("logPage.free"), max = 160) } }),
    )
    Cells(fields, if (wide) 2 else 1, gap = 16.dp) { it() }
    Column(Modifier.part()) { LogMarks(form.marks, form::rate, form.sections, form.options, form.attempts > 0, form.blank, problem, form.recall::of, form::seed) }
}

/** What both ways of logging show: the recordings, the details of the whole session and the one way to finish, saving. `back` wraps the way back to where the page came from; `fields` gets what takes the focus of the first answer missing. */
@Composable
private fun LogPage(form: LogForm, title: String, back: (() -> Unit) -> Unit, fromPractice: Boolean = false, queue: Queue? = null, head: @Composable ColumnScope.() -> Unit = {}, fields: @Composable ColumnScope.(FocusRequester) -> Unit) {
    val nav = LocalNav.current; val draft = form.draft; val d = draft.value; val problem = remember { FocusRequester() }; val list = remember { FocusRequester() }
    var discarding by remember { mutableStateOf(false) }; val recorder = rememberRecorder(draft::addClip); val ask = rememberPageLeave(draft.failed, t("draft.leaveWarning")) { nav.back() }
    val leave = { ask { nav.back() } }
    /** Logged: practice may have started from a page of the library, but the rest of the day is on Today. */
    val done = { nav.back(); if (fromPractice) nav.home() }
    val save = { if (form.save({ nav.go(Screen.OneSession(it)) }) { nav.go(Screen.Plan(PlanTab.routines)) }) { queue?.offer?.invoke(); done() } }
    // The first answer missing comes into view, so the musician sees which section; other problems show in their list.
    LaunchedEffect(form.attempts) { if (form.attempts > 0) try { problem.requestFocus() } catch (_: IllegalStateException) { list.requestFocus() } }
    LaunchedEffect(draft.gone) { if (draft.gone) nav.back() } // saved from the widget meanwhile
    CompositionLocalProvider(LocalListening provides recorder.on) { Page(bar = { Btn(t("session.saveSession"), null, Modifier.weight(1f), enabled = !recorder.on && !form.done, onClick = save) }) {
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextLink(t(if (fromPractice) "practice.practiceMode" else "nav.today"), Icons.ChevronLeft, style = T.of(13, 19.5).medium.primary) { back(leave) }
            if (!recorder.on) MenuButton(t("common.more")) { close -> MenuItem(t("draft.leave"), Icons.Bookmark) { close(); leave() }; if (d.hasContent) MenuItem(t("draft.discard"), Icons.Trash) { close(); discarding = true } }
        }
        PageHeader(title); head()
        TellButton({ LogFacts(form.item?.title ?: title, form.sections, form.options.methods, form.options.tempo) }) { form.fill(it.marks, it.minutes, it.notes, it.next) }
        FormCard(768.dp) {
            fields(problem)
            Column(Modifier.part(), Arrangement.spacedBy(12.dp)) { Heading(t("audio.title"), T.sm.medium); ClipRecorder(recorder, form.sections, form.whole); ClipDrafts(draft, form.sections) }
            SessionDetails(draft, form.item)
            if (form.attempts > 0) FormErrors(form.errors, Modifier.padding(top = 24.dp).focusTarget(list))
        }
        if (draft.failed || d.hasContent) Txt(t(if (draft.failed) "draft.storageFailed" else "draft.kept"), if (draft.failed) T.xs.destructive else T.xs.muted, Modifier.padding(vertical = 16.dp).semantics { liveRegion = LiveRegionMode.Polite })
    } }
    if (discarding) ConfirmDialog(t("draft.discard"), t("draft.discardDescription"), { discarding = false }, t("draft.discard"), false) { form.discard().also { if (it) nav.back() } }
    if (form.confirming) ConfirmDialog(t("rating.notStudied"), "${t("log.confirmBlank")}\n\n${form.blankNames.joinToString("\n")}", { form.confirming = false }, t("common.confirm"), false) { form.dropBlank(); save(); true }
    form.summary?.let { summary ->
        val next = remember(summary) { queue?.next?.invoke() }
        SummarySheet(summary.summary, next, { id -> form.closeSummary(); queue?.start?.invoke(id); done() }, { form.closeSummary(); done() })
    }
}
/** Duration, notes and a question for the teacher, each in a row that opens its editor. */
@Composable
private fun SessionDetails(draft: Draft, item: LibraryItem?) = Column(Modifier.padding(top = 24.dp)) {
    val d = draft.value
    EditSection(t("session.duration"), d.durationMs?.let { "${(it / 60000.0).roundToInt()}" } ?: "—") { DurationField(d.durationMs) { next -> draft.update { it.copy(durationMs = next) } } }
    EditSection(t("session.notes"), listOf(d.notes, d.nextFocus).find { !it.isNullOrBlank() } ?: "—") {
        SessionTexts(d.notes, { next -> draft.update { it.copy(notes = next) } }, d.nextFocus.orEmpty()) { next -> draft.update { it.copy(nextFocus = next) } }
    }
    if (LocalQuestions.current.shown) EditSection(t("session.needHelp"), if (d.needHelp) d.helpText.trim().ifEmpty { t("session.flagLesson") } else "—") {
        ToggleRow(d.needHelp, { on -> draft.update { it.copy(needHelp = on) } }) { Column { Txt(t("session.needHelp"), T.sm.medium); Txt(t("session.flagLesson"), T.xs.muted) } }
        if (d.needHelp) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Input(d.helpText, { next -> draft.update { it.copy(helpText = next) } }, t("help.questionPlaceholder"), placeholder = t("help.questionPlaceholder"), multiline = true, max = 1000)
            QuestionSection(item?.id, d.helpSegmentId) { next -> draft.update { it.copy(helpSegmentId = next) } }
            Txt(if (item != null) t("logPage.helpLinked", "title" to item.title) else t("logPage.helpNoItem"), T.xs.muted)
        }
    }
}
/** How a session went and what comes next, in the musician's words. */
@Composable
fun SessionTexts(notes: String, onNotes: (String) -> Unit, next: String, onNext: (String) -> Unit) {
    Labeled(t("session.notes")) { Input(notes, onNotes, t("session.notes"), placeholder = t("session.notesPlaceholder"), multiline = true, max = SESSION_NOTES) }
    Labeled(t("reflection.nextFocus")) { Input(next, onNext, t("reflection.nextFocus"), multiline = true, max = 2000) }
}
/** What changed since the last time, right after saving. */
@Composable
private fun SummarySheet(rows: List<SummaryRow>, next: Task?, onNext: (Int) -> Unit, onClose: () -> Unit) = Sheet(t("summary.title"), onClose, footer = {
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) { Btn(t("common.close"), look = if (next == null) Look.primary else Look.outline, onClick = onClose); next?.let { Btn(t("queue.next", "task" to it.title), Icons.Play) { onNext(it.id) } } }
}) {
    val grown = remember { Animatable(0f) }; LaunchedEffect(Unit) { grown.animateTo(1f, tween(600, easing = LinearEasing)) }
    Ruled(rows) { row ->
        val now = row.tempo; val change = row.previous?.let { (now.bpm - it.inUnits(now.noteVal)).roundToInt() }
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(6.dp)) {
            Txt(row.label, T.base.medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.previous?.let { Txt("${it.noteVal.glyph} ${it.bpm} →", T.base.num.muted, Modifier.alignByBaseline()) }; Txt("${now.noteVal.glyph} ${now.bpm}", T.lg.num, Modifier.alignByBaseline())
                if (change != null && change != 0) Txt(if (change > 0) "+$change" else "$change", if (change > 0) T.sm.num.success else T.sm.num.muted, Modifier.alignByBaseline())
            }
            row.targetPct?.let { pct -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { TempoBar(row.standing, Modifier.weight(1f), 6.dp, grown.value); Txt("$pct%", T.xs.num.muted.copy(textAlign = TextAlign.End), Modifier.width(40.dp).clearAndSetSemantics { }) } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val good = @Composable { icon: Char, words: String -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic(icon, 14.dp, C.success); Txt(words, T.xs.success) } }
                if (row.reachedTarget) good(Icons.CheckCircle, t("summary.targetReached")); if (row.record) good(Icons.TrendingUp, t("summary.personalBest")); if (row.previous == null) Txt(t("summary.first"), T.xs.muted)
            }
        }
    }
}
