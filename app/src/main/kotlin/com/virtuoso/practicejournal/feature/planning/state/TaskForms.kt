package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Series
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
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.scheduledOrder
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
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.ApplyMode
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.MAX_BULK_TASKS
import com.virtuoso.practicejournal.feature.planning.domain.RecurrenceState
import com.virtuoso.practicejournal.feature.planning.domain.bulkTasks
import com.virtuoso.practicejournal.feature.planning.domain.byHand
import com.virtuoso.practicejournal.feature.planning.domain.changedTo
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.linkedTitle
import com.virtuoso.practicejournal.feature.planning.domain.on
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import com.virtuoso.practicejournal.feature.planning.domain.taskErrors
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** What both task forms hold. The plan has one entry per chosen section and follows every change of what the task is linked to. */
@Stable
class TaskForm(task: Task?, from: TaskPrefill, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val t: Texts) {
    var subjectId by mutableStateOf(task?.subjectId ?: library[from.items.firstOrNull()?.item]?.subjectId ?: from.subject); private set
    var linkType by mutableStateOf(if (task != null) task.linkType ?: if (task.collectionId != null) TaskLinkType.collection else if (task.itemId != null) TaskLinkType.item else TaskLinkType.free else if (from.collection != null) TaskLinkType.collection else if (from.items.isEmpty() && from.title != null) TaskLinkType.free else TaskLinkType.item); private set
    var itemId by mutableStateOf(if (task != null) task.itemId else from.items.firstOrNull()?.item); private set
    var collectionId by mutableStateOf(if (task != null) task.collectionId else from.collection); private set
    var sectionIds by mutableStateOf(task?.plan?.sectionIds() ?: from.items.firstOrNull()?.sections.orEmpty()); private set
    var plan by mutableStateOf(task?.plan.orEmpty())
    var title by mutableStateOf(task?.title ?: from.title.orEmpty()); private set
    var importance by mutableStateOf(task?.importance ?: TaskImportance.medium)
    var notes by mutableStateOf(if (task != null) task.executionNotes.orEmpty() else from.notes.orEmpty())
    /** Once a title is typed, picking material or sections no longer rewrites it. */
    private var named = task != null
    private val isNew = task == null
    init { link(true) }
    /** The plan as opened: filling it in is no change. */
    private var planned = plan
    val changed by changes { listOf(subjectId, linkType, itemId, collectionId, sectionIds, plan, title, importance, notes) }

    val subjects by live { subjectRepository.active() }
    val subject by live { subjectRepository[subjectId] }
    val item by live { library[itemId] }
    val collection by live { library.collection(collectionId) }
    /** Nothing to study chosen yet. */
    val open by live { linkType == TaskLinkType.item && itemId == null }
    val free by live { linkType == TaskLinkType.free }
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
    /** For what has no subject of its own. */
    fun pickSubject(id: Int?) { subjectId = id; link(false) }
    private fun pick(type: TaskLinkType, subject: Int?, item: Int? = null, collection: Int? = null) { linkType = type; subjectId = subject ?: subjectId; itemId = item; collectionId = collection; sectionIds = emptyList(); link(false) }
    fun pickItem(id: Int) = pick(TaskLinkType.item, library[id]?.subjectId, item = id)
    fun pickCollection(id: Int) = pick(TaskLinkType.collection, library.collection(id)?.defaultSubjectId ?: library[library.linksOf(id).map { it.itemId }].firstOrNull { it.active }?.subjectId, collection = id)
    fun pickFree(typed: String) { if (typed.isNotBlank()) name(typed.trim()); pick(TaskLinkType.free, null) }
    /** Back to the search; the title typed for a free task goes with it. */
    fun unpick() { if (isNew && linkType == TaskLinkType.free) { named = false; title = "" }; pick(TaskLinkType.item, null) }
    fun pickSections(ids: List<Int>) { sectionIds = ids; link(true) }
    /** The plan as an accepted offer left it. */
    fun adopt(next: List<SegmentEntry>) { sectionIds = next.sectionIds(); plan = next; planned = next }
    fun adoptMethods(hints: List<MethodHint>) { val same = plan == planned; plan = withHintedMethods(plan, hints); if (same) planned = plan }
    /** `task` as the form has it. */
    fun on(task: Task) = task.copy(
        subjectId = subjectId!!, linkType = linkType, itemId = itemId.takeIf { linkType == TaskLinkType.item }, collectionId = collectionId.takeIf { linkType == TaskLinkType.collection }, title = title.trim(),
        plan = if (plan == planned) task.plan else plan, importance = importance.takeIf { it != (task.importance ?: TaskImportance.medium) } ?: task.importance, executionNotes = notes.trim().orNull(),
    )
    fun errors(date: String) = taskErrors(subjectId, linkType, itemId, collectionId, title, date, plan, t.current)
    /** The closed row to open, for something missing in it. */
    val culprit by live { if (title.isBlank()) TaskRow.title else if (plan.any { e -> e.bpm?.let { it !in BPM_MIN..BPM_MAX } == true }) TaskRow.tempo else null }
}

