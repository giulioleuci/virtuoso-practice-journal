package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.allLike
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.joining
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.planTempoLabel
import com.virtuoso.practicejournal.core.domain.replacing
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.splitting
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.withRepetitionMethods
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Chip
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.MultiPicker
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.feature.library.ui.LocalLibrary
import com.virtuoso.practicejournal.feature.library.ui.MaterialFinder
import com.virtuoso.practicejournal.feature.library.ui.MaterialsSheet
import com.virtuoso.practicejournal.feature.library.ui.TempoField
import com.virtuoso.practicejournal.feature.library.ui.layerOptions
import com.virtuoso.practicejournal.feature.planning.domain.ApplyMode
import com.virtuoso.practicejournal.feature.planning.state.EditSeriesForm
import com.virtuoso.practicejournal.feature.planning.state.EditTaskForm
import com.virtuoso.practicejournal.feature.planning.state.NewTaskForm
import com.virtuoso.practicejournal.feature.planning.state.Rules
import com.virtuoso.practicejournal.feature.planning.state.TaskForm
import com.virtuoso.practicejournal.feature.planning.state.TaskRow

// ---------- What a task practises ----------

@Composable
fun ImportanceSelect(value: TaskImportance?, label: String = t("importance.label"), onChange: (TaskImportance) -> Unit) = Select(value ?: TaskImportance.medium, TaskImportance.entries.map { it to t("importance.$it") }, onChange, label)
@Composable
fun OrderSelect(value: SubtaskOrder, onChange: (SubtaskOrder) -> Unit) = Small(t("tasks.subtaskOrder")) { Select(value, SubtaskOrder.entries.map { it to t(it.words) }, onChange, t("tasks.subtaskOrder")) }
val SubtaskOrder.words get() = when (this) { SubtaskOrder.library -> "tasks.subtaskOrderLibrary"; SubtaskOrder.furthest -> "tasks.subtaskOrderFurthest"; SubtaskOrder.alphabetical -> "tasks.subtaskOrderAlphabetical"; SubtaskOrder.custom -> "tasks.subtaskOrderCustom" }
@Composable
fun MoveButtons(name: String, index: Int, count: Int, look: Look = Look.ghost, onMove: (Int) -> Unit) = Row {
    val place = Modifier.semantics { stateDescription = "${index + 1}" } // said again once it has moved
    IconBtn(Icons.ArrowUp, "${t("segments.moveUp")}: $name", place, look, enabled = index > 0) { onMove(index - 1) }
    IconBtn(Icons.ArrowDown, "${t("segments.moveDown")}: $name", place, look, enabled = index < count - 1) { onMove(index + 1) }
}

/** What the plan holds on each chosen section: tempo, aspects, techniques, methods and repetitions. */
@Composable
fun PlanEditor(plan: List<SegmentEntry>, sections: List<Segment>, subject: Subject?, order: SubtaskOrder?, onOrder: ((SubtaskOrder) -> Unit)?, onChange: (List<SegmentEntry>) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
    val models = LocalPlanning.current; val known by remember(subject?.id) { models.techniquesOf(subject) }; val techniques = known.map { it.id to it.name }
    val methods = subject?.practiceModifiers.orEmpty(); val ordered = orderSubtasks(plan, order, sections, i18n.lang.locale)
    fun name(e: SegmentEntry) = entryLabel(e, sections) ?: "—"
    if (order != null && onOrder != null) OrderSelect(order, onOrder)
    if (plan.size > 1) Btn(t("tasks.copyFirstToAll"), Icons.Copy, look = Look.outline, size = Size.sm) { onChange(plan.allLike(ordered[0])) }
    if (ordered.count { it.segmentId != null } > 1) Txt(t("tasks.joinHint"), T.xs.muted)
    ordered.forEachIndexed { i, e -> key(e.key) {
        val patch = { next: SegmentEntry -> onChange(plan.replacing(next)) }; val previous = ordered.getOrNull(i - 1)
        Column(Modifier.ruleTop().padding(top = 16.dp), Arrangement.spacedBy(16.dp)) {
            if (e.segmentId != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Heading(name(e), T.lg.serif.semibold, Modifier.weight(1f))
                if (!e.with.isNullOrEmpty()) IconBtn(Icons.Unlink, t("tasks.splitGroupLabel", "label" to name(e)), tint = C.mutedForeground) { onChange(plan.splitting(e)) }
                if (previous?.segmentId != null) IconBtn(Icons.Link, t("tasks.joinNextLabel", "a" to name(previous), "b" to name(e)), tint = C.mutedForeground) { onChange(plan.joining(previous, e)) }
                if (order == SubtaskOrder.custom && plan.size > 1 && onOrder != null) MoveButtons(name(e), i, plan.size) { onChange(plan.moved(i, it)) }
            }
            Labeled(t("tasks.blockMinutes")) { NumberInput(e.minutes, { patch(e.copy(minutes = it?.coerceIn(1, 180))) }, t("tasks.blockMinutes"), Modifier.width(112.dp), max = 3, style = T.control.num) }
            TempoField(e.bpm, e.noteVal, t("tasks.targetTempo")) { bpm, note -> patch(e.copy(bpm = bpm, noteVal = note)) }
            MultiPicker(layerOptions(subject), e.layers, { patch(e.copy(layers = it)) }, t("tasks.layersToPractice"), t("tasks.defineLayersHint"))
            MultiPicker(techniques, e.techniques, { patch(e.copy(techniques = it)) }, t("tasks.techniquesToFocus"), t("tasks.addTechniquesHint"))
            MethodsPicker(methods, e.methods) { patch(e.copy(methods = it)) }
            RepetitionsEditor(e.repetitions.orEmpty(), methods, e.noteVal) { patch(e.copy(repetitions = it, methods = withRepetitionMethods(e.methods, it, methods))) }
        }
    } }
}

