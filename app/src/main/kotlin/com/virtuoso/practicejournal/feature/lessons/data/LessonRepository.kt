package com.virtuoso.practicejournal.feature.lessons.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonNote
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonSnapshot
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.ui.now
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.feature.lessons.domain.nextLessonDate
import com.virtuoso.practicejournal.feature.lessons.domain.openHomework
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.util.UUID
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put

/** Teachers and their timetable, the lessons held, and the homework given in them with the tasks planned for it. */
class LessonRepository(
    private val db: Db, private val recurrences: Table<LessonRecurrence>, private val lessons: Table<Lesson>, private val assignments: Table<Assignment>,
    private val subjects: SubjectRepository, private val tasks: TaskRepository, private val clock: Clock,
) {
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
    fun assignmentsOf(lessonIds: List<Int>): List<Assignment> = assignments.rows("{lessonId} IN ?", lessonIds)
    /** Homework of a teacher still to do, each with how many tasks were planned for it. */
    fun homeworkOf(teacher: LessonRecurrence): List<Pair<Assignment, Int>> {
        val given = assignments.rows(); val planned = tasks.active(given.flatMap { it.taskIds })
        return openHomework(teacher, given, lessons.rows(), planned).map { a -> a to planned.count { it.id in a.taskIds } }
    }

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
    fun addAssignment(lessonId: Int, text: String): Int = text.trim().let { if (it.isEmpty()) 0 else assignments.add(Assignment(lessonId = lessonId, text = it, createdAt = clock.now())) }
    fun updateAssignment(id: Int, text: String) { val filled = text.trim(); if (filled.isNotEmpty()) assignments.update(id) { it.copy(text = filled) } }
    fun ignoreAssignment(id: Int, ignored: Boolean) { assignments.update(id) { it.copy(ignored = ignored) } }
    fun linkTask(assignmentId: Int, taskId: Int) { assignments.update(assignmentId) { it.copy(taskIds = (it.taskIds + taskId).distinct()) } }
    /** Creates a task, for a homework when there is one. */
    fun createTask(task: Task, assignmentId: Int?) = db.transaction { val id = tasks.createTask(task); assignmentId?.let { linkTask(it, id) } }
    /** Creates a task for the homework on each of `dates`. */
    fun planHomework(a: Assignment, subjectId: Int, dates: List<String>) = db.transaction { dates.forEach { linkTask(a.id, tasks.createTask(Task(date = it, subjectId = subjectId, linkType = TaskLinkType.free, title = a.text, createdAt = clock.now()))) } }

    /** Homework no task was planned for yet. A deleted task no longer counts. */
    fun homeworkToPlan(): List<Assignment> = assignments.rows().filter { it.ignored != true }.let { all -> val planned = tasks.active(all.flatMap { it.taskIds }).map { it.id }.toSet(); all.filter { a -> a.taskIds.none { it in planned } } }
    fun deleteAssignment(id: Int) = assignments.delete(id)
    /** Puts back a homework just deleted. */
    fun restoreAssignment(assignment: Assignment) { assignments.put(assignment) }
}
