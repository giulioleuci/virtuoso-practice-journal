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
import androidx.compose.runtime.staticCompositionLocalOf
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
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.next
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
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.TimeField
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.now
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.paperRaised
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.lessons.data.LiveLesson
import com.virtuoso.practicejournal.feature.lessons.domain.LessonAddress
import com.virtuoso.practicejournal.feature.lessons.domain.PlannedLesson
import com.virtuoso.practicejournal.feature.lessons.state.LessonField
import com.virtuoso.practicejournal.feature.lessons.state.LessonModels
import com.virtuoso.practicejournal.feature.lessons.state.LiveLessonModel
import com.virtuoso.practicejournal.feature.library.ui.ColorPicker
import com.virtuoso.practicejournal.feature.questions.ui.LessonLinks
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import com.virtuoso.practicejournal.feature.questions.ui.RecapSheet

val LocalLessons = staticCompositionLocalOf<LessonModels> { error("No lessons") }
private val LessonAddress.screen get() = Screen.LiveLesson(lesson, recurrence, subject, date)
val Screen.LiveLesson.address get() = LessonAddress(lesson, recurrence, subject, date)
/** The screen of the lesson being taken, to go back to it. */
val openLesson: Screen.LiveLesson? @Composable get() {
    val models = LocalLessons.current; val lesson = models.open
    LaunchedEffect(lesson) { models.forgetMissing() }
    return lesson?.screen
}

private enum class LessonsTab(val title: String) { upcoming("lessons.upcoming"), recorded("lessons.recent"), teachers("lessons.teachers") }
private val muted @Composable get() = C.mutedForeground

