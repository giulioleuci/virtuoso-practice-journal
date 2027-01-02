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
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.TASK_NOTES
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.orNull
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
import com.virtuoso.practicejournal.feature.lessons.domain.homeworkMatches
import com.virtuoso.practicejournal.feature.lessons.domain.isOpenAssignment
import com.virtuoso.practicejournal.feature.lessons.domain.lessonAgenda
import com.virtuoso.practicejournal.feature.lessons.domain.lessonRuleErrors
import com.virtuoso.practicejournal.feature.lessons.domain.lookBack
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.state.MaterialSearch
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.progress.domain.pieceReport
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import kotlinx.serialization.json.Json

/** Homework with the tasks planned for it. */
data class Given(val assignment: Assignment, val tasks: List<Task>) { val done get() = !isOpenAssignment(assignment, tasks) }

/** The teachers, their lessons and the homework, for the screens that show them. */
@Stable
class LessonModels(
    private val lessons: LessonRepository, private val subjectRepository: SubjectRepository, private val questions: QuestionRepository, private val library: LibraryRepository, private val sessions: SessionRepository, private val tasks: TaskRepository, private val performances: PerformanceRepository,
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

    /** The lesson of a teacher on a day; null when they are gone. */
    fun prepare(teacherId: Int, date: String) = lessons.teacher(teacherId)?.let { PrepareModel(it, date, lessons, subjectRepository, library, sessions, performances, calendar, t) }
    fun about(subjectId: Int?) = HomeworkAbout(subjectId, lessons, library, MaterialSearch(library, subjectRepository, sessions, calendar, t))
    /** The materials a homework is about; empty for a text alone. */
    fun namesOf(about: List<Picked>) = live { lessons.materialsOf(about).joinToString(", ") { (item, sections) -> nameOf(item, sections) } }
    /** A new task for a homework: what to do is its title, or goes in the notes under the materials. */
    fun taskFor(a: Assignment, subjectId: Int?) = lessons.materialsOf(a.about.orEmpty()).map { (item, sections) -> Picked(item.id, sections.map { it.id }) }.let { about ->
        TaskPrefill(subject = subjectId, items = about, title = a.text.takeIf { about.isEmpty() }, notes = a.text.takeIf { about.isNotEmpty() }?.take(TASK_NOTES), assignment = a.id)
    }
    /** The homework given in a lesson. */
    fun givenIn(lessonId: Int) = live { lessons.withTasks(lessons.assignmentsOf(listOf(lessonId))).map { (a, tasks) -> Given(a, tasks) } }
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
    fun edit(assignment: Assignment, text: String, about: List<Picked>) = feedback.attempt(t("lessonLive.notSaved")) { lessons.updateAssignment(assignment.id, text, about) }
    fun ignore(assignment: Assignment) = feedback.undoable(t("toast.ignored"), { lessons.ignoreAssignment(assignment.id, true) }) { lessons.ignoreAssignment(assignment.id, false) }
    fun restore(assignment: Assignment) = feedback.attempt(done = t("toast.restored")) { lessons.ignoreAssignment(assignment.id, false) }
    fun plan(assignment: Assignment, subjectId: Int, days: Set<String>) = feedback.attempt(done = t("assignments.created", "count" to tasksFor(assignment, days))) { lessons.planHomework(assignment, subjectId, days.sorted()) }
    /** How many tasks planning it on these days makes. */
    fun tasksFor(assignment: Assignment, days: Set<String>) = days.size * maxOf(1, lessons.materialsOf(assignment.about.orEmpty()).size)
    fun link(assignment: Assignment, taskId: Int) = feedback.attempt { lessons.linkTask(assignment.id, taskId) }
    fun deleteLesson(id: Int) = feedback.attempt(done = t("toast.lessonDeleted")) { lessons.deleteLesson(id) }
    fun deleteTeacher(id: Int) = feedback.attempt(done = t("toast.removed")) { lessons.deleteTeacher(id) }
}

private fun nameOf(item: LibraryItem, sections: List<Segment>) = item.title + if (sections.isEmpty()) "" else " · ${sections.joinToString { it.label }}"

