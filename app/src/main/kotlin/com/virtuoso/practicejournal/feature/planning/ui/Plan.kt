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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.monthGrid
import com.virtuoso.practicejournal.core.domain.monthStart
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planTempoLabel
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.weekdayName
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Align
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
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.MenuRule
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Paged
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
import com.virtuoso.practicejournal.core.ui.WEEK
import com.virtuoso.practicejournal.core.ui.WeekdayDots
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberPicker
import com.virtuoso.practicejournal.core.ui.rememberSave
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.share
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.undoable
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.RoutineFile
import com.virtuoso.practicejournal.data.RoutineTemplate
import com.virtuoso.practicejournal.data.createRoutine
import com.virtuoso.practicejournal.data.createTask
import com.virtuoso.practicejournal.data.exportRoutine
import com.virtuoso.practicejournal.data.importRoutine
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.parseRoutineFile
import com.virtuoso.practicejournal.data.plannedTasks
import com.virtuoso.practicejournal.data.regenerate
import com.virtuoso.practicejournal.data.removeRoutine
import com.virtuoso.practicejournal.data.removeSeries
import com.virtuoso.practicejournal.data.removeTasks
import com.virtuoso.practicejournal.data.sectionsOf
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.planning.domain.MAX_BULK_TASKS
import com.virtuoso.practicejournal.feature.planning.domain.PlanFilter
import com.virtuoso.practicejournal.feature.planning.domain.PlanStatus
import com.virtuoso.practicejournal.feature.planning.domain.RepeatPreset
import com.virtuoso.practicejournal.feature.planning.domain.When
import com.virtuoso.practicejournal.feature.planning.domain.bulkTasks
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.filterPlan
import com.virtuoso.practicejournal.feature.planning.domain.presetDates

@Composable
fun PlanScreen(first: PlanTab) = Page {
    val nav = LocalNav.current; var tab by rememberSaveable { mutableStateOf(first) }
    PageHeader(t("nav.plan")) {
        if (tab == PlanTab.routines) RoutineImporter() else Btn(t("plan.fromLibrary"), look = Look.outline) { nav.go(Screen.BulkTasks()) }
        if (tab == PlanTab.routines) Btn(t("plan.newRoutine"), Icons.Plus) { nav.go(Screen.Routine()) } else Btn(t("tasks.newTask"), Icons.Plus) { nav.go(Screen.NewTask()) }
    }
    Tabs(tab, PlanTab.entries.map { it to t("plan.tab.$it") }, { tab = it }, Modifier.label(t("nav.plan")))
    when (tab) { PlanTab.calendar -> Calendar(); PlanTab.routines -> Routines(); else -> key(tab) { TaskList(tab == PlanTab.series) } }
}

@Composable
private fun TaskList(series: Boolean) {
    val nav = LocalNav.current; val lang = i18n.lang; val subjects = live { subjects.active() }
    var upcoming by rememberSaveable { mutableStateOf(true) }; var status by rememberSaveable { mutableStateOf(PlanStatus.active) }; var subject by rememberSaveable { mutableStateOf<Int?>(null) }; var query by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Task?>(null) }
    val tasks = live(series, upcoming) { plannedTasks(series, if (upcoming && !series) today() else null) }
    val found = filterPlan(tasks, PlanFilter(series, upcoming, status, subject, query), today())
    FilterPanel(query, { query = it }, t("tasks.searchByTitle"), listOfNotNull(
        if (upcoming) ActiveFilter(t("plan.fromToday")) { upcoming = false } else null,
        subject?.let { id -> ActiveFilter("${t("common.subject")}: ${subjects.find { it.id == id }?.name ?: "—"}") { subject = null } },
        if (status != PlanStatus.all) ActiveFilter(t(status.words)) { status = PlanStatus.all } else null,
    ), { query = ""; subject = null; status = PlanStatus.all; upcoming = false }, found.size) {
        FilterSelect(t("common.subject"), subject, listOf(null to t("library.allSubjects")) + subjects.map { it.id to it.name }) { subject = it }
        FilterSelect(t("plan.period"), upcoming, listOf(true to t("plan.fromToday"), false to t("common.all"))) { upcoming = it }
        FilterSelect(t("plan.status"), status, PlanStatus.entries.map { it to t(it.words) }) { status = it }
    }
    if (found.isEmpty()) return EmptyState(t("plan.noMatch"), t("plan.noMatchHint"), Icons.SearchX)
    Paged(found, 8, upcoming, status, subject, query) { page ->
        Ruled(page, Modifier.ruleTop()) { task ->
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
                IconBtn(Icons.Trash, t("plan.deleteTask", "title" to task.title)) {
                    // A series asks "one or all"; a studied task is only archived, and the dialog says so. Anything else goes at once, with undo.
                    if (task.seriesRootId != null || db.sessions.count("{taskId} = ?", task.id) > 0) deleting = task
                    else undoable(t("toast.taskDeleted"), { db.removeTasks(listOf(task.id)) }) { db.tasks.put(task) }
                }
            }
        }
    }
    deleting?.let { task -> DeleteTask(task) { deleting = null } }
}
private val PlanStatus.words get() = when (this) { PlanStatus.all -> "common.all"; PlanStatus.active -> "plan.statusOpen"; PlanStatus.done -> "common.done" }
fun TextStyle.struck(on: Boolean) = if (on) muted.copy(textDecoration = TextDecoration.LineThrough) else this