// ---------- The pages ----------

/** Where a save attempt puts the reader: on the first thing missing, or in the closed row that holds it. */
private class Problem {
    val subject = FocusRequester(); val title = FocusRequester(); val list = FocusRequester(); var attempts by mutableIntStateOf(0); private var row by mutableStateOf<TaskRow?>(null); val shown get() = attempts > 0
    fun tell(culprit: TaskRow?) { row = culprit; attempts += 1 }
    fun asked(of: TaskRow) = if (row == of) attempts else 0
}
@Composable
private fun rememberProblem(form: TaskForm): Problem = remember { Problem() }.also { p -> LaunchedEffect(p.attempts) { if (p.shown) (if (form.subjectId == null && form.free) p.subject else if (form.title.isBlank() && form.free) p.title else p.list).requestFocus() } }

/** What is practiced: the search until something is picked, then what was. `more`: what stands beside the pick. */
@Composable
private fun Target(form: TaskForm, problem: Problem, onPick: (Int) -> Unit = form::pickItem, picked: @Composable () -> Unit = { Chip((form.item?.title ?: form.collection?.name).takeIf { !form.free } ?: t("link.freeTask"), form::unpick) }) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val library = LocalLibrary.current; val search = remember { library.search() }
    Txt(t("pick.what"), T.xs.medium)
    if (form.open) return@Column MaterialFinder(search, { onPick(it); search.clear() }, { form.pickCollection(it); search.clear() }) { form.pickFree(it); search.clear() }
    picked()
    if (form.free) {
        if (form.subjects.size > 1 || form.subjectId == null) Small(t("common.subject")) { SubjectSelect(form.subjects, form.subjectId, form::pickSubject, t("common.subject"), Modifier.focusTarget(problem.subject), placeholder = t("tasks.pickSubject"), invalid = t("errors.pickSubject").takeIf { problem.shown && form.subjectId == null }) }
        TitleField(form, problem)
    }
}
@Composable
private fun TitleField(form: TaskForm, problem: Problem) = Small(t("common.title")) {
    Input(form.title, form::name, t("common.title"), placeholder = t("tasks.taskTitle"), max = 140, invalid = t("errors.titleRequired").takeIf { problem.shown && form.title.isBlank() }, focus = problem.title)
}
@Composable
private fun SectionPicker(sections: List<Segment>, chosen: List<Int>, label: String, onChange: (List<Int>) -> Unit) { if (sections.isNotEmpty()) MultiPicker(sections.map { it.id to it.label }, chosen, onChange, label, placeholder = t("link.wholeItem")) }

