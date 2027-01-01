package com.virtuoso.practicejournal.feature.lessons.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Chip
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LazyPage
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.lessons.state.Given
import com.virtuoso.practicejournal.feature.library.ui.MaterialsSheet
import com.virtuoso.practicejournal.feature.maestro.state.Work
import com.virtuoso.practicejournal.feature.maestro.ui.HomeworkProposal
import com.virtuoso.practicejournal.feature.maestro.ui.LocalMaestro
import com.virtuoso.practicejournal.feature.maestro.ui.ProposalNews
import com.virtuoso.practicejournal.feature.maestro.ui.ProposeButton

/** What a homework is about, under its text: the materials tied to it, the ones its words seem to name, and a search for any other. Nothing is tied without a tap. */
@Composable
fun AboutField(subjectId: Int?, text: String, about: List<Picked>, onChange: (List<Picked>) -> Unit) {
    if (text.isBlank() && about.isEmpty()) return
    val models = LocalLessons.current; val field = remember(subjectId) { models.about(subjectId) }; var searching by remember { mutableStateOf(false) }; val maestro = LocalMaestro.current; val seen = maestro.recognized(text); val matches = remember(field, text, about, seen) { field.matches(text, about, seen) }
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Txt(t("homework.about"), T.xs.medium.muted)
        about.forEach { p -> field.nameOf(p)?.let { name -> Chip(name) { onChange(about - p) } } }
        matches.forEach { p -> field.nameOf(p)?.let { name -> Btn(name, Icons.Plus, look = Look.outline, size = Size.sm, label = t("homework.tie", "title" to name)) { onChange(about.filter { it.item != p.item } + p) } } }
        if (maestro.recognizes && text.isNotBlank()) (maestro.doing == Work.Kind.tie).let { busy -> Btn(t("homework.recognize"), Icons.Lightbulb, look = Look.outline, size = Size.sm, enabled = maestro.waiting == null, busy = busy) { maestro.recognize(text, subjectId) } }
        TextLink(t("homework.other"), style = T.xs.medium.primary) { searching = true }
    }
    if (searching) MaterialsSheet(field.search, about.map { it.item }.toSet(), { searching = false }) { ids, on -> onChange(if (on) about + (ids - about.map { it.item }.toSet()).map { Picked(it) } else about.filter { it.item !in ids }) }
}
/** The materials a homework is about, under its text; nothing for a text alone. */
@Composable
fun AboutLine(a: Assignment) { val models = LocalLessons.current; val names by remember(a.about) { models.namesOf(a.about.orEmpty()) }; if (names.isNotEmpty()) Txt(names, T.xs.muted) }

/** A homework or a note being changed in place. `about`: null for a note. */
@Composable
fun EntryEditor(words: String, about: List<Picked>?, subjectId: Int?, onClose: () -> Unit, onSave: (String, List<Picked>) -> Boolean) = FlowRow(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
    var text by remember { mutableStateOf(words) }; var tied by remember { mutableStateOf(about.orEmpty()) }; var empty by remember { mutableStateOf(false) }
    val save = { if (text.isBlank()) empty = true else if (onSave(text, tied)) onClose() }
    GrowField(text, { text = it; empty = false }, "${t("common.edit")}: $words", Modifier.fillMaxWidth(), multiline = about == null, invalid = if (empty) t("lessonLive.emptyEdit") else null, onSubmit = save)
    if (empty) Txt(t("lessonLive.emptyEdit"), T.xs.destructive, Modifier.fillMaxWidth())
    if (about != null) AboutField(subjectId, text, tied) { tied = it }
    Btn(t("common.cancel"), look = Look.outline, onClick = onClose); Btn(t("common.save"), onClick = save)
}

