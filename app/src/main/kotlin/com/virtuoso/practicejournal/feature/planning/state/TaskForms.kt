package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.syncPlan
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.domain.withHintedMethods
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.domain.filterLibrary
import com.virtuoso.practicejournal.feature.library.domain.sortLibrary
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.ApplyMode
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.RecurrenceState
import com.virtuoso.practicejournal.feature.planning.domain.SeriesEdit
import com.virtuoso.practicejournal.feature.planning.domain.TaskEdit
import com.virtuoso.practicejournal.feature.planning.domain.TempoEdit
import com.virtuoso.practicejournal.feature.planning.domain.changedTo
import com.virtuoso.practicejournal.feature.planning.domain.linkedTitle
import com.virtuoso.practicejournal.feature.planning.domain.taskErrors
import com.virtuoso.practicejournal.feature.planning.domain.taskPatch
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** What both task forms hold. The plan has one entry per chosen section and follows every change of what the task is linked to. */
@Stable
class TaskForm(task: Task?, from: TaskPrefill, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val t: Texts) {
    var subjectId by mutableStateOf(task?.subjectId ?: library[from.item]?.subjectId ?: from.subject); private set
    var linkType by mutableStateOf(if (task != null) task.linkType ?: if (task.collectionId != null) TaskLinkType.collection else if (task.itemId != null) TaskLinkType.item else TaskLinkType.free else if (from.collection != null) TaskLinkType.collection else TaskLinkType.item); private set
    var itemId by mutableStateOf(if (task != null) task.itemId else from.item); private set
    var collectionId by mutableStateOf(if (task != null) task.collectionId else from.collection); private set
    var sectionIds by mutableStateOf(task?.plan?.sectionIds() ?: from.sections); private set
    var plan by mutableStateOf(task?.plan.orEmpty())
    var title by mutableStateOf(task?.title ?: from.title.orEmpty()); private set
    var importance by mutableStateOf(task?.importance ?: TaskImportance.medium)
    var notes by mutableStateOf(task?.executionNotes.orEmpty())
    /** Once a title is typed, picking material or sections no longer rewrites it. */
    private var named = task != null
    init { link(true) }
    val changed by changes { listOf(subjectId, linkType, itemId, collectionId, sectionIds, plan, title, importance, notes) }

    val subjects by live { subjectRepository.active() }
    val subject by live { subjectRepository[subjectId] }
    val item by live { library[itemId] }
    val collection by live { library.collection(collectionId) }
    val collections by live { library.collections() }
    /** Those of the material, to choose from. */
    val itemSections by live { library.sectionsOf(itemId) }
    val sections by live { library.sections(sectionIds) }

    private fun link(same: Boolean) {
        val subject = subjectRepository[subjectId]; val item = library[itemId]; val chosen = library.sections(sectionIds).associateBy { it.id }
        if (!named) (if (linkType == TaskLinkType.item) item?.let { linkedTitle(it, chosen.values.toList(), t.current) } else library.collection(collectionId)?.name)?.let { title = it }
        val base = if (same) plan else emptyList()
        if (subject == null || linkType == TaskLinkType.item && item == null || chosen.size < sectionIds.toSet().size) { plan = base; return }
        // A combined routine task is linked to nothing although it has sections, of several materials.
        if (linkType == TaskLinkType.free && sectionIds.isNotEmpty()) return
        val ordered = (base.mapNotNull { it.segmentId } + sectionIds).distinct().filter { it in sectionIds }.map { chosen.getValue(it) }
        plan = syncPlan(base, ordered, item.takeIf { linkType == TaskLinkType.item }).map { if (subject.type.aspects.isNotEmpty() && it.layers.isEmpty() && base.entryFor(it) == null) it.copy(layers = layersOf(subject)) else it }
    }
    fun name(typed: String) { named = true; title = typed }
    fun pickSubject(id: Int?) { subjectId = id; itemId = null; collectionId = null; sectionIds = emptyList(); link(false); picker = ItemPicker(this, library, t) }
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
    fun adoptMethods(hints: List<MethodHint>) { plan = withHintedMethods(plan, hints) }
    fun errors(date: String) = taskErrors(subjectId, linkType, itemId, collectionId, title, date, plan, t.current)

    /** Finds the material to link; it starts afresh with another subject. */
    var picker by mutableStateOf(ItemPicker(this, library, t)); private set
}

/** The materials of the form's subject, searched, filtered and in order. */
@Stable
class ItemPicker(private val form: TaskForm, private val library: LibraryRepository, private val t: Texts) {
    var filter by mutableStateOf(LibraryFilter())
    var search by mutableStateOf("")
    var sort by mutableStateOf(LibrarySort.title)
    private val all by live { form.subjectId?.let(library::ofSubject).orEmpty() }
    val found by live { sortLibrary(filterLibrary(all, filter, library.links()).filter { matchesSearch(search, it.title, it.composer, it.catalog) }, sort, t.lang.locale) }
    /** The picked material stays named even when the filters leave it out. */
    val shown by live { found + all.filter { it.id == form.itemId && it !in found } }
    fun clearFilters() { filter = LibraryFilter(); search = "" }
}

