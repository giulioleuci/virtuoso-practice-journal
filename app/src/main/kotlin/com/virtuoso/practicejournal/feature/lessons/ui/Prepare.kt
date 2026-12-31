package com.virtuoso.practicejournal.feature.lessons.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.relativeDay
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Beside
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LinkRow
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.RatingMeters
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.feature.lessons.domain.PlannedLesson
import com.virtuoso.practicejournal.feature.lessons.state.PrepareModel
import com.virtuoso.practicejournal.feature.library.domain.coverage
import com.virtuoso.practicejournal.feature.library.domain.left
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.ui.ReviewLink
import com.virtuoso.practicejournal.feature.progress.domain.ReportRow
import com.virtuoso.practicejournal.feature.questions.ui.QuestionList

/** What to go over before the lesson of a teacher: what was practiced since the last one, the homework, the questions to ask. */
@Composable
fun PrepareLessonScreen(recurrence: Int, date: String) {
    val nav = LocalNav.current; val models = LocalLessons.current; val model = remember(recurrence, date) { models.prepare(recurrence, date) } ?: return Page { Missing(t("teacher.notFound"), t("nav.lessons"), Screen.Lessons) }
    val lesson = Screen.LiveLesson(recurrence = recurrence, date = date); val subjectId = model.teacher.subjectId
    Page(narrow = true, bar = { Btn(t(if (openLesson?.address == lesson.address) "lessonLive.resume" else "lessonLive.start"), Icons.Play) { nav.go(lesson) } }) {
        BackLink(t("nav.lessons")) { nav.back(Screen.Lessons) }
        PageHeader(t("lessons.prepare")) { IconBtn(Icons.Printer, t("print.title"), look = Look.outline) { nav.go(Screen.Print(subjectId, model.printedFrom)) } }
        Row(Modifier.padding(bottom = 28.dp), Arrangement.spacedBy(8.dp)) { SubjectDot(model.subject, Modifier.padding(top = 5.dp)); Txt("${model.teacher.teacher} · ${when_(PlannedLesson(model.teacher, date), formatDate(date, i18n.lang, DateStyle.weekdayShort))}", T.sm.muted) }
        Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
            Column { Practiced(model); if (model.practiced.isNotEmpty()) ReviewLink(ReviewOf(subject = subjectId, from = model.since.from)) }; HomeworkGiven(model); if (model.upcoming.isNotEmpty()) UpcomingPerformances(model)
            Column { SectionHeader(t("lessons.questionsForTeacher")); QuestionList(subjectId) }
        }
    }
}

/** What was practiced since the last lesson, each material with its sections: how many times, from which tempo to which, and how well. */
@Composable
fun Practiced(model: PrepareModel) = Column {
    val since = model.since.lesson
    SectionHeader(if (since == null) t("lessons.practicedLately") else t("lessons.practicedSince", "date" to formatDate(since, i18n.lang, DateStyle.dayMonth)))
    if (model.practiced.isEmpty()) Txt(t("print.noPieces"), T.sm.muted)
    Ruled(model.practiced, Modifier.ruleTop()) { p -> Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(8.dp)) {
        PracticedRow(p.piece, T.sm.medium); p.fragments.forEach { PracticedRow(it, T.sm, Modifier.padding(start = 16.dp)) }
    } }
}
@Composable
private fun PracticedRow(row: ReportRow, style: TextStyle, modifier: Modifier = Modifier) = Beside(modifier, words = {
    Column { Txt(row.title, style); Txt(listOfNotNull(t("history.sessions", "count" to row.count), listOfNotNull(row.start?.label, row.end?.label).distinct().joinToString(" → ").orNull()).joinToString(" · "), T.xs.num.muted) }
}) { RatingMeters(row.quality, null) }

/** The performances to come and the pieces with the most left to do for each: what a teacher can still help with. */
@Composable
private fun UpcomingPerformances(model: PrepareModel) = Column {
    val nav = LocalNav.current; val i18n = i18n; SectionHeader(t("performances.toCome"))
    Column(Modifier.ruleTop()) { model.upcoming.forEach { p -> LinkRow({ nav.go(Screen.Event(p.event.id)) }) {
        Txt(p.event.name, T.sm.medium); Txt("${formatDate(p.event.date, i18n.lang, DateStyle.medium)} · ${relativeDay(daysBetween(today(), p.event.date), i18n.lang)}", T.xs.num.muted)
        p.behind.take(3).forEach { (piece, e) -> Column(Modifier.padding(top = 8.dp)) { Txt(piece.title, T.sm); e.left(i18n).ifEmpty { listOf(e.coverage(i18n)) }.forEach { Txt(it, T.xs.muted) } } }
    } } }
}

/** The homework of the last lesson, and what is still open from the earlier ones. */
@Composable
fun HomeworkGiven(model: PrepareModel) = Column {
    val all = model.homework
    SectionHeader(t("homework.addShort")) { if (all.isNotEmpty()) Txt(t("lessons.homeworkDone", "done" to model.done, "count" to all.size), T.xs.num.muted) }
    if (all.isEmpty()) Txt(t("lessons.noOpenHomework"), T.sm.muted)
    Ruled(all, Modifier.ruleTop()) { given -> key(given.assignment.id) { HomeworkRow(given, model.teacher.subjectId, {
        if (given.done) Ic(Icons.CheckCircle, 18.dp, C.success, label = t("lessons.homeworkIsDone")) else Box(Modifier.padding(1.dp).size(16.dp).border(1.5.dp, C.border, R4.full))
    }) } }
}
