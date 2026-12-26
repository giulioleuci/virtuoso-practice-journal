package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.WEEK
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.monthGrid
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planTempoLabel
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.weekdayName
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Align
import com.virtuoso.practicejournal.core.ui.Beside
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LazyPage
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.MenuRule
import com.virtuoso.practicejournal.core.ui.Nav
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.Popover
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.WeekdayDots
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.grown
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.rememberPicker
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.share
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.planning.domain.PlanFilter
import com.virtuoso.practicejournal.feature.planning.domain.PlanStatus
import com.virtuoso.practicejournal.feature.planning.domain.RepeatPreset
import com.virtuoso.practicejournal.feature.planning.domain.RoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.RoutineTemplate
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.parseRoutineFile
import com.virtuoso.practicejournal.feature.planning.state.PlanningModels
import com.virtuoso.practicejournal.feature.planning.state.RoutinesModel
import com.virtuoso.practicejournal.feature.planning.state.TaskListModel

val LocalPlanning = staticCompositionLocalOf<PlanningModels> { error("No planning") }

@Composable
fun PlanScreen(first: PlanTab) {
    val nav = LocalNav.current; val models = LocalPlanning.current; val routines = remember { models.routines() }; var tab by rememberSaveable { mutableStateOf(first) }
    val tasks = if (tab == PlanTab.tasks || tab == PlanTab.series) key(tab) { val view = rememberSerializable { mutableStateOf(PlanFilter(tab == PlanTab.series, status = PlanStatus.active)) }; remember { models.list(view) } } else null
    val lang = i18n.lang; val listed: LazyListScope.() -> Unit = tasks?.let { taskList(it, lang, nav) } ?: {}
    LazyPage(tasks?.filter) {
        item {
            PageHeader(t("nav.plan")) {
                if (tab == PlanTab.routines) RoutineImporter(routines) else Btn(t("plan.fromLibrary"), look = Look.outline) { nav.go(Screen.BulkTasks()) }
                if (tab == PlanTab.routines) Btn(t("plan.newRoutine"), Icons.Plus) { nav.go(Screen.Routine()) } else Btn(t("tasks.newTask"), Icons.Plus) { nav.go(Screen.NewTask()) }
            }
            Tabs(tab, PlanTab.entries.map { it to t("plan.tab.$it") }, { tab = it }, Modifier.label(t("nav.plan")))
            if (tab == PlanTab.calendar) Calendar() else if (tab == PlanTab.routines) Routines(routines)
        }
        listed()
    }
    tasks?.run { deleting?.let { task -> DeleteTask(task, this) { deleting = null } } }
}

/** The tasks on the plan, with their filters above. */
private fun taskList(model: TaskListModel, lang: Lang, nav: Nav): LazyListScope.() -> Unit {
    val filter = model.filter; val subjects = model.subjects; val found = model.found
    return {
    item {
        FilterPanel(filter.query, { model.filter = filter.copy(query = it) }, t("tasks.searchByTitle"), listOfNotNull(
            if (filter.upcomingOnly) ActiveFilter(t("plan.fromToday")) { model.filter = filter.copy(upcomingOnly = false) } else null,
            filter.subjectId?.let { id -> ActiveFilter("${t("common.subject")}: ${subjects.find { it.id == id }?.name ?: "—"}") { model.filter = filter.copy(subjectId = null) } },
            if (filter.status != PlanStatus.all) ActiveFilter(t(filter.status.words)) { model.filter = filter.copy(status = PlanStatus.all) } else null,
        ), model::clearFilters, found.size) {
            FilterSelect(t("common.subject"), filter.subjectId, listOf(null to t("library.allSubjects")) + subjects.map { it.id to it.name }) { model.filter = filter.copy(subjectId = it) }
            FilterSelect(t("plan.period"), filter.upcomingOnly, listOf(true to t("plan.fromToday"), false to t("common.all"))) { model.filter = filter.copy(upcomingOnly = it) }
            FilterSelect(t("plan.status"), filter.status, PlanStatus.entries.map { it to t(it.words) }) { model.filter = filter.copy(status = it) }
        }
        if (found.isEmpty()) EmptyState(t("plan.noMatch"), t("plan.noMatchHint"), Icons.SearchX)
    }
    rows(found, "task", { it.id }) { task ->
        Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 14.dp else 12.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Txt(task.title, T.of(16, 22).medium.struck(task.done))
                FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
                    val small = T.xs.num.muted; val rec = task.recurrence
                    SubjectDot(subjects.find { it.id == task.subjectId })
                    if (task.done) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.Check, 14.dp, C.primary); Txt(t("plan.done"), T.xs.num.primary) }
                    Txt(if (rec != null) t("tasks.fromDate", "date" to formatDate(task.date, lang)) else formatDate(task.date, lang, DateStyle.medium), small)
                    if (rec?.kind == RecurrenceKind.weekdays) WeekdayDots(rec.days.orEmpty())
                    rec?.let { recurrenceSummary(it).orNull() }?.let { Txt(it, small) }
                    planTempoLabel(task.plan)?.let { Txt(it, small) }
                }
            }
            IconBtn(Icons.Pencil, t("plan.editTask", "title" to task.title)) { nav.go(Screen.EditTask(task.id)) }
            IconBtn(Icons.Trash, t("plan.deleteTask", "title" to task.title)) { model.delete(task) }
        }
    }
    }
}
private val PlanStatus.words get() = when (this) { PlanStatus.all -> "common.all"; PlanStatus.active -> "plan.statusOpen"; PlanStatus.done -> "common.done" }
@Composable
fun TextStyle.struck(on: Boolean) = if (on) muted.copy(textDecoration = TextDecoration.LineThrough) else this

