package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonNote
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonSnapshot
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.ui.size
import java.util.UUID

fun Db.lessonAt(subjectId: Int, recurrenceId: Int?, date: String) = lessons.rows("{date} = ? AND {subjectId} = ? AND {recurrenceId} IS ?", date, subjectId, recurrenceId).firstOrNull()

/** The lesson of a teacher (or without one) on a day, created when it is not there yet. */
fun Db.ensureLesson(subjectId: Int, recurrence: LessonRecurrence?, date: String): Int = transaction {
    lessonAt(subjectId, recurrence?.id, date)?.id ?: lessons.add(Lesson(
        recurrenceId = recurrence?.id, subjectId = subjectId, date = date, piecesPlayed = emptyList(), piecesPlayedTitles = emptyList(), createdAt = now(),
        snapshot = LessonSnapshot(subjects[subjectId]?.name ?: "—", recurrence?.teacher, recurrence?.schedules?.firstOrNull()?.frequency),
    ))
}
/** False when another lesson already holds that day. */
fun Db.setLessonDate(id: Int, date: String): Boolean = transaction {
    val lesson = lessons[id] ?: return@transaction true
    if (lessonAt(lesson.subjectId, lesson.recurrenceId, date).let { it != null && it.id != id }) return@transaction false
    lessons.update(id) { it.copy(date = date) }
}
fun Db.deleteLesson(id: Int) = transaction { assignments.deleteWhere("{lessonId} = ?", id); lessons.delete(id) }

private fun Db.editNotes(lessonId: Int, change: (List<LessonNote>) -> List<LessonNote>) { lessons.update(lessonId) { it.copy(notes = change(it.notes)) } }
/** Returns the id of the note; null for an empty text. */
fun Db.addNote(lessonId: Int, text: String): String? = text.trim().ifEmpty { null }?.let { filled -> "${UUID.randomUUID()}".also { id -> editNotes(lessonId) { it + LessonNote(id, filled) } } }
fun Db.updateNote(lessonId: Int, noteId: String, text: String) { val filled = text.trim(); if (filled.isNotEmpty()) editNotes(lessonId) { notes -> notes.map { if (it.id == noteId) it.copy(text = filled) else it } } }
fun Db.removeNote(lessonId: Int, noteId: String) = editNotes(lessonId) { notes -> notes.filter { it.id != noteId } }
fun Db.reinsertNote(lessonId: Int, note: LessonNote, index: Int) = editNotes(lessonId) { notes -> if (notes.any { it.id == note.id }) notes else notes.toMutableList().apply { add(index.coerceAtMost(size), note) } }

/** Returns the id of the homework; 0 for an empty text. */
fun Db.addAssignment(lessonId: Int, text: String): Int = text.trim().let { if (it.isEmpty()) 0 else assignments.add(Assignment(lessonId = lessonId, text = it, createdAt = now())) }
fun Db.updateAssignment(id: Int, text: String) { val filled = text.trim(); if (filled.isNotEmpty()) assignments.update(id) { it.copy(text = filled) } }
fun Db.ignoreAssignment(id: Int, ignored: Boolean) { assignments.update(id) { it.copy(ignored = ignored) } }
fun Db.linkTask(assignmentId: Int, taskId: Int) { assignments.update(assignmentId) { it.copy(taskIds = (it.taskIds + taskId).distinct()) } }
/** Creates a task for the homework on each of `dates`. */
fun Db.planHomework(a: Assignment, subjectId: Int, dates: List<String>) = transaction { dates.forEach { linkTask(a.id, createTask(Task(date = it, subjectId = subjectId, linkType = TaskLinkType.free, title = a.text, createdAt = now()))) } }

/** Homework no task was planned for yet. A deleted task no longer counts. */
fun Db.homeworkToPlan(): List<Assignment> = assignments.rows().filter { it.ignored != true }.let { all -> val planned = tasks.active("id IN ?", all.flatMap { it.taskIds }).map { it.id }.toSet(); all.filter { a -> a.taskIds.none { it in planned } } }
