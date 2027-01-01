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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.TempoOwner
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
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.Fold
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LazyPage
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.MenuRule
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
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberPicker
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.share
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.week
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.ui.FromTextButton
import com.virtuoso.practicejournal.feature.maestro.ui.ReviewLink
import com.virtuoso.practicejournal.feature.planning.domain.PlanFilter
import com.virtuoso.practicejournal.feature.planning.domain.PlanStatus
import com.virtuoso.practicejournal.feature.planning.domain.RoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.RoutineTemplate
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.parseRoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.recurrenceSummary
import com.virtuoso.practicejournal.feature.planning.state.MonthModel
import com.virtuoso.practicejournal.feature.planning.state.PlanView
import com.virtuoso.practicejournal.feature.planning.state.PlanningModels
import com.virtuoso.practicejournal.feature.planning.state.RoutinesModel
import com.virtuoso.practicejournal.feature.planning.state.SeriesModel
import com.virtuoso.practicejournal.feature.planning.state.TaskDeletion
import com.virtuoso.practicejournal.feature.today.ui.LocalToday
import com.virtuoso.practicejournal.feature.today.ui.TaskDialogs
import com.virtuoso.practicejournal.feature.today.ui.TaskMenu

val LocalPlanning = staticCompositionLocalOf<PlanningModels> { error("No planning") }

@Composable
fun PlanScreen(first: PlanTab) {
    var tab by rememberSaveable { mutableStateOf(first) }
    val head = @Composable { action: @Composable () -> Unit -> PageHeader(t("nav.plan")) { FromTextButton(); action() }; Tabs(tab, PlanTab.entries.map { it to t("plan.tab.$it") }, { tab = it }, Modifier.label(t("nav.plan"))) }
    when (tab) { PlanTab.tasks -> PlanTasks(head); PlanTab.series -> PlanSeries(head); PlanTab.routines -> PlanRoutines(head) }
}
@Composable
private fun NewTaskButton(day: String?) { val nav = LocalNav.current; Btn(t("tasks.newTask"), Icons.Plus) { nav.go(Screen.NewTask(day)) } }