@Composable
fun LessonsScreen() = Page {
    val nav = LocalNav.current; val models = LocalLessons.current; var tab by rememberSaveable { mutableStateOf(LessonsTab.upcoming) }; val pending = models.toPlan.size; val asked = models.openQuestions; val teachers = models.teachers; val lang = i18n.lang
    var recap by remember { mutableStateOf<RecapOf?>(null) }; var editing by remember { mutableStateOf<TeacherOf?>(null) }; val add = { editing = TeacherOf(null) }
    PageHeader(t("nav.lessons")) {
        Btn({ recap = RecapOf(null) }, look = Look.outline) { Ic(Icons.MessageCircleQuestion); Txt(t("lessons.recap")); if (asked > 0) Txt("$asked", T.xs.num.copy(color = C.onPrimary), Modifier.background(C.primary, R4.full).padding(6.dp, 2.dp)) }
        Btn(t("lessons.addRecurrence"), Icons.Plus, look = Look.outline, onClick = add)
    }
    if (pending > 0) Row(Modifier.padding(bottom = 20.dp).fillMaxWidth().ruleTop(C.primary.alpha(0.3f)).ruleBottom(C.primary.alpha(0.3f)).press { nav.go(Screen.Homework) }.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Ic(Icons.ClipboardList, color = C.primary); Txt(t("lessons.assignments", "count" to pending), T.sm.medium.primary, Modifier.weight(1f)); Ic(Icons.ChevronRight, color = C.primary)
    }
    Tabs(tab, LessonsTab.entries.map { it to t(it.title) }, { tab = it }, Modifier.label(t("lessons.tabs")))
    if (tab == LessonsTab.recorded) Recorded()
    else if (teachers.isEmpty()) EmptyState(hint = t("lessons.empty"), quote = remember(lang) { pickQuote(QuotePool.lesson, lang) }, action = t("lessons.addRecurrence"), onAction = add)
    else if (tab == LessonsTab.upcoming) Upcoming { recap = RecapOf(it) }
    else Teachers { editing = TeacherOf(it) }
    recap?.let { RecapSheet(it.subject) { recap = null } }; editing?.let { TeacherSheet(it.teacher) { editing = null } }
}
private class RecapOf(val subject: Int?)
private class TeacherOf(val teacher: LessonRecurrence?)
@Composable
private fun SubjectLine(subject: Subject?, words: String) = Row(Modifier.padding(top = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { SubjectDot(subject); Txt(words, T.sm.muted) }
@Composable
private fun when_(lesson: PlannedLesson, day: String) = day + lesson.slot?.let { " · ${it.startTime}–${it.endTime}" }.orEmpty()

// ---------- Upcoming ----------

/** The next lesson of each teacher with its preparation, then the dates after those. */
@Composable
private fun Upcoming(onQuestions: (Int) -> Unit) {
    val nav = LocalNav.current; val models = LocalLessons.current; val subjects = models.subjects; val today = today(); val (next, later) = models.agenda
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
    val nav = LocalNav.current; val models = LocalLessons.current; val rec = lesson.rec; val lang = i18n.lang; val days = daysBetween(today(), lesson.date)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Txt(inDays(days, lang), T.xs.muted); Heading(rec.teacher, T.of(28, 35).serif.semibold, Modifier.padding(top = 4.dp))
        }
        Btn(t("lessons.log"), Icons.NotebookPen, onClick = onLog)
    }
    Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(6.dp)) { Ic(Icons.CalendarClock, 16.dp, muted, modifier = Modifier.padding(top = 2.dp)); Txt("${subject?.name ?: t("diary.otherSubject")} · ${when_(lesson, formatDate(lesson.date, lang, DateStyle.weekdayShort))}", T.sm.muted) }
    // Homework given in a lesson, on one line: it goes to that day's lesson, created on first use.
    var typed by remember { mutableStateOf("") }; val add = { val text = typed.trim(); if (text.isNotEmpty() && models.addHomework(lesson, text)) typed = "" }
    Row(Modifier.padding(top = 16.dp).ruleTop().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
        Input(typed, { typed = it }, t("homework.add"), Modifier.weight(1f), t("homework.textPlaceholder"), onSubmit = add); IconBtn(Icons.Plus, t("common.add"), look = Look.outline, enabled = typed.isNotBlank(), onClick = add)
    }
    val homework by remember(rec) { models.homeworkOf(rec) }; val questions by remember(rec) { models.questionsFor(rec) }; val asked = LocalQuestions.current; val preparationError = t("lessons.preparationError"); val part = T.xs.serif.semibold
    Details(t("lessons.preparationCount", "homework" to homework.size, "questions" to questions.size), Modifier.padding(top = 16.dp).ruleTop().padding(top = 12.dp), homework.size + questions.size in 1..6, T.of(13, 19.5).medium.primary) { Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(t("homework.addShort"), part)
            if (homework.isEmpty()) Txt(t("lessons.noOpenHomework"), T.xs.muted) else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { homework.forEach { (a, linked) -> key(a.id) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.padding(top = 8.dp).size(12.dp).border(1.dp, C.border, R4.sm)); Txt(a.text, T.sm, Modifier.weight(1f).padding(vertical = 4.dp))
                if (linked > 0) Txt(t("homework.tasksLinked", "count" to linked), T.xs.primary, Modifier.padding(vertical = 4.dp)) else TextLink(t("lessons.makeTask"), style = T.xs.medium.primary) { nav.go(taskFrom(a, rec.subjectId)) }
                IgnoreButton(a)
            } } } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading(t("lessons.questionsShort"), part)
            if (questions.isEmpty()) Txt(t("recap.noOpenQuestions"), T.xs.muted) else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { questions.forEach { q -> key(q.id) {
                CheckBox(false, { asked.resolve(q, preparationError) }, text = q.question, label = t("lessons.resolveQuestion", "question" to q.question))
            } } }
            Btn(t("lessons.questionsShort"), Icons.MessageCircleQuestion, look = Look.ghost, size = Size.sm, onClick = onQuestions)
        }
    } }
}
private fun taskFrom(a: Assignment, subjectId: Int?) = Screen.NewTask(prefill = TaskPrefill(subject = subjectId, title = a.text, assignment = a.id))
@Composable
private fun IgnoreButton(a: Assignment, onDone: () -> Unit = {}) { val models = LocalLessons.current; IconBtn(Icons.Close, "${t("common.ignore")}: ${a.text}") { if (models.ignore(a)) onDone() } }

// ---------- Recorded ----------

/** Lessons already held: what was said and what was assigned. */
@Composable
private fun Recorded() {
    val nav = LocalNav.current; val models = LocalLessons.current; val teachers = models.teachers; val subjects = models.subjects; val held = models.held; var removing by remember { mutableStateOf<Int?>(null) }
    if (held.isEmpty()) return EmptyState(t("lessons.noLessonsLogged"))
    Paged(held, 5) { shown ->
        val homework by remember(shown) { models.givenIn(shown) }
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
            homework[lesson.id]?.let { given -> Heading(t("homework.addShort").uppercase(), part, Modifier.padding(top = 12.dp, bottom = 4.dp)); given.forEach { (a, linked) -> key(a.id) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                if (linked.isEmpty()) Ic(Icons.ClipboardList, 16.dp, muted) else Ic(Icons.CheckCircle, 16.dp, C.primary); Txt(a.text, T.sm, Modifier.weight(1f).padding(vertical = 8.dp))
                if (linked.isNotEmpty()) Txt("→ ${linked.singleOrNull()?.title ?: t("homework.tasksLinked", "count" to linked.size)}", T.xs.primary, Modifier.weight(0.6f, false), 1)
                else if (a.ignored == true) TextLink(t("lessons.ignoredRestore"), style = T.xs.muted.italic) { models.restore(a) }
                else { TextLink(t("lessons.makeTask"), style = T.xs.medium.primary) { nav.go(taskFrom(a, lesson.subjectId)) }; IgnoreButton(a) }
            } } } }
        } }
    }
    removing?.let { id -> ConfirmDialog(t("dialog.deleteLesson"), t("dialog.deleteLessonDesc"), { removing = null }) { models.deleteLesson(id) } }
}

