package com.virtuoso.practicejournal.feature.today.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.lastMarkFor
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.maestro.state.AdviceModel
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.state.TaskDeletion
import com.virtuoso.practicejournal.feature.planning.state.finish
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import com.virtuoso.practicejournal.feature.today.domain.TaskAction
import com.virtuoso.practicejournal.feature.today.domain.planMenu
import com.virtuoso.practicejournal.feature.today.domain.taskMenu

/** A part of what a task studies: its name, and the tempo last reached and to reach. */
data class StudyLine(val name: String, val tempo: String?)
/** What there is to read of a task. `last`: its own session when it is done, else the latest on the same material. */
class TaskDetail(val task: Task, val subject: String?, val routine: String?, val lines: List<StudyLine>, val methods: List<String>, val last: Session?)
/** The latest `session` of a task, about to be deleted with its `clips`. `reopens`: the ones left no longer make the task done. */
class SessionDeletion(val session: Session, val clips: Int, val reopens: Boolean)

/** What can be done with one task, wherever it is listed. */
@Stable
class TaskActions(
    private val maestro: MaestroModels,
    private val tasks: TaskRepository, private val sessions: SessionRepository, private val log: SessionLog, private val library: LibraryRepository, private val subjects: SubjectRepository, private val routines: RoutineRepository,
    private val questions: QuestionRepository, private val drafts: Drafts, private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** The task whose detail is open. */
    var reading by mutableStateOf<Int?>(null)
    /** The one whose answers of the teacher are. */
    var answers by mutableStateOf<Task?>(null)
    /** The advice that is open. */
    var advice by mutableStateOf<AdviceModel?>(null)
    val deletion = TaskDeletion(tasks, sessions, feedback, t)
    var deletingSession by mutableStateOf<SessionDeletion?>(null)

    fun latest(task: Task) = sessions.ofTask(task.id).maxWithOrNull(compareBy({ it.date }, { it.createdAt }, { it.id }))
    /** `planning`: on the page where one organises, not where one plays. */
    fun menu(task: Task, planning: Boolean = false): List<List<TaskAction>> {
        val studied = latest(task) != null; val answered = profiles.shows(Feature.lessons) && questions.of(task.itemId).any { !it.answer.isNullOrEmpty() }; val returns = routines.canFinish(task)
        return if (planning) planMenu(task, calendar.today, studied, answered, returns, routines.active().any { it.id == task.studyRoutineId }) else taskMenu(task, studied, answered, returns, maestro.advises(task))
    }
    val detail by live { tasks[reading]?.takeIf { it.active }?.let(::detailOf) }
    private fun detailOf(task: Task): TaskDetail {
        val item = library[task.itemId]; val sections = library.sections(task.plan.sectionIds()); val latest = sessions.lastMarks(task.id, task.itemId, sections.map { it.id })
        val lines = orderSubtasks(task.plan, task.scheduledOrder, sections, t.lang.code, latest).mapNotNull { e ->
            val reached = lastMarkFor(latest, e)?.tempo; val goal = e.tempo
            val tempo = if (item?.kind?.tempo == false) null else if (reached == null || goal == null) (reached ?: goal)?.label else "${reached.label} → ${if (goal.noteVal == reached.noteVal) "${goal.bpm}" else goal.label}"
            (entryLabel(e, sections) ?: if (item != null) t("study.whole") else library.collection(task.collectionId)?.name ?: tempo?.let { task.title })?.let { StudyLine(it, tempo) }
        }
        return TaskDetail(task, subjects[task.subjectId]?.name, routines.active().find { it.id == task.studyRoutineId }?.name.orNull(), lines, task.plan.flatMap { it.methods.orEmpty() }.distinct(), if (task.done) latest(task) else sessions.last(task.id, task.itemId, "\uffff"))
    }

    /** To the day after today, wherever it was. */
    fun move(task: Task) = move(task, shiftDay(calendar.today, 1), t("diary.bulkMoved", "count" to 1))
    fun moveToday(task: Task) = move(task, calendar.today, t("toast.movedToToday"))
    private fun move(task: Task, day: String, done: String) = feedback.undoable(done, { tasks[task.id]!!.also { tasks.moveTasks(listOf(it.id), day) } }) { tasks.restore(it) }
    fun ignore(task: Task) = feedback.undoable(t("toast.ignored"), { tasks.setSkipped(listOf(task.id), true) }) { tasks.setSkipped(listOf(task.id), false) }
    fun unignore(task: Task) = feedback.attempt(done = t("toast.restored")) { tasks.setSkipped(listOf(task.id), false) }
    fun finish(task: Task) = feedback.finish(task, routines, drafts, t)
    fun askSession(task: Task) { deletingSession = latest(task)?.let { last -> SessionDeletion(last, sessions.recordings(last.id).size, task.done && !tasks.isDone(task, sessions.ofTask(task.id) - last)) } }
    fun deleteSession() = feedback.attempt(done = t("toast.sessionDeleted")) { deletingSession?.let { log.deleteSession(it.session.id) } }
}