/** The tasks as a list and as a calendar: beside each other where there is room, else one at a time. */
@Composable
private fun PlanTasks(head: @Composable (@Composable () -> Unit) -> Unit) {
    val nav = LocalNav.current; val lang = i18n.lang; val models = LocalPlanning.current; val today = today(); val daily = LocalToday.current; val actions = remember { daily.actions() }
    val view = rememberSerializable { mutableStateOf(PlanFilter()) }; val model = remember { models.list(view) }; val turned = rememberSaveable { mutableStateOf<String?>(null) }; val month = remember { models.month(turned, view) }
    /** The day tapped in the calendar. */
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val both = LocalWindow.current.width >= 900.dp; val calendar = !both && models.view == PlanView.calendar
    val day = if (calendar) picked ?: today else picked.takeIf { both }; val filter = model.filter; val subjects = model.subjects; val found by remember(day) { model.found(day) }
    val search = @Composable {
        FilterPanel(filter.query, { model.filter = filter.copy(query = it) }, t("tasks.searchByTitle"), listOfNotNull(
            if (both && day != null) ActiveFilter(formatDate(day, lang, DateStyle.medium)) { picked = null } else if (filter.upcomingOnly && !calendar) ActiveFilter(t("plan.fromToday")) { model.filter = filter.copy(upcomingOnly = false) } else null,
            filter.subjectId?.let { id -> ActiveFilter("${t("common.subject")}: ${subjects.find { it.id == id }?.name ?: "—"}") { model.filter = filter.copy(subjectId = null) } },
            if (filter.status != PlanStatus.all) ActiveFilter(t(filter.status.words)) { model.filter = filter.copy(status = PlanStatus.all) } else null,
        ), { picked = null; model.clearFilters() }, found.size, tail = { if (!both) ViewSwitch(models.view) { models.view = it } }) {
            FilterSelect(t("common.subject"), filter.subjectId, listOf(null to t("library.allSubjects")) + subjects.map { it.id to it.name }) { model.filter = filter.copy(subjectId = it) }
            if (day == null) FilterSelect(t("plan.period"), filter.upcomingOnly, listOf(true to t("plan.fromToday"), false to t("common.all"))) { model.filter = filter.copy(upcomingOnly = it) }
            FilterSelect(t("plan.status"), filter.status, PlanStatus.entries.map { it to t(it.words) }) { model.filter = filter.copy(status = it) }
        }
    }
    val top = @Composable { head { NewTaskButton(day) } }
    LazyPage(filter, day.takeIf { both }, head = { top() }, aside = if (both) { { Calendar(month, picked, true, { picked = null }) { picked = it.takeIf { day -> day != picked } } } } else null) {
        item {
            if (!both) top()
            search()
            if (calendar) {
                Calendar(month, day, false, { picked = null }) { picked = it }
                Heading(formatDate(day!!, lang, DateStyle.long).replaceFirstChar(Char::uppercase), T.xl.serif.semibold, Modifier.padding(top = 24.dp, bottom = 8.dp))
            }
            if (found.isEmpty()) if (day != null) Txt(t("tasks.noTasksOnDay"), T.sm.muted.italic.center, Modifier.fillMaxWidth().ruleTop().padding(vertical = 24.dp)) else EmptyState(t("plan.noMatch"), t("plan.noMatchHint"), Icons.SearchX)
        }
        rows(found, "task", { it.id }) { task ->
            Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 6.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).press { actions.reading = task.id }.padding(vertical = 8.dp).padding(end = 8.dp)) {
                    Txt(task.title, T.of(16, 22).medium.struck(task.done))
                    FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
                        SubjectDot(subjects.find { it.id == task.subjectId })
                        if (task.done) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.Check, 14.dp, C.primary); Txt(t("plan.done"), T.xs.num.primary) }
                        if (day == null) Txt(formatDate(task.date, lang, DateStyle.medium), T.xs.num.muted)
                        planTempoLabel(task.plan)?.let { Txt(it, T.xs.num.muted) }
                        if (task.seriesId != null || task.studyRoutineId != null) Ic(Icons.RefreshCw, 12.dp, C.mutedForeground, label = t("plan.repeats"))
                    }
                }
                TaskMenu(task, actions, planning = true)
            }
        }
    }
    TaskDialogs(actions) { nav.open(Screen.Today(practice = it)) }
}
@Composable
private fun ViewSwitch(value: PlanView, onChange: (PlanView) -> Unit) = Row(Modifier.selectableGroup().label(t("plan.view"))) {
    PlanView.entries.forEach { view -> IconBtn(if (view == PlanView.list) Icons.ListChecks else Icons.CalendarDays, t("plan.view.$view"), Modifier.semantics { selected = view == value }, if (view == value) Look.secondary else Look.ghost) { onChange(view) } }
}

