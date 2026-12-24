package com.virtuoso.practicejournal.feature.lessons.ui

import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.util.ULocale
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.address
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LessonFrequency
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.domain.QuotePool
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.pickQuote
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Paged
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TaskPrefill
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.TimeField
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.paperRaised
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberSave
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.undoable
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.LiveLesson
import com.virtuoso.practicejournal.data.addAssignment
import com.virtuoso.practicejournal.data.addNote
import com.virtuoso.practicejournal.data.deleteLesson
import com.virtuoso.practicejournal.data.ensureLesson
import com.virtuoso.practicejournal.data.homeworkToPlan
import com.virtuoso.practicejournal.data.ignoreAssignment
import com.virtuoso.practicejournal.data.lessonAt
import com.virtuoso.practicejournal.data.linkTask
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.planHomework
import com.virtuoso.practicejournal.data.reinsertNote
import com.virtuoso.practicejournal.data.removeNote
import com.virtuoso.practicejournal.data.resolveQuestions
import com.virtuoso.practicejournal.data.setLessonDate
import com.virtuoso.practicejournal.data.updateAssignment
import com.virtuoso.practicejournal.data.updateNote
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.lessons.domain.PlannedLesson
import com.virtuoso.practicejournal.feature.lessons.domain.lessonAgenda
import com.virtuoso.practicejournal.feature.lessons.domain.lessonRuleErrors
import com.virtuoso.practicejournal.feature.lessons.domain.openHomework
import com.virtuoso.practicejournal.feature.library.ui.ColorPicker
import com.virtuoso.practicejournal.feature.questions.domain.questionsOn
import com.virtuoso.practicejournal.feature.questions.ui.LessonLinks
import com.virtuoso.practicejournal.feature.questions.ui.RecapSheet
import com.virtuoso.practicejournal.liveLesson

private enum class LessonsTab(val title: String) { upcoming("lessons.upcoming"), recorded("lessons.recent"), teachers("lessons.teachers") }
private val muted @Composable get() = C.mutedForeground

