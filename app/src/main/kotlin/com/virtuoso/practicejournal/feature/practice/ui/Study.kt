package com.virtuoso.practicejournal.feature.practice.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.ui.Beside
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.CenterDialog
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.DialogButtons
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.RadioRow
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.StarMeter
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.planning.domain.SkipShape.whole
import com.virtuoso.practicejournal.feature.planning.domain.lastStudied
import com.virtuoso.practicejournal.feature.planning.domain.studied
import com.virtuoso.practicejournal.feature.practice.state.StudyChange
import com.virtuoso.practicejournal.feature.practice.state.StudyChoice
import com.virtuoso.practicejournal.feature.questions.ui.AnswersSheet
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions

/** "Practice" on a material, or on one of its sections: what it returns starts, over the page that calls this once. Closing goes back to the page. */
@Composable
fun rememberStudy(): (LibraryItem, Int?) -> Unit {
    val nav = LocalNav.current; val models = LocalPractice.current; val practicing = rememberSaveable { mutableStateOf<Int?>(null) }; val study = remember { models.study(practicing) }
    var answers by remember { mutableStateOf(false) }
    LaunchedEffect(models.resuming) { models.resuming?.let { study.resume(it); models.resuming = null } }
    study.choice?.let { ChoiceOfSections(it, { study.choice = null }, study::confirm) }
    study.change?.let { Change(it, { study.change = null }, study::makeAnother, study::changeTask) }
    study.task?.let { task -> key(task.id) {
        val questions = LocalQuestions.current; val answered by remember { questions.answers(task.itemId ?: 0) }
        PracticeMode(task, study::close, { study.finish(); nav.go(Screen.Log(task.id, fromPractice = true)) }, if (questions.shown && answered.isNotEmpty()) { { answers = true } } else null)
        if (answers) AnswersSheet(task.itemId!!, task.title) { answers = false }
    } }
    return remember(study) { { item, section -> study.start(item, section) } }
}

@Composable
private fun ChoiceOfSections(choice: StudyChoice, onClose: () -> Unit, onPractice: () -> Unit) = Sheet(t("study.title"), onClose, choice.item.title, footer = { Btn(t("study.practice"), Icons.Play, Modifier.fillMaxWidth(), enabled = choice.valid, onClick = onPractice) }) {
    if (choice.planned != null) Txt(t("study.planned"), T.sm.muted)
    Column {
        RadioRow(choice.whole, { choice.whole = true }, Modifier.fillMaxWidth()) { Txt(t("study.whole"), T.sm.medium) }
        RadioRow(!choice.whole, { choice.whole = false }, Modifier.fillMaxWidth()) { Txt(t("study.some"), T.sm.medium) }
        if (!choice.whole) choice.studied.forEach { s -> val id = s.segmentId!!
            CheckBox(id in choice.picked, { choice.pick(id, it) }, Modifier.fillMaxWidth().padding(start = 28.dp)) {
                Beside(words = { Txt(s.label, T.sm) }) { val rated = s.lastConfidence; if (rated != null) StarMeter(rated.first.toDouble()) else if (s.lastStudied == null) Txt(t("evidence.never"), T.xs.muted) }
            }
        }
    }
}
/** The proposed answer changes the task; closing the question does nothing. */
@Composable
private fun Change(change: StudyChange, onClose: () -> Unit, onAnother: () -> Unit, onChange: () -> Unit) {
    val names by LocalQuestions.current.let { models -> remember(change) { models.sections(change.item.id) } }; val words = i18n; val whole = t("study.whole")
    fun of(ids: List<Int?>) = words.list(ids.map { id -> if (id == null) whole else names.find { it.id == id }?.label ?: "—" })
    CenterDialog(t("study.changeTitle"), onClose, listOfNotNull(
        t("study.has", "task" to change.task.title, "sections" to of(change.task.plan.sectionIds().ifEmpty { listOf(null) })),
        change.changes.added.ifEmpty { null }?.let { t("study.added", "sections" to of(it)) }, change.changes.removed.ifEmpty { null }?.let { t("study.removed", "sections" to of(it)) },
    ).joinToString("\n"), footer = { DialogButtons(t("study.another"), onAnother, t("study.change"), Look.primary, onChange) }) { }
}
/** The two ways to study a material: written on the plan, or at once. */
@Composable
fun PlanOrStudy(onPlan: () -> Unit, size: Size = Size.normal, onStudy: () -> Unit) {
    Btn(t("library.plan"), Icons.ListPlus, look = Look.outline, size = size, onClick = onPlan); Btn(t("study.now"), Icons.Play, size = size, onClick = onStudy)
}