@Composable
private fun PlanSeries(head: @Composable (@Composable () -> Unit) -> Unit) {
    val models = LocalPlanning.current; val view = rememberSerializable { mutableStateOf(PlanFilter()) }; val model = remember { models.series(view) }; val filter = model.filter; val subjects = model.subjects; val running = model.running; val ended = model.ended
    val nav = LocalNav.current; val create = { nav.go(Screen.NewTask(repeats = true)) }
    LazyPage(filter) {
        item {
            head { Btn(t("plan.newSeries"), Icons.Plus, onClick = create) }
            FilterPanel(filter.query, { model.filter = filter.copy(query = it) }, t("tasks.searchByTitle"), listOfNotNull(
                filter.subjectId?.let { id -> ActiveFilter("${t("common.subject")}: ${subjects.find { it.id == id }?.name ?: "—"}") { model.filter = filter.copy(subjectId = null) } },
            ), model::clearFilters, running.size + ended.size) {
                FilterSelect(t("common.subject"), filter.subjectId, listOf(null to t("library.allSubjects")) + subjects.map { it.id to it.name }) { model.filter = filter.copy(subjectId = it) }
            }
            if (running.isEmpty()) if (filter == PlanFilter()) EmptyState(t("plan.noSeries"), t("plan.noSeriesHint"), action = t("plan.newSeries"), onAction = create) else EmptyState(t("plan.noMatch"), t("plan.noMatchHint"), Icons.SearchX)
        }
        rows(running, "series", { it.id }) { SeriesRow(it, model) }
        if (ended.isNotEmpty()) item { Box(Modifier.padding(top = 24.dp)) { Fold(t("series.ended"), ended.size) { Ruled(ended, Modifier.ruleTop()) { SeriesRow(it, model) } } } }
    }
    model.ending?.let { series ->
        val kept = remember { model.keptAfterEnd(series) }
        ConfirmDialog(t("series.endTitle", "title" to series.title), listOfNotNull(t("series.endDesc"), if (kept > 0) t("series.endKept", "count" to kept) else null).joinToString(" "), { model.ending = null }, t("series.endConfirm"), destructive = false) { model.end(series) }
    }
    PauseDialogs(model.pauses) { id -> running.find { it.id == id }?.title.orEmpty() }
    model.deleting?.let { series -> ConfirmDialog(t("series.deleteTitle", "title" to series.title), t("series.deleteDesc"), { model.deleting = null }) { model.delete(series) } }
}
@Composable
private fun SeriesRow(series: Series, model: SeriesModel) {
    val nav = LocalNav.current; val rule = series.rule; val edit = { nav.go(Screen.EditSeries(series.id)) }; val pauses = model.pauses; val owner = TempoOwner(OwnerKind.recurrence, series.id); val resting = pauses.pauseOf(owner)?.let(pauses::isOn) == true
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 6.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).press(onClick = edit).padding(vertical = 8.dp).padding(end = 8.dp)) {
                Txt(series.title, T.of(16, 22).medium.let { if (resting) it.muted else it })
                FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
                    SubjectDot(model.subjects.find { it.id == series.subjectId })
                    Txt(t("tasks.fromDate", "date" to formatDate(rule.startDate, i18n.lang)), T.xs.num.muted)
                    if (rule.kind == RecurrenceKind.weekdays) WeekdayDots(rule.days.orEmpty())
                    recurrenceSummary(rule, i18n).orNull()?.let { Txt(it, T.xs.num.muted) }
                }
            }
            MenuButton("${t("common.more")}: ${series.title}") { close ->
                MenuItem(t("common.edit"), Icons.Pencil) { close(); edit() }
                if (pauses.canPause(owner)) MenuItem(t("pause.suspend"), Icons.Pause) { close(); pauses.ask(owner) }
                if (model.canEnd(series)) MenuItem(t("series.end"), Icons.Flag) { close(); model.ending = series }
                MenuRule(); MenuItem(t("series.delete"), Icons.Trash, danger = true) { close(); model.deleting = series }
            }
        }
        if (pauses.canPause(owner)) PauseLine(pauses, owner, series.title)
    }
}
private val PlanStatus.words get() = when (this) { PlanStatus.all -> "common.all"; PlanStatus.active -> "plan.statusOpen"; PlanStatus.done -> "common.done" }
@Composable
fun TextStyle.struck(on: Boolean) = if (on) muted.copy(textDecoration = TextDecoration.LineThrough) else this

/** Asks before deleting a task of a series, or one already studied. */
@Composable
fun DeleteTask(deletion: TaskDeletion) {
    val task = deletion.asked ?: return; val root = task.seriesId; var all by remember { mutableStateOf(false) }
    ConfirmDialog(t("dialog.deleteTask"), t(if (root != null) "tasks.partOfSeries" else "tasks.cannotBeUndone"), { deletion.asked = null }, content = {
        if (root != null) Choices(t("tasks.partOfSeries"), all, listOf(Choice(false, t("tasks.justThisOne")), Choice(true, t("tasks.entireSeries"))), { all = it }, 2, style = T.xs.center)
    }) { deletion.confirm(task, all) }
}