/** What is seldom decided, each in a closed row that says how it stands. `single` false: several materials, each with a tempo and a title of its own. `titled`: the title is one of the rows. */
@Composable
private fun DetailRows(form: TaskForm, problem: Problem, single: Boolean = true, titled: Boolean = single && !form.free, plan: @Composable () -> Unit) {
    if (single && form.plan.isNotEmpty()) EditSection(t("task.tempoAndMethods"), listOfNotNull(planTempoLabel(form.plan), form.plan.flatMap { it.methods.orEmpty() }.distinct().joinToString().orNull()).joinToString(" · ").ifEmpty { "—" }, asked = problem.asked(TaskRow.tempo)) { plan() }
    EditSection(t("importance.label"), t("importance.${form.importance}")) { Small(t("importance.label")) { ImportanceSelect(form.importance) { form.importance = it } } }
    if (titled) EditSection(t("common.title"), form.title.ifBlank { "—" }, asked = problem.asked(TaskRow.title)) { TitleField(form, problem) }
    EditSection(t("tasks.executionNotes"), form.notes.trim().ifEmpty { "—" }) { Input(form.notes, { form.notes = it }, t("tasks.executionNotes"), placeholder = t("tasks.executionNotesPlaceholder"), multiline = true, max = 2000) }
}
@Composable
private fun Errors(errors: List<String>, problem: Problem) { if (problem.shown && errors.isNotEmpty()) FormErrors(errors, Modifier.padding(top = 24.dp).focusTarget(problem.list)) }
@Composable
private fun ruleSummary(rules: Rules) = listOfNotNull(t("tempo.title").takeIf { rules.tempo?.enabled == true }, t("skip.title").takeIf { rules.skip.isSet }).joinToString(" · ").ifEmpty { t("schedule.defaults") }

@Composable
fun NewTaskScreen(date: String, prefill: TaskPrefill, repeats: Boolean) {
    val nav = LocalNav.current; val models = LocalPlanning.current; val form = remember { models.newTask(date, prefill, repeats) }; TaskEditor(form) { nav.back() }
}
/** `saved`: told before going `back`. */
@Composable
fun TaskEditor(form: NewTaskForm, saved: () -> Unit = {}, back: () -> Unit) {
    val task = form.task; val rec = form.repeats; val problem = rememberProblem(task); val leave = rememberPageLeave(form.changed, onBack = back)
    val library = LocalLibrary.current; val search = remember { library.search() }; var adding by remember { mutableStateOf(false) }; val items = form.items
    Page(narrow = true, bar = {
        Btn(t("common.cancel"), look = Look.ghost) { leave(back) }
        if (!task.open) Btn(if (form.several) t("bulk.addN", "count" to form.count) else t("common.save")) { if (!form.valid) problem.tell(form.culprit) else if (form.save()) { saved(); back() } }
    }) {
        PageHeader(t(if (rec.enabled) "plan.newSeries" else "tasks.newTask"))
        FormCard {
            Target(task, problem) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.forEach { (item, _) -> Chip(item.title) { form.pick(listOf(item.id), false) } }
                    if (items.isEmpty()) Chip(task.collection?.name ?: t("link.freeTask"), task::unpick) else Btn(t("pick.addMore"), Icons.Plus, look = Look.outline, size = Size.sm) { adding = true }
                }
            }
            if (task.open) return@FormCard
            Column(Modifier.padding(vertical = 24.dp), Arrangement.spacedBy(16.dp)) {
                if (form.several) Txt("${t("pick.materials", "count" to items.size)}, ${t("pick.tasks", "count" to form.count)}", T.sm.num.muted)
                items.forEach { (item, picked) -> key(item.id) { SectionPicker(form.sectionsOf(item.id), picked.sections, if (form.several) item.title else t("link.segmentsOptional")) { form.pickSections(item.id, it) } } }
                DayField(rec.startDate, t(if (rec.enabled) "teacher.startDate" else "task.day")) { form.repeats = rec.copy(startDate = it) }
            }
            Column(Modifier.ruleBottom()) {
                RecurrenceSection(rec, form.nextLesson, asked = problem.asked(TaskRow.repeat)) { form.repeats = it }
                if (rec.enabled) EditSection(t("schedule.advanced"), ruleSummary(form.rules), asked = problem.asked(TaskRow.rules)) {
                    if (form.several) OrderSelect(form.order) { form.order = it }
                    RuleFields(form.rules)
                }
                DetailRows(task, problem, !form.several) { PlanEditor(task.plan, task.sections, task.subject, form.order.takeIf { rec.enabled }, { form.order = it }, { task.plan = it }) }
            }
            Errors(form.errors, problem)
        }
    }
    if (adding) MaterialsSheet(search, items.map { it.first.id }.toSet(), { adding = false; search.clear() }, form::pick)
}

