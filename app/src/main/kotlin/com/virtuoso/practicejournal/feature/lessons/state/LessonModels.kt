package com.virtuoso.practicejournal.feature.lessons.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LessonFrequency
import com.virtuoso.practicejournal.core.domain.LessonNote
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.domain.with
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.lessons.data.LiveLesson
import com.virtuoso.practicejournal.feature.lessons.domain.LessonAddress
import com.virtuoso.practicejournal.feature.lessons.domain.PlannedLesson
import com.virtuoso.practicejournal.feature.lessons.domain.lessonAgenda
import com.virtuoso.practicejournal.feature.lessons.domain.lessonRuleErrors
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** Homework with the tasks planned for it. */
data class Given(val assignment: Assignment, val tasks: List<Task>)

/** The teachers, their lessons and the homework, for the screens that show them. */
@Stable
class LessonModels(
    private val lessons: LessonRepository, private val subjectRepository: SubjectRepository, private val questions: QuestionRepository, private val tasks: TaskRepository,
    private val taking: LiveLesson, private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** Whether lessons are part of the app: without them no homework waits and none is being taken, whatever the journal holds. */
    val shown by live { profiles.shows(Feature.lessons) }
    val teachers by live { lessons.teachers() }
    /** Deleted ones too: lessons keep naming them. */
    val subjects by live { subjectRepository.all().associateBy { it.id } }
    val openQuestions by live { questions.countOpen() }
    /** The next lesson of each teacher, and the dates after those. */
    val agenda by live { lessonAgenda(teachers, calendar.today) }
    /** Lessons already held, the latest first. */
    val held by live { lessons.held() }
    /** Homework no task was planned for yet, with the lesson it was given in. */
    val toPlan by live { val waiting = if (shown) lessons.homeworkToPlan() else emptyList(); val given = lessons[waiting.map { it.lessonId }].associateBy { it.id }; waiting.map { it to given[it.lessonId] } }

    fun homeworkOf(teacher: LessonRecurrence) = live { lessons.homeworkOf(teacher) }
    fun questionsFor(teacher: LessonRecurrence) = live { questions.on(teacher.subjectId).filter { !it.resolved } }
    /** The homework given in a lesson. */
    fun givenIn(lessonId: Int) = live {
        val given = lessons.assignmentsOf(listOf(lessonId)); val planned = tasks.active(given.flatMap { it.taskIds })
        given.map { a -> Given(a, planned.filter { it.id in a.taskIds }) }
    }
    /** The tasks of a subject still to do from today on. */
    fun openTasks(subjectId: Int?) = live { tasks.from(calendar.today).filter { it.subjectId == subjectId && !it.done && it.skipped != true } }

    /** Of a new teacher with 0; null when they are gone. */
    fun teacherForm(id: Int) = teachers.find { it.id == id }.let { teacher -> if (id != 0 && teacher == null) null else TeacherForm(teacher, lessons, subjectRepository, calendar, feedback, t) }
    fun take(at: LessonAddress) = LiveLessonModel(at, lessons, subjectRepository, taking, calendar, feedback, t)

    /** The lesson being taken, to go back to it; null as well for one deleted since. */
    val open by live { taking.address?.takeIf { shown && (it.lesson == null || lessons[it.lesson] != null) && (it.recurrence == null || lessons.teacher(it.recurrence) != null) } }
    /** Forgets a lesson deleted while it was being taken. */
    fun forgetMissing() { if (shown && open == null && taking.address != null) taking.clear() }

    // What writes answers whether it was saved.
    /** Homework given at a lesson, whose record is created with it. */
    fun addHomework(lesson: PlannedLesson, text: String) = feedback.attempt { lessons.addAssignment(lessons.ensureLesson(lesson.rec.subjectId, lesson.rec, lesson.date), text) }
    fun ignore(assignment: Assignment) = feedback.undoable(t("toast.ignored"), { lessons.ignoreAssignment(assignment.id, true) }) { lessons.ignoreAssignment(assignment.id, false) }
    fun restore(assignment: Assignment) = feedback.attempt(done = t("toast.restored")) { lessons.ignoreAssignment(assignment.id, false) }
    fun plan(assignment: Assignment, subjectId: Int, days: Set<String>) = feedback.attempt(done = t("assignments.created", "count" to days.size)) { lessons.planHomework(assignment, subjectId, days.sorted()) }
    fun link(assignment: Assignment, taskId: Int) = feedback.attempt { lessons.linkTask(assignment.id, taskId) }
    fun deleteLesson(id: Int) = feedback.attempt(done = t("toast.lessonDeleted")) { lessons.deleteLesson(id) }
    fun deleteTeacher(id: Int) = feedback.attempt(done = t("toast.removed")) { lessons.deleteTeacher(id) }
}