// ---------- Teachers ----------

@Composable
private fun Teachers(onEdit: (LessonRecurrence) -> Unit) {
    val nav = LocalNav.current; val models = LocalLessons.current; val subjects = models.subjects; val today = today(); var removing by remember { mutableStateOf<Int?>(null) }
    Paged(models.teachers, 5) { shown -> Ruled(shown, Modifier.ruleTop().ruleBottom()) { rec -> Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { Txt(rec.teacher, T.of(24, 30).serif.semibold); SubjectLine(subjects[rec.subjectId], subjects[rec.subjectId]?.name ?: "—") }
            IconBtn(Icons.Pencil, "${t("common.edit")} ${rec.teacher}", tint = muted) { onEdit(rec) }; IconBtn(Icons.Trash, "${t("common.delete")} ${rec.teacher}", tint = muted) { removing = rec.id }
        }
        Column(Modifier.padding(top = 6.dp, bottom = 8.dp), Arrangement.spacedBy(2.dp)) { rec.schedules.forEach { slot -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Ic(Icons.CalendarClock, 14.dp, muted); Txt("${t("weekday.${slot.dayOfWeek}")} · ${slot.startTime}–${slot.endTime} · ${t("teacher.freq.${slot.frequency}")}", T.xs.num.muted)
        } } }
        TextLink(t("lessons.log"), Icons.NotebookPen, style = T.of(13, 19.5).medium.primary) { nav.go(Screen.LiveLesson(recurrence = rec.id, date = today)) }
        LessonLinks(rec.subjectId)
    } } }
    removing?.let { id -> ConfirmDialog(t("dialog.removeTeacher"), t("dialog.removeTeacherDesc"), { removing = null }, t("common.remove")) { models.deleteTeacher(id) } }
}
@Composable
private fun TeacherSheet(teacher: LessonRecurrence?, onClose: () -> Unit) {
    val models = LocalLessons.current; val form = remember { models.teacherForm(teacher) }; var d by form::draft; val slots = form.slots
    Sheet(t(if (teacher != null) "teacher.edit" else "teacher.new"), onClose, footer = { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn(t("common.cancel"), null, Modifier.weight(1f), Look.outline, onClick = onClose)
        Btn(t(if (teacher != null) "common.save" else "common.add"), null, Modifier.weight(1f), enabled = form.errors.isEmpty()) { if (form.save()) onClose() }
    } }) {
        val small = T.xs.medium
        Labeled(t("common.subject"), style = small) { SubjectSelect(form.subjects, form.subjectId, { form.subjectId = it }, t("common.subject"), placeholder = t("tasks.pickSubject")) }
        Labeled(t("teacher.teacherName"), style = small) { Input(d.teacher, { d = d.copy(teacher = it) }, t("teacher.teacherName"), placeholder = t("common.name")) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Txt(t("teacher.schedules"), small); Btn(t("teacher.addSchedule"), Icons.Plus, look = Look.ghost, size = Size.sm) { form.addSlot() } }
            slots.forEachIndexed { i, s -> Column(Modifier.fillMaxWidth().background(C.card.alpha(0.4f), R4.lg).border(1.dp, C.border.alpha(0.6f), R4.lg).padding(12.dp), Arrangement.spacedBy(12.dp)) {
                val set = { next: LessonScheduleSlot -> form.updateSlot(i, next) }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Txt(t("teacher.scheduleN", "n" to i + 1).uppercase(), T.xs.muted.spaced); if (slots.size > 1) IconBtn(Icons.Trash, t("common.delete"), tint = muted) { form.removeSlot(i) } }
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
        FormErrors(form.errors)
    }
}

// ---------- A lesson being held ----------

