package com.virtuoso.practicejournal.feature.practice.ui

import android.util.Log
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.SummaryRow
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alignMarks
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.daysAgoLabel
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.marksFromHistory
import com.virtuoso.practicejournal.core.domain.marksFromPlan
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.restartFrom
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.sessionSummary
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.Nav
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.ProgressBar
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.ask
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.field
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.success
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.Draft
import com.virtuoso.practicejournal.data.SessionDraft
import com.virtuoso.practicejournal.data.SessionInput
import com.virtuoso.practicejournal.data.adaptRoutine
import com.virtuoso.practicejournal.data.draftScope
import com.virtuoso.practicejournal.data.dropOldMarks
import com.virtuoso.practicejournal.data.lastMarks
import com.virtuoso.practicejournal.data.lastSession
import com.virtuoso.practicejournal.data.logSession
import com.virtuoso.practicejournal.data.oldMarks
import com.virtuoso.practicejournal.data.sectionsOf
import com.virtuoso.practicejournal.data.sessionsOf
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.ui.EditSection
import com.virtuoso.practicejournal.feature.planning.ui.PieceHints
import com.virtuoso.practicejournal.feature.planning.ui.TempoSuggestions
import com.virtuoso.practicejournal.feature.practice.domain.newSessionErrors
import com.virtuoso.practicejournal.feature.questions.ui.AnswersSheet
import com.virtuoso.practicejournal.feature.questions.ui.QuestionSection
import com.virtuoso.practicejournal.storage
import kotlin.math.roundToInt

/** Logs a session: of the planned task `taskId`, or a free one. */
@Composable
fun LogScreen(taskId: Int?, fromPractice: Boolean) {
    if (taskId == null) return FreeLog()
    val task = live(taskId) { tasks[taskId]?.takeIf { it.deletedAt == null } }; val nav = LocalNav.current
    if (task == null) Page { EmptyState(t("logPage.taskNotFound"), action = t("nav.today"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Today()) }) } else key(task.id) { TaskLog(task, fromPractice) }
}

/** Adaptive routines plan again after a log; that has an outcome of its own, so a planning that fails never touches the saved session. */
private fun replan(routineId: Int, from: String, nav: Nav) {
    val again = try { db.adaptRoutine(routineId, from) } catch (e: Exception) { Log.w("Virtuoso", e); return toast(t("routine.regenerateFailed"), action = t("common.retry")) { replan(routineId, from, nav) } }
    if (again) toast("${t("routine.regenerated")}\n${t("routine.regeneratedKept")}", action = t("routine.openPlan")) { nav.go(Screen.Plan(PlanTab.routines)) }
}

