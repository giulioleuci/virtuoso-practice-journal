package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.allLike
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.joining
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.replacing
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.splitting
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.withRepetitionMethods
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MultiPicker
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.ui.TempoField
import com.virtuoso.practicejournal.feature.library.ui.layerOptions
import com.virtuoso.practicejournal.feature.planning.domain.joining
import com.virtuoso.practicejournal.feature.planning.domain.replacing
import com.virtuoso.practicejournal.feature.planning.domain.splitting
import com.virtuoso.practicejournal.feature.planning.state.EditTaskForm
import com.virtuoso.practicejournal.feature.planning.state.ItemPicker
import com.virtuoso.practicejournal.feature.planning.state.TaskForm

// ---------- What a task practises ----------

@Composable
fun ImportanceSelect(value: TaskImportance?, label: String = t("importance.label"), onChange: (TaskImportance) -> Unit) = Select(value ?: TaskImportance.medium, TaskImportance.entries.map { it to t("importance.$it") }, onChange, label)
@Composable
fun OrderSelect(value: SubtaskOrder, onChange: (SubtaskOrder) -> Unit) = Labeled(t("tasks.subtaskOrder"), Modifier.fillMaxWidth(), T.xs.medium) { Select(value, SubtaskOrder.entries.map { it to t(it.words) }, onChange, t("tasks.subtaskOrder")) }
val SubtaskOrder.words get() = when (this) { SubtaskOrder.library -> "tasks.subtaskOrderLibrary"; SubtaskOrder.furthest -> "tasks.subtaskOrderFurthest"; SubtaskOrder.alphabetical -> "tasks.subtaskOrderAlphabetical"; SubtaskOrder.custom -> "tasks.subtaskOrderCustom" }
@Composable
fun MoveButtons(name: String, index: Int, count: Int, look: Look = Look.ghost, onMove: (Int) -> Unit) = Row {
    IconBtn(Icons.ArrowUp, "${t("segments.moveUp")}: $name", look = look, enabled = index > 0) { onMove(index - 1) }
    IconBtn(Icons.ArrowDown, "${t("segments.moveDown")}: $name", look = look, enabled = index < count - 1) { onMove(index + 1) }
}
private fun titled(title: String, composer: String?) = if (composer.isNullOrEmpty()) title else "$title — $composer"

/** What the plan holds on each chosen section: tempo, aspects, techniques, methods and repetitions. */
@Composable
fun PlanEditor(plan: List<SegmentEntry>, sections: List<Segment>, subject: Subject?, order: SubtaskOrder?, onOrder: ((SubtaskOrder) -> Unit)?, onChange: (List<SegmentEntry>) -> Unit, onReorder: (List<SegmentEntry>) -> Unit = onChange) = Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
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
                if (order == SubtaskOrder.custom && plan.size > 1 && onOrder != null) MoveButtons(name(e), i, plan.size) { onReorder(plan.moved(i, it)) }
            }
            Labeled(t("tasks.blockMinutes"), style = T.xs.medium) { NumberInput(e.minutes, { patch(e.copy(minutes = it?.coerceIn(1, 180))) }, t("tasks.blockMinutes"), Modifier.width(112.dp), max = 3, style = T.control.num) }
            TempoField(e.bpm, e.noteVal, t("tasks.targetTempo")) { bpm, note -> patch(e.copy(bpm = bpm, noteVal = note)) }
            MultiPicker(layerOptions(subject), e.layers, { patch(e.copy(layers = it)) }, t("tasks.layersToPractice"), t("tasks.defineLayersHint"))
            MultiPicker(techniques, e.techniques, { patch(e.copy(techniques = it)) }, t("tasks.techniquesToFocus"), t("tasks.addTechniquesHint"))
            MethodsPicker(methods, e.methods) { patch(e.copy(methods = it)) }
            RepetitionsEditor(e.repetitions.orEmpty(), methods, e.noteVal) { patch(e.copy(repetitions = it, methods = withRepetitionMethods(e.methods, it, methods))) }
        }
    } }
}

