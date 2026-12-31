package com.virtuoso.practicejournal.feature.today.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.nearDate
import com.virtuoso.practicejournal.core.domain.sessionLabel
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.ui.Beside
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.MenuRule
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.feature.maestro.ui.AdviceSheet
import com.virtuoso.practicejournal.feature.maestro.ui.LocalMaestro
import com.virtuoso.practicejournal.feature.planning.ui.DeleteTask
import com.virtuoso.practicejournal.feature.questions.ui.AnswersSheet
import com.virtuoso.practicejournal.feature.today.domain.TaskAction
import com.virtuoso.practicejournal.feature.today.state.TaskActions
import com.virtuoso.practicejournal.feature.today.state.TaskDetail
import kotlin.math.roundToInt

private val TaskAction.look: Pair<String, Char> get() = when (this) {
    TaskAction.details -> "task.details" to Icons.Info
    TaskAction.advice -> "maestro.askTask" to Icons.Lightbulb
    TaskAction.log -> "rate.logResults" to Icons.BookPlus
    TaskAction.openSession -> "toast.openSession" to Icons.NotebookText
    TaskAction.logAnother -> "task.logAnother" to Icons.BookPlus
    TaskAction.moveToday -> "task.toToday" to Icons.CalendarClock
    TaskAction.edit -> "common.edit" to Icons.Pencil
    TaskAction.openSeries -> "task.openSeries" to Icons.RefreshCw
    TaskAction.openRoutine -> "task.openRoutine" to Icons.Layers
    TaskAction.move -> "task.toTomorrow" to Icons.ArrowRightCircle
    TaskAction.unignore -> "diary.unignore" to Icons.RotateCcw
    TaskAction.finish -> "task.finish" to Icons.Flag
    TaskAction.openPiece -> "task.openPiece" to Icons.BookMarked
    TaskAction.answers -> "teacherAnswers.openLabel" to Icons.MessageSquareQuote
    TaskAction.deleteSession -> "session.delete" to Icons.Trash
    TaskAction.delete -> "task.delete" to Icons.Trash
}

/** Everything that can be done with a task, behind its three dots. The page draws [TaskDialogs] of the same `actions`. */
@Composable
fun TaskMenu(task: Task, actions: TaskActions, planning: Boolean = false) = MenuButton("${t("common.more")}: ${task.title}") { close ->
    val nav = LocalNav.current; val maestro = LocalMaestro.current
    remember { actions.menu(task, planning) }.forEachIndexed { i, part ->
        if (i > 0) MenuRule()
        part.forEach { action -> val (words, icon) = action.look; MenuItem(t(words, "name" to maestro.name), icon, action == TaskAction.deleteSession || action == TaskAction.delete) {
            close()
            when (action) {
                TaskAction.details -> actions.reading = task.id
                TaskAction.advice -> actions.advice = maestro.advice(task)
                TaskAction.log, TaskAction.logAnother -> nav.go(Screen.Log(task.id))
                TaskAction.openSession -> actions.latest(task)?.let { nav.go(Screen.OneSession(it.id)) }
                TaskAction.moveToday -> actions.moveToday(task)
                TaskAction.edit -> nav.go(Screen.EditTask(task.id))
                TaskAction.openSeries -> nav.go(Screen.EditSeries(task.seriesId!!))
                TaskAction.openRoutine -> nav.go(Screen.Routine(task.studyRoutineId!!))
                TaskAction.move -> actions.move(task)
                TaskAction.unignore -> actions.unignore(task)
                TaskAction.finish -> actions.finish(task)
                TaskAction.openPiece -> nav.go(Screen.Item(task.itemId!!))
                TaskAction.answers -> actions.answers = task
                TaskAction.deleteSession -> actions.askSession(task)
                TaskAction.delete -> actions.deletion.delete(task)
            }
        } }
    }
}

/** What `actions` opens over the page: the detail of a task, the teacher's answers, the questions before deleting. */
@Composable
fun TaskDialogs(actions: TaskActions, onPractice: (Int) -> Unit) {
    actions.detail?.let { TaskSheet(it, { actions.reading = null }, onPractice) }
    actions.answers?.let { task -> AnswersSheet(task.itemId!!, task.title) { actions.answers = null } }
    actions.advice?.let { AdviceSheet(it, { actions.advice = null }, onPractice) }
    DeleteTask(actions.deletion)
    actions.deletingSession?.let { ask ->
        val s = ask.session; val today = today()
        val what = listOfNotNull(nearDate(s.date, i18n.lang, today).replaceFirstChar(Char::uppercase), s.durationMs?.let { t("practice.breakMinutes", "count" to (it / 60000.0).roundToInt()) }, meanConfidence(s.marks)?.let { confidenceLabel(it, i18n.lang) }).joinToString(" · ")
        ConfirmDialog(t("task.deleteSessionTitle"), listOfNotNull(what, if (ask.clips > 0) t("audio.deleteSessionClips", "count" to ask.clips) else null, if (ask.reopens) t("task.reopens") else null, t("tasks.cannotBeUndone")).joinToString("\n"), { actions.deletingSession = null }) { actions.deleteSession() }
    }
}

/** What a task asks for, to read before starting. */
@Composable
private fun TaskSheet(detail: TaskDetail, onClose: () -> Unit, onPractice: (Int) -> Unit) {
    val nav = LocalNav.current; val task = detail.task; val last = detail.last
    Sheet(task.title, onClose, listOfNotNull(detail.subject, detail.routine?.let { "${t("diary.routine")}: $it" }).joinToString(" · "), footer = {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
            if (!task.done) Btn(t("common.edit"), look = Look.outline) { onClose(); nav.go(Screen.EditTask(task.id)) }
            if (!task.done) Btn(t("study.practice"), Icons.Play) { onClose(); onPractice(task.id) }
            else if (last != null) Btn(t("toast.openSession")) { onClose(); nav.go(Screen.OneSession(last.id)) }
            else Btn(t("rate.logResults"), Icons.BookPlus) { onClose(); nav.go(Screen.Log(task.id)) }
        }
    }) {
        val part = @Composable { title: String, content: @Composable () -> Unit -> Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { Txt(title, T.xs.medium.muted); content() } }
        if (detail.lines.isNotEmpty()) part(t("task.toStudy")) { detail.lines.forEach { line -> Beside(words = { Txt(line.name, T.sm) }) { line.tempo?.let { Txt(it, T.sm.num.muted) } } } }
        if (detail.methods.isNotEmpty()) part(t("methods.title")) { Txt(detail.methods.joinToString(), T.sm) }
        task.executionNotes?.let { part(t("task.notes")) { Txt(it, T.sm) } }
        last?.let { s -> val day = nearDate(s.date, i18n.lang, today()).replaceFirstChar(Char::uppercase); val results = sessionLabel(s.marks, i18n.lang)
            if (task.done) part(day) { Txt(results.ifEmpty { "—" }, T.sm.num) } else part(t("task.lastTime")) { Txt(listOf(day, results).filter { it.isNotEmpty() }.joinToString(" · "), T.sm.num) } }
    }
}