@Composable
fun EditTaskScreen(id: Int) {
    val models = LocalPlanning.current; val form = remember(id) { models.editTask(id) }
    if (form?.exists != true) Page { Missing(t("tasks.notFound"), t("nav.plan"), Screen.Plan()) } else EditTask(form)
}
@Composable
private fun EditTask(form: EditTaskForm) {
    val nav = LocalNav.current; val task = form.task; val current = form.current; val problem = rememberProblem(task); val back = { nav.back(Screen.Plan()) }; val leave = rememberPageLeave(form.changed, onBack = back)
    Page(narrow = true, bar = { Btn(t("common.cancel"), look = Look.ghost) { leave(back) }; if (!task.open) Btn(t("common.save")) { if (form.errors.isNotEmpty()) problem.tell(task.culprit) else if (form.save()) nav.back(Screen.Plan()) } }) {
        PageHeader(t("tasks.editTask"))
        FormCard {
            Target(task, problem)
            if (task.open) return@FormCard
            Column(Modifier.padding(vertical = 24.dp), Arrangement.spacedBy(16.dp)) {
                SectionPicker(task.itemSections, task.sectionIds, t("link.segmentsOptional"), task::pickSections)
                DayField(form.date, t("task.day")) { form.date = it }
                PieceHints(current.id, onMethods = task::adoptMethods, onPlan = task::adopt)
            }
            Column(Modifier.ruleBottom()) {
                DetailRows(task, problem) { PlanEditor(task.plan, task.sections, task.subject, current.scheduledOrder, null, { task.plan = it }) }
                current.seriesId?.let { series -> RowButton(t("tasks.partOfSeries"), t("task.openSeries"), icon = Icons.RefreshCw) { leave { nav.go(Screen.EditSeries(series)) } } }
            }
            Errors(form.errors, problem)
        }
    }
}

@Composable
fun EditSeriesScreen(id: Int) {
    val models = LocalPlanning.current; val form = remember(id) { models.editSeries(id) }
    if (form?.exists != true) Page { Missing(t("tasks.notFound"), t("nav.plan"), Screen.Plan(PlanTab.series)) } else { val nav = LocalNav.current; EditSeries(form) { nav.back(Screen.Plan(PlanTab.series)) } }
}
@Composable
fun EditSeries(form: EditSeriesForm, saved: () -> Unit = {}, back: () -> Unit) {
    val task = form.task; val problem = rememberProblem(task); val leave = rememberPageLeave(form.changed, onBack = back)
    Page(narrow = true, bar = { Btn(t("common.cancel"), look = Look.ghost) { leave(back) }; Btn(t("series.save"), Icons.Check) { if (!form.valid) problem.tell(form.culprit) else if (form.save()) { saved(); back() } } }) {
        PageHeader(t("series.editTitle"))
        FormCard {
            Column(Modifier.padding(bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
                TitleField(task, problem)
                (task.item?.title ?: task.collection?.name)?.let { Small(t("pick.what")) { Txt(it, T.sm.medium, Modifier.label("${t("pick.what")}: $it")) } }
                SectionPicker(task.itemSections, task.sectionIds, t("link.segmentsOptional"), task::pickSections)
            }
            Column(Modifier.ruleBottom()) {
                RecurrenceSection(form.repeats, null, form.rule, problem.asked(TaskRow.repeat)) { form.repeats = it }
                DetailRows(task, problem, titled = false) { PlanEditor(task.plan, task.sections, task.subject, form.order, { form.order = it }, { task.plan = it }) }
                EditSection(t("schedule.advanced"), ruleSummary(form.rules), description = t("tempo.seriesRule"), asked = problem.asked(TaskRow.rules)) {
                    RuleFields(form.rules)
                }
                ScopeSection(form.scope, today(), modes = ApplyMode.entries - ApplyMode.only) { form.scope = it }
            }
            Errors(form.errors, problem)
        }
    }
}