@Composable
fun LessonsScreen() = Page {
    val nav = LocalNav.current; var tab by rememberSaveable { mutableStateOf(LessonsTab.upcoming) }; val pending = live { homeworkToPlan().size }; val asked = live { helpRequests.count("COALESCE({resolved}, 0) = 0") }
    var recap by remember { mutableStateOf<RecapOf?>(null) }; var editing by remember { mutableStateOf<TeacherForm?>(null) }; val add = { editing = TeacherForm(null) }
    PageHeader(t("nav.lessons")) {
        Btn({ recap = RecapOf(null) }, look = Look.outline) { Ic(Icons.MessageCircleQuestion); Txt(t("lessons.recap")); if (asked > 0) Txt("$asked", T.xs.num.copy(color = C.onPrimary), Modifier.background(C.primary, R4.full).padding(6.dp, 2.dp)) }
        Btn(t("lessons.addRecurrence"), Icons.Plus, look = Look.outline, onClick = add)
    }
    if (pending > 0) Row(Modifier.padding(bottom = 20.dp).fillMaxWidth().ruleTop(C.primary.alpha(0.3f)).ruleBottom(C.primary.alpha(0.3f)).press { nav.go(Screen.Homework) }.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Ic(Icons.ClipboardList, color = C.primary); Txt(t("lessons.assignments", "count" to pending), T.sm.medium.primary, Modifier.weight(1f)); Ic(Icons.ChevronRight, color = C.primary)
    }
    Tabs(tab, LessonsTab.entries.map { it to t(it.title) }, { tab = it }, Modifier.label(t("lessons.tabs")))
    val teachers = live { recurrences.active() }; val subjects = live { subjects.rows() }.associateBy { it.id }; val lang = i18n.lang
    if (tab == LessonsTab.recorded) Recorded(teachers, subjects)
    else if (teachers.isEmpty()) EmptyState(hint = t("lessons.empty"), quote = remember(lang) { pickQuote(QuotePool.lesson, lang) }, action = t("lessons.addRecurrence"), onAction = add)
    else if (tab == LessonsTab.upcoming) Upcoming(teachers, subjects) { recap = RecapOf(it) }
    else Teachers(teachers, subjects) { editing = TeacherForm(it) }
    recap?.let { RecapSheet(it.subject) { recap = null } }; editing?.let { TeacherSheet(it.teacher) { editing = null } }
}
private class RecapOf(val subject: Int?)
private class TeacherForm(val teacher: LessonRecurrence?)
@Composable
private fun SubjectLine(subject: Subject?, words: String) = Row(Modifier.padding(top = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { SubjectDot(subject); Txt(words, T.sm.muted) }
@Composable
private fun when_(lesson: PlannedLesson, day: String) = day + lesson.slot?.let { " · ${it.startTime}–${it.endTime}" }.orEmpty()

// ---------- Upcoming ----------

/** The next lesson of each teacher with its preparation, then the dates after those. */
@Composable
private fun Upcoming(teachers: List<LessonRecurrence>, subjects: Map<Int, Subject>, onQuestions: (Int) -> Unit) {
    val nav = LocalNav.current; val today = today(); val (next, later) = remember(teachers, today) { lessonAgenda(teachers, today) }
    if (next.isEmpty()) return EmptyState(hint = t("lessons.empty"))
    val log = { lesson: PlannedLesson -> nav.go(Screen.LiveLesson(recurrence = lesson.rec.id, date = lesson.date)) }
    Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
        next.forEach { key(it.rec.id) { NextLesson(it, subjects[it.rec.subjectId], { log(it) }) { onQuestions(it.rec.subjectId) } } }
        if (later.isNotEmpty()) Column {
            SectionHeader(t("lessons.later"))
            Paged(later, 5) { shown -> Ruled(shown, Modifier.ruleTop()) { lesson -> Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 14.dp else 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                val subject = subjects[lesson.rec.subjectId]; val now = lesson.date == today; SubjectDot(subject)
                Column(Modifier.weight(1f)) { Txt("${lesson.rec.teacher} · ${subject?.name ?: "—"}", T.sm.medium); Txt(when_(lesson, if (now) t("common.today") else formatDate(lesson.date, i18n.lang)), T.xs.num.muted) }
                Btn(t("lessons.log"), Icons.NotebookPen, look = if (now) Look.primary else Look.outline, size = Size.sm) { log(lesson) }
            } } }
        }
    }
}
/** "today", "tomorrow", a word of its own for the day after where the language has one, else "in 3 days". */
internal fun inDays(days: Int, lang: Lang): String = RelativeDateTimeFormatter.getInstance(ULocale(lang.locale)).run {
    listOf(Direction.THIS, Direction.NEXT, Direction.NEXT_2).getOrNull(days)?.let { format(it, AbsoluteUnit.DAY) } ?: format(days.toDouble(), Direction.NEXT, RelativeUnit.DAYS)
}
@Composable
private fun NextLesson(lesson: PlannedLesson, subject: Subject?, onLog: () -> Unit, onQuestions: () -> Unit) = Column(Modifier.fillMaxWidth().label("${t("lessons.nextLesson")}: ${lesson.rec.teacher}").paperRaised().padding(if (wide) 24.dp else 16.dp)) {
    val nav = LocalNav.current; val rec = lesson.rec; val lang = i18n.lang; val days = daysBetween(today(), lesson.date)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Txt(inDays(days, lang), T.xs.muted); Heading(rec.teacher, T.of(28, 35).serif.semibold, Modifier.padding(top = 4.dp))
        }
        Btn(t("lessons.log"), Icons.NotebookPen, onClick = onLog)
    }
    Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(6.dp)) { Ic(Icons.CalendarClock, 16.dp, muted, modifier = Modifier.padding(top = 2.dp)); Txt("${subject?.name ?: t("diary.otherSubject")} · ${when_(lesson, formatDate(lesson.date, lang, DateStyle.weekdayShort))}", T.sm.muted) }
    // Homework given in a lesson, on one line: it goes to that day's lesson, created on first use.
    var typed by remember { mutableStateOf("") }; val add = { val text = typed.trim(); if (text.isNotEmpty() && attempt { db.addAssignment(db.ensureLesson(rec.subjectId, rec, lesson.date), text) }) typed = "" }
    Row(Modifier.padding(top = 16.dp).ruleTop().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
        Input(typed, { typed = it }, t("homework.add"), Modifier.weight(1f), t("homework.textPlaceholder"), onSubmit = add); IconBtn(Icons.Plus, t("common.add"), look = Look.outline, enabled = typed.isNotBlank(), onClick = add)
    }
    val given = live(rec) { assignments.rows() }; val planned = live(given) { tasks.active("id IN ?", given.flatMap { it.taskIds }) }; val homework = live(rec, given, planned) { openHomework(rec, given, lessons.rows(), planned) }
    val questions = live(rec.subjectId) { questionsOn(rec.subjectId, helpRequests.rows(), library.active()) }.filter { !it.resolved }; val part = T.xs.serif.semibold
    Details(t("lessons.preparationCount", "homework" to homework.size, "questions" to questions.size), Modifier.padding(top = 16.dp).ruleTop().padding(top = 12.dp), homework.size + questions.size in 1..6, T.of(13, 19.5).medium.primary) { Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(t("homework.addShort"), part)
            if (homework.isEmpty()) Txt(t("lessons.noOpenHomework"), T.xs.muted) else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { homework.forEach { a -> key(a.id) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.padding(top = 8.dp).size(12.dp).border(1.dp, C.border, R4.sm)); Txt(a.text, T.sm, Modifier.weight(1f).padding(vertical = 4.dp))
                val linked = planned.count { it.id in a.taskIds }
                if (linked > 0) Txt(t("homework.tasksLinked", "count" to linked), T.xs.primary, Modifier.padding(vertical = 4.dp)) else TextLink(t("lessons.makeTask"), style = T.xs.medium.primary) { nav.go(taskFrom(a, rec.subjectId)) }
                IgnoreButton(a)
            } } } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(t("lessons.questionsShort"), part)
            if (questions.isEmpty()) Txt(t("recap.noOpenQuestions"), T.xs.muted) else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { questions.forEach { q -> key(q.id) {
                CheckBox(false, { if (attempt(t("lessons.preparationError")) { db.resolveQuestions(listOf(q.id)) }) toast(t("toast.markedResolved")) }, text = q.question, label = t("lessons.resolveQuestion", "question" to q.question))
            } } }
            Btn(t("lessons.questionsShort"), Icons.MessageCircleQuestion, look = Look.ghost, size = Size.sm, onClick = onQuestions)
        }
    } }
}
private fun taskFrom(a: Assignment, subjectId: Int?) = Screen.NewTask(today(), TaskPrefill(subject = subjectId, title = a.text, assignment = a.id))
@Composable
private fun IgnoreButton(a: Assignment, onDone: () -> Unit = {}) = IconBtn(Icons.Close, "${t("common.ignore")}: ${a.text}") { undoable(t("toast.ignored"), { db.ignoreAssignment(a.id, true); onDone() }) { db.ignoreAssignment(a.id, false) } }