/** Asks before deleting a task of a series, or one already studied. */
@Composable
private fun DeleteTask(task: Task, model: TaskListModel, onClose: () -> Unit) {
    val root = task.seriesRootId; var all by remember { mutableStateOf(false) }
    ConfirmDialog(t("dialog.deleteTask"), t(if (root != null) "tasks.partOfSeries" else "tasks.cannotBeUndone"), onClose, content = {
        if (root != null) Choices(t("tasks.partOfSeries"), all, listOf(Choice(false, t("tasks.justThisOne")), Choice(true, t("tasks.entireSeries"))), { all = it }, 2, style = T.xs.center)
    }) { model.confirmDelete(task, all) }
}

/** Month grid with the chosen day's tasks listed underneath. */
@Composable
private fun Calendar() {
    val nav = LocalNav.current; val lang = i18n.lang; val models = LocalPlanning.current; val today = today(); val saved = rememberSaveable { mutableStateOf<String?>(null) }; val model = remember { models.month(saved) }
    var chosen by model::chosen; val month = model.month; val subjects = model.subjects; val byDay = model.byDay
    Beside(Modifier.padding(bottom = 12.dp), words = { Heading(monthTitle(month), T.of(28, 35, Fonts.serif).semibold) }) { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconBtn(Icons.ChevronLeft, t("calendar.prevMonth"), look = Look.outline) { model.turn(-1) }
        Btn(t("common.today"), look = Look.outline, size = Size.sm) { chosen = today }
        IconBtn(Icons.ChevronRight, t("calendar.nextMonth"), look = Look.outline) { model.turn(1) }
    } }
    val line = Modifier.border(0.5.dp, C.border)
    Cells(WEEK, 7) { Txt(weekdayName(it, lang).replaceFirstChar(Char::uppercase), T.xs.medium.muted, Modifier.fillMaxWidth().background(C.card).then(line).padding(6.dp), shrink = true) }
    Cells(monthGrid(month), 7) { key ->
        val cell = Modifier.fillMaxWidth().height((if (wide) 104.dp else 54.dp).grown)
        if (key == null) return@Cells Box(cell.then(line))
        val list = byDay[key].orEmpty(); val done = list.isNotEmpty() && list.all { it.done }
        Column(cell.then(if (key == chosen) Modifier.background(C.primary.alpha(0.1f)) else Modifier).then(line).selectable(key == chosen, role = Role.Button) { chosen = key }
            .label("${formatDate(key, lang, DateStyle.long)}: ${t("calendar.tasksOnDay", "count" to list.size)}${if (done) ", ${t("common.done")}" else ""}").padding(6.dp), Arrangement.spacedBy(2.dp)) {
            Txt("${day(key).dayOfMonth}", T.sm.num.medium.copy(color = if (key == today) C.primary else C.foreground), Modifier.clearAndSetSemantics { })
            if (wide) {
                list.take(2).forEach { task -> Row(Modifier.padding(horizontal = 4.dp).clearAndSetSemantics { }, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { SubjectDot(subjects[task.subjectId], size = 6.dp); Txt(task.title, T.of(11, 20).struck(task.done), lines = 1) } }
                if (list.size > 2) Txt(t("calendar.moreN", "count" to list.size - 2), T.caption.muted, Modifier.padding(horizontal = 4.dp).clearAndSetSemantics { })
            } else if (list.isNotEmpty()) Row(Modifier.padding(top = 2.dp).clearAndSetSemantics { }, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { if (done) Ic(Icons.Check, 12.dp, C.success); Txt("${list.size}", T.xs.num.muted) }
        }
    }
    Beside(Modifier.padding(top = 24.dp, bottom = 4.dp), words = { Heading(formatDate(chosen, lang, DateStyle.long).replaceFirstChar(Char::uppercase), T.xl.serif.semibold) }) {
        Btn(t("calendar.addTask"), Icons.Plus, size = Size.sm) { nav.go(Screen.NewTask(chosen)) }
    }
    val list = byDay[chosen].orEmpty()
    if (list.isEmpty()) Txt(t("tasks.noTasksOnDay"), T.sm.muted.italic.center, Modifier.fillMaxWidth().ruleTop().padding(vertical = 24.dp))
    Ruled(list, Modifier.ruleTop()) { task ->
        Row(Modifier.fillMaxWidth().press { nav.go(Screen.EditTask(task.id)) }.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { SubjectDot(subjects[task.subjectId]); Txt(task.title, T.sm.medium.struck(task.done), Modifier.weight(1f)) }
    }
}

@Composable
private fun Routines(model: RoutinesModel) {
    val nav = LocalNav.current; val context = LocalContext.current; val routines = model.all; val subjects = model.subjects
    var deleting by remember { mutableStateOf<StudyRoutine?>(null) }
    if (routines.isEmpty()) return EmptyState(t("plan.noRoutines"), t("plan.noRoutinesHint"), action = t("plan.createRoutine"), onAction = { nav.go(Screen.Routine()) })
    Ruled(routines, Modifier.ruleTop()) { r ->
        val name = model.nameOf(r)
        Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 16.dp else 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Heading(name, T.of(16, 22, Fonts.serif).medium)
                FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    SubjectDot(subjects[r.subjectId]); Txt("${r.groups.size} ${t("studyRoutine.groupsLabel", "count" to r.groups.size)}", T.xs.num.muted); WeekdayDots(r.matrix.days)
                }
            }
            IconBtn(Icons.RefreshCw, "${t("studyRoutine.regenerate")}: $name", look = Look.outline) { model.regenerate(r.id) }
            IconBtn(Icons.Pencil, "${t("common.edit")} $name") { nav.go(Screen.Routine(r.id)) }
            MenuButton(t("routine.more", "name" to name)) { close ->
                MenuItem(t("routine.export")) { close(); model.export(r.id, context::share) }
                MenuItem(t("common.delete"), danger = true) { close(); deleting = r }
            }
        }
    }
    deleting?.let { r -> ConfirmDialog(t("dialog.deleteRoutine"), t("dialog.deleteRoutineDesc"), { deleting = null }) { model.remove(r.id) } }
}
/** Brings in a routine from a file or a template, asking for the subject when there are several. */
@Composable
private fun RoutineImporter(model: RoutinesModel) {
    val nav = LocalNav.current; val open = { id: Int? -> if (id != null) nav.go(Screen.Routine(id)) }; val start = { file: RoutineFile -> open(model.import(file)) }
    val pick = rememberPicker(t("routine.importInvalid")) { start(parseRoutineFile(it)) }
    var menu by remember { mutableStateOf(false) }
    Box {
        Btn(t("routine.import"), modifier = Modifier.expandable(menu) { menu = !menu }, look = Look.outline) { menu = true }
        if (menu) Popover({ menu = false }, Align.end, pad = 4.dp) {
            MenuItem(t("routine.fromFile")) { menu = false; pick() }; MenuRule()
            val words = i18n; RoutineTemplate.entries.forEach { MenuItem(t("template.$it")) { menu = false; start(it.file(words)) } }
        }
    }
    if (model.importing != null) Sheet(t("routine.importSubject"), model::cancelImport, footer = { Btn(t("routine.import"), null, Modifier.fillMaxWidth()) { open(model.confirmImport()) } }) {
        SubjectSelect(model.choices, model.importSubject, { model.importSubject = it!! }, t("common.subject"))
    }
}

