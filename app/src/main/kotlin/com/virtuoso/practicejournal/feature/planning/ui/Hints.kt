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
import com.virtuoso.practicejournal.core.domain.MethodHint
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.task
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
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.planning.state.OffersModel
import com.virtuoso.practicejournal.feature.planning.state.TogetherOffer
import java.util.Locale

/** The offers for a task on a piece, read live so they follow the plan they change. `onPlan` and `onMethods` pass an accepted one on to the form around them. */
@Composable
fun PieceHints(taskId: Int, modifier: Modifier = Modifier, onMethods: (List<MethodHint>) -> Unit = {}, onPlan: (List<SegmentEntry>) -> Unit = {}) {
    val models = LocalPlanning.current; val model = remember(taskId) { models.offers(taskId) }; val task = model.task ?: return; val methods = model.methods; val together = model.together
    if (methods != null || together != null) Column(modifier, Arrangement.spacedBy(8.dp)) {
        if (methods != null) MethodsHint(task, methods, onMethods)
        if (together != null) TogetherHint(model, together, onPlan)
    }
}

/** Offers the methods added on the fly the last time as the default from now on. Gone once the plan holds them or a later run skips them. */
@Composable
fun MethodsHint(task: Task, hints: List<MethodHint>, onApplied: (List<MethodHint>) -> Unit = {}) {
    var hidden by remember { mutableStateOf(false) }
    if (task.done || hidden || hints.isEmpty()) return
    val models = LocalPlanning.current; val sections by remember(task.itemId) { models.sectionsOf(task.itemId) }
    Row(Modifier.fillMaxWidth().clip(R4.md).background(C.primary.alpha(0.05f)).border(1.dp, C.primary.alpha(0.3f), R4.md).padding(12.dp, 8.dp), Arrangement.spacedBy(8.dp)) {
        Ic(Icons.Layers, 14.dp, C.primary, modifier = Modifier.padding(top = 2.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Txt(t("methods.hintAdded"), T.xs.medium)
            hints.forEach { hint -> Txt(listOfNotNull(if (task.plan.size > 1) entryLabel(hint, sections) else null, hint.methods.joinToString()).joinToString(": "), T.xs) }
            HintButtons(t("methods.hintApply"), { hidden = true }) { if (models.applyMethods(task, hints)) { hidden = true; onApplied(hints) } }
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

/** The whole piece, or a run of neighbouring sections, offered as one from now on. */
@Composable
private fun TogetherHint(model: OffersModel, offer: TogetherOffer, onPlan: (List<SegmentEntry>) -> Unit) {
    val accept = { model.accept(offer)?.let(onPlan); Unit }; val ignore = { model.dismiss(offer); Unit }
    if (offer.run == null) Offer(t("wholeHint.text", "stars" to offer.least), null, t("wholeHint.apply"), ignore, accept)
    else Offer(t("mergeHint.text", "stars" to offer.least), offer.labels.joinToString(" + "), t("mergeHint.apply"), ignore, accept)
}