/** What a homework of a subject can be about: what its text seems to name, and everything else to search. */
@Stable
class HomeworkAbout(subjectId: Int?, private val lessons: LessonRepository, private val library: LibraryRepository, val search: MaterialSearch) {
    init { search.filter = LibraryFilter(subjectId = subjectId) }
    private val items by live { library.active().filter { it.subjectId == subjectId } }
    private val sections by live { library.sectionsOf(items.map { it.id }.toSet()) }
    /** What the words of the library find in the text and, before it, what was `seen` there by Maestro AI: only what is not tied yet. */
    fun matches(text: String, about: List<Picked>, seen: List<Picked> = emptyList()) = (seen.filter { p -> items.any { it.id == p.item } }.mapNotNull { p -> val tied = about.find { it.item == p.item }; p.copy(sections = (tied?.sections.orEmpty() + p.sections).distinct()).takeIf { it != tied } } +
        homeworkMatches(text, items, sections, search.recent, about)).distinctBy { it.item }
    /** Null for what the library no longer has. */
    fun nameOf(picked: Picked) = lessons.materialsOf(listOf(picked)).firstOrNull()?.let { (item, sections) -> nameOf(item, sections) }
}

/** What there is to go over before a lesson. */
@Stable
class PrepareModel(val teacher: LessonRecurrence, val date: String, private val lessons: LessonRepository, private val subjects: SubjectRepository, private val library: LibraryRepository, private val sessions: SessionRepository, private val performances: PerformanceRepository, private val calendar: Calendar, private val t: Texts) {
    val subject by live { subjects[teacher.subjectId] }
    val since by live { lookBack(teacher, lessons.held(), date, calendar.today) }
    /** The most practiced first. */
    val practiced by live {
        val logged = sessions.between(since.from, calendar.today).filter { it.subjectId == teacher.subjectId }; val before = logged.mapNotNull { it.itemId }.distinct().flatMap(library::sessionsOf).filter { it.date < since.from }
        pieceReport(logged, before, library.active(), library.sections(), t("history.untitled"))
    }
    val homework by live { val all = lessons.homeworkBefore(teacher, date); all.map { (a, planned) -> Given(a, planned) } }
    val done by live { homework.count { it.done } }
    /** The performances to come with materials of the subject; none while they are switched off. */
    val upcoming by live { performances.upcoming(calendar.today, teacher.subjectId) }
    /** The summary begins with the last lesson, whose homework belongs to it. */
    val printedFrom by live { since.lesson.takeIf { since.held } ?: since.from }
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
    val teacher by live { lessons.teacher(recurrenceId) }
    val subjectId by live { given?.subjectId ?: teacher?.subjectId ?: at.subject }
    private val subject by live { subjects[subjectId]?.takeIf { it.active } }
    val date by live { given?.date ?: at.date ?: calendar.today }
    /** Today or still to come: one of the past is only corrected. */
    val current by live { date >= calendar.today }
    val today by live { date == calendar.today }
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
    /** What the homework being typed is about, kept with its text. */
    var about: List<Picked>
        get() = taking.draft("${LessonField.homework.scope}-about").orNull()?.let { Json.decodeFromString(it) } ?: emptyList()
        set(next) = taking.write("${LessonField.homework.scope}-about", if (next.isEmpty()) "" else Json.encodeToString(next))
    /** Saves the text typed in a field and empties it; one that fails stays there. */
    fun send(field: LessonField): Boolean = text(field).let { text ->
        text.isBlank() || feedback.attempt(t("lessonLive.notSaved")) { when (field) { LessonField.homework -> lessons.addAssignment(lessonId(), text, about); LessonField.notes -> lessons.addNote(lessonId(), text) } }.also { if (it) { type(field, ""); if (field == LessonField.homework) about = emptyList() } }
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

    fun edit(note: LessonNote, text: String) = feedback.attempt(t("lessonLive.notSaved")) { lessons.updateNote(lessonId(), note.id, text) }
    fun remove(homework: Assignment) { feedback.undoable(t("lessonLive.removed"), { lessons.deleteAssignment(homework.id) }) { lessons.restoreAssignment(homework) } }
    /** Taken back, the note returns to the same place. */
    fun remove(note: LessonNote, index: Int) { feedback.undoable(t("lessonLive.removed"), { lessons.removeNote(lessonId(), note.id) }) { lessons.reinsertNote(lessonId(), note, index) } }
}
