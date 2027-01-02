package com.virtuoso.practicejournal.feature.today.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.lessons.domain.lessonsOn
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.progress.domain.streakOf
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import com.virtuoso.practicejournal.feature.today.domain.DiaryOrder
import com.virtuoso.practicejournal.feature.today.domain.diaryTaskGroups
import com.virtuoso.practicejournal.feature.today.domain.sortDiaryTasks
import kotlinx.serialization.Serializable

/** The day at hand, for whatever shows it. */
@Stable
class TodayModels(
    private val maestro: MaestroModels,
    private val tasks: TaskRepository, private val sessions: SessionRepository, private val log: SessionLog, private val library: LibraryRepository, private val subjects: SubjectRepository, private val routines: RoutineRepository, private val questions: QuestionRepository,
    private val lessons: LessonRepository, private val drafts: Drafts, private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** `view` outlives the visit's absence from the screen: whoever draws the day keeps it. */
    fun day(view: MutableState<DayView>) = DayModel(view, tasks, sessions, log, subjects, routines, questions, lessons, profiles, calendar, feedback, t)
    fun actions() = TaskActions(maestro, tasks, sessions, log, library, subjects, routines, questions, drafts, profiles, calendar, feedback, t)
    /** Today's tasks in the order of the page, the ones done last. */
    val list by live { sortDiaryTasks(tasks.on(calendar.today), routines.ordered(), DiaryOrder.routine, t.lang.locale) }
    // ---------- The queue: from one practice to the next ----------

    /** How Today was last sorted: the queue follows it. */
    var order = DiaryOrder.routine
    /** The task Today is to open in practice. */
    var start by mutableStateOf<Int?>(null)
    /** A practice was logged with no summary to offer the next task from: Today offers it. */
    var offering by mutableStateOf(false)
    /** The first task still open today, in the order Today shows, other than the one just logged. */
    fun next(logged: Int? = null) = sortDiaryTasks(tasks.on(calendar.today), routines.ordered(), order, t.lang.locale, { tasks.skipCounts(calendar.today) }).firstOrNull { !it.done && it.skipped != true && it.id != logged }
    val offered by live { if (offering) next() else null }
    fun missed() = MissedModel(tasks, subjects, profiles, calendar, feedback, t)
    /** The days with tasks in the week that starts on `first`. */
    fun busyDays(first: String) = live { tasks.between(first, shiftDay(first, 7)).map { it.date }.toSet() }
}

/** How the day is looked at. A `date` chosen stays; today is not one, so that it follows the clock. */
@Serializable
data class DayView(val date: String? = null, val subjectId: Int? = null, val order: DiaryOrder = DiaryOrder.routine, val selecting: Boolean = false)
/** A routine as a task shows it: `shade` is which of its subject's it is, so that each keeps its colour. */
data class RoutineTag(val id: Int, val name: String, val shade: Int)
/** Tasks next to each other on the same subject, null for one that is gone. */
data class DayGroup(val subject: Subject?, val tasks: List<Task>)