@Composable
private fun TaskLog(task: Task, fromPractice: Boolean) {
    val nav = LocalNav.current; val draft = remember { Draft(storage, task.draftScope) { SessionDraft(storage.oldMarks(task.id) ?: marksFromPlan(task.plan)) } }; val d = draft.value
    // A draft saved before sections were merged or the piece went whole follows the plan as it is now.
    val marks = alignMarks(task.plan, d.marks); val setMarks = { next: List<SegmentMark> -> draft.update { it.copy(marks = next) } }
    val subject = live(task.subjectId) { subjects[task.subjectId] }; val item = live(task.itemId) { library[task.itemId] }; val options = markOptions(subject, item); val ids = task.plan.sectionIds()
    val sections = live(ids) { segments[ids] }; val history = live(task) { lastMarks(task.id, task.itemId, ids, task.date) }; val today = today()
    val answers = live(task.itemId) { task.itemId?.let { id -> helpRequests.rows("{itemId} = ?", id).count { !it.answer.isNullOrEmpty() } } ?: 0 }; var reading by remember { mutableStateOf(false) }
    // Every planned section keeps a row even when the library's was deleted.
    val rows = orderSubtasks(task.plan, task.scheduledOrder, sections, i18n.lang.code, history).mapNotNull { e -> e.segmentId?.let { it to (entryLabel(e, sections) ?: "—") } }
    LogPage(draft, t("logPage.title"), newSessionErrors(d.notes, marks, i18n) + listOfNotNull(t("session.helpDescribe").takeIf { d.needHelp && d.helpText.isBlank() }), rows, item, task.id, { if (fromPractice) nav.go(Screen.Today(practice = task.id)) else it() }, fromPractice, save = {
        val summary = sessionSummary(marks, history, task.itemId?.let { db.sessionsOf(it) }.orEmpty()) { entryLabel(it, sections) ?: task.title }
        val id = db.logSession(task.target, SessionInput(task.date, marks, d.notes, d.durationMs, d.improved, d.nextFocus, d.clips, d.helpText.trim().takeIf { d.needHelp }, d.helpSegmentId)); Logged(id, task.title, summary)
    }, after = { task.studyRoutineId?.let { replan(it, task.date, nav) } }, head = {
        Column(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(4.dp)) {
            Txt(task.title, T.base.semibold); if (item != null && item.title != task.title) Txt(item.title, T.sm.muted); task.executionNotes?.let { Txt(it, T.sm.muted) }
        }
        if (answers > 0) TextLink("${t("teacherAnswers.openLabel")} · $answers", Icons.MessageSquareQuote, Modifier.padding(bottom = 16.dp), T.of(13, 19.5).medium.primary) { reading = true }
    }) { attempted, problem ->
        PieceHints(task.id, Modifier.padding(bottom = 20.dp))
        val last = live(task) { lastSession(task.id, task.itemId, today) }; val tempo = options.tempo && task.tempoOwner != null; var sheet by remember { mutableStateOf<String?>(null) }
        if (last != null || tempo) Column(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(8.dp)) {
            last?.nextFocus?.let { Txt("${t("reflection.lastNextFocus")}: $it", T.sm) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val chip = @Composable { words: String, onClick: () -> Unit -> Row(Modifier.heightIn(min = 44.dp).clip(R4.full).background(C.background).border(1.dp, C.input, R4.full).press(onClick = onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Txt(words, T.sm.medium, lines = 1) } }
                last?.let { s -> chip(listOfNotNull(t("session.lastSession"), topMark(s.marks)?.tempo?.label, daysAgoLabel(s.date, i18n)).joinToString(" · ")) { sheet = "last" } }
                if (tempo) chip(t("tempo.title")) { sheet = "tempo" }
            }
        }
        val close = @Composable { ->  Btn(t("schedule.done"), null, Modifier.fillMaxWidth()) { sheet = null } }
        if (sheet == "last" && last != null) Sheet(t("session.lastSession"), { sheet = null }, footer = { close() }) { LastSession(last, task.itemId) { setMarks(restartFrom(marks, last.marks)); sheet = null } }
        if (sheet == "tempo") Sheet(t("tempo.title"), { sheet = null }, footer = { close() }) {
            TempoSuggestions(task) { state, reference -> setMarks(alignMarks(task.plan, draft.value.marks).map { m -> if (resolveTempoContext(task.itemId, m, sections)?.contextKey == state.contextKey) m.copy(targetBpm = state.tempo.bpm, targetNoteVal = state.tempo.noteVal, progression = reference) else m }) }
        }
        LogMarks(marks, setMarks, rows, options, attempted, problem) { id -> marksFromHistory(task.plan, history.associateBy { it.key }).find { it.segmentId == id } ?: SegmentMark(id) }
    }
    if (reading) AnswersSheet(task.itemId!!, item?.title ?: task.title) { reading = false }
}
/** The last session on the same material: what it reached, and a start from there. */
@Composable
private fun LastSession(last: Session, itemId: Int?, onRestart: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val nav = LocalNav.current; meanConfidence(last.marks)?.let { Txt(confidenceLabel(it), T.sm.num.muted) }
    TextLink(t("logPage.restartFrom"), style = T.of(13, 19.5).medium.primary, onClick = onRestart)
    val rows = last.snapshot?.segments.orEmpty().mapNotNull { s -> last.marks.find { it.segmentId.toString() == s.id }?.let { s to it } }
    if (rows.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 4.dp).ruleTop(C.border.alpha(0.4f)).padding(top = 8.dp), Arrangement.spacedBy(4.dp)) {
        rows.forEach { (s, m) ->
            Row(Modifier.fillMaxWidth().press(t("session.segmentHistory"), itemId != null) { nav.go(Screen.Section(itemId!!, m.segmentId!!)) }.heightIn(min = 44.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Txt(listOfNotNull(s.label, s.barStart?.let { t("segments.bars", "start" to it, "end" to s.barEnd!!) }).joinToString(" · "), T.xs, Modifier.weight(1f), 1); Txt(listOfNotNull(m.bpm?.let { tempoLabel(m.noteVal, it) }, m.confidence?.let { "★$it" }).joinToString(" "), T.xs.num.muted)
            }
        }
    }
}

@Composable
private fun FreeLog() {
    val nav = LocalNav.current; val today = today(); val draft = remember { Draft(storage, "free") { SessionDraft(marksFromPlan(emptyList()), title = "", date = today) } }; val d = draft.value
    val subjects = live { subjects.active() }; val subject = subjects.find { it.id == d.subjectId } ?: subjects.firstOrNull(); val pieces = live(subject?.id) { subject?.let { library.active("{subjectId} = ?", it.id) }.orEmpty() }.sortedBy { it.title.lowercase() }
    val item = pieces.find { it.id == d.itemId }; val sections = live(item?.id) { item?.let { sectionsOf(it.id) }.orEmpty() }; val options = markOptions(subject, item); val date = d.date ?: today
    val history = live(item?.id, sections) { lastMarks(null, item?.id, sections.map { it.id }, today) }; val rows = sections.map { it.id to it.label }; val earliest = shiftDay(today, -(live { profile?.lateRecoveryDays } ?: 3))
    val pick = { subjectId: Int?, piece: LibraryItem? -> draft.update { it.copy(subjectId = subjectId, itemId = piece?.id, helpSegmentId = null, marks = if (piece != null && db.sectionsOf(piece.id).isNotEmpty()) emptyList() else marksFromPlan(syncPlan(emptyList(), emptyList(), piece))) } }
    val errors = newSessionErrors(d.notes, d.marks, i18n) + listOfNotNull(
        t("errors.pickSubject").takeIf { subject == null }, t("session.dateRequired").takeIf { date.isEmpty() }, t("session.helpDescribe").takeIf { d.needHelp && d.helpText.isBlank() }, t("logPage.helpNoItem").takeIf { d.needHelp && item == null },
    )
    LogPage(draft, t("logPage.free"), errors, rows, item, null, { it() }, save = {
        val title = item?.title ?: d.title.orEmpty().trim().ifEmpty { t("logPage.free") }
        val summary = sessionSummary(d.marks, history, item?.let { db.sessionsOf(it.id) }.orEmpty()) { entryLabel(it, sections) ?: title }
        val id = db.logSession(SessionTarget(subjectId = subject!!.id, linkType = if (item != null) TaskLinkType.item else TaskLinkType.free, itemId = item?.id, title = title), SessionInput(date, d.marks, d.notes, d.durationMs, d.improved, d.nextFocus, d.clips, d.helpText.trim().takeIf { d.needHelp && item != null }, d.helpSegmentId))
        Logged(id, title, summary)
    }) { attempted, problem ->
        val fields = listOfNotNull<@Composable () -> Unit>(
            { Labeled(t("logPage.dateLabel"), style = T.xs.medium) { DateField(date, { next -> draft.update { it.copy(date = next) } }, t("logPage.dateLabel"), min = earliest, max = today) } },
            if (subjects.size < 2) null else ({ Labeled(t("common.subject"), style = T.xs.medium) { SubjectSelect(subjects, subject?.id, { pick(it, null) }, t("common.subject")) } }),
            { Labeled(t("logPage.itemOptional"), style = T.xs.medium) { Select(item?.id, listOf(null to t("common.none")) + pieces.map { it.id to it.title }, { id -> pick(d.subjectId, pieces.find { it.id == id }) }, t("logPage.itemOptional")) } },
            if (item != null) null else ({ Labeled(t("logPage.titleLabel"), style = T.xs.medium) { Input(d.title.orEmpty(), { next -> draft.update { it.copy(title = next) } }, t("logPage.titleLabel"), placeholder = t("logPage.free"), max = 160) } }),
        )
        Cells(fields, if (wide) 2 else 1, gap = 16.dp) { it() }
        Column(Modifier.part()) { LogMarks(d.marks, { next -> draft.update { it.copy(marks = next) } }, rows, options, attempted, problem) { id -> val plan = syncPlan(emptyList(), sections.filter { it.id == id }, item); marksFromHistory(plan, history.associateBy { it.key })[0] } }
    }
}

private class Logged(val id: Int, val title: String, val summary: List<SummaryRow>)
/** What both ways of logging share: the draft that survives leaving, the recordings, the details of the whole session and the one way to finish, saving. `back` wraps the way back to where the page came from. */
@Composable
private fun LogPage(draft: Draft, title: String, errors: List<String>, sections: List<Pair<Int, String>>, item: LibraryItem?, taskId: Int?, back: (() -> Unit) -> Unit, fromPractice: Boolean = false, save: () -> Logged, after: () -> Unit = {}, head: @Composable ColumnScope.() -> Unit = {}, fields: @Composable ColumnScope.(Boolean, FocusRequester) -> Unit) {
    val nav = LocalNav.current; val context = LocalContext.current; val d = draft.value; var attempts by remember { mutableIntStateOf(0) }; val problem = remember { FocusRequester() }; val list = remember { FocusRequester() }
    var saved by remember { mutableStateOf<Logged?>(null) }; var discarding by remember { mutableStateOf(false) }
    val recorder = rememberRecorder { clip -> draft.update { it.copy(clips = it.clips + clip) } }
    val leave: () -> Unit = { if (draft.failed) context.ask(t("draft.leaveWarning")) { nav.back() } else nav.back() }
    // The first answer missing comes into view, so the musician sees which section; other problems show in their list.
    LaunchedEffect(attempts) { if (attempts > 0) try { problem.requestFocus() } catch (_: IllegalStateException) { list.requestFocus() } }
    BackHandler { leave() }
    val submit: () -> Unit = {
        if (errors.isNotEmpty()) attempts += 1
        else if (!recorder.on && saved == null && attempt { saved = save() }) {
            draft.clear(); taskId?.let(storage::dropOldMarks); val done = saved!!
            if (db.profile?.hideSessionSummary == true || done.summary.isEmpty()) { toast("${t("toast.sessionLogged")}\n${done.title}", action = t("toast.openSession")) { nav.go(Screen.OneSession(done.id)) }; nav.back() }
            after()
        }
    }
    Page(bar = { Btn(t("session.saveSession"), null, Modifier.weight(1f), enabled = !recorder.on && saved == null, onClick = submit) }) {
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextLink(t(if (fromPractice) "practice.practiceMode" else "nav.today"), Icons.ChevronLeft, style = T.of(13, 19.5).medium.primary) { back(leave) }
            if (!recorder.on) MenuButton(t("common.more")) { close -> MenuItem(t("draft.leave"), Icons.Bookmark) { close(); leave() }; if (d.hasContent) MenuItem(t("draft.discard"), Icons.Trash) { close(); discarding = true } }
        }
        PageHeader(title); head()
        FormCard(768.dp) {
            fields(attempts > 0, problem)
            Column(Modifier.part()) { ClipRecorder(recorder, d.clips, sections) { next -> draft.update { it.copy(clips = next) } } }
            SessionDetails(draft, item)
            if (attempts > 0) FormErrors(errors, Modifier.padding(top = 24.dp).focusTarget(list))
        }
        if (draft.failed || d.hasContent) Txt(t(if (draft.failed) "draft.storageFailed" else "draft.kept"), if (draft.failed) T.xs.destructive else T.xs.muted, Modifier.padding(vertical = 16.dp).semantics { liveRegion = LiveRegionMode.Polite })
    }
    if (discarding) ConfirmDialog(t("draft.discard"), t("draft.discardDescription"), { discarding = false }, t("draft.discard"), false) { db.discardClips(d.clips.map { it.uid }); draft.clear(); taskId?.let(storage::dropOldMarks); nav.back() }
    saved?.let { done -> if (done.summary.isNotEmpty() && db.profile?.hideSessionSummary != true) SummarySheet(done.summary, { saved = null; nav.back() }, { nav.go(Screen.OneSession(done.id), replace = true) }) { attempt { db.updateProfile { it.copy(hideSessionSummary = true) } }; nav.back() } }
}
/** Duration, notes and a question for the teacher, each in a row that opens its editor. */
@Composable
private fun SessionDetails(draft: Draft, item: LibraryItem?) = Column(Modifier.padding(top = 24.dp)) {
    val d = draft.value
    EditSection(t("session.duration"), d.durationMs?.let { "${(it / 60000.0).roundToInt()}" } ?: "—") { DurationField(d.durationMs) { next -> draft.update { it.copy(durationMs = next) } } }
    EditSection(t("session.notes"), listOf(d.notes, d.improved, d.nextFocus).find { !it.isNullOrBlank() } ?: "—") {
        val field = @Composable { label: String, value: String, hint: String, set: (String) -> Unit -> Labeled(label, style = T.xs.medium) { Input(value, set, label, placeholder = hint, multiline = true, max = 2000) } }
        field(t("session.notes"), d.notes, t("session.notesPlaceholder")) { next -> draft.update { it.copy(notes = next) } }
        field(t("reflection.improved"), d.improved.orEmpty(), "") { next -> draft.update { it.copy(improved = next) } }
        field(t("reflection.nextFocus"), d.nextFocus.orEmpty(), "") { next -> draft.update { it.copy(nextFocus = next) } }
    }
    EditSection(t("session.needHelp"), if (d.needHelp) d.helpText.trim().ifEmpty { t("session.flagLesson") } else "—") {
        ToggleRow(d.needHelp, { on -> draft.update { it.copy(needHelp = on) } }) { Column { Txt(t("session.needHelp"), T.sm.medium); Txt(t("session.flagLesson"), T.xs.muted) } }
        if (d.needHelp) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Input(d.helpText, { next -> draft.update { it.copy(helpText = next) } }, t("help.questionPlaceholder"), placeholder = t("help.questionPlaceholder"), multiline = true, max = 1000)
            QuestionSection(item?.id, d.helpSegmentId) { next -> draft.update { it.copy(helpSegmentId = next) } }
            Txt(if (item != null) t("logPage.helpLinked", "title" to item.title) else t("logPage.helpNoItem"), T.xs.muted)
        }
    }
}
/** What changed since the last time, right after saving. */
@Composable
private fun SummarySheet(rows: List<SummaryRow>, onClose: () -> Unit, onOpen: () -> Unit, onNever: () -> Unit) = Sheet(t("summary.title"), onClose, footer = {
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) { Btn(t("summary.dontShow"), look = Look.ghost, onClick = onNever); Btn(t("toast.openSession"), look = Look.outline, onClick = onOpen); Btn(t("summary.continue"), onClick = onClose) }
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
            row.targetPct?.let { pct -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { ProgressBar(pct / 100f * grown.value, Modifier.weight(1f).label(t("summary.ofTarget", "pct" to pct)), height = 6.dp); Txt("$pct%", T.xs.num.muted.copy(textAlign = TextAlign.End), Modifier.width(40.dp).clearAndSetSemantics { }) } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val good = @Composable { icon: Char, words: String -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic(icon, 14.dp, C.success); Txt(words, T.xs.success) } }
                if (row.reachedTarget) good(Icons.CheckCircle, t("summary.targetReached")); if (row.record) good(Icons.TrendingUp, t("summary.personalBest")); if (row.previous == null) Txt(t("summary.first"), T.xs.muted)
            }
        }
    }
}