/** A month to pick a day from. `compact`: the column beside the list, too narrow for titles. */
@Composable
private fun Calendar(model: MonthModel, chosen: String?, compact: Boolean, onToday: () -> Unit, onDay: (String) -> Unit) = Column {
    val lang = i18n.lang; val today = today(); val month = model.month; val subjects = model.subjects; val byDay = model.byDay; val titles = wide && !compact
    Beside(Modifier.padding(bottom = 12.dp), words = { Heading(monthTitle(month), if (compact) T.lg.serif.semibold else T.of(28, 35, Fonts.serif).semibold) }) { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconBtn(Icons.ChevronLeft, t("calendar.prevMonth"), look = Look.outline) { model.turn(-1) }
        Btn(t("common.today"), look = Look.outline, size = Size.sm) { model.back(); onToday() }
        IconBtn(Icons.ChevronRight, t("calendar.nextMonth"), look = Look.outline) { model.turn(1) }
    } }
    val line = Modifier.border(0.5.dp, C.border)
    Cells(week(), 7) { Txt(weekdayName(it, lang).replaceFirstChar(Char::uppercase), T.xs.medium.muted, Modifier.fillMaxWidth().background(C.card).then(line).padding(if (compact) 4.dp else 6.dp), shrink = true) }
    Cells(monthGrid(month, week()[0]), 7) { key ->
        val cell = Modifier.fillMaxWidth().height((if (titles) 104.dp else if (compact) 48.dp else 54.dp).grown)
        if (key == null) return@Cells Box(cell.then(line))
        val list = byDay[key].orEmpty(); val done = list.isNotEmpty() && list.all { it.done }
        Column(cell.then(if (key == chosen) Modifier.background(C.primary.alpha(0.1f)) else Modifier).then(line).selectable(key == chosen, role = Role.Button) { onDay(key) }
            .label("${formatDate(key, lang, DateStyle.long)}: ${t("calendar.tasksOnDay", "count" to list.size)}${if (done) ", ${t("common.done")}" else ""}").padding(if (compact) 4.dp else 6.dp), Arrangement.spacedBy(2.dp)) {
            Txt("${day(key).dayOfMonth}", T.sm.num.medium.copy(color = if (key == today) C.primary else C.foreground), Modifier.clearAndSetSemantics { })
            if (titles) {
                list.take(2).forEach { task -> Row(Modifier.padding(horizontal = 4.dp).clearAndSetSemantics { }, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { SubjectDot(subjects[task.subjectId], size = 6.dp); Txt(task.title, T.of(11, 20).struck(task.done), lines = 1) } }
                if (list.size > 2) Txt(t("calendar.moreN", "count" to list.size - 2), T.caption.muted, Modifier.padding(horizontal = 4.dp).clearAndSetSemantics { })
            } else if (list.isNotEmpty()) Row(Modifier.padding(top = 2.dp).clearAndSetSemantics { }, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { if (done) Ic(Icons.Check, 12.dp, C.success); Txt("${list.size}", T.xs.num.muted) }
        }
    }
}

@Composable
private fun PlanRoutines(head: @Composable (@Composable () -> Unit) -> Unit) {
    val nav = LocalNav.current; val models = LocalPlanning.current; val routines = remember { models.routines() }
    Page { head { Btn(t("plan.newRoutine"), Icons.Plus) { nav.go(Screen.Routine()) } }; Routines(routines); Box(Modifier.padding(top = 16.dp)) { RoutineImporter(routines) } }
}
@Composable
private fun Routines(model: RoutinesModel) {
    val nav = LocalNav.current; val context = LocalContext.current; val routines = model.all; val subjects = model.subjects; val pauses = model.pauses
    var deleting by remember { mutableStateOf<StudyRoutine?>(null) }
    if (routines.isEmpty()) return EmptyState(t("plan.noRoutines"), t("plan.noRoutinesHint"), action = t("plan.createRoutine"), onAction = { nav.go(Screen.Routine()) })
    Ruled(routines, Modifier.ruleTop()) { r ->
        val name = model.nameOf(r); val owner = TempoOwner(OwnerKind.routine, r.id); val resting = pauses.pauseOf(owner)?.let(pauses::isOn) == true
        Column {
            Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 16.dp else 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Heading(name, T.of(16, 22, Fonts.serif).medium.let { if (resting) it.muted else it })
                    FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        SubjectDot(subjects[r.subjectId]); Txt("${r.groups.size} ${t("studyRoutine.groupsLabel", "count" to r.groups.size)}", T.xs.num.muted); WeekdayDots(r.matrix.days)
                    }
                }
                IconBtn(Icons.RefreshCw, "${t("studyRoutine.regenerate")}: $name", look = Look.outline) { model.regenerate(r.id) }
                IconBtn(Icons.Pencil, "${t("common.edit")} $name") { nav.go(Screen.Routine(r.id)) }
                MenuButton(t("routine.more", "name" to name)) { close ->
                    if (pauses.canPause(owner)) MenuItem(t("pause.suspend")) { close(); pauses.ask(owner) }
                    MenuItem(t("presets.duplicate")) { close(); nav.go(Screen.Routine(copy = r.id)) }
                    MenuItem(t("routine.export")) { close(); model.export(r.id, context::share) }
                    MenuItem(t("common.delete"), danger = true) { close(); deleting = r }
                }
            }
            PauseLine(pauses, owner, name); ReviewLink(ReviewOf(routine = r.id), t("maestro.review.routine"))
        }
    }
    PauseDialogs(pauses) { id -> routines.find { it.id == id }?.let(model::nameOf).orEmpty() }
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