// ---------- Recorded ----------

/** Lessons already held: what was said and what was assigned. */
@Composable
private fun Recorded(teachers: List<LessonRecurrence>, subjects: Map<Int, Subject>) {
    val nav = LocalNav.current; val held = live { lessons.rows(order = "{date} DESC, {createdAt} DESC") }; var removing by remember { mutableStateOf<Int?>(null) }
    if (held.isEmpty()) return EmptyState(t("lessons.noLessonsLogged"))
    Paged(held, 5) { shown ->
        val homework = live(shown) { assignments.rows("{lessonId} IN ?", shown.map { it.id }) }.groupBy { it.lessonId }; val planned = live(homework) { tasks.active("id IN ?", homework.values.flatten().flatMap { it.taskIds }) }
        Ruled(shown, Modifier.ruleTop().ruleBottom()) { lesson -> Column(Modifier.fillMaxWidth().padding(vertical = 20.dp)) {
            val subject = subjects[lesson.subjectId]; val day = formatDate(lesson.date, i18n.lang)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Heading(day, T.of(24, 30).serif.semibold)
                    SubjectLine(subject, listOfNotNull(lesson.snapshot?.teacher ?: teachers.find { it.id == lesson.recurrenceId }?.teacher, subject?.name ?: lesson.snapshot?.subjectName).joinToString(" · ").ifEmpty { "—" })
                }
                IconBtn(Icons.Pencil, "${t("common.edit")} $day", tint = muted) { nav.go(Screen.LiveLesson(lesson = lesson.id)) }; IconBtn(Icons.Trash, "${t("common.delete")} $day", tint = muted) { removing = lesson.id }
            }
            val part = T.xs.serif.medium.muted.spaced
            if (lesson.notes.isNotEmpty()) { Heading(t("lessonLive.notes").uppercase(), part, Modifier.padding(top = 12.dp)); Column(Modifier.padding(start = 20.dp, top = 4.dp), Arrangement.spacedBy(2.dp)) { lesson.notes.forEach { Txt(it.text, T.sm) } } }
            homework[lesson.id]?.let { given -> Heading(t("homework.addShort").uppercase(), part, Modifier.padding(top = 12.dp, bottom = 4.dp)); given.forEach { a -> key(a.id) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                val linked = planned.filter { it.id in a.taskIds }
                if (linked.isEmpty()) Ic(Icons.ClipboardList, 16.dp, muted) else Ic(Icons.CheckCircle, 16.dp, C.primary); Txt(a.text, T.sm, Modifier.weight(1f).padding(vertical = 8.dp))
                if (linked.isNotEmpty()) Txt("→ ${linked.singleOrNull()?.title ?: t("homework.tasksLinked", "count" to linked.size)}", T.xs.primary, Modifier.weight(0.6f, false), 1)
                else if (a.ignored == true) TextLink(t("lessons.ignoredRestore"), style = T.xs.muted.italic) { if (attempt { db.ignoreAssignment(a.id, false) }) toast(t("toast.restored")) }
                else { TextLink(t("lessons.makeTask"), style = T.xs.medium.primary) { nav.go(taskFrom(a, lesson.subjectId)) }; IgnoreButton(a) }
            } } } }
        } }
    }
    removing?.let { id -> ConfirmDialog(t("dialog.deleteLesson"), t("dialog.deleteLessonDesc"), { removing = null }) { if (attempt { db.deleteLesson(id) }) toast(t("toast.lessonDeleted")) } }
}