@Composable
private fun LinkFields(form: TaskForm) = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    val collections = form.collections; val sections = form.itemSections
    Labeled(t("link.linkTo"), style = T.xs.medium, gap = 8.dp) {
        Choices(t("link.linkTo"), form.linkType, listOf(Choice(TaskLinkType.free, t("link.freeTask")), Choice(TaskLinkType.item, t("link.item")), Choice(TaskLinkType.collection, t("link.collection"))), form::pickLink, 3)
    }
    if (form.linkType == TaskLinkType.item) ItemPicker(form, form.picker)
    if (form.linkType == TaskLinkType.item && sections.isNotEmpty()) MultiPicker(sections.map { it.id to it.label }, form.sectionIds, form::pickSections, t("link.segmentsOptional"), placeholder = t("link.wholeItem"))
    if (form.linkType == TaskLinkType.collection) Labeled(t("link.collection"), style = T.xs.medium, gap = 8.dp) {
        Select(form.collectionId, collections.map { it.id to titled(it.name, it.composer) }, form::pickCollection, t("link.collection"), placeholder = t("link.pickCollection"))
        if (collections.isEmpty()) Txt(t("link.noCollections"), T.sm.muted)
    }
}
@Composable
private fun ItemPicker(form: TaskForm, picker: ItemPicker) = Column {
    val filter = picker.filter; val collections = form.collections
    FilterPanel(picker.search, { picker.search = it }, t("library.searchTitleComposer"), listOfNotNull(
        filter.kind?.let { ActiveFilter(t("library.kind.$it")) { picker.filter = filter.copy(kind = null) } }, if (filter.repertoireOnly) ActiveFilter(t("repertoire.title")) { picker.filter = filter.copy(repertoireOnly = false) } else null,
        filter.collectionId?.let { id -> ActiveFilter(collections.find { it.id == id }?.name ?: "$id") { picker.filter = filter.copy(collectionId = null) } },
    ), picker::clearFilters, picker.found.size, sorting = {
        FilterSelect(t("link.sortBy"), picker.sort, listOf(LibrarySort.title to t("common.title"), LibrarySort.composer to t("link.sortByComposerAuthor"))) { picker.sort = it }
    }) {
        // One list: any kind, the repertoire, or one kind.
        FilterSelect(t("link.filterByKind"), if (filter.repertoireOnly) "repertoire" else filter.kind?.name ?: "all", listOf("all" to t("common.all"), "repertoire" to t("repertoire.title")) + LibraryKind.entries.map { it.name to t("library.kind.$it") }) { picked ->
            picker.filter = filter.copy(repertoireOnly = picked == "repertoire", kind = LibraryKind.entries.find { it.name == picked })
        }
        if (collections.isNotEmpty()) FilterSelect(t("link.filterByCollection"), filter.collectionId, listOf(null to t("link.allCollections")) + collections.map { it.id to it.name }) { picker.filter = filter.copy(collectionId = it) }
    }
    Labeled(t("link.item"), style = T.xs.medium, gap = 8.dp) {
        Select(form.itemId, picker.shown.map { it.id to titled(it.title, it.composer) }, form::pickItem, t("link.item"), placeholder = t(if (form.subjectId == null) "link.pickSubjectFirst" else "link.pickItem"), enabled = form.subjectId != null)
        if (form.subjectId != null && picker.found.isEmpty()) Txt(t("link.noItems"), T.sm.muted)
    }
}

// ---------- The two pages ----------

/** Where a save attempt puts the reader: on the first thing missing. */
private class Problem { val subject = FocusRequester(); val title = FocusRequester(); val list = FocusRequester(); var attempts by mutableIntStateOf(0); val shown get() = attempts > 0 }
@Composable
private fun rememberProblem(form: TaskForm): Problem = remember { Problem() }.also { p -> LaunchedEffect(p.attempts) { if (p.shown) (if (form.subjectId == null) p.subject else if (form.title.isBlank()) p.title else p.list).requestFocus() } }

@Composable
private fun SubjectField(form: TaskForm, problem: Problem) = Labeled(t("common.subject"), Modifier.fillMaxWidth(), T.xs.medium) {
    SubjectSelect(form.subjects, form.subjectId, form::pickSubject, t("common.subject"), Modifier.focusTarget(problem.subject), placeholder = t("tasks.pickSubject"), invalid = problem.shown && form.subjectId == null)
}
@Composable
private fun TitleField(form: TaskForm, problem: Problem, onSubmit: () -> Unit) = Labeled(t("common.title"), Modifier.fillMaxWidth(), T.xs.medium) {
    Input(form.title, form::name, t("common.title"), placeholder = t("tasks.taskTitle"), max = 140, invalid = t("errors.titleRequired").takeIf { problem.shown && form.title.isBlank() }, focus = problem.title, onSubmit = onSubmit)
}
@Composable
private fun DetailFields(form: TaskForm, first: Modifier = Modifier.part()) = Column {
    Labeled(t("importance.label"), first.fillMaxWidth(), T.xs.medium) { ImportanceSelect(form.importance) { form.importance = it } }
    Labeled(t("tasks.executionNotes"), Modifier.part().fillMaxWidth(), T.xs.medium) { Input(form.notes, { form.notes = it }, t("tasks.executionNotes"), placeholder = t("tasks.executionNotesPlaceholder"), multiline = true, max = 2000) }
}
@Composable
private fun Errors(errors: List<String>, problem: Problem) { if (problem.shown && errors.isNotEmpty()) FormErrors(errors, Modifier.padding(top = 24.dp).focusTarget(problem.list)) }
private fun ruleSummary(tempo: TempoProgressionRule?, skip: SkipSettings) = listOfNotNull(t("tempo.title").takeIf { tempo?.enabled == true }, t("skip.title").takeIf { skip.isSet }).joinToString(" · ").ifEmpty { t("schedule.defaults") }