/** A task being written, once or repeated. */
@Stable
class NewTaskForm(date: String, val task: TaskForm, private val assignment: Int?, private val lessons: LessonRepository, private val calendar: Calendar, feedback: Feedback, private val t: Texts) {
    var repeats by mutableStateOf(RecurrenceState(days = listOf(weekday(date)), startDate = date))
    var order by mutableStateOf(SubtaskOrder.library)
    var tempo by mutableStateOf<TempoProgressionRule?>(null)
    var tempoValid by mutableStateOf(true)
    var skip by mutableStateOf(SkipChoice())
    /** The next lesson of the subject, where a repetition may end. */
    val nextLesson by live { task.subjectId?.let { lessons.nextLesson(it, repeats.startDate.orNull()) } }
    val errors by live { task.errors(repeats.startDate) + repeats.errors(nextLesson, t.current) }
    val valid by live { errors.isEmpty() && (!repeats.enabled || tempoValid) }

    private val own by changes { listOf(repeats, order, tempo, skip) }
    val changed get() = own || task.changed
    private val once = SaveOnce(feedback)
    fun save(): Boolean {
        val recurrence = repeats.build(nextLesson)
        val made = Task(
            date = repeats.startDate, subjectId = task.subjectId!!, linkType = task.linkType, itemId = task.itemId, collectionId = task.collectionId, title = task.title.trim(), plan = task.plan, importance = task.importance, executionNotes = task.notes.trim().orNull(),
        ).let { if (recurrence == null) it else it.copy(recurrence = recurrence, subtaskOrder = order, tempoRule = tempo, skipLevels = skip.skipLevels, skipWindow = skip.skipWindow, skipRunDays = skip.skipRunDays) }
        return once(t(if (recurrence != null) "toast.recurringTaskCreated" else "toast.taskAdded")) { lessons.createTask(made, assignment) }
    }
}

/** A task being changed, and how much of its series changes with it. */
@Stable
class EditTaskForm(private val opened: Task, val task: TaskForm, private val tasks: TaskRepository, private val profiles: ProfileRepository, private val calendar: Calendar, feedback: Feedback, private val t: Texts) {
    private val saved by live { tasks[opened.id] }
    val exists by live { saved != null }
    /** As it is saved now: an accepted offer changes it while the form is open. */
    val current by live { saved ?: opened }
    val inSeries by live { current.seriesRootId != null }
    val root by live { tasks[current.seriesRootId] }

    var date by mutableStateOf(opened.date)
    private var planChanged = false
    private var reordered = false
    var order by mutableStateOf<SubtaskOrder?>(null)
    private var tempo by mutableStateOf<TempoEdit?>(null)
    var tempoValid by mutableStateOf(true)
    private var ownSkip by mutableStateOf<SkipSettings?>(null)
    /** The rule of the series, as edited. */
    val tempoRule by live { tempo.let { if (it != null) it.rule else root?.tempoRule } }
    val skip: SkipSettings by live { ownSkip ?: root ?: SkipChoice() }
    fun setTempoRule(rule: TempoProgressionRule?) { tempo = TempoEdit(rule) }
    fun setSkip(skip: SkipChoice) { ownSkip = skip }
    fun changePlan(plan: List<SegmentEntry>) { planChanged = true; task.plan = plan }
    fun reorderPlan(plan: List<SegmentEntry>) { reordered = true; task.plan = plan }

    /** The recurrence of the series, as it was and as edited; null out of a series. */
    val rule = tasks[opened.seriesRootId]?.recurrence
    var repeats by mutableStateOf(rule?.let(::RecurrenceState))
    private val rescheduled by changes { listOf(repeats) }

    /** The activity edited is the "current day": the others reached follow the chosen scope. */
    var scope by mutableStateOf(ApplyScope())
    private fun Task.sameTarget() = subjectId == task.subjectId && itemId == task.itemId && collectionId == task.collectionId
    /** A change of target stays on this activity: the series keeps its own. */
    val repeatable by live { root?.sameTarget() == true && current.sameTarget() }
    val errors by live { task.errors(date) + listOfNotNull(scope.problem?.takeIf { repeatable }?.let { t("scope.$it") }) + repeats?.takeIf { rescheduled }?.errors(null, t.current).orEmpty() }
    val valid by live { errors.isEmpty() && tempoValid }

    private val own by changes { listOf(date, order, tempo, ownSkip, scope) }
    val changed get() = own || rescheduled || task.changed
    private val once = SaveOnce(feedback)
    fun save(): Boolean {
        val propagate = repeatable && scope.mode != ApplyMode.only; val range = scope.range(current.date)
        // The occurrence edited is part of the shared change unless a custom range leaves it out.
        val shared = propagate && (scope.mode != ApplyMode.custom || current.date in range)
        val traits = SeriesEdit(tempo, ownSkip, if (inSeries) order ?: SubtaskOrder.custom.takeIf { reordered } else null, repeats?.takeIf { rescheduled }?.build(null)?.let { rule!!.changedTo(it, calendar.today, profiles::isOff) })
        val patch = taskPatch(current, TaskEdit(task.subjectId!!, task.linkType, task.itemId, task.collectionId, task.title, date, task.plan, task.importance, task.notes, task.sectionIds, planChanged), traits, shared)
        return once(t("toast.taskUpdated")) { tasks.updateTask(current.id, traits, if (reordered) task.plan.sectionIds() else null, propagate && patch.sectionsTouched, range.takeIf { propagate }) { patch.task } }
    }
}