// ---------- Teachers ----------

@Composable
private fun Teachers(teachers: List<LessonRecurrence>, subjects: Map<Int, Subject>, onEdit: (LessonRecurrence) -> Unit) {
    val nav = LocalNav.current; var removing by remember { mutableStateOf<Int?>(null) }
    Paged(teachers, 5) { shown -> Ruled(shown, Modifier.ruleTop().ruleBottom()) { rec -> Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { Txt(rec.teacher, T.of(24, 30).serif.semibold); SubjectLine(subjects[rec.subjectId], subjects[rec.subjectId]?.name ?: "—") }
            IconBtn(Icons.Pencil, "${t("common.edit")} ${rec.teacher}", tint = muted) { onEdit(rec) }; IconBtn(Icons.Trash, "${t("common.delete")} ${rec.teacher}", tint = muted) { removing = rec.id }
        }
        Column(Modifier.padding(top = 6.dp, bottom = 8.dp), Arrangement.spacedBy(2.dp)) { rec.schedules.forEach { slot -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Ic(Icons.CalendarClock, 14.dp, muted); Txt("${t("weekday.${slot.dayOfWeek}")} · ${slot.startTime}–${slot.endTime} · ${t("teacher.freq.${slot.frequency}")}", T.xs.num.muted)
        } } }
        TextLink(t("lessons.log"), Icons.NotebookPen, style = T.of(13, 19.5).medium.primary) { nav.go(Screen.LiveLesson(recurrence = rec.id, date = today())) }
        LessonLinks(rec.subjectId)
    } } }
    removing?.let { id -> ConfirmDialog(t("dialog.removeTeacher"), t("dialog.removeTeacherDesc"), { removing = null }, t("common.remove")) { if (attempt { db.recurrences.delete(id) }) toast(t("toast.removed")) } }
}
@Composable
private fun TeacherSheet(teacher: LessonRecurrence?, onClose: () -> Unit) {
    val slot = LessonScheduleSlot(1, "17:00", "18:00", LessonFrequency.weekly)
    var subjectId by remember { mutableStateOf(teacher?.subjectId) }; var d by remember { mutableStateOf(teacher ?: LessonRecurrence(subjectId = 0, teacher = "", startDate = today(), color = ColorKey.terracotta, createdAt = now())) }
    val slots = d.schedules.ifEmpty { listOf(slot) }; val setSlots = { next: List<LessonScheduleSlot> -> d = d.copy(schedules = next) }; val errors = lessonRuleErrors(subjectId, d.teacher, d.startDate, slots, i18n); val save = rememberSave()
    Sheet(t(if (teacher != null) "teacher.edit" else "teacher.new"), onClose, footer = { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn(t("common.cancel"), null, Modifier.weight(1f), Look.outline, onClick = onClose)
        Btn(t(if (teacher != null) "common.save" else "common.add"), null, Modifier.weight(1f), enabled = errors.isEmpty()) {
            if (save { d.copy(subjectId = subjectId!!, teacher = d.teacher.trim(), schedules = slots).let { if (teacher != null) db.recurrences.put(it) else db.recurrences.add(it) } }) { toast(t(if (teacher != null) "toast.updated" else "toast.added")); onClose() }
        }
    } }) {
        val small = T.xs.medium
        Labeled(t("common.subject"), style = small) { SubjectSelect(live { subjects.active() }, subjectId, { subjectId = it }, t("common.subject"), placeholder = t("tasks.pickSubject")) }
        Labeled(t("teacher.teacherName"), style = small) { Input(d.teacher, { d = d.copy(teacher = it) }, t("teacher.teacherName"), placeholder = t("common.name")) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Txt(t("teacher.schedules"), small); Btn(t("teacher.addSchedule"), Icons.Plus, look = Look.ghost, size = Size.sm) { setSlots(slots + slot) } }
            slots.forEachIndexed { i, s -> Column(Modifier.fillMaxWidth().background(C.card.alpha(0.4f), R4.lg).border(1.dp, C.border.alpha(0.6f), R4.lg).padding(12.dp), Arrangement.spacedBy(12.dp)) {
                val set = { next: LessonScheduleSlot -> setSlots(slots.toMutableList().also { it[i] = next }) }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Txt(t("teacher.scheduleN", "n" to i + 1).uppercase(), T.xs.muted.spaced); if (slots.size > 1) IconBtn(Icons.Trash, t("common.delete"), tint = muted) { setSlots(slots.filterIndexed { at, _ -> at != i }) } }
                Cells(listOf<@Composable () -> Unit>(
                    { Labeled(t("teacher.day"), style = small) { Select(s.dayOfWeek, (0..6).map { it to t("weekday.$it") }, { set(s.copy(dayOfWeek = it)) }, t("teacher.day")) } },
                    { Labeled(t("teacher.frequency"), style = small) { Select(s.frequency, LessonFrequency.entries.map { it to t("teacher.freq.$it") }, { set(s.copy(frequency = it)) }, t("teacher.frequency")) } },
                    { Labeled(t("teacher.start"), style = small) { TimeField(s.startTime, { set(s.copy(startTime = it)) }, t("teacher.start")) } },
                    { Labeled(t("teacher.end"), style = small) { TimeField(s.endTime, { set(s.copy(endTime = it)) }, t("teacher.end")) } },
                ), 2, gap = 12.dp) { it() }
            } }
        }
        Labeled(t("teacher.startDate"), style = small) { DateField(d.startDate, { d = d.copy(startDate = it) }, t("teacher.startDate")) }
        Labeled(t("teacher.color"), style = small) { ColorPicker(ColorKey.entries.take(5), d.color) { d = d.copy(color = it!!) } }
        FormErrors(errors)
    }
}

