package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.monthStart
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineSharing
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.planning.domain.MAX_BULK_TASKS
import com.virtuoso.practicejournal.feature.planning.domain.PlanFilter
import com.virtuoso.practicejournal.feature.planning.domain.RepeatPreset
import com.virtuoso.practicejournal.feature.planning.domain.RoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.When
import com.virtuoso.practicejournal.feature.planning.domain.bulkTasks
import com.virtuoso.practicejournal.feature.planning.domain.filterPlan
import com.virtuoso.practicejournal.feature.planning.domain.presetDates
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.skipDefaults
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** The tasks, their series and the routines, for whatever plans them. */
@Stable
class PlanningModels(
    private val tasks: TaskRepository, private val routines: RoutineRepository, private val sharing: RoutineSharing, private val tempo: TempoRepository, private val performances: PerformanceRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository,
    private val sessions: SessionRepository, private val lessons: LessonRepository, private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    fun techniquesOf(subject: Subject?) = live { subject?.let { subjectRepository.techniquesOf(it.id) }.orEmpty() }
    /** When a skipped task is pointed out, unless a series says otherwise. */
    val skipDefaults by live { skipDefaults(profiles.profile) }
    fun isOff(date: String) = profiles.isOff(date)

    /** `view` outlives the visit's absence from the screen: whoever draws the list keeps it. */
    fun list(view: MutableState<PlanFilter>) = TaskListModel(view, tasks, sessions, subjectRepository, calendar, feedback, t)
    /** `picked`: the day whose tasks are listed, null for today. */
    fun month(picked: MutableState<String?>) = MonthModel(picked, tasks, subjectRepository, calendar)
    fun routines() = RoutinesModel(routines, sharing, subjectRepository, calendar, feedback, t)
    /** `event`, `subject`: what a new one is for. */
    fun routine(id: Int, event: Int?, subject: Int?) = RoutineForm(id, event, subject, routines, performances, profiles, library, subjectRepository, calendar, feedback, t)
    fun bulk(subjectId: Int?) = BulkForm(subjectId, tasks, library, subjectRepository, calendar, feedback, t)
    fun newTask(date: String, from: TaskPrefill) = NewTaskForm(date, TaskForm(null, from, library, subjectRepository, t), from.assignment, lessons, calendar, feedback, t)
    /** Null when there is no such task. */
    fun editTask(id: Int) = tasks[id]?.let { EditTaskForm(it, TaskForm(it, TaskPrefill(), library, subjectRepository, t), tasks, profiles, calendar, feedback, t) }

    /** What to offer on a task about a piece: the methods added last time, and studying together what has been learnt apart. */
    fun offers(taskId: Int) = OffersModel(taskId, tasks, routines, library, sessions, calendar, feedback, t)
    fun sectionsOf(itemId: Int?) = live { library.sectionsOf(itemId) }
    /** The last time this series or routine was studied, methods were added on the fly: makes them the default from now on (a routine: in its pool, from tomorrow on). */
    fun applyMethods(task: Task, hints: List<MethodHint>) = feedback.attempt(done = t(if (task.studyRoutineId != null) "methods.hintAppliedRoutine" else "methods.hintApplied")) { routines.applyMethods(task, hints) }

    /** The sections whose tempo progresses, in order, null for one that cannot. `source`: a saved session, whose results are looked at instead of the plan. */
    fun tempoContexts(task: Task, source: Session?) = live {
        val entries: List<Entry> = source?.marks ?: task.plan; val sections = library.sections(entries.sectionIds())
        orderSubtasks(entries, if (source == null) task.scheduledOrder else null, sections, t.lang.code).map { resolveTempoContext(source?.itemId ?: task.itemId, it, sections) }
    }
    /** Whether the progression of a saved session has a next step to propose. */
    fun hasTempoOffer(task: Task, session: Session) = live {
        val sections = library.sections(session.marks.sectionIds())
        task.tempoOwner?.let { owner -> session.marks.mapNotNull { resolveTempoContext(session.itemId ?: task.itemId, it, sections) }.any { c -> tempo.tempoView(owner, c).let { it.evaluation?.suggestion != null && !it.released } } } == true
    }
    fun tempoStep(owner: TempoOwner, context: TempoContext, sourceTaskId: Int?) = TempoStepModel(owner, context, sourceTaskId, tempo, library, feedback, t)
}

