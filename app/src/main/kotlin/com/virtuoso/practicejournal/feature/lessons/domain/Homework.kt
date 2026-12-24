package com.virtuoso.practicejournal.feature.lessons.domain

import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.Task



// ---------- Homework ----------

/** Homework still to do: unplanned, or planned with at least one linked task not yet done or skipped. */
fun isOpenAssignment(a: Assignment, activeTasks: Map<Int, Task>): Boolean {
    if (a.ignored == true) return false
    val linked = a.taskIds.mapNotNull { activeTasks[it] }
    return linked.isEmpty() || linked.any { !it.done && it.skipped != true }
}

/** Homework of a teacher's past lessons still to do, oldest first. */
fun openHomework(recurrence: LessonRecurrence, assignments: List<Assignment>, lessons: List<Lesson>, tasks: List<Task>): List<Assignment> {
    val ids = lessons.filter { it.recurrenceId == recurrence.id && it.subjectId == recurrence.subjectId }.map { it.id }.toSet()
    val active = tasks.associateBy { it.id }
    return assignments.filter { it.lessonId in ids && isOpenAssignment(it, active) }.sortedBy { it.createdAt }
}