/** What is wrong with a task, by the row of the form that mends it. */
enum class TaskRow { title, tempo, repeat, rules }

/** What a series or a routine goes by besides its days: the progression of the tempo and when a skipped task is told. */
@Stable
class Rules(tempo: TempoProgressionRule? = null, skip: SkipSettings? = null) {
    var tempo by mutableStateOf(tempo)
    var valid by mutableStateOf(true)
    var skip by mutableStateOf(SkipChoice(skip?.skipLevels, skip?.skipWindow, skip?.skipRunDays))
}

/** A task being written, once or repeated; with several materials, one for each. */
@Stable
class NewTaskForm(date: String, series: Boolean, val task: TaskForm, more: List<Picked>, private val assignment: Int?, private val lessons: LessonRepository, private val library: LibraryRepository, private val profiles: ProfileRepository, feedback: Feedback, private val t: Texts) {
    /** The materials after the one of `task`. */
    private var more by mutableStateOf(more)
    val picked by live { listOfNotNull(task.itemId?.let { Picked(it, task.sectionIds) }) + this.more }
    val several by live { this.more.isNotEmpty() }
    val items by live { picked.mapNotNull { p -> library[p.item]?.let { it to p } } }
    fun sectionsOf(itemId: Int) = library.sectionsOf(itemId)
    fun pick(ids: List<Int>, on: Boolean) = place(if (on) picked + (ids - picked.map { it.item }.toSet()).map { Picked(it) } else picked.filter { it.item !in ids })
    fun pickSections(itemId: Int, ids: List<Int>) = place(picked.map { if (it.item == itemId) Picked(itemId, ids) else it })
    private fun place(next: List<Picked>) {
        val first = next.firstOrNull(); more = next.drop(1)
        if (first == null) return task.unpick()
        if (first.item != task.itemId) task.pickItem(first.item); if (first.sections != task.sectionIds) task.pickSections(first.sections)
    }

    var repeats by mutableStateOf(RecurrenceState(days = listOf(weekday(date)), startDate = date).let { if (series) it.copy(enabled = true, kind = RecurrenceKind.interval, everyX = 1) else it })
    var order by mutableStateOf(SubtaskOrder.library)
    val rules = Rules()
    /** The next lesson of the subject, where a repetition may end. */
    val nextLesson by live { task.subjectId?.let { lessons.nextLesson(it, repeats.startDate.orNull()) } }
    /** Tasks, not materials: every material lands on every day. */
    val count by live { picked.size * if (repeats.startDate.isEmpty()) 1 else repeats.build(nextLesson)?.let { expandTaskRecurrence(it, profiles::isOff).size } ?: 1 }
    private val repeatErrors by live { repeats.errors(nextLesson, t.current).ifEmpty { listOfNotNull("bulk.noDates".takeIf { several && count == 0 }, "bulk.tooMany".takeIf { several && count > MAX_BULK_TASKS }).map { t(it) } } }
    val errors by live { task.errors(repeats.startDate) + repeatErrors }
    /** The closed row to open, for something missing in it. */
    val culprit by live { if (repeatErrors.isNotEmpty()) TaskRow.repeat else task.culprit ?: TaskRow.rules.takeIf { repeats.enabled && !rules.valid } }
    val valid by live { errors.isEmpty() && (!repeats.enabled || rules.valid) }