/** Kept open from start to end of the lesson: homework and notes are saved as they are sent, the text not sent yet survives leaving. */
@Composable
fun LiveLessonScreen(at: LessonAddress) {
    val nav = LocalNav.current; val models = LocalLessons.current; val model = remember(at) { models.take(at) }; val missing = model.missing
    LaunchedEffect(at, missing) { model.follow(); if (missing) nav.go(Screen.Lessons, replace = true) }
    val subjectId = model.subjectId; if (missing || subjectId == null) return
    var discarding by remember { mutableStateOf(false) }; val fields = remember { LessonField.entries.map { FocusRequester() } }
    Page { Column(Modifier.widthIn(max = 672.dp)) {
        PageHeader(t("lessonLive.title")) { Btn(t("lessonLive.finish")) { if (model.finish()) nav.up(Screen.Lessons) } }
        Column(Modifier.padding(bottom = 20.dp), Arrangement.spacedBy(4.dp)) {
            Txt(model.who, T.sm.medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(t("common.date"), T.sm.muted)
                    DateField(model.date, { day -> model.moveTo(day)?.let { nav.go(it.screen, replace = true) } }, t("common.date"), Modifier.width(170.dp), invalid = model.dateError != null)
                }
                LessonLinks(subjectId)
                Btn(t("lessonLive.toDiary"), Icons.CalendarDays, look = Look.ghost) { nav.go(Screen.Today()) }
                Btn({ discarding = true }, look = Look.ghost) { Ic(Icons.Trash, color = C.destructive); Txt(t("lessonLive.discard"), T.control.medium.destructive) }
            }
            model.dateError?.let { Txt(it, T.sm.destructive, Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            EntryField(t("lessonLive.homework"), t("homework.textPlaceholder"), t("homework.add"), model, LessonField.homework, false, fields[0])
            EntryField(t("lessonLive.notes"), t("lessonLive.notePlaceholder"), t("lessonLive.addNote"), model, LessonField.notes, true, fields[1])
        }
        val homework = model.homework; val notes = model.notes
        if (homework.isNotEmpty() || notes.isNotEmpty()) Column(Modifier.part(32.dp), Arrangement.spacedBy(28.dp)) {
            Entries(t("lessonLive.homework"), homework, { it.id to it.text }, false, fields[0], model::edit) { a, _ -> model.remove(a) }
            Entries(t("lessonLive.notes"), notes, { it.id to it.text }, true, fields[1], model::edit, model::remove)
        }
    } }
    if (discarding) ConfirmDialog(t("dialog.deleteLesson"), t("dialog.deleteLessonDesc"), { discarding = false }) { model.discard().also { if (it) nav.go(Screen.Lessons, replace = true) } }
}
/** Grows with its text, up to a part of the screen. */
@Composable
private fun GrowField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier, hint: String = "", multiline: Boolean, focus: FocusRequester? = null, invalid: String? = null, onSubmit: () -> Unit) =
    Input(value, onChange, label, modifier.heightIn(max = LocalWindow.current.height * 0.4f), hint, multiline = true, minHeight = 44.dp, style = T.of(16, 22), invalid = invalid, focus = focus, autoFocus = invalid != null || focus == null, onSubmit = if (multiline) null else onSubmit)
@Composable
private fun EntryField(title: String, hint: String, addLabel: String, model: LiveLessonModel, field: LessonField, multiline: Boolean, focus: FocusRequester) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val text = model.text(field); val add = { model.send(field); Unit }
    // The stored draft is trimmed of nothing: what is typed is what shows.
    var typed by remember(model) { mutableStateOf(text) }; if (text.isEmpty() && typed.isNotBlank()) typed = ""
    Txt(title.uppercase(), T.xs.semibold.muted.spaced)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        GrowField(typed, { typed = it; model.type(field, it) }, title, Modifier.weight(1f), hint, multiline, focus, onSubmit = add); IconBtn(Icons.Plus, addLabel, look = Look.outline, enabled = typed.isNotBlank(), onClick = add)
    }
}
/** Homework or notes of the lesson, newest first: changed in place, deleted with a way back to the same position. */
@Composable
private fun <E> Entries(title: String, entries: List<E>, read: (E) -> Pair<Any, String>, multiline: Boolean, field: FocusRequester, onEdit: (E, String) -> Boolean, onRemove: (E, Int) -> Unit) {
    var editing by remember { mutableStateOf<Any?>(null) }; if (entries.isEmpty()) return
    Column {
        Heading(title, T.of(20, 27.5).serif.semibold)
        Ruled(entries.withIndex().reversed(), Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }) { (index, entry) -> val (id, words) = read(entry); key(id) {
            if (editing == id) FlowRow(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
                var text by remember { mutableStateOf(words) }; var empty by remember { mutableStateOf(false) }
                val save = { if (text.isBlank()) empty = true else if (onEdit(entry, text)) editing = null }
                GrowField(text, { text = it; empty = false }, "${t("common.edit")}: $words", Modifier.fillMaxWidth(), multiline = multiline, invalid = if (empty) t("lessonLive.emptyEdit") else null, onSubmit = save)
                if (empty) Txt(t("lessonLive.emptyEdit"), T.xs.destructive, Modifier.fillMaxWidth()); Btn(t("common.cancel"), look = Look.outline) { editing = null }; Btn(t("common.save"), onClick = save)
            } else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Txt(words, T.of(14, 19.25), Modifier.weight(1f).padding(vertical = 10.dp)); IconBtn(Icons.Pencil, "${t("common.edit")}: $words", tint = muted) { editing = id }
                IconBtn(Icons.Trash, "${t("common.delete")}: $words", tint = muted) { if (entries.size == 1) field.requestFocus(); onRemove(entry, index) }
            }
        } }
    }
}