// ---------- A lesson being held ----------

/** Kept open from start to end of the lesson: homework and notes are saved as they are sent, the text not sent yet survives leaving. */
@Composable
fun LiveLessonScreen(at: Screen.LiveLesson) {
    val nav = LocalNav.current; val given = live(at.lesson) { at.lesson?.let { lessons[it] } }; val recurrenceId = if (at.lesson != null) given?.recurrenceId else at.recurrence
    val rec = live(recurrenceId) { recurrences[recurrenceId]?.takeIf { it.deletedAt == null } }; val subjectId = given?.subjectId ?: rec?.subjectId ?: at.subject; val subject = live(subjectId) { subjects[subjectId]?.takeIf { it.deletedAt == null } }; val date = given?.date ?: at.date ?: today()
    val missing = if (at.lesson != null) given == null else if (at.recurrence != null) rec == null else subject == null
    // A lesson or teacher deleted elsewhere: nothing left to resume.
    LaunchedEffect(at, missing) { if (missing) { liveLesson.clear(); nav.go(Screen.Lessons, replace = true) } else liveLesson.address = at.address }
    if (missing || subjectId == null) return
    val lesson = given ?: live(subjectId, recurrenceId, date) { lessonAt(subjectId, recurrenceId, date) }; val homework = live(lesson?.id) { lesson?.let { assignments.rows("{lessonId} = ?", it.id) }.orEmpty() }
    // The row appears with the first thing written.
    val lessonId = { lesson?.id ?: db.ensureLesson(subjectId, rec, date) }
    // No date in the scope: one lesson at a time, and a new date must not hide the text being typed.
    val scope = at.lesson?.let { "lesson-$it" } ?: at.recurrence?.let { "recurrence-$it" } ?: "subject-$subjectId"; val addHomework = { text: String -> db.addAssignment(lessonId(), text); Unit }; val addNote = { text: String -> db.addNote(lessonId(), text); Unit }
    var dateError by remember { mutableStateOf<String?>(null) }; var discarding by remember { mutableStateOf(false) }; val fields = remember { listOf(FocusRequester(), FocusRequester()) }
    val finish = {
        // Text typed but not sent is saved first, each on its own, so that a retry adds nothing twice.
        val saved = listOf("$scope-homework" to addHomework, "$scope-notes" to addNote).all { (draft, add) -> liveLesson.draft(draft).let { text -> text.isBlank() || attempt(t("lessonLive.notSaved")) { add(text) }.also { if (it) liveLesson.write(draft, "") } } }
        if (saved) { liveLesson.clear(); nav.up(Screen.Lessons) }
    }
    Page { Column(Modifier.widthIn(max = 672.dp)) {
        PageHeader(t("lessonLive.title")) { Btn(t("lessonLive.finish"), onClick = finish) }
        Column(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(4.dp)) {
            Txt(listOfNotNull(rec?.teacher ?: lesson?.snapshot?.teacher, subject?.name ?: lesson?.snapshot?.subjectName).joinToString(" · "), T.sm.medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(t("common.date"), T.sm.muted)
                    DateField(date, { next ->
                        dateError = null
                        if (next.isNotEmpty() && next != date) {
                            val moved = attempt { if (lesson != null && !db.setLessonDate(lesson.id, next)) dateError = t("lessonLive.dateTaken") }
                            if (moved && dateError == null && at.lesson == null) nav.go(at.copy(date = next), replace = true)
                        }
                    }, t("common.date"), Modifier.width(170.dp), invalid = dateError != null)
                }
                LessonLinks(subjectId)
                Btn(t("lessonLive.toDiary"), Icons.CalendarDays, look = Look.ghost) { nav.go(Screen.Today()) }
                Btn({ discarding = true }, look = Look.ghost) { Ic(Icons.Trash, color = C.destructive); Txt(t("lessonLive.discard"), T.control.medium.destructive) }
            }
            dateError?.let { Txt(it, T.sm.destructive, Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            EntryField(t("lessonLive.homework"), t("homework.textPlaceholder"), t("homework.add"), "$scope-homework", false, fields[0], addHomework)
            EntryField(t("lessonLive.notes"), t("lessonLive.notePlaceholder"), t("lessonLive.addNote"), "$scope-notes", true, fields[1], addNote)
        }
        val notes = lesson?.notes.orEmpty()
        if (homework.isNotEmpty() || notes.isNotEmpty()) Column(Modifier.part(32.dp), Arrangement.spacedBy(28.dp)) {
            Entries(t("lessonLive.homework"), homework, { it.id to it.text }, false, fields[0], { a, text -> db.updateAssignment(a.id, text) }, { db.assignments.delete(it.id) }) { a, _ -> db.assignments.put(a) }
            Entries(t("lessonLive.notes"), notes, { it.id to it.text }, true, fields[1], { n, text -> db.updateNote(lessonId(), n.id, text) }, { db.removeNote(lessonId(), it.id) }) { n, index -> db.reinsertNote(lessonId(), n, index) }
        }
    } }
    if (discarding) ConfirmDialog(t("dialog.deleteLesson"), t("dialog.deleteLessonDesc"), { discarding = false }) { if (attempt { lesson?.let { db.deleteLesson(it.id) } }) { liveLesson.clear(); toast(t("toast.lessonDeleted")); nav.go(Screen.Lessons, replace = true) } }
}
/** Grows with its text, up to a part of the screen. */
@Composable
private fun GrowField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier, hint: String = "", multiline: Boolean, focus: FocusRequester? = null, invalid: String? = null, onSubmit: () -> Unit) =
    Input(value, onChange, label, modifier.heightIn(max = LocalWindow.current.height * 0.4f), hint, multiline = true, minHeight = 44.dp, style = T.of(16, 22), invalid = invalid, focus = focus, autoFocus = invalid != null || focus == null, onSubmit = if (multiline) null else onSubmit)
