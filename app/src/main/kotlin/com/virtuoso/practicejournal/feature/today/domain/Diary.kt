package com.virtuoso.practicejournal.feature.today.domain

import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.natural
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.feature.planning.domain.SkipCount
import com.virtuoso.practicejournal.feature.planning.domain.groupTaskOrder
import com.virtuoso.practicejournal.feature.planning.domain.routineTaskOrder

enum class DiaryOrder { routine, skipped, title, created }

/** `skips`: how often each was skipped, worked out only where the order asks for it. */
fun sortDiaryTasks(tasks: List<Task>, routines: List<StudyRoutine>, order: DiaryOrder, locale: String, skips: () -> Map<Int, SkipCount> = ::emptyMap): List<Task> {
    val byId = routines.associateBy { it.id }
    val open = compareBy<Task> { it.done }; val moment = open.thenBy { it.importance ?: TaskImportance.medium }
    /** As the editor of the routine has its groups, and the materials of each. */
    fun Comparator<Task>.thenRoutine() = thenBy { it.studyRoutineId == null }.thenBy { it.studyRoutineId ?: 0 }.thenBy { task -> byId[task.studyRoutineId]?.let { routineTaskOrder(task, it) } ?: Int.MAX_VALUE }.thenBy { task -> byId[task.studyRoutineId]?.let { groupTaskOrder(task, it) } ?: 0 }
    val by = when (order) {
        DiaryOrder.routine -> moment.thenRoutine()
        DiaryOrder.skipped -> skips().let { counts -> moment.thenByDescending { counts[it.id]?.halves ?: 0 }.thenByDescending { counts[it.id]?.whole ?: 0 } }.thenRoutine()
        DiaryOrder.title -> open.thenBy(natural(locale)) { it.title }
        DiaryOrder.created -> open
    }
    return tasks.sortedWith(by.thenBy { it.createdAt }.thenBy { it.id })
}

/** The day's tasks in order, with neighbours of the same subject gathered under one heading. */
fun diaryTaskGroups(tasks: List<Task>, routines: List<StudyRoutine>, order: DiaryOrder, locale: String, skips: () -> Map<Int, SkipCount> = ::emptyMap): List<Pair<Int, List<Task>>> =
    sortDiaryTasks(tasks, routines, order, locale, skips).fold(mutableListOf<Pair<Int, MutableList<Task>>>()) { groups, task ->
        groups.lastOrNull()?.takeIf { it.first == task.subjectId }?.second?.add(task) ?: groups.add(task.subjectId to mutableListOf(task))
        groups
    }