// ---------- Homework to plan ----------

@Composable
fun HomeworkScreen() = Page {
    val nav = LocalNav.current; val models = LocalLessons.current; val waiting = models.toPlan; val subjects = models.subjects; var planning by remember { mutableStateOf<Int?>(null) }
    BackLink(t("common.back")) { nav.up(Screen.Lessons) }; PageHeader(t("assignments.title"))
    if (waiting.isEmpty()) return@Page EmptyState(t("assignments.allCaughtUp"), t("assignments.noneWaiting"))
    Paged(waiting, 8) { shown -> Ruled(shown, Modifier.ruleTop()) { (a, lesson) -> key(a.id) { Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        val open = planning == a.id
        val words = @Composable { modifier: Modifier -> Row(modifier, Arrangement.spacedBy(12.dp)) { SubjectDot(subjects[lesson?.subjectId], Modifier.padding(top = 6.dp)); Column { Txt(a.text, T.of(14, 19.25)); lesson?.let { Txt(formatDate(it.date, i18n.lang), T.xs.muted, Modifier.padding(top = 4.dp)) } } } }
        val actions = @Composable { Btn(t("assignments.makeTask"), Icons.Link, Modifier.expandable(open) { planning = if (open) null else a.id }, if (open) Look.secondary else Look.outline, Size.sm) { planning = if (open) null else a.id }; IgnoreButton(a) { if (open) planning = null } }
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { words(Modifier.weight(1f)); actions() } else { words(Modifier.fillMaxWidth()); Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { actions() } }
        if (open) PlanHomework(a, lesson?.subjectId) { planning = null }
    } } } }
}
/** Pick days to create a task on each, or link the homework to a task already there. */
@Composable
private fun PlanHomework(a: Assignment, subjectId: Int?, onDone: () -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 12.dp).ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
    val nav = LocalNav.current; val models = LocalLessons.current; val today = today(); var days by remember { mutableStateOf(emptySet<String>()) }; val open by remember(subjectId) { models.openTasks(subjectId) }
    FlowRow(Modifier.label(t("assignments.pickDays")), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { (0..6).forEach { ahead ->
        val date = shiftDay(today, ahead); val on = date in days
        Box(Modifier.heightIn(min = 44.dp).widthIn(min = 56.dp).clip(R4.md).background(if (on) C.primary else Color.Transparent).border(1.dp, if (on) C.primary else C.border, R4.md).toggleable(on, role = Role.Checkbox) { days = if (it) days + date else days - date }.padding(horizontal = 12.dp), Alignment.Center) {
            Txt(if (ahead == 0) t("common.today") else formatDate(date, i18n.lang, DateStyle.weekdayShort), T.xs.medium.copy(color = if (on) C.onPrimary else C.mutedForeground))
        }
    } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Btn(t("assignments.create", "count" to maxOf(1, days.size)), Icons.Plus, size = Size.sm, enabled = days.isNotEmpty() && subjectId != null) { if (models.plan(a, subjectId!!, days)) onDone() }
        Btn(t("assignments.moreOptions"), look = Look.ghost, size = Size.sm) { nav.go(taskFrom(a, subjectId)) }
        if (open.isNotEmpty()) Select(null, listOf(null to t("assignments.linkExisting")) + open.map { it.id to "${formatDate(it.date, i18n.lang)} · ${it.title}" }, { id -> if (id != null && models.link(a, id)) onDone() }, t("assignments.linkExisting"), Modifier.widthIn(max = 256.dp))
    }
}