@Composable
private fun EntryField(title: String, hint: String, addLabel: String, scope: String, multiline: Boolean, focus: FocusRequester, onAdd: (String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val text = liveLesson.draft(scope); val add = { if (text.isNotBlank() && attempt(t("lessonLive.notSaved")) { onAdd(text) }) liveLesson.write(scope, "") }
    // The stored draft is trimmed of nothing: what is typed is what shows.
    var typed by remember(scope) { mutableStateOf(text) }; if (text.isEmpty() && typed.isNotBlank()) typed = ""
    Txt(title.uppercase(), T.xs.semibold.muted.spaced)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        GrowField(typed, { typed = it; liveLesson.write(scope, it) }, title, Modifier.weight(1f), hint, multiline, focus, onSubmit = add); IconBtn(Icons.Plus, addLabel, look = Look.outline, enabled = typed.isNotBlank(), onClick = add)
    }
}
/** Homework or notes of the lesson, newest first: changed in place, deleted with a way back to the same position. */
@Composable
private fun <E> Entries(title: String, entries: List<E>, read: (E) -> Pair<Any, String>, multiline: Boolean, field: FocusRequester, onEdit: (E, String) -> Unit, onRemove: (E) -> Unit, onRestore: (E, Int) -> Unit) {
    var editing by remember { mutableStateOf<Any?>(null) }; if (entries.isEmpty()) return
    Column {
        Heading(title, T.of(20, 27.5).serif.semibold)
        Ruled(entries.withIndex().reversed(), Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }) { (index, entry) -> val (id, words) = read(entry); key(id) {
            if (editing == id) FlowRow(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
                var text by remember { mutableStateOf(words) }; var empty by remember { mutableStateOf(false) }
                val save = { if (text.isBlank()) empty = true else if (attempt(t("lessonLive.notSaved")) { onEdit(entry, text) }) editing = null }
                GrowField(text, { text = it; empty = false }, "${t("common.edit")}: $words", Modifier.fillMaxWidth(), multiline = multiline, invalid = if (empty) t("lessonLive.emptyEdit") else null, onSubmit = save)
                if (empty) Txt(t("lessonLive.emptyEdit"), T.xs.destructive, Modifier.fillMaxWidth()); Btn(t("common.cancel"), look = Look.outline) { editing = null }; Btn(t("common.save"), onClick = save)
            } else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Txt(words, T.of(14, 19.25), Modifier.weight(1f).padding(vertical = 10.dp)); IconBtn(Icons.Pencil, "${t("common.edit")}: $words", tint = muted) { editing = id }
                IconBtn(Icons.Trash, "${t("common.delete")}: $words", tint = muted) { if (entries.size == 1) field.requestFocus(); undoable(t("lessonLive.removed"), { onRemove(entry) }) { onRestore(entry, index) } }
            }
        } }
    }
}