/** The tasks on the plan, or only the series. */
@Stable
class TaskListModel(view: MutableState<PlanFilter>, private val tasks: TaskRepository, private val sessions: SessionRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    var filter by view
    val deletion = TaskDeletion(tasks, sessions, feedback, t)
    val subjects by live { subjectRepository.active() }
    private val planned by live { tasks.plannedTasks(filter.seriesOnly, if (filter.upcomingOnly && !filter.seriesOnly) calendar.today else null) }
    val found by live { filterPlan(planned, filter, calendar.today) }
    fun clearFilters() { filter = PlanFilter(filter.seriesOnly, upcomingOnly = false) }
}

/** Deleting a task, wherever it is listed. */
@Stable
class TaskDeletion(private val tasks: TaskRepository, private val sessions: SessionRepository, private val feedback: Feedback, private val t: Texts) {
    /** Waiting for a yes: of a series one or all are deleted, and a studied task is only archived. */
    var asked by mutableStateOf<Task?>(null)
    /** Asks when there is something to say about it; else deletes at once, with a way back. */
    fun delete(task: Task) {
        if (task.seriesRootId != null || sessions.ofTask(task.id).isNotEmpty()) asked = task
        else feedback.undoable(t("toast.taskDeleted"), { tasks.removeTasks(listOf(task.id)) }) { tasks.restore(task) }
    }
    /** `series`: all of it, not only this one. */
    fun confirm(task: Task, series: Boolean) = feedback.attempt {
        val kept = if (series) tasks.removeSeries(task.seriesRootId!!) else tasks.removeTasks(listOf(task.id))
        feedback.toast(if (series) (if (kept > 0) t("toast.seriesRemoved", "count" to kept) else t("toast.seriesDeleted")) else t(if (kept > 0) "toast.taskArchived" else "toast.taskDeleted"))
    }
}

/** A month of tasks, day by day. */
@Stable
class MonthModel(private val picked: MutableState<String?>, private val tasks: TaskRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar) {
    /** Today is not a day picked, so that it follows the clock. */
    var chosen: String
        get() = picked.value ?: calendar.today
        set(day) { picked.value = day.takeIf { it != calendar.today } }
    /** Its first day. */
    val month by live { monthStart(this.chosen) }
    val subjects by live { subjectRepository.active().associateBy { it.id } }
    val byDay by live { tasks.between(month, monthStart(month, 1)).groupBy { it.date } }
    fun turn(months: Int) { chosen = monthStart(month, months) }
}

