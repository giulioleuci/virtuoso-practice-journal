package com.virtuoso.practicejournal.feature.today.domain

import com.virtuoso.practicejournal.core.domain.Task

/** What can be done with a task from its menu. `log`: the first session, `logAnother`: one more. */
enum class TaskAction { details, log, openSession, logAnother, edit, move, ignore, unignore, openPiece, answers, deleteSession, delete }

/** The menu of a task, in the parts a line divides. `studied`: it has a session; `answered`: the teacher said something about its material. */
fun taskMenu(task: Task, studied: Boolean, answered: Boolean): List<List<TaskAction>> =
    listOf(
        listOfNotNull(TaskAction.details, TaskAction.log.takeIf { !task.done || !studied }, TaskAction.openSession.takeIf { studied }, TaskAction.logAnother.takeIf { task.done && studied }),
        if (task.done) emptyList() else listOf(TaskAction.edit, TaskAction.move, if (task.skipped == true) TaskAction.unignore else TaskAction.ignore),
        listOfNotNull(TaskAction.openPiece.takeIf { task.itemId != null }, TaskAction.answers.takeIf { answered }),
        listOfNotNull(TaskAction.deleteSession.takeIf { studied }, TaskAction.delete),
    ).filter { it.isNotEmpty() }