/** Asks before deleting a task of a series, or one already studied. */
@Composable
fun DeleteTask(task: Task, onClose: () -> Unit) {
    val root = task.seriesRootId; var all by remember { mutableStateOf(false) }
    ConfirmDialog(t("dialog.deleteTask"), t(if (root != null) "tasks.partOfSeries" else "tasks.cannotBeUndone"), onClose, content = {
        if (root != null) Choices(t("tasks.partOfSeries"), all, listOf(Choice(false, t("tasks.justThisOne")), Choice(true, t("tasks.entireSeries"))), { all = it }, 2, style = T.xs.center)
    }) {
        val kept = if (all) db.removeSeries(root!!).soft else db.removeTasks(listOf(task.id)).soft
        toast(if (all) (if (kept > 0) t("toast.seriesRemoved", "count" to kept) else t("toast.seriesDeleted")) else t(if (kept > 0) "toast.taskArchived" else "toast.taskDeleted"))
    }
}

/** Month grid with the chosen day's tasks listed underneath. */
@Composable
private fun Calendar() {
    val nav = LocalNav.current; val lang = i18n.lang; val today = today(); val subjects = live { subjects.active() }.associateBy { it.id }
    var chosen by rememberSaveable { mutableStateOf(today) }; val month = monthStart(chosen)
    val byDay = live(month) { tasks.active("{date} >= ? AND {date} < ?", month, monthStart(month, 1)) }.groupBy { it.date }
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        Heading(monthTitle(month), T.of(28, 35, Fonts.serif).semibold, Modifier.weight(1f).padding(end = 8.dp))
        IconBtn(Icons.ChevronLeft, t("calendar.prevMonth"), look = Look.outline) { chosen = monthStart(month, -1) }
        Btn(t("common.today"), look = Look.outline, size = Size.sm) { chosen = today }
        IconBtn(Icons.ChevronRight, t("calendar.nextMonth"), look = Look.outline) { chosen = monthStart(month, 1) }
    }
    val line = Modifier.border(0.5.dp, C.border)
    Cells(WEEK, 7) { Txt(weekdayName(it, lang).replaceFirstChar(Char::uppercase), T.xs.medium.muted, Modifier.fillMaxWidth().background(C.card).then(line).padding(8.dp, 6.dp), 1) }
    Cells(monthGrid(month), 7) { key ->
        val cell = Modifier.fillMaxWidth().height(if (wide) 104.dp else 54.dp)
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
    Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Heading(formatDate(chosen, lang, DateStyle.long).replaceFirstChar(Char::uppercase), T.xl.serif.semibold, Modifier.weight(1f))
        Btn(t("calendar.addTask"), Icons.Plus, size = Size.sm) { nav.go(Screen.NewTask(chosen)) }
    }
    val list = byDay[chosen].orEmpty()
    if (list.isEmpty()) Txt(t("tasks.noTasksOnDay"), T.sm.muted.italic.center, Modifier.fillMaxWidth().ruleTop().padding(vertical = 24.dp))
    Ruled(list, Modifier.ruleTop()) { task ->
        Row(Modifier.fillMaxWidth().press { nav.go(Screen.EditTask(task.id)) }.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { SubjectDot(subjects[task.subjectId]); Txt(task.title, T.sm.medium.struck(task.done), Modifier.weight(1f)) }
    }
}

