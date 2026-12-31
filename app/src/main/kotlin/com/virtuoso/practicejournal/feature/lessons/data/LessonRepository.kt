package com.virtuoso.practicejournal.feature.lessons.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonNote
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonSnapshot
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Refused
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.TASK_NOTES
import com.virtuoso.practicejournal.core.domain.TASK_TITLE
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.feature.lessons.domain.isOpenAssignment
import com.virtuoso.practicejournal.feature.lessons.domain.nextLessonDate
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.MaterialUser
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.bulkTasks
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.util.UUID
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put

/** Teachers and their timetable, the lessons held, and the homework given in them with the tasks planned for it. */
class LessonRepository(
    private val db: Db, private val recurrences: Table<LessonRecurrence>, private val lessons: Table<Lesson>, private val assignments: Table<Assignment>,
    private val subjects: SubjectRepository, private val library: LibraryRepository, private val tasks: TaskRepository, private val clock: Clock,
) : MaterialUser {
    fun teachers(): List<LessonRecurrence> = recurrences.active()
    fun teacher(id: Int?): LessonRecurrence? = recurrences[id]?.takeIf { it.active }
    /** Saves a teacher, new or not. */
    fun saveTeacher(teacher: LessonRecurrence) { recurrences.put(if (teacher.id == 0) teacher.copy(createdAt = clock.now()) else teacher) }
    fun deleteTeacher(id: Int) = recurrences.delete(id)
    /** The earliest lesson of a subject after a day (or from today on), logged or planned. */
    fun nextLesson(subjectId: Int, after: String?): String? = nextLessonDate(teachers(), subjectId, after, lessons.rows(), clock.today())

    operator fun get(id: Int?): Lesson? = lessons[id]
    operator fun get(ids: List<Int>): List<Lesson> = lessons[ids]
    fun all(): List<Lesson> = lessons.rows()
    /** The latest first. */
    fun held(): List<Lesson> = lessons.rows(order = "{date} DESC, {createdAt} DESC")
    fun assignments(): List<Assignment> = assignments.rows()
    fun assignment(id: Int): Assignment? = assignments[id]
    fun assignmentsOf(lessonIds: List<Int>): List<Assignment> = assignments.rows("{lessonId} IN ?", lessonIds)
    /** Homework to go over with a teacher on a day, each with its tasks: what the lesson before gave, done or not, and what is still open from the earlier ones. */
    fun homeworkBefore(teacher: LessonRecurrence, date: String): List<Pair<Assignment, List<Task>>> {
        val held = lessons.rows().filter { it.recurrenceId == teacher.id && it.subjectId == teacher.subjectId && it.date < date }; val last = held.maxByOrNull { it.date }?.id
        val given = assignmentsOf(held.map { it.id }).filter { it.ignored != true }.sortedBy { it.createdAt }
        return withTasks(given).filter { (a, tasks) -> a.lessonId == last || isOpenAssignment(a, tasks) }
    }
    /** Each homework with the tasks planned for it, one deleted no longer counting; of a series, its first day. */
    fun withTasks(all: List<Assignment>): List<Pair<Assignment, List<Task>>> {
        val single = tasks.active(all.flatMap { it.taskIds }).associateBy { it.id }; val first = tasks.firstOf(all.flatMap { it.seriesIds.orEmpty() }).associateBy { it.seriesId }
        return all.map { a -> a to a.taskIds.mapNotNull(single::get) + a.seriesIds.orEmpty().mapNotNull(first::get) }
    }
    /** What a homework is about, without what the library no longer has. */
    fun materialsOf(about: List<Picked>): List<Pair<LibraryItem, List<Segment>>> = about.mapNotNull { p -> library[p.item]?.takeIf { it.active }?.let { item -> item to library.sections(p.sections).filter { it.active } } }

    fun lessonAt(subjectId: Int, recurrenceId: Int?, date: String) = lessons.rows("{date} = ? AND {subjectId} = ? AND {recurrenceId} IS ?", date, subjectId, recurrenceId).firstOrNull()

    /** The lesson of a teacher (or without one) on a day, created when it is not there yet. */
    fun ensureLesson(subjectId: Int, recurrence: LessonRecurrence?, date: String): Int = db.transaction {
        lessonAt(subjectId, recurrence?.id, date)?.id ?: lessons.add(Lesson(
            recurrenceId = recurrence?.id, subjectId = subjectId, date = date, piecesPlayed = emptyList(), piecesPlayedTitles = emptyList(), createdAt = clock.now(),
            snapshot = LessonSnapshot(subjects[subjectId]?.name ?: "—", recurrence?.teacher, recurrence?.schedules?.firstOrNull()?.frequency),
        ))
    }
    /** False when another lesson already holds that day. */
    fun setLessonDate(id: Int, date: String): Boolean = db.transaction {
        val lesson = lessons[id] ?: return@transaction true
        if (lessonAt(lesson.subjectId, lesson.recurrenceId, date).let { it != null && it.id != id }) return@transaction false
        lessons.update(id) { it.copy(date = date) }
    }
    fun deleteLesson(id: Int) = db.transaction { assignments.deleteWhere("{lessonId} = ?", id); lessons.delete(id) }

    private fun editNotes(lessonId: Int, change: (List<LessonNote>) -> List<LessonNote>) { lessons.update(lessonId) { it.copy(notes = change(it.notes)) } }
    /** Returns the id of the note; null for an empty text. */
    fun addNote(lessonId: Int, text: String): String? = text.trim().ifEmpty { null }?.let { filled -> "${UUID.randomUUID()}".also { id -> editNotes(lessonId) { it + LessonNote(id, filled) } } }
    fun updateNote(lessonId: Int, noteId: String, text: String) { val filled = text.trim(); if (filled.isNotEmpty()) editNotes(lessonId) { notes -> notes.map { if (it.id == noteId) it.copy(text = filled) else it } } }
    fun removeNote(lessonId: Int, noteId: String) = editNotes(lessonId) { notes -> notes.filter { it.id != noteId } }
    fun reinsertNote(lessonId: Int, note: LessonNote, index: Int) = editNotes(lessonId) { notes -> if (notes.any { it.id == note.id }) notes else notes.toMutableList().apply { add(index.coerceAtMost(size), note) } }

    /** Returns the id of the homework; 0 for an empty text. */
    fun addAssignment(lessonId: Int, text: String, about: List<Picked> = emptyList()): Int = text.trim().let { if (it.isEmpty()) 0 else assignments.add(Assignment(lessonId = lessonId, text = it, about = about.ifEmpty { null }, createdAt = clock.now())) }
    fun updateAssignment(id: Int, text: String, about: List<Picked>) { val filled = text.trim(); if (filled.isNotEmpty()) assignments.update(id) { it.copy(text = filled, about = about.ifEmpty { null }) } }
    fun ignoreAssignment(id: Int, ignored: Boolean) { assignments.update(id) { it.copy(ignored = ignored) } }
    fun linkTask(assignmentId: Int, taskId: Int) { assignments.update(assignmentId) { it.copy(taskIds = (it.taskIds + taskId).distinct()) } }
    /** Creates tasks, for a homework when there is one; returns their ids. */
    fun createTasks(all: List<Task>, assignmentId: Int?): List<Int> = db.transaction { all.map(tasks::createTask).also { made -> if (assignmentId != null) assignments.update(assignmentId) { it.copy(taskIds = it.taskIds + made) } } }
    /** Ties a homework to what it is `about` and creates its tasks; returns what takes both back. */
    fun planHomework(a: Assignment, about: List<Picked>, all: List<Task>): () -> Unit = db.transaction {
        val before = assignments[a.id] ?: throw Refused("errors.couldNotSave"); updateAssignment(a.id, before.text, about); val made = createTasks(all, a.id);
        { db.transaction { tasks.removeTasks(made); assignments.put(before) } }
    }
    fun createSeries(all: List<Series>, assignmentId: Int?): List<Int> = db.transaction { all.map(tasks::createSeries).also { made -> if (assignmentId != null) assignments.update(assignmentId) { it.copy(seriesIds = it.seriesIds.orEmpty() + made) } } }
    /** Creates a task for the homework on each of `dates`, for each material it is about: what to do is then in the notes. */
    fun planHomework(a: Assignment, subjectId: Int, dates: List<String>) = db.transaction {
        val about = materialsOf(a.about.orEmpty()); val sections = about.flatMap { it.second }
        createTasks(dates.flatMap { date ->
            if (about.isEmpty()) listOf(Task(date = date, subjectId = subjectId, linkType = TaskLinkType.free, title = a.text.take(TASK_TITLE)))
            else bulkTasks(about.map { it.first }, sections, sections.map { it.id }, date, null).map { it.copy(executionNotes = a.text.take(TASK_NOTES)) }
        }, a.id)
    }

    /** Homework no task was planned for yet. A deleted task no longer counts. */
    fun homeworkToPlan(): List<Assignment> = assignments.rows().filter { it.ignored != true }.let(::withTasks).filter { (_, tasks) -> tasks.isEmpty() }.map { it.first }
    fun deleteAssignment(id: Int) = assignments.delete(id)
    /** Puts back a homework just deleted. */
    fun restoreAssignment(assignment: Assignment) { assignments.put(assignment) }

    /** Changes what is said of a material wherever homework is about it; returns the homework as it was. */
    private fun retarget(itemId: Int, change: (Picked) -> Picked?): List<Assignment> = assignments.rows("{about} IS NOT NULL").filter { a -> a.about!!.any { it.item == itemId } }.also { all ->
        assignments.putAll(all.map { a -> a.copy(about = a.about!!.mapNotNull { if (it.item == itemId) change(it) else it }.ifEmpty { null }) })
    }
    override fun sectionsRemoved(item: LibraryItem, segmentIds: Set<Int>) { retarget(item.id) { it.copy(sections = it.sections - segmentIds) } }
    override fun forget(itemId: Int, segmentIds: Set<Int>): () -> Unit { val before = retarget(itemId) { null }; return { assignments.putAll(before) } }
}