@Composable
fun NewTaskScreen(date: String, prefill: TaskPrefill) {
    val nav = LocalNav.current; val models = LocalPlanning.current; val form = remember { models.newTask(date, prefill) }; val task = form.task; val rec = form.repeats; val problem = rememberProblem(task)
    val submit: () -> Unit = { if (!form.valid) problem.attempts += 1 else if (form.save()) nav.back() }
    Page(bar = { Btn(t("common.cancel"), look = Look.ghost) { nav.back() }; Btn(t("tasks.addTask"), onClick = submit) }) {
        PageHeader(t("tasks.newTask"))
        FormCard {
            Box(Modifier.fillMaxWidth(if (wide) 0.5f else 1f)) { SubjectField(task, problem) }
            Box(Modifier.part()) { LinkFields(task) }
            Cells(listOf(0, 1), if (wide) 2 else 1, Modifier.part(), 16.dp) {
                if (it == 0) TitleField(task, problem, submit)
                else t(if (rec.enabled) "teacher.startDate" else "common.date").let { label -> Labeled(label, Modifier.fillMaxWidth(), T.xs.medium) { DateField(rec.startDate, { form.repeats = rec.copy(startDate = it) }, label) } }
            }
            if (task.plan.isNotEmpty()) Box(Modifier.part()) { PlanEditor(task.plan, task.sections, task.subject, form.order.takeIf { rec.enabled }, { form.order = it }, { task.plan = it }) }
            DetailFields(task)
            Column(Modifier.padding(top = 24.dp).ruleBottom()) {
                RecurrenceSection(rec, form.nextLesson) { form.repeats = it }
                if (rec.enabled) EditSection(t("schedule.advanced"), ruleSummary(form.tempo, form.skip)) { TempoRuleFields(form.tempo, { form.tempoValid = it }) { form.tempo = it }; SkipFields(form.skip) { form.skip = it } }
            }
            Errors(form.errors, problem)
        }
    }
}

@Composable
fun EditTaskScreen(id: Int) {
    val models = LocalPlanning.current; val form = remember(id) { models.editTask(id) }
    if (form?.exists != true) Page { val nav = LocalNav.current; EmptyState(t("tasks.notFound"), action = t("nav.plan"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Plan()) }) } else EditTask(form)
}
@Composable
private fun EditTask(form: EditTaskForm) {
    val nav = LocalNav.current; val task = form.task; val current = form.current; val problem = rememberProblem(task)
    val submit: () -> Unit = { if (!form.valid) problem.attempts += 1 else if (form.save()) nav.back(Screen.Plan()) }
    val hints = @Composable { PieceHints(current.id, Modifier.padding(top = 24.dp), task::adoptMethods, task::adopt) }
    val plan = @Composable { PlanEditor(task.plan, task.sections, task.subject, form.order ?: current.scheduledOrder, if (form.inSeries) { { form.order = it } } else null, form::changePlan, form::reorderPlan) }
    Page(bar = { Btn(t("common.cancel"), look = Look.ghost) { nav.back(Screen.Plan()) }; Btn(t("common.save"), onClick = submit) }) {
        PageHeader(t("tasks.editTask"))
        FormCard {
            Cells(listOf(0, 1), if (wide) 2 else 1, Modifier.padding(bottom = 16.dp), 16.dp) {
                if (it == 0) Labeled(t("common.date"), Modifier.fillMaxWidth(), T.xs.medium) { DateField(form.date, { form.date = it }, t("common.date")) } else SubjectField(task, problem)
            }
            TitleField(task, problem, submit)
            if (form.inSeries) Column(Modifier.padding(top = 24.dp).ruleBottom()) {
                val (target, missing) = when (task.linkType) {
                    TaskLinkType.item -> task.item?.title to "errors.pickItem".takeIf { task.itemId == null }
                    TaskLinkType.collection -> task.collection?.name to "errors.pickCollection".takeIf { task.collectionId == null }
                    TaskLinkType.free -> t("link.freeTask") to null
                }
                EditSection(t("link.linkTo"), target ?: "—", missing?.let { t(it) }) { LinkFields(task) }
                hints()
                if (task.plan.isNotEmpty()) EditSection(t("practice.segmentsLabel"), task.plan.joinToString { entryLabel(it, task.sections) ?: task.item?.title ?: "—" }) { plan() }
                EditSection(t("importance.label"), listOfNotNull(t("importance.${task.importance}"), task.notes.trim().orNull()).joinToString(" · ")) { DetailFields(task, Modifier) }
                if (form.repeatable) ScopeSection(form.scope, current.date) { form.scope = it }
                if (form.root != null) EditSection(t("schedule.advanced"), ruleSummary(form.tempoRule, form.skip), description = t("tempo.seriesRule")) {
                    TempoRuleFields(form.tempoRule, { form.tempoValid = it }, form::setTempoRule); SkipFields(form.skip, onChange = form::setSkip)
                }
            } else {
                Box(Modifier.part()) { LinkFields(task) }
                hints()
                if (task.plan.isNotEmpty()) Box(Modifier.part()) { plan() }
                DetailFields(task)
            }
            Errors(form.errors, problem)
        }
    }
}
