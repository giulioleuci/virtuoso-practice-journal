package com.virtuoso.practicejournal.feature.planning.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.monthStart
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineSharing
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.data.TempoRepository
import com.virtuoso.practicejournal.feature.planning.domain.PlanFilter
import com.virtuoso.practicejournal.feature.planning.domain.RecurrenceState
import com.virtuoso.practicejournal.feature.planning.domain.RoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.filterPlan
import com.virtuoso.practicejournal.feature.planning.domain.on
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.skipDefaults
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

private const val PLAN_VIEW = "virtuoso-plan-view"

/** The tasks, their series and the routines, for whatever plans them. */
@Stable
class PlanningModels(
    private val tasks: TaskRepository, private val routines: RoutineRepository, private val sharing: RoutineSharing, private val tempo: TempoRepository, private val performances: PerformanceRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository,
    private val sessions: SessionRepository, private val lessons: LessonRepository, private val profiles: ProfileRepository, private val drafts: Drafts, private val storage: Storage, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    fun techniquesOf(subject: Subject?) = live { subject?.let { subjectRepository.techniquesOf(it.id) }.orEmpty() }
    /** When a skipped task is pointed out, unless a series says otherwise. */
    val skipDefaults by live { skipDefaults(profiles.profile) }
    fun isOff(date: String) = profiles.isOff(date)

    /** `view` outlives the visit's absence from the screen: whoever draws the list keeps it. */
    fun list(view: MutableState<PlanFilter>) = TaskListModel(view, tasks, subjectRepository, calendar)
    fun series(view: MutableState<PlanFilter>) = SeriesModel(view, tasks, sessions, subjectRepository, pauses(), calendar, feedback, t)
    private var chosenView by mutableStateOf(PlanView.entries.find { it.name == storage[PLAN_VIEW] } ?: PlanView.list)
    /** How the tasks are looked at where there is no room for both, as it was left on this device. */
    var view: PlanView
        get() = chosenView
        set(next) { chosenView = next; storage[PLAN_VIEW] = next.name }
    fun month(turned: MutableState<String?>, filter: State<PlanFilter>) = MonthModel(turned, filter, tasks, subjectRepository, calendar)
    fun routines() = RoutinesModel(routines, sharing, subjectRepository, pauses(), calendar, feedback, t)
    private fun pauses() = PauseModel(routines, drafts, calendar, feedback, t)
    /** `event`, `subject`: what a new one is for; `copy`: the one it starts from. */
    fun routine(id: Int, event: Int?, subject: Int?, copy: Int? = null, draft: StudyRoutine? = null) = RoutineForm(id, event, subject, copy, draft, routines, performances, profiles, library, subjectRepository, calendar, feedback, t)
    fun newTask(date: String, from: TaskPrefill, repeats: Boolean = false) = NewTaskForm(date, repeats, TaskForm(null, from.copy(subject = from.subject ?: tasks.lastSubject()?.takeIf { subjectRepository[it]?.active == true } ?: subjectRepository.active().firstOrNull()?.id), library, subjectRepository, t), from.items.drop(1), from.assignment, lessons, library, profiles, feedback, t)
    /** Null when there is no such task. */
    fun editTask(id: Int) = tasks[id]?.let { EditTaskForm(it, TaskForm(it, TaskPrefill(), library, subjectRepository, t), tasks, feedback, t) }
    /** A task or, with a `rule`, a series that was suggested, to change before it is saved. */
    fun newTask(from: Task, rule: TaskRecurrence?, homework: Int?) = newTask(from.date, TaskPrefill(from.subjectId, from.itemId?.let { listOf(Picked(it, from.plan.sectionIds())) }.orEmpty(), title = from.title.takeIf { from.itemId == null }, notes = from.executionNotes, assignment = homework)).apply { task.plan = from.plan; rule?.let { repeats = RecurrenceState(it) } }
    /** A series with the changes suggested. */
    fun editSeries(changed: Series) = editSeries(changed.id)?.apply { task.name(changed.title); task.plan = changed.plan; task.notes = changed.executionNotes.orEmpty(); if (changed.rule != rule) repeats = RecurrenceState(changed.rule).copy(startDate = repeats.startDate, since = repeats.since) }
    /** Null when there is no such series. */
    fun editSeries(id: Int) = tasks.series(id)?.let { EditSeriesForm(it, TaskForm(it.on(it.rule.startDate), TaskPrefill(), library, subjectRepository, t), tasks, profiles, calendar, feedback, t) }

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

/** The tasks on the plan. */
@Stable
class TaskListModel(view: MutableState<PlanFilter>, private val tasks: TaskRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar) {
    var filter by view
    val subjects by live { subjectRepository.active() }
    /** `day`: only that one, however long ago. */
    fun found(day: String?) = live { val f = filter; if (day != null) filterPlan(tasks.on(day), f.copy(upcomingOnly = false), day) else filterPlan(tasks.planned(calendar.today.takeIf { f.upcomingOnly }), f, calendar.today) }
    fun clearFilters() { filter = PlanFilter(upcomingOnly = false) }
}

/** The series, running and ended, and what can be done with one. */
@Stable
class SeriesModel(view: MutableState<PlanFilter>, private val tasks: TaskRepository, private val sessions: SessionRepository, private val subjectRepository: SubjectRepository, val pauses: PauseModel, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    var filter by view
    val subjects by live { subjectRepository.active() }
    private val found by live { tasks.series().filter { filter.finds(it.subjectId, it.title) }.sortedBy { it.rule.startDate }.partition { !tasks.isOver(it) } }
    val running by live { found.first }
    val ended by live { found.second }
    /** Waiting for a yes. */
    var ending by mutableStateOf<Series?>(null)
    var deleting by mutableStateOf<Series?>(null)
    /** One that has not begun is deleted instead. */
    fun canEnd(series: Series) = series.rule.startDate <= calendar.today && !tasks.isOver(series)
    fun keptAfterEnd(series: Series) = tasks.keptAfterEnd(series.id)
    fun end(series: Series) = feedback.attempt(done = t("toast.seriesEnded")) { tasks.endSeries(series.id) }
    fun delete(series: Series) = TaskDeletion(tasks, sessions, feedback, t).deleteSeries(series.id)
    fun clearFilters() { filter = PlanFilter() }
}

/** Deleting a task, wherever it is listed. */
@Stable
class TaskDeletion(private val tasks: TaskRepository, private val sessions: SessionRepository, private val feedback: Feedback, private val t: Texts) {
    /** Waiting for a yes: of a series one or all are deleted, and a studied task is only archived. */
    var asked by mutableStateOf<Task?>(null)
    /** Asks when there is something to say about it; else deletes at once, with a way back. */
    fun delete(task: Task) {
        if (task.seriesId != null || sessions.ofTask(task.id).isNotEmpty()) asked = task
        else feedback.undoable(t("toast.taskDeleted"), { tasks.removeTasks(listOf(task.id)) }) { tasks.restore(task) }
    }
    /** `series`: all of it, not only this one. */
    fun confirm(task: Task, series: Boolean) = if (series) deleteSeries(task.seriesId!!) else feedback.attempt { feedback.toast(t(if (tasks.removeTasks(listOf(task.id)) > 0) "toast.taskArchived" else "toast.taskDeleted")) }
    fun deleteSeries(id: Int) = feedback.attempt { val kept = tasks.removeSeries(id); feedback.toast(if (kept > 0) t("toast.seriesRemoved", "count" to kept) else t("toast.seriesDeleted")) }
}

enum class PlanView { list, calendar }

/** A month of the tasks that pass the filter, day by day. `turned`: its first day once turned to another, null for the month of today. */
@Stable
class MonthModel(private val turned: MutableState<String?>, filter: State<PlanFilter>, private val tasks: TaskRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar) {
    val month by live { turned.value ?: monthStart(calendar.today) }
    val subjects by live { subjectRepository.active().associateBy { it.id } }
    val byDay by live { filterPlan(tasks.between(month, monthStart(month, 1)), filter.value.copy(upcomingOnly = false), calendar.today).groupBy { it.date } }
    fun turn(months: Int) { turned.value = monthStart(month, months) }
    fun back() { turned.value = null }
}

/** The routines, and the ones brought in from a file or a template. */
@Stable
class RoutinesModel(private val routines: RoutineRepository, private val sharing: RoutineSharing, private val subjectRepository: SubjectRepository, val pauses: PauseModel, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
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
