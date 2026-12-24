package com.virtuoso.practicejournal.feature.planning.ui

import android.icu.text.ListFormatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.mergeCandidate
import com.virtuoso.practicejournal.core.domain.mergeKey
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.wholePieceReady
import com.virtuoso.practicejournal.core.domain.withHintedMethods
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tone
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.rememberSave
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.data.addRoutineMethods
import com.virtuoso.practicejournal.data.dismissMergeHint
import com.virtuoso.practicejournal.data.lastMarks
import com.virtuoso.practicejournal.data.mergeRoutineSections
import com.virtuoso.practicejournal.data.mergeSubtasks
import com.virtuoso.practicejournal.data.methodHints
import com.virtuoso.practicejournal.data.sectionsOf
import com.virtuoso.practicejournal.data.studyWhole
import com.virtuoso.practicejournal.data.updateTask
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import java.util.Locale

/** The offers for a task on a piece, read live so they follow the plan they change. `onPlan` and `onMethods` pass an accepted one on to the form around them. */
@Composable
fun PieceHints(taskId: Int, modifier: Modifier = Modifier, onMethods: (List<MethodHint>) -> Unit = {}, onPlan: (List<SegmentEntry>) -> Unit = {}) {
    val task = live(taskId) { tasks[taskId] } ?: return; val item = live(task.itemId) { library[task.itemId] } ?: return
    if (!item.kind.tempo) return
    val hints = live(task.date) { methodHints(task.date) }[task.id]
    Column(modifier, Arrangement.spacedBy(8.dp)) {
        if (hints != null) MethodsHint(task, hints, onMethods)
        if (!task.done) TogetherHint(task, item, onPlan)
    }
}

/** The last time this series or routine was studied, methods were added on the fly: offers them as the default from now on (a routine: in its pool,
 *  from tomorrow on). Gone once the plan holds them or a later run skips them. */
@Composable
fun MethodsHint(task: Task, hints: List<MethodHint>, onApplied: (List<MethodHint>) -> Unit = {}) {
    var hidden by remember { mutableStateOf(false) }
    if (task.done || hidden || hints.isEmpty()) return
    val sections = live(task.itemId) { task.itemId?.let { sectionsOf(it) }.orEmpty() }; val save = rememberSave(); val routine = task.studyRoutineId
    Row(Modifier.fillMaxWidth().clip(R4.md).background(C.primary.alpha(0.05f)).border(1.dp, C.primary.alpha(0.3f), R4.md).padding(12.dp, 8.dp), Arrangement.spacedBy(8.dp)) {
        Ic(Icons.Layers, 14.dp, C.primary, modifier = Modifier.padding(top = 2.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Txt(t("methods.hintAdded"), T.xs.medium)
            hints.forEach { hint -> Txt(listOfNotNull(if (task.plan.size > 1) entryLabel(hint, sections) else null, hint.methods.joinToString()).joinToString(": "), T.xs) }
            HintButtons(t("methods.hintApply"), { hidden = true }) {
                val applied = save {
                    db.transaction {
                        db.updateTask(task.id, repeatInSeries = routine == null) { it.copy(plan = withHintedMethods(it.plan.ifEmpty { listOf(SegmentEntry()) }, hints)) }
                        if (routine != null) db.addRoutineMethods(routine, hints, task.itemId)
                    }
                }
                if (applied) { onApplied(hints); toast(t(if (routine != null) "methods.hintAppliedRoutine" else "methods.hintApplied")) }
            }
        }
    }
}
@Composable
private fun HintButtons(apply: String, onIgnore: () -> Unit, onApply: () -> Unit) = FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
    Btn(apply, size = Size.sm, onClick = onApply); Btn(t("wholeHint.ignore"), look = Look.ghost, size = Size.sm, onClick = onIgnore)
}
@Composable
private fun Offer(text: String, title: String?, apply: String, onIgnore: () -> Unit, onApply: () -> Unit) =
    Row(Modifier.fillMaxWidth().clip(R4.md).background(Tone.success.fill).border(1.dp, Tone.success.line, R4.md).padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
        Ic(Tone.success.icon, modifier = Modifier.padding(top = 2.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { title?.let { Txt(it, T.sm.medium) }; Txt(text, T.sm); HintButtons(apply, onIgnore, onApply) }
    }

/** Once every section of the piece holds its target tempo at the confidence threshold, offers to practice the whole piece from this task on. Else,
 *  once two or more subtasks next to each other in the score do, offers the longest such run as one (a routine: in its pool, from the next day on).
 *  An offer turned down is remembered on the piece. */
@Composable
private fun TogetherHint(task: Task, item: LibraryItem, onPlan: (List<SegmentEntry>) -> Unit) {
    val sections = live(item.id) { sectionsOf(item.id) }; val latest = live(item.id) { lastMarks(null, item.id, sectionsOf(item.id).map { it.id }, "9999-12-31") }
    val routine = task.studyRoutineId?.let { id -> live(id) { studyRoutines[id]?.takeIf { it.active } } ?: return }
    val least = task.plan.firstNotNullOfOrNull { it.progression }?.minConfidence ?: 4
    if (item.wholeHintDismissed != true && wholePieceReady(sections, item.goal, latest, least)) {
        if (task.plan.sectionIds().isNotEmpty()) Offer(t("wholeHint.text", "stars" to least), null, t("wholeHint.apply"), { attempt { db.library.update(item.id) { it.copy(wholeHintDismissed = true) } } }) {
            if (attempt { db.studyWhole(task.id)?.let(onPlan) }) toast(t("wholeHint.applied"))
        }
        return
    }
    // A routine draws each section on its own: its pairs come from the pool groups holding this task's subtasks.
    val plans = if (routine == null) listOf(task.plan) else task.plan.map { "segment:${it.key}" }.toSet().let { mine ->
        routine.groups.filter { g -> g.pool.any { it.poolKey in mine } }.map { g -> g.pool.filter { it.type == PoolType.segment }.map { SegmentEntry(it.id, it.with, methods = it.methods) } }
    }
    val run = plans.firstNotNullOfOrNull { mergeCandidate(it, sections, latest, least, item.mergeHintsDismissed.orEmpty()) } ?: return
    val labels = run.map { entryLabel(it, sections).orEmpty() }; val names = "names" to sentence(labels, i18n.lang)
    Offer(t("mergeHint.text", "stars" to least), labels.joinToString(" + "), t("mergeHint.apply"), { attempt { db.dismissMergeHint(item.id, mergeKey(run)) } }) {
        if (routine != null) {
            val parts = run.map { StudyPoolEntry(PoolType.segment, it.segmentId!!, it.with, methods = it.methods) }
            if (attempt { db.mergeRoutineSections(routine.id, parts, shiftDay(maxOf(today(), task.date), 1)) }) toast(t("mergeHint.appliedNext", names))
        } else if (attempt { db.mergeSubtasks(task.id, run.map { it.key })?.let(onPlan) }) toast(t("mergeHint.applied", names))
    }
}
/** "a, b and c" in the given language. */
fun sentence(words: List<String>, lang: Lang): String = ListFormatter.getInstance(Locale.forLanguageTag(lang.locale)).format(words)