/** One homework to plan, change or leave out, each in place. `mark` stands before the words, `under` below them. */
@Composable
fun HomeworkRow(given: Given, subjectId: Int?, mark: @Composable () -> Unit, under: @Composable () -> Unit = {}) = Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
    val a = given.assignment; val models = LocalLessons.current; var planning by rememberSaveable { mutableStateOf(false) }; var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) return@Column EntryEditor(a.text, a.about.orEmpty(), subjectId, { editing = false }) { text, about -> models.edit(a, text, about) }
    val words = @Composable { modifier: Modifier -> Row(modifier, Arrangement.spacedBy(12.dp)) { mark(); Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Txt(a.text, T.of(14, 19.25)); AboutLine(a); under() } } }
    val actions = @Composable {
        if (given.tasks.isEmpty()) Btn(t("assignments.makeTask"), Icons.CalendarDays, Modifier.expandable(planning) { planning = !planning }, if (planning) Look.secondary else Look.outline, Size.sm) { planning = !planning }
        else Txt(t("homework.tasksLinked", "count" to given.tasks.size), T.xs.primary)
        if (!given.done) { IconBtn(Icons.Pencil, "${t("common.edit")}: ${a.text}", tint = C.mutedForeground) { editing = true }; IgnoreButton(a) }
    }
    if (wide) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { words(Modifier.weight(1f)); actions() }
    else { words(Modifier.fillMaxWidth()); Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { actions() } }
    if (planning && given.tasks.isEmpty()) PlanHomework(a, subjectId) { planning = false }
    else if (given.tasks.isEmpty()) LocalMaestro.current.planFor(a)?.let { HomeworkProposal(it) { planning = true } }
}

@Composable
fun HomeworkScreen() {
    val nav = LocalNav.current; val models = LocalLessons.current; val waiting = models.toPlan; val subjects = models.subjects
    LazyPage {
    item {
        BackLink(t("common.back")) { nav.up(Screen.Lessons) }; PageHeader(t("assignments.title")) { ProposeButton() }; ProposalNews()
        if (waiting.isEmpty()) EmptyState(t("assignments.allCaughtUp"), t("assignments.noneWaiting"))
    }
    rows(waiting, "homework", { (a) -> a.id }) { (a, lesson) -> HomeworkRow(Given(a, emptyList()), lesson?.subjectId, { SubjectDot(subjects[lesson?.subjectId], Modifier.padding(top = 6.dp)) }) { lesson?.let { Txt(formatDate(it.date, i18n.lang), T.xs.muted) } } }
    }
}
/** Days to choose among, for the tasks of a homework. */
@Composable
fun DayChips(dates: List<String>, chosen: Collection<String>, onPick: (String, Boolean) -> Unit) { val today = today(); FlowRow(Modifier.label(t("assignments.pickDays")), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { dates.forEach { date ->
    val on = date in chosen
    Box(Modifier.heightIn(min = 44.dp).widthIn(min = 56.dp).clip(R4.md).background(if (on) C.primary else Color.Transparent).border(1.dp, if (on) C.primary else C.border, R4.md).toggleable(on, role = Role.Checkbox) { onPick(date, it) }.padding(horizontal = 12.dp), Alignment.Center) {
        Txt(if (date == today) t("common.today") else formatDate(date, i18n.lang, DateStyle.weekdayShort), T.xs.medium.copy(color = if (on) C.onPrimary else C.mutedForeground))
    }
} } }
/** Pick days to create a task on each, or link the homework to a task already there. */
@Composable
private fun PlanHomework(a: Assignment, subjectId: Int?, onDone: () -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 12.dp).ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
    val nav = LocalNav.current; val models = LocalLessons.current; val today = today(); var days by remember { mutableStateOf(emptySet<String>()) }; val open by remember(subjectId) { models.openTasks(subjectId) }
    DayChips((0..6).map { shiftDay(today, it) }, days) { date, on -> days = if (on) days + date else days - date }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Btn(t("assignments.create", "count" to maxOf(1, models.tasksFor(a, days))), Icons.Plus, size = Size.sm, enabled = days.isNotEmpty() && subjectId != null) { if (models.plan(a, subjectId!!, days)) onDone() }
        Btn(t("assignments.moreOptions"), look = Look.ghost, size = Size.sm) { nav.go(Screen.NewTask(prefill = models.taskFor(a, subjectId))) }
        if (open.isNotEmpty()) Select(null, listOf(null to t("assignments.linkExisting")) + open.map { it.id to "${formatDate(it.date, i18n.lang)} · ${it.title}" }, { id -> if (id != null && models.link(a, id)) onDone() }, t("assignments.linkExisting"), Modifier.widthIn(max = 256.dp))
    }
}