// ---------- Homework to plan ----------

@Composable
fun HomeworkScreen() = Page {
    val nav = LocalNav.current; val waiting = live { homeworkToPlan() }; val lessons = live(waiting) { lessons[waiting.map { it.lessonId }] }.associateBy { it.id }; val subjects = live { subjects.rows() }; var planning by remember { mutableStateOf<Int?>(null) }
    BackLink(t("common.back")) { nav.up(Screen.Lessons) }; PageHeader(t("assignments.title"))
    if (waiting.isEmpty()) return@Page EmptyState(t("assignments.allCaughtUp"), t("assignments.noneWaiting"))
    Paged(waiting, 8) { shown -> Ruled(shown, Modifier.ruleTop()) { a -> key(a.id) { Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        val lesson = lessons[a.lessonId]; val open = planning == a.id
        val words = @Composable { modifier: Modifier -> Row(modifier, Arrangement.spacedBy(12.dp)) { SubjectDot(subjects.find { it.id == lesson?.subjectId }, Modifier.padding(top = 6.dp)); Column { Txt(a.text, T.of(14, 19.25)); lesson?.let { Txt(formatDate(it.date, i18n.lang), T.xs.muted, Modifier.padding(top = 4.dp)) } } } }
        val actions = @Composable { Btn(t("assignments.makeTask"), Icons.Link, Modifier.expandable(open) { planning = if (open) null else a.id }, if (open) Look.secondary else Look.outline, Size.sm) { planning = if (open) null else a.id }; IgnoreButton(a) { if (open) planning = null } }
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { words(Modifier.weight(1f)); actions() } else { words(Modifier.fillMaxWidth()); Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { actions() } }
        if (open) PlanHomework(a, lesson?.subjectId) { planning = null }
    } } } }
}
/** Pick days to create a task on each, or link the homework to a task already there. */
@Composable
private fun PlanHomework(a: Assignment, subjectId: Int?, onDone: () -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 12.dp).ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
    val nav = LocalNav.current; val today = today(); var days by remember { mutableStateOf(emptySet<String>()) }
    val open = live(subjectId, today) { tasks.active("{subjectId} = ? AND {date} >= ?", subjectId ?: -1, today, order = "{date}") }.filter { !it.done && it.skipped != true }
    FlowRow(Modifier.label(t("assignments.pickDays")), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { (0..6).forEach { ahead ->
        val date = shiftDay(today, ahead); val on = date in days
        Box(Modifier.heightIn(min = 44.dp).widthIn(min = 56.dp).clip(R4.md).background(if (on) C.primary else Color.Transparent).border(1.dp, if (on) C.primary else C.border, R4.md).toggleable(on, role = Role.Checkbox) { days = if (it) days + date else days - date }.padding(horizontal = 12.dp), Alignment.Center) {
            Txt(if (ahead == 0) t("common.today") else formatDate(date, i18n.lang, DateStyle.weekdayShort), T.xs.medium.copy(color = if (on) C.onPrimary else C.mutedForeground))
        }
    } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Btn(t("assignments.create", "count" to maxOf(1, days.size)), Icons.Plus, size = Size.sm, enabled = days.isNotEmpty() && subjectId != null) { if (attempt { db.planHomework(a, subjectId!!, days.sorted()) }) { toast(t("assignments.created", "count" to days.size)); onDone() } }
        Btn(t("assignments.moreOptions"), look = Look.ghost, size = Size.sm) { nav.go(taskFrom(a, subjectId)) }
        if (open.isNotEmpty()) Select(null, listOf(null to t("assignments.linkExisting")) + open.map { it.id to "${formatDate(it.date, i18n.lang)} · ${it.title}" }, { id -> if (id != null && attempt { db.linkTask(a.id, id) }) onDone() }, t("assignments.linkExisting"), Modifier.widthIn(max = 256.dp))
    }
}