    private val own by changes { listOf(this.more, repeats, order, rules.tempo, rules.skip) }
    val changed get() = own || task.changed
    private val once = SaveOnce(feedback)
    fun save(): Boolean {
        val rule = repeats.build(nextLesson); val order = order.takeIf { rule != null }
        val all = if (several) items.map { it.first }.let { items -> bulkTasks(items, library.sections(picked.flatMap { it.sections }).sortedBy { it.position }, picked.flatMap { it.sections }, repeats.startDate, order) } else listOf(task.on(Task(date = repeats.startDate, subjectId = task.subjectId!!, title = "", plan = task.plan, subtaskOrder = order)))
        val made = all.map { it.copy(importance = task.importance, executionNotes = task.notes.trim().orNull()) }
        return once(if (several) t("bulk.done", "count" to count) else t(if (rule != null) "toast.recurringTaskCreated" else "toast.taskAdded")) {
            if (rule == null) lessons.createTasks(made, assignment) else lessons.createSeries(made.map { it.repeated(rule).copy(tempoRule = rules.tempo).with(rules.skip) }, assignment)
        }
    }
}

/** A task being changed: it alone, whatever it comes from. */
@Stable
class EditTaskForm(private val opened: Task, val task: TaskForm, private val tasks: TaskRepository, feedback: Feedback, private val t: Texts) {
    private val saved by live { tasks[opened.id] }
    val exists by live { saved != null }
    /** As it is saved now: an accepted offer changes it while the form is open. */
    val current by live { saved ?: opened }
    var date by mutableStateOf(opened.date)
    val errors by live { task.errors(date) }
    val changed get() = date != opened.date || task.changed
    private val once = SaveOnce(feedback)
    /** Edited by hand, it is left alone by later changes of its series or routine. */
    fun save() = once(t("toast.taskUpdated")) { tasks.updateTask(opened.id) { old -> task.on(old).copy(date = date).let { if (it != old.copy(linkType = it.linkType)) it.byHand() else it } } }
}

/** A series being changed, from a day on. */
@Stable
class EditSeriesForm(private val opened: Series, val task: TaskForm, private val tasks: TaskRepository, private val profiles: ProfileRepository, private val calendar: Calendar, feedback: Feedback, private val t: Texts) {
    val exists by live { tasks.series(opened.id)?.active == true }
    /** The recurrence as it was. */
    val rule = opened.rule
    /** One that is over would begin again today. */
    var repeats by mutableStateOf(RecurrenceState(rule).let { state ->
        val over = tasks.isOver(opened)
        // Asked to stop once all is studied, a series begun long ago counts from today.
        state.copy(startDate = if (over) calendar.today else rule.startDate, since = if (over || rule.startDate > calendar.today) null else rule.once ?: calendar.today)
    })
    private val rescheduled by changes { listOf(repeats) }
    var order by mutableStateOf(opened.scheduledOrder)
    val rules = Rules(opened.tempoRule, opened)
    var scope by mutableStateOf(ApplyScope(ApplyMode.current))

    private val repeatErrors by live { if (rescheduled) repeats.errors(null, t.current) else emptyList() }
    val culprit by live { task.culprit ?: TaskRow.repeat.takeIf { repeatErrors.isNotEmpty() } ?: TaskRow.rules.takeIf { !rules.valid } }
    val errors by live { task.errors(rule.startDate) + listOfNotNull(scope.problem?.let { t("scope.$it") }) + repeatErrors }
    val valid by live { errors.isEmpty() && rules.valid }
    private val own by changes { listOf(repeats, order, rules.tempo, rules.skip) }
    val changed get() = own || task.changed
    private val once = SaveOnce(feedback)
    fun save() = once(t("toast.seriesUpdated")) {
        tasks.updateSeries(opened.id, scope.range(calendar.today)) { it.with(task.on(it.on(rule.startDate))).with(rules.skip).copy(
            rule = if (rescheduled) rule.changedTo(repeats.build(null)!!, calendar.today, profiles::isOff) else it.rule, tempoRule = rules.tempo, subtaskOrder = order.takeIf { o -> o != it.scheduledOrder } ?: it.subtaskOrder,
        ) }
    }
}