@Composable
private fun Routines() {
    val nav = LocalNav.current; val context = LocalContext.current; val routines = live { studyRoutines.active() }; val subjects = live { subjects.rows() }.associateBy { it.id }
    var deleting by remember { mutableStateOf<StudyRoutine?>(null) }
    if (routines.isEmpty()) return EmptyState(t("plan.noRoutines"), t("plan.noRoutinesHint"), action = t("plan.createRoutine"), onAction = { nav.go(Screen.Routine()) })
    Ruled(routines, Modifier.ruleTop()) { r ->
        val name = r.name ?: subjects[r.subjectId]?.name ?: "—"
        Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 16.dp else 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Heading(name, T.of(16, 22, Fonts.serif).medium)
                FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    SubjectDot(subjects[r.subjectId]); Txt("${r.groups.size} ${t("studyRoutine.groupsLabel", "count" to r.groups.size)}", T.xs.num.muted); WeekdayDots(r.matrix.days)
                }
            }
            IconBtn(Icons.RefreshCw, "${t("studyRoutine.regenerate")}: $name", look = Look.outline) { if (attempt { db.regenerate(r.id, today()) }) toast(t("toast.routineRegenerated")) }
            IconBtn(Icons.Pencil, "${t("common.edit")} $name") { nav.go(Screen.Routine(r.id)) }
            MenuButton(t("routine.more", "name" to name)) { close ->
                MenuItem(t("routine.export")) { close(); attempt { val (file, text) = db.exportRoutine(r.id); context.share(file, text) } }
                MenuItem(t("common.delete"), danger = true) { close(); deleting = r }
            }
        }
    }
    deleting?.let { r -> ConfirmDialog(t("dialog.deleteRoutine"), t("dialog.deleteRoutineDesc"), { deleting = null }) { db.removeRoutine(r.id); toast(t("toast.routineDeleted")) } }
}
/** Brings in a routine from a file or a template, asking for the subject when there are several. */
@Composable
private fun RoutineImporter() {
    val nav = LocalNav.current; val subjects = live { subjects.active() }; var waiting by remember { mutableStateOf<RoutineFile?>(null) }
    val run = { file: RoutineFile, subject: Int -> attempt { db.importRoutine(file, subject, today()).let { done -> toast(t("routine.imported", "created" to done.created, "skipped" to done.skipped)); nav.go(Screen.Routine(done.routineId)) } } }
    val start: (RoutineFile) -> Unit = { file -> if (subjects.isEmpty()) toast(t("errors.pickSubject")) else if (subjects.size == 1) run(file, subjects[0].id) else waiting = file }
    val pick = rememberPicker(t("routine.importInvalid")) { start(parseRoutineFile(it)) }
    var open by remember { mutableStateOf(false) }
    Box {
        Btn(t("routine.import"), modifier = Modifier.expandable(open) { open = !open }, look = Look.outline) { open = true }
        if (open) Popover({ open = false }, Align.end, pad = 4.dp) {
            MenuItem(t("routine.fromFile")) { open = false; pick() }; MenuRule()
            RoutineTemplate.entries.forEach { MenuItem(t("template.$it")) { open = false; start(it.file(i18n)) } }
        }
    }
    waiting?.let { file ->
        var subject by remember(file) { mutableIntStateOf((subjects.find { it.name.trim().equals(file.routine.subjectName.trim(), ignoreCase = true) } ?: subjects[0]).id) }
        Sheet(t("routine.importSubject"), { waiting = null }, footer = { Btn(t("routine.import"), null, Modifier.fillMaxWidth()) { waiting = null; run(file, subject) } }) { SubjectSelect(subjects, subject, { subject = it!! }, t("common.subject")) }
    }
}

