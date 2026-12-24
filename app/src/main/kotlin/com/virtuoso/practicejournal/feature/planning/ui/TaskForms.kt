package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.mergeEntries
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.splitEntry
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.domain.withHintedMethods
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
import com.virtuoso.practicejournal.core.ui.TaskPrefill
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.rememberSave
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.createTask
import com.virtuoso.practicejournal.data.linkTask
import com.virtuoso.practicejournal.data.sectionsOf
import com.virtuoso.practicejournal.data.updateTask
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.lessons.domain.nextLessonDate
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.domain.filterLibrary
import com.virtuoso.practicejournal.feature.library.domain.sortLibrary
import com.virtuoso.practicejournal.feature.library.ui.TempoField
import com.virtuoso.practicejournal.feature.library.ui.layerOptions
import com.virtuoso.practicejournal.feature.library.ui.moved
import com.virtuoso.practicejournal.feature.planning.domain.ApplyMode
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.RecurrenceState
import com.virtuoso.practicejournal.feature.planning.domain.SeriesEdit
import com.virtuoso.practicejournal.feature.planning.domain.TaskEdit
import com.virtuoso.practicejournal.feature.planning.domain.TempoEdit
import com.virtuoso.practicejournal.feature.planning.domain.linkedTitle
import com.virtuoso.practicejournal.feature.planning.domain.taskErrors
import com.virtuoso.practicejournal.feature.planning.domain.taskPatch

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
    val techniques = live(subject?.id) { subject?.let { techniques.active("{subjectId} = ?", it.id) }.orEmpty() }.map { it.id to it.name }
    val methods = subject?.practiceModifiers.orEmpty(); val ordered = orderSubtasks(plan, order, sections, i18n.lang.locale)
    fun name(e: SegmentEntry) = entryLabel(e, sections) ?: "—"
    if (order != null && onOrder != null) OrderSelect(order, onOrder)
    if (plan.size > 1) Btn(t("tasks.copyFirstToAll"), Icons.Copy, look = Look.outline, size = Size.sm) { onChange(plan.map { ordered[0].copy(segmentId = it.segmentId, with = it.with, repetitions = it.repetitions) }) }
    if (ordered.count { it.segmentId != null } > 1) Txt(t("tasks.joinHint"), T.xs.muted)
    ordered.forEachIndexed { i, e -> key(e.key) {
        val patch = { next: SegmentEntry -> onChange(plan.map { if (it.key == e.key) next else it }) }; val previous = ordered.getOrNull(i - 1)
        Column(Modifier.ruleTop().padding(top = 16.dp), Arrangement.spacedBy(16.dp)) {
            if (e.segmentId != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Heading(name(e), T.lg.serif.semibold, Modifier.weight(1f))
                if (!e.with.isNullOrEmpty()) IconBtn(Icons.Unlink, t("tasks.splitGroupLabel", "label" to name(e)), tint = C.mutedForeground) { onChange(plan.flatMap { if (it.key == e.key) splitEntry(e) else listOf(it) }) }
                if (previous?.segmentId != null) IconBtn(Icons.Link, t("tasks.joinNextLabel", "a" to name(previous), "b" to name(e)), tint = C.mutedForeground) { onChange(plan.mapNotNull { if (it.key == previous.key) mergeEntries(previous, e) else if (it.key == e.key) null else it }) }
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

/** What both task forms hold. The plan has one entry per chosen section and follows every change of what the task is linked to. */
@Stable
class TaskForm(task: Task?, from: TaskPrefill = TaskPrefill()) {
    var subjectId by mutableStateOf(task?.subjectId ?: db.library[from.item]?.subjectId ?: from.subject); private set
    var linkType by mutableStateOf(if (task != null) task.linkType ?: if (task.collectionId != null) TaskLinkType.collection else if (task.itemId != null) TaskLinkType.item else TaskLinkType.free else if (from.collection != null) TaskLinkType.collection else TaskLinkType.item); private set
    var itemId by mutableStateOf(if (task != null) task.itemId else from.item); private set
    var collectionId by mutableStateOf(if (task != null) task.collectionId else from.collection); private set
    var sectionIds by mutableStateOf(task?.plan?.sectionIds() ?: from.sections); private set
    var plan by mutableStateOf(task?.plan.orEmpty())
    var title by mutableStateOf(task?.title ?: from.title.orEmpty())
    var importance by mutableStateOf(task?.importance ?: TaskImportance.medium)
    var notes by mutableStateOf(task?.executionNotes.orEmpty())
    /** Once a title is typed, picking material or sections no longer rewrites it. */
    private var named = task != null
    init { link(true) }

    private fun link(same: Boolean) {
        val subject = db.subjects[subjectId]; val item = db.library[itemId]; val chosen = db.segments[sectionIds].associateBy { it.id }
        if (!named) (if (linkType == TaskLinkType.item) item?.let { linkedTitle(it, chosen.values.toList(), i18n) } else db.collections[collectionId]?.name)?.let { title = it }
        val base = if (same) plan else emptyList()
        if (subject == null || linkType == TaskLinkType.item && item == null || chosen.size < sectionIds.toSet().size) { plan = base; return }
        // A combined routine task is linked to nothing although it has sections, of several materials.
        if (linkType == TaskLinkType.free && sectionIds.isNotEmpty()) return
        val ordered = (base.mapNotNull { it.segmentId } + sectionIds).distinct().filter { it in sectionIds }.map { chosen.getValue(it) }
        plan = syncPlan(base, ordered, item.takeIf { linkType == TaskLinkType.item }).map { if (subject.type.aspects.isNotEmpty() && it.layers.isEmpty() && base.entryFor(it) == null) it.copy(layers = layersOf(subject)) else it }
    }
    fun name(typed: String) { named = true; title = typed }
    fun pickSubject(id: Int?) { subjectId = id; itemId = null; collectionId = null; sectionIds = emptyList(); link(false) }
    fun pickLink(type: TaskLinkType) {
        if (type == linkType) return
        linkType = type; if (type != TaskLinkType.item) { itemId = null; sectionIds = emptyList() }; if (type != TaskLinkType.collection) collectionId = null
        link(false)
    }
    fun pickItem(id: Int?) { itemId = id; sectionIds = emptyList(); link(false) }
    fun pickSections(ids: List<Int>) { sectionIds = ids; link(true) }
    fun pickCollection(id: Int?) { collectionId = id; link(true) }
    /** The plan as an accepted offer left it. */
    fun adopt(next: List<SegmentEntry>) { sectionIds = next.sectionIds(); plan = next }
    fun errors(date: String) = taskErrors(subjectId, linkType, itemId, collectionId, title, date, plan, i18n)
}

@Composable
private fun LinkFields(form: TaskForm) = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    val collections = live { collections.active() }; val sections = live(form.itemId) { form.itemId?.let { sectionsOf(it) }.orEmpty() }
    Labeled(t("link.linkTo"), style = T.xs.medium, gap = 8.dp) {
        Choices(t("link.linkTo"), form.linkType, listOf(Choice(TaskLinkType.free, t("link.freeTask")), Choice(TaskLinkType.item, t("link.item")), Choice(TaskLinkType.collection, t("link.collection"))), form::pickLink, 3)
    }
    if (form.linkType == TaskLinkType.item) key(form.subjectId) { ItemPicker(form, collections) }
    if (form.linkType == TaskLinkType.item && sections.isNotEmpty()) MultiPicker(sections.map { it.id to it.label }, form.sectionIds, form::pickSections, t("link.segmentsOptional"), placeholder = t("link.wholeItem"))
    if (form.linkType == TaskLinkType.collection) Labeled(t("link.collection"), style = T.xs.medium, gap = 8.dp) {
        Select(form.collectionId, collections.map { it.id to titled(it.name, it.composer) }, form::pickCollection, t("link.collection"), placeholder = t("link.pickCollection"))
        if (collections.isEmpty()) Txt(t("link.noCollections"), T.sm.muted)
    }
}
@Composable
private fun ItemPicker(form: TaskForm, collections: List<Collection>) = Column {
    var kind by remember { mutableStateOf<LibraryKind?>(null) }; var repertoire by remember { mutableStateOf(false) }; var within by remember { mutableStateOf<Int?>(null) }
    var search by remember { mutableStateOf("") }; var by by remember { mutableStateOf(LibrarySort.title) }
    val library = live(form.subjectId) { form.subjectId?.let { library.active("{subjectId} = ?", it) }.orEmpty() }; val links = live { collectionItems.rows() }
    val found = sortLibrary(filterLibrary(library, LibraryFilter(kind = kind, collectionId = within, repertoireOnly = repertoire), links).filter { matchesSearch(search, it.title, it.composer, it.catalog) }, by, i18n.lang.locale)
    FilterPanel(search, { search = it }, t("library.searchTitleComposer"), listOfNotNull(
        kind?.let { ActiveFilter(t("library.kind.$it")) { kind = null } }, if (repertoire) ActiveFilter(t("repertoire.title")) { repertoire = false } else null,
        within?.let { id -> ActiveFilter(collections.find { it.id == id }?.name ?: "$id") { within = null } },
    ), { search = ""; kind = null; repertoire = false; within = null }, found.size, sorting = {
        FilterSelect(t("link.sortBy"), by, listOf(LibrarySort.title to t("common.title"), LibrarySort.composer to t("link.sortByComposerAuthor"))) { by = it }
    }) {
        // One list: any kind, the repertoire, or one kind.
        FilterSelect(t("link.filterByKind"), if (repertoire) "repertoire" else kind?.name ?: "all", listOf("all" to t("common.all"), "repertoire" to t("repertoire.title")) + LibraryKind.entries.map { it.name to t("library.kind.$it") }) { picked ->
            repertoire = picked == "repertoire"; kind = LibraryKind.entries.find { it.name == picked }
        }
        if (collections.isNotEmpty()) FilterSelect(t("link.filterByCollection"), within, listOf(null to t("link.allCollections")) + collections.map { it.id to it.name }) { within = it }
    }
    Labeled(t("link.item"), style = T.xs.medium, gap = 8.dp) {
        // The picked material stays named even when the filters leave it out.
        val shown = found + library.filter { it.id == form.itemId && it !in found }
        Select(form.itemId, shown.map { it.id to titled(it.title, it.composer) }, form::pickItem, t("link.item"), placeholder = t(if (form.subjectId == null) "link.pickSubjectFirst" else "link.pickItem"), enabled = form.subjectId != null)
        if (form.subjectId != null && found.isEmpty()) Txt(t("link.noItems"), T.sm.muted)
    }
}

// ---------- The two pages ----------

/** Where a save attempt puts the reader: on the first thing missing. */
private class Problem { val subject = FocusRequester(); val title = FocusRequester(); val list = FocusRequester(); var attempts by mutableIntStateOf(0); val shown get() = attempts > 0 }
@Composable
private fun rememberProblem(form: TaskForm): Problem = remember { Problem() }.also { p -> LaunchedEffect(p.attempts) { if (p.shown) (if (form.subjectId == null) p.subject else if (form.title.isBlank()) p.title else p.list).requestFocus() } }

@Composable
private fun SubjectField(form: TaskForm, problem: Problem) = Labeled(t("common.subject"), Modifier.fillMaxWidth(), T.xs.medium) {
    SubjectSelect(live { subjects.active() }, form.subjectId, form::pickSubject, t("common.subject"), Modifier.focusTarget(problem.subject), placeholder = t("tasks.pickSubject"), invalid = problem.shown && form.subjectId == null)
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
    val nav = LocalNav.current; val form = remember { TaskForm(null, prefill) }; val problem = rememberProblem(form); val save = rememberSave()
    var rec by remember { mutableStateOf(RecurrenceState(days = listOf(weekday(date)), startDate = date)) }; var order by remember { mutableStateOf(SubtaskOrder.library) }
    var tempo by remember { mutableStateOf<TempoProgressionRule?>(null) }; var tempoValid by remember { mutableStateOf(true) }; var skip by remember { mutableStateOf(SkipChoice()) }
    val nextLesson = live(form.subjectId, rec.startDate) { form.subjectId?.let { id -> nextLessonDate(recurrences.active(), id, rec.startDate.orNull(), lessons.rows()) } }
    val errors = form.errors(rec.startDate) + rec.errors(nextLesson, i18n)
    val submit: () -> Unit = {
        if (errors.isNotEmpty() || rec.enabled && !tempoValid) problem.attempts += 1 else {
            val repeats = rec.build(nextLesson)
            val task = Task(
                date = rec.startDate, subjectId = form.subjectId!!, linkType = form.linkType, itemId = form.itemId, collectionId = form.collectionId, title = form.title.trim(), plan = form.plan, importance = form.importance, executionNotes = form.notes.trim().orNull(),
            ).let { if (repeats == null) it else it.copy(recurrence = repeats, subtaskOrder = order, tempoRule = tempo, skipLevels = skip.skipLevels, skipWindow = skip.skipWindow, skipRunDays = skip.skipRunDays) }
            if (save { db.transaction { val id = db.createTask(task); prefill.assignment?.let { db.linkTask(it, id) } } }) { toast(t(if (repeats != null) "toast.recurringTaskCreated" else "toast.taskAdded")); nav.back() }
        }
    }
    Page(bar = { Btn(t("common.cancel"), look = Look.ghost) { nav.back() }; Btn(t("tasks.addTask"), onClick = submit) }) {
        PageHeader(t("tasks.newTask"))
        FormCard {
            Box(Modifier.fillMaxWidth(if (wide) 0.5f else 1f)) { SubjectField(form, problem) }
            Box(Modifier.part()) { LinkFields(form) }
            Cells(listOf(0, 1), if (wide) 2 else 1, Modifier.part(), 16.dp) {
                if (it == 0) TitleField(form, problem, submit)
                else t(if (rec.enabled) "teacher.startDate" else "common.date").let { label -> Labeled(label, Modifier.fillMaxWidth(), T.xs.medium) { DateField(rec.startDate, { rec = rec.copy(startDate = it) }, label) } }
            }
            val sections = live(form.sectionIds) { segments[form.sectionIds] }; val subject = live(form.subjectId) { subjects[form.subjectId] }
            if (form.plan.isNotEmpty()) Box(Modifier.part()) { PlanEditor(form.plan, sections, subject, order.takeIf { rec.enabled }, { order = it }, { form.plan = it }) }
            DetailFields(form)
            Column(Modifier.padding(top = 24.dp).ruleBottom()) {
                RecurrenceSection(rec, nextLesson) { rec = it }
                if (rec.enabled) EditSection(t("schedule.advanced"), ruleSummary(tempo, skip)) { TempoRuleFields(tempo, { tempoValid = it }) { tempo = it }; SkipFields(skip) { skip = it } }
            }
            Errors(errors, problem)
        }
    }
}

@Composable
fun EditTaskScreen(id: Int) {
    val task = live(id) { tasks[id] }
    if (task == null) Page { val nav = LocalNav.current; EmptyState(t("tasks.notFound"), action = t("nav.plan"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Plan()) }) } else EditTask(task)
}
@Composable
private fun EditTask(task: Task) {
    val nav = LocalNav.current; val form = remember { TaskForm(task) }; val problem = rememberProblem(form); val save = rememberSave()
    var date by remember { mutableStateOf(task.date) }; var planChanged by remember { mutableStateOf(false) }; var reordered by remember { mutableStateOf(false) }; var order by remember { mutableStateOf<SubtaskOrder?>(null) }
    var tempo by remember { mutableStateOf<TempoEdit?>(null) }; var tempoValid by remember { mutableStateOf(true) }; var skip by remember { mutableStateOf<SkipChoice?>(null) }
    // The activity edited is the "current day": the others reached follow the chosen scope.
    var scope by remember { mutableStateOf(ApplyScope()) }
    val root = task.seriesRootId?.let { id -> live(id) { tasks[id] } }; val series = task.seriesRootId != null
    fun Task.sameTarget() = subjectId == form.subjectId && itemId == form.itemId && collectionId == form.collectionId
    // A change of target stays on this activity: the series keeps its own.
    val repeatable = root?.sameTarget() == true && task.sameTarget(); val propagate = repeatable && scope.mode != ApplyMode.only; val range = scope.range(task.date)
    // The occurrence edited is part of the shared change unless a custom range leaves it out.
    val shared = propagate && (scope.mode != ApplyMode.custom || task.date in range)
    val errors = form.errors(date) + listOfNotNull(scope.problem?.takeIf { repeatable }?.let { t("scope.$it") })
    val submit: () -> Unit = {
        if (errors.isNotEmpty() || !tempoValid) problem.attempts += 1 else {
            val traits = SeriesEdit(tempo, skip, if (series) order ?: SubtaskOrder.custom.takeIf { reordered } else null)
            val patch = taskPatch(task, TaskEdit(form.subjectId!!, form.linkType, form.itemId, form.collectionId, form.title, date, form.plan, form.importance, form.notes, form.sectionIds, planChanged), traits, shared)
            if (save { db.updateTask(task.id, traits, if (reordered) form.plan.sectionIds() else null, propagate && patch.sectionsTouched, range.takeIf { propagate }) { patch.task } }) { toast(t("toast.taskUpdated")); nav.back(Screen.Plan()) }
        }
    }
    val item = live(form.itemId) { library[form.itemId] }; val sections = live(form.sectionIds) { segments[form.sectionIds] }; val subject = live(form.subjectId) { subjects[form.subjectId] }
    val hints = @Composable { PieceHints(task.id, Modifier.padding(top = 24.dp), { form.plan = withHintedMethods(form.plan, it) }) { form.adopt(it) } }
    val plan = @Composable {
        PlanEditor(form.plan, sections, subject, order ?: task.scheduledOrder, if (series) { { order = it } } else null, { planChanged = true; form.plan = it }) { reordered = true; form.plan = it }
    }
    Page(bar = { Btn(t("common.cancel"), look = Look.ghost) { nav.back(Screen.Plan()) }; Btn(t("common.save"), onClick = submit) }) {
        PageHeader(t("tasks.editTask"))
        FormCard {
            Cells(listOf(0, 1), if (wide) 2 else 1, Modifier.padding(bottom = 16.dp), 16.dp) {
                if (it == 0) Labeled(t("common.date"), Modifier.fillMaxWidth(), T.xs.medium) { DateField(date, { date = it }, t("common.date")) } else SubjectField(form, problem)
            }
            TitleField(form, problem, submit)
            if (series) Column(Modifier.padding(top = 24.dp).ruleBottom()) {
                val (target, missing) = when (form.linkType) {
                    TaskLinkType.item -> item?.title to "errors.pickItem".takeIf { form.itemId == null }
                    TaskLinkType.collection -> live(form.collectionId) { collections[form.collectionId]?.name } to "errors.pickCollection".takeIf { form.collectionId == null }
                    TaskLinkType.free -> t("link.freeTask") to null
                }
                EditSection(t("link.linkTo"), target ?: "—", missing?.let { t(it) }) { LinkFields(form) }
                hints()
                if (form.plan.isNotEmpty()) EditSection(t("practice.segmentsLabel"), form.plan.joinToString { entryLabel(it, sections) ?: item?.title ?: "—" }) { plan() }
                EditSection(t("importance.label"), listOfNotNull(t("importance.${form.importance}"), form.notes.trim().orNull()).joinToString(" · ")) { DetailFields(form, Modifier) }
                if (repeatable) ScopeSection(scope, task.date) { scope = it }
                if (root != null) {
                    val rule = tempo.let { if (it != null) it.rule else root.tempoRule }
                    EditSection(t("schedule.advanced"), ruleSummary(rule, skip ?: root), description = t("tempo.seriesRule")) { TempoRuleFields(rule, { tempoValid = it }) { tempo = TempoEdit(it) }; SkipFields(skip ?: root) { skip = it } }
                }
            } else {
                Box(Modifier.part()) { LinkFields(form) }
                hints()
                if (form.plan.isNotEmpty()) Box(Modifier.part()) { plan() }
                DetailFields(form)
            }
            Errors(errors, problem)
        }
    }
}