/** A day: its tasks with what there is to know about each, the lessons, the sessions without a task, and what is done with several tasks at once. */
@Stable
class DayModel(
    view: MutableState<DayView>, private val tasks: TaskRepository, private val sessions: SessionRepository, private val log: SessionLog, private val subjects: SubjectRepository, private val routines: RoutineRepository,
    private val questions: QuestionRepository, private val lessons: LessonRepository, private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    var view by view
    val today get() = calendar.today
    val date by live { this.view.date ?: today }
    val isToday by live { date == today }
    fun pickDay(day: String) { view = view.copy(date = day.takeIf { it != today }) }

    val profile by live { profiles.profile }
    /** Whether any session was ever logged, and only one. */
    val sessionCount by live { sessions.count() }
    val streak by live { val rest = tasks.restDays(); streakOf(sessions.practiceDays(), today, profile?.graceDay != false) { it in rest || profile?.isOff(it) == true } }
    /** Today's lessons with their hour and the name of the subject. */
    val lessonsToday by live { lessonsOn(if (profiles.shows(Feature.lessons)) lessons.teachers() else emptyList(), today).map { (teacher, slot) -> Triple(teacher, slot.startTime, bySubject[teacher.subjectId]?.takeIf { it.active }?.name) } }

    private val bySubject by live { subjects.all().associateBy { it.id } }
    val all by live { tasks.on(date) }
    val done by live { all.count { it.done } }
    /** The subjects of the day, each with how many tasks. */
    val present by live { bySubject.values.filter { it.active }.map { s -> s to all.count { it.subjectId == s.id } }.filter { it.second > 0 } }
    val shown by live { this.view.subjectId.let { id -> if (id == null) all else all.filter { it.subjectId == id } } }
    private val activeRoutines by live { routines.ordered() }
    val groups by live { diaryTaskGroups(shown, activeRoutines, this.view.order, t.lang.locale, { tasks.skipCounts(date) }).map { (id, them) -> DayGroup(bySubject[id], them) } }
    fun subjectName(id: Int) = bySubject[id]?.name ?: "$id"
    fun routineOf(task: Task) = activeRoutines.find { it.id == task.studyRoutineId }?.let { of -> of.name.orNull()?.let { RoutineTag(of.id, it, activeRoutines.filter { r -> r.subjectId == of.subjectId }.indexOf(of)) } }
    private val logged by live { sessions.byTask(all) }
    private val progress by live { tasks.dayProgress(date) }
    fun progressOf(task: Task) = progress[task.id]?.takeIf { it.attained != null || it.confidence != null || it.relaxation != null }
    private val skips by live { tasks.skips(date) }
    fun skipOf(task: Task) = skips[task.id]?.notice
    private val hints by live { tasks.methodHints(date) }
    fun hintsFor(task: Task) = hints[task.id]?.ifEmpty { null }
    private val answered by live { if (profiles.shows(Feature.lessons)) questions.answered() else emptyMap() }
    /** How many times the teacher answered about its material. */
    fun answersOf(task: Task) = answered[task.itemId] ?: 0
    /** Sessions logged without a task have no row of their own: listed so that a free session never vanishes from its day. */
    val free by live { sessions.freeOn(date) }
    fun task(id: Int?) = live { tasks[id] }

    /** Just marked done, with a way back for a few seconds. */
    var completed by mutableStateOf<Task?>(null)
    /** Waiting for a yes: its sessions of the day go with it. */
    var reopening by mutableStateOf<Task?>(null)
    fun toggle(task: Task) {
        if (!task.done) { if (setDone(task, true)) completed = task }
        else if (logged[task.id].orEmpty().any { it.date == task.date }) reopening = task else setDone(task, false)
    }
    fun undoCompletion() { completed?.let { completed = null; setDone(it, false) } }
    private fun setDone(task: Task, on: Boolean) = feedback.attempt(t("rate.failed"), t("toast.taskReopened").takeIf { !on }) { tasks.setDone(listOf(task.id), on) }
    fun reopen(task: Task) = feedback.attempt(done = t("toast.taskReopened")) { log.reopenTask(task.id) }

    private var pickedIds by mutableStateOf(emptySet<Int>())
    val picked by live { shown.filter { it.id in pickedIds } }
    val pickedOpen by live { picked.filter { !it.done } }
    fun select(on: Boolean) { view = view.copy(selecting = on); pickAll(false) }
    fun pick(task: Task, on: Boolean) { pickedIds = if (on) pickedIds + task.id else pickedIds - task.id }
    fun pickAll(on: Boolean) { pickedIds = if (on) shown.map { it.id }.toSet() else emptySet() }
    private fun together(items: List<Task>, message: String, write: (List<Int>) -> Unit) = feedback.attempt(t("diary.batchError"), message) { write(items.map { it.id }) }.also { if (it) pickAll(false) }
    fun completePicked() = pickedOpen.let { items -> together(items, t("toast.tasksBulkDone", "count" to items.size)) { tasks.setDone(it, true) } }
    fun movePicked() = pickedOpen.let { items -> together(items, t("diary.bulkMoved", "count" to items.size)) { tasks.moveTasks(it, shiftDay(today, 1)) } }
    fun removePicked() = picked.let { items -> together(items, t("diary.bulkRemoved", "count" to items.size)) { tasks.removeTasks(it) } }
}

/** The last days' tasks left behind, to move to today or set aside, and the ones set aside. */
@Stable
class MissedModel(private val tasks: TaskRepository, private val subjects: SubjectRepository, private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    /** How many days back. */
    val days by live { profiles.profile?.carryoverDays ?: 2 }
    private fun found(ignored: Boolean) = tasks.missedTasks(shiftDay(calendar.today, -days), calendar.today, ignored)
    val missed by live { found(false).sortedByDescending { it.date } }
    val ignored by live { found(true) }
    private val bySubject by live { subjects.all().associateBy { it.id } }
    fun subjectOf(task: Task) = bySubject[task.subjectId]
    private var ids by mutableStateOf(emptySet<Int>())
    val picked by live { missed.filter { it.id in ids } }
    fun pick(task: Task, on: Boolean) { ids = if (on) ids + task.id else ids - task.id }
    fun pickAll(on: Boolean) { ids = if (on) missed.map { it.id }.toSet() else emptySet() }
    private fun together(message: String, write: (List<Int>) -> Unit) { if (feedback.attempt(t("diary.batchError"), t(message)) { write(picked.map { it.id }) }) pickAll(false) }
    fun movePicked() = together("toast.movedToToday") { tasks.carryOver(it, calendar.today) }
    fun ignorePicked() = together("toast.ignored") { tasks.setSkipped(it, true) }
    fun move(task: Task) = feedback.attempt(done = t("toast.movedToToday")) { tasks.carryOver(task.id, calendar.today) }
    fun restore(task: Task) = feedback.attempt(done = t("toast.restored")) { tasks.setSkipped(listOf(task.id), false) }
}