/** Many library materials put on the plan at once: whole kinds, whole collections or single sections. */
@Composable
fun BulkScreen(first: Int?) {
    val nav = LocalNav.current; val models = LocalPlanning.current; val form = remember { models.bulk(first) }; val items = form.items; val back = { nav.back() }; val leave = rememberPageLeave(form.changed, onBack = back)
    Page(bar = {
        Btn(t("common.cancel"), look = Look.ghost) { leave(back) }
        Btn(t("bulk.addN", "count" to form.count), Icons.Check, enabled = form.hasSelection) { form.save()?.let { nav.go(Screen.Today(it)) } }
    }) {
        PageHeader(t("bulk.title")) { Btn(t("bulk.back"), Icons.ChevronLeft, look = Look.outline) { leave { nav.up(Screen.NewTask()) } } }
        FormCard(1200.dp) {
            Labeled(t("common.subject"), Modifier.fillMaxWidth(if (wide) 0.5f else 1f)) { SubjectSelect(form.subjects, form.subjectId, form::pickSubject, t("common.subject")) }
            Box(Modifier.height(16.dp))
            FilterPanel(form.search, { form.search = it }, t("bulk.searchPlaceholder"), if (form.repertoireOnly) listOf(ActiveFilter(t("repertoire.title")) { form.repertoireOnly = false }) else emptyList(), form::clearFilters, items.size) { CheckBox(form.repertoireOnly, { form.repertoireOnly = it }, text = t("repertoire.title")) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(t("bulk.selectAll"), Icons.Check, look = Look.outline, size = Size.sm) { form.pickAll(true) }; Btn(t("common.none"), look = Look.ghost, size = Size.sm) { form.pickAll(false) }
                form.collections.forEach { (c, within) -> Btn("+ ${c.name}", Icons.FolderOpen, look = Look.outline, size = Size.sm) { form.pick(within, true) } }
            }
            if (items.isEmpty()) Box(Modifier.padding(top = 24.dp)) { EmptyState(t("bulk.emptyTitle"), t("bulk.emptyHint")) }
            LibraryKind.entries.forEach { kind ->
                val ofKind = items.filter { it.kind == kind }.ifEmpty { return@forEach }
                Column(Modifier.part()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                        Heading(t("library.kind.$kind"), T.xl2.serif.semibold, Modifier.weight(1f))
                        Btn(t("common.all"), look = Look.ghost, size = Size.sm) { form.pick(ofKind.map { it.id }, true) }; Btn(t("common.none"), look = Look.ghost, size = Size.sm) { form.pick(ofKind.map { it.id }, false) }
                    }
                    Ruled(ofKind) { item -> key(item.id) {
                        val own = form.sections[item.id].orEmpty()
                        Column(Modifier.padding(vertical = 12.dp)) {
                            CheckBox(item.id in form.chosen, { form.pick(listOf(item.id), it) }, Modifier.fillMaxWidth(), label = item.title) { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { Txt(item.title, T.base.medium); item.composer?.let { Txt(it, T.xs.muted) } } }
                            if (own.isNotEmpty()) Details(t("bulk.sections", "count" to own.size), Modifier.padding(start = 32.dp), style = T.xs.muted) {
                                FlowRow(Modifier.label(t("bulk.sectionsOf", "title" to item.title)), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(4.dp)) {
                                    own.forEach { s -> CheckBox(s.id in form.parts, { form.pickSection(s, it) }, text = s.label, style = T.of(13, 19.5)) }
                                }
                            }
                        }
                    } }
                }
            }
            FlowRow(Modifier.part().fillMaxWidth(), Arrangement.spacedBy(28.dp), Arrangement.spacedBy(16.dp), Alignment.Bottom) {
                WhenFields(form.at, form.customDay, form.repeat, { form.at = it }, { form.customDay = it }, { form.repeat = it })
                if (form.repeat != RepeatPreset.none) { OrderSelect(form.order) { form.order = it }; Txt(t("quick.repeatHelp") + if (form.order == SubtaskOrder.custom) " ${t("bulk.customSubtaskOrderHint")}" else "", T.xs.muted) }
            }
        }
    }
}