/** The routines, and the ones brought in from a file or a template. */
@Stable
class RoutinesModel(private val routines: RoutineRepository, private val sharing: RoutineSharing, private val subjectRepository: SubjectRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    val all by live { routines.active() }
    val subjects by live { subjectRepository.all().associateBy { it.id } }
    val choices by live { subjectRepository.active() }
    fun nameOf(routine: StudyRoutine) = routine.name ?: subjects[routine.subjectId]?.name ?: "—"
    fun regenerate(id: Int) = feedback.attempt(done = t("toast.routineRegenerated")) { routines.regenerate(id, calendar.today) }
    fun remove(id: Int) = feedback.attempt(done = t("toast.routineDeleted")) { routines.removeRoutine(id) }
    /** Hands the name and the content of its file to `share`. */
    fun export(id: Int, share: (String, String) -> Unit) = feedback.attempt { val (name, content) = sharing.exportRoutine(id); share(name, content) }

    /** Brought in, but for which of the subjects? */
    var importing by mutableStateOf<RoutineFile?>(null); private set
    var importSubject by mutableIntStateOf(0)
    /** Brings a routine in at once when there is no choice of subject. Answers with its id, null while it is not there. */
    fun import(file: RoutineFile): Int? = when (choices.size) {
        0 -> { feedback.toast(t("errors.pickSubject")); null }
        1 -> import(file, choices[0].id)
        else -> { importSubject = (choices.find { it.name.trim().equals(file.routine.subjectName.trim(), ignoreCase = true) } ?: choices[0]).id; importing = file; null }
    }
    fun confirmImport(): Int? = importing?.let { importing = null; import(it, importSubject) }
    fun cancelImport() { importing = null }
    private fun import(file: RoutineFile, subjectId: Int): Int? {
        var id: Int? = null
        feedback.attempt { sharing.importRoutine(file, subjectId, calendar.today).let { feedback.toast(t("routine.imported", "created" to it.created, "skipped" to it.skipped)); id = it.routineId } }
        return id
    }
}

/** Many library materials put on the plan at once: whole kinds, whole collections or single sections. */
@Stable
class BulkForm(subjectId: Int?, private val tasks: TaskRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    val subjects by live { subjectRepository.active() }
    private var picked by mutableStateOf(subjectId)
    val subjectId by live { picked ?: subjects.firstOrNull()?.id }
    var repertoireOnly by mutableStateOf(false)
    var search by mutableStateOf("")
    /** In picking order: a custom series studies its sections that way. */
    var chosen by mutableStateOf(emptyList<Int>()); private set
    var parts by mutableStateOf(emptyList<Int>()); private set
    var at by mutableStateOf(When.today)
    var customDay by mutableStateOf(calendar.today)
    var repeat by mutableStateOf(RepeatPreset.none)
    var order by mutableStateOf(SubtaskOrder.library)

    val items by live { library.ofSubject(this.subjectId).filter { (!repertoireOnly || it.inRepertoire == true) && matchesSearch(search, it.title, it.composer) } }
    val sections by live { library.sections().groupBy { it.itemId } }
    /** The collections that hold some of these materials, with which. */
    val collections by live { val links = library.links().groupBy({ it.collectionId }, { it.itemId }); library.collections().map { c -> c to links[c.id].orEmpty().toSet().let { ids -> items.map { it.id }.filter { it in ids } } }.filter { it.second.isNotEmpty() } }
    private val selected by live { items.filter { it.id in chosen } }
    private val date by live { at.day(customDay, calendar.today) }
    private val dates by live { presetDates(date, repeat) }
    /** Tasks, not materials: every material lands on every chosen day. */
    val count by live { selected.size * dates.size }
    val hasSelection by live { selected.isNotEmpty() }

    fun pickSubject(id: Int?) { picked = id; chosen = emptyList(); parts = emptyList() }
    fun pick(ids: List<Int>, on: Boolean) { chosen = if (on) (chosen + ids).distinct() else chosen - ids.toSet() }
    fun pickAll(on: Boolean) = pick(items.map { it.id }, on)
    fun pickSection(section: Segment, on: Boolean) { parts = if (on) parts + section.id else parts - section.id; if (on) pick(listOf(section.itemId), true) }
    fun clearFilters() { search = ""; repertoireOnly = false }

    val changed by changes { listOf(chosen, parts, at, customDay, repeat, order) }
    private val once = SaveOnce(feedback)
    /** Answers with the first day of the tasks; null when they were not saved. */
    fun save(): String? {
        if (dates.isEmpty()) feedback.toast(t("bulk.noDates")) else if (count > MAX_BULK_TASKS) feedback.toast(t("bulk.tooMany"))
        else if (once(t("bulk.done", "count" to count)) { tasks.createTasks(bulkTasks(selected, sections.values.flatten(), parts, date, repeat.from(date), order)) }) return dates[0]
        return null
    }
}