/** Many library materials put on the plan at once: whole kinds, whole collections or single sections. */
@Composable
fun BulkScreen(first: Int?) {
    val nav = LocalNav.current; val subjects = live { subjects.active() }; var picked by remember { mutableStateOf(first) }; val subject = picked ?: subjects.firstOrNull()?.id
    var repertoire by remember { mutableStateOf(false) }; var query by remember { mutableStateOf("") }
    /** In picking order: a custom series studies its sections that way. */
    var chosen by remember { mutableStateOf(emptyList<Int>()) }; var parts by remember { mutableStateOf(emptyList<Int>()) }
    var at by remember { mutableStateOf(When.today) }; var custom by remember { mutableStateOf(today()) }; var repeat by remember { mutableStateOf(RepeatPreset.none) }; var order by remember { mutableStateOf(SubtaskOrder.library) }
    val items = live(subject) { library.active("{subjectId} = ?", subject) }.filter { (!repertoire || it.inRepertoire == true) && matchesSearch(query, it.title, it.composer) }
    val sections = live { segments.active(order = "{position}, id") }.groupBy { it.itemId }; val links = live { collectionItems.rows() }.groupBy({ it.collectionId }, { it.itemId }); val collections = live { collections.active() }
    val selected = items.filter { it.id in chosen }; val date = at.day(custom); val dates = presetDates(date, repeat); val save = rememberSave()
    val set = { ids: List<Int>, on: Boolean -> chosen = if (on) (chosen + ids).distinct() else chosen - ids.toSet() }
    Page(bar = {
        Btn(t("common.cancel"), look = Look.ghost) { nav.back() }
        // The count is tasks, not materials: every material lands on every chosen day.
        Btn(t("bulk.addN", "count" to selected.size * dates.size), Icons.Check, enabled = selected.isNotEmpty()) {
            if (dates.isEmpty()) toast(t("bulk.noDates")) else if (dates.size * selected.size > MAX_BULK_TASKS) toast(t("bulk.tooMany"))
            else if (save { db.transaction { bulkTasks(selected, sections.values.flatten(), parts, date, repeat.from(date), order).forEach(db::createTask) } }) { toast(t("bulk.done", "count" to dates.size * selected.size)); nav.go(Screen.Today(dates[0])) }
        }
    }) {
        PageHeader(t("bulk.title")) { Btn(t("bulk.back"), Icons.ChevronLeft, look = Look.outline) { nav.up(Screen.NewTask()) } }
        FormCard(1200.dp) {
            Labeled(t("common.subject"), Modifier.fillMaxWidth(if (wide) 0.5f else 1f), T.xs.medium) { SubjectSelect(subjects, subject, { picked = it; chosen = emptyList(); parts = emptyList() }, t("common.subject")) }
            Box(Modifier.height(16.dp))
            FilterPanel(query, { query = it }, t("bulk.searchPlaceholder"), if (repertoire) listOf(ActiveFilter(t("repertoire.title")) { repertoire = false }) else emptyList(), { query = ""; repertoire = false }, items.size) { CheckBox(repertoire, { repertoire = it }, text = t("repertoire.title")) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(t("bulk.selectAll"), Icons.Check, look = Look.outline, size = Size.sm) { set(items.map { it.id }, true) }; Btn(t("common.none"), look = Look.ghost, size = Size.sm) { set(items.map { it.id }, false) }
                collections.forEach { c -> val within = links[c.id].orEmpty().toSet().let { ids -> items.map { it.id }.filter { it in ids } }; if (within.isNotEmpty()) Btn("+ ${c.name}", Icons.FolderOpen, look = Look.outline, size = Size.sm) { set(within, true) } }
            }
            if (items.isEmpty()) Box(Modifier.padding(top = 24.dp)) { EmptyState(t("bulk.emptyTitle"), t("bulk.emptyHint")) }
            LibraryKind.entries.forEach { kind ->
                val ofKind = items.filter { it.kind == kind }.ifEmpty { return@forEach }
                Column(Modifier.part()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                        Heading(t("library.kind.$kind"), T.xl2.serif.semibold, Modifier.weight(1f))
                        Btn(t("common.all"), look = Look.ghost, size = Size.sm) { set(ofKind.map { it.id }, true) }; Btn(t("common.none"), look = Look.ghost, size = Size.sm) { set(ofKind.map { it.id }, false) }
                    }
                    Ruled(ofKind) { item -> key(item.id) {
                        val own = sections[item.id].orEmpty()
                        Column(Modifier.padding(vertical = 12.dp)) {
                            CheckBox(item.id in chosen, { set(listOf(item.id), it) }, Modifier.fillMaxWidth(), label = item.title) { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { Txt(item.title, T.base.medium); item.composer?.let { Txt(it, T.xs.muted) } } }
                            if (own.isNotEmpty()) Details(t("bulk.sections", "count" to own.size), Modifier.padding(start = 32.dp), style = T.xs.muted) {
                                FlowRow(Modifier.label(t("bulk.sectionsOf", "title" to item.title)), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(4.dp)) {
                                    own.forEach { s -> CheckBox(s.id in parts, { on -> parts = if (on) parts + s.id else parts - s.id; if (on) set(listOf(item.id), true) }, text = s.label, style = T.of(13, 19.5)) }
                                }
                            }
                        }
                    } }
                }
            }
            FlowRow(Modifier.part().fillMaxWidth(), Arrangement.spacedBy(28.dp), Arrangement.spacedBy(16.dp), Alignment.Bottom) {
                WhenFields(at, custom, repeat, { at = it }, { custom = it }, { repeat = it })
                if (repeat != RepeatPreset.none) { OrderSelect(order) { order = it }; Txt(t("quick.repeatHelp") + if (order == SubtaskOrder.custom) " ${t("bulk.customSubtaskOrderHint")}" else "", T.xs.muted) }
            }
        }
    }
}