/** A teacher being written, with the hours of the lessons. */
@Stable
class TeacherForm(teacher: LessonRecurrence?, private val lessons: LessonRepository, private val subjectRepository: SubjectRepository, calendar: Calendar, feedback: Feedback, private val t: Texts) {
    val isNew = teacher == null
    val subjects by live { subjectRepository.active() }
    /** Null until one is picked. */
    var subjectId by mutableStateOf(teacher?.subjectId)
    var draft by mutableStateOf(teacher ?: LessonRecurrence(subjectId = 0, teacher = "", startDate = calendar.today, color = ColorKey.terracotta, createdAt = 0))
    /** At least one. */
    val slots by live { draft.schedules.ifEmpty { listOf(NEW_SLOT) } }
    val errors by live { lessonRuleErrors(subjectId, draft.teacher, draft.startDate, slots, t.current) }
    fun addSlot() { draft = draft.copy(schedules = slots + NEW_SLOT) }
    fun updateSlot(i: Int, slot: LessonScheduleSlot) { draft = draft.copy(schedules = slots.with(i, slot)) }
    fun removeSlot(i: Int) { draft = draft.copy(schedules = slots.filterIndexed { at, _ -> at != i }) }
    val changed by changes { listOf(subjectId, draft) }
    private val once = SaveOnce(feedback)
    fun save() = once(t(if (isNew) "toast.added" else "toast.updated")) { lessons.saveTeacher(draft.copy(subjectId = subjectId!!, teacher = draft.teacher.trim(), schedules = slots)) }
    private companion object { val NEW_SLOT = LessonScheduleSlot(1, "17:00", "18:00", LessonFrequency.weekly) }
}

/** What is written during a lesson. */
enum class LessonField { homework, notes }

/** The lesson being taken: homework and notes are saved as they are sent, the text not sent yet survives leaving. */
@Stable
class LiveLessonModel(private val at: LessonAddress, private val lessons: LessonRepository, private val subjects: SubjectRepository, private val taking: LiveLesson, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
    private val given by live { lessons[at.lesson] }
    private val recurrenceId by live { if (at.lesson != null) given?.recurrenceId else at.recurrence }
    private val teacher by live { lessons.teacher(recurrenceId) }
    val subjectId by live { given?.subjectId ?: teacher?.subjectId ?: at.subject }
    private val subject by live { subjects[subjectId]?.takeIf { it.active } }
    val date by live { given?.date ?: at.date ?: calendar.today }
    /** The lesson or its teacher was deleted elsewhere: nothing left to resume. */
    val missing by live { (if (at.lesson != null) given == null else if (at.recurrence != null) teacher == null else subject == null) || subjectId == null }
    /** Null until the first thing is written. */
    private val lesson by live { given ?: subjectId?.let { lessons.lessonAt(it, recurrenceId, date) } }
    val homework by live { lesson?.let { lessons.assignmentsOf(listOf(it.id)) }.orEmpty() }
    val notes by live { lesson?.notes.orEmpty() }
    val who by live { listOfNotNull(teacher?.teacher ?: lesson?.snapshot?.teacher, subject?.name ?: lesson?.snapshot?.subjectName).joinToString(" · ") }
    var dateError by mutableStateOf<String?>(null); private set

    /** Remembers this lesson as the one being taken, or forgets it once it is gone. */
    fun follow() { if (missing) taking.clear() else taking.address = at }
    private fun lessonId() = lesson?.id ?: lessons.ensureLesson(subjectId!!, teacher, date)

    private val LessonField.scope get() = "${at.scope}-$name"
    fun text(field: LessonField) = taking.draft(field.scope)
    fun type(field: LessonField, text: String) = taking.write(field.scope, text)
    /** Saves the text typed in a field and empties it; one that fails stays there. */
    fun send(field: LessonField): Boolean = text(field).let { text ->
        text.isBlank() || feedback.attempt(t("lessonLive.notSaved")) { when (field) { LessonField.homework -> lessons.addAssignment(lessonId(), text); LessonField.notes -> lessons.addNote(lessonId(), text) } }.also { if (it) type(field, "") }
    }
    /** Ends the lesson. Text typed but not sent is saved first, each on its own, so that a retry adds nothing twice. */
    fun finish(): Boolean = LessonField.entries.all(::send).also { if (it) taking.clear() }
    fun discard() = feedback.attempt(done = t("toast.lessonDeleted")) { lesson?.let { lessons.deleteLesson(it.id) } }.also { if (it) taking.clear() }
    /** Moves the lesson to another day; returns the address it is found at from then on, null when it did not move or needs none. */
    fun moveTo(day: String): LessonAddress? {
        dateError = null; if (day.isEmpty() || day == date) return null
        val moved = feedback.attempt { lesson?.let { if (!lessons.setLessonDate(it.id, day)) dateError = t("lessonLive.dateTaken") } }
        return if (moved && dateError == null && at.lesson == null) at.copy(date = day) else null
    }

    fun edit(homework: Assignment, text: String) = feedback.attempt(t("lessonLive.notSaved")) { lessons.updateAssignment(homework.id, text) }
    fun edit(note: LessonNote, text: String) = feedback.attempt(t("lessonLive.notSaved")) { lessons.updateNote(lessonId(), note.id, text) }
    fun remove(homework: Assignment) { feedback.undoable(t("lessonLive.removed"), { lessons.deleteAssignment(homework.id) }) { lessons.restoreAssignment(homework) } }
    /** Taken back, the note returns to the same place. */
    fun remove(note: LessonNote, index: Int) { feedback.undoable(t("lessonLive.removed"), { lessons.removeNote(lessonId(), note.id) }) { lessons.reinsertNote(lessonId(), note, index) } }
}
