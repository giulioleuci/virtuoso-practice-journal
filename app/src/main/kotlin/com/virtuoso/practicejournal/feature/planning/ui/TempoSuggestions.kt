package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.TempoProgressionRef
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.library.ui.TempoField
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner

/** Where the tempo progression of a task stands, section by section, and the next step to review and accept. `source`: a saved session, whose results are looked at instead of the plan. */
@Composable
fun TempoSuggestions(task: Task, source: Session? = null, onStart: (TempoProgression, TempoProgressionRef) -> Unit = { _, _ -> }) = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    val owner = task.tempoOwner ?: return@Column; val models = LocalPlanning.current; val contexts by remember(task, source) { models.tempoContexts(task, source) }
    var reviewing by remember { mutableStateOf<String?>(null) }
    if (null in contexts) Txt(t("tempo.unavailable"), T.sm.muted)
    contexts.filterNotNull().distinctBy { it.contextKey }.forEach { context -> key(context.contextKey) { Progression(task, owner, context, source?.taskId, onStart, reviewing == context.contextKey) { reviewing = if (it) context.contextKey else null } } }
}
/** Whether the progression of a saved session has a next step to propose. */
@Composable
fun hasTempoOffer(task: Task, session: Session): Boolean { val models = LocalPlanning.current; return remember(task, session) { models.hasTempoOffer(task, session) }.value }

@Composable
private fun Progression(task: Task, owner: TempoOwner, context: TempoContext, sourceTaskId: Int?, onStart: (TempoProgression, TempoProgressionRef) -> Unit, open: Boolean, onOpen: (Boolean) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val models = LocalPlanning.current; val model = remember(owner, context) { models.tempoStep(owner, context, sourceTaskId) }; val view = model.view; val rule = view.rule; val lang = i18n.lang
    if (rule?.enabled != true) return@Column Txt(t("tempo.disabled"), T.sm.muted)
    val evaluation = view.evaluation; val suggestion = evaluation?.suggestion; val offered = suggestion != null && !view.released; val state = view.state
    val preview = model.preview; val message = model.message; val told = remember { FocusRequester() }
    fun level(click: ClickLevel?) = t("click.${(click ?: ClickLevel.all).key}")
    fun Tempo.with(click: ClickLevel?) = if (preview?.currentClick != null || preview?.proposedClick != null) "$label · ${level(click)}" else label

    Heading((model.title ?: task.title) + model.section?.let { " · $it" }.orEmpty(), T.sm.medium)
    if (context.layers.isNotEmpty()) Txt(context.layers.joinToString(), T.sm.muted)
    val window = rule.window; val num = T.sm.num
    val counts = evaluation?.let { t("tempo.counts", "successes" to if (window == null) it.trailingSuccesses else it.successes, "evaluated" to if (window == null) it.evaluated else minOf(window, it.evaluated), "required" to rule.successes) + if (window == null) "" else " · ${t("tempo.windowSize", "count" to window)}" }
    val working = state?.tempo ?: view.working.takeIf { offered }
    if (working != null) {
        Txt("${t("tempo.working")}: ${working.label}" + if (state?.click == null || state.click == ClickLevel.all) "" else " · ${level(state.click)}", num); counts?.let { Txt(it, T.sm.muted) }
        if (view.released) Txt(t("tempo.released"), T.sm.medium)
        else if (suggestion != null) Txt("${t(if (suggestion.increase) "tempo.increase" else "tempo.decrease")}: ${suggestion.click?.let { level(it) } ?: suggestion.tempo.label}" + if (suggestion.increase) "" else " · ${t("tempo.failureCount", "count" to evaluation.trailingFailures)}", num)
        if (evaluation?.outOfRange == true) Txt(t("tempo.blocked"), T.sm)
        if (!view.released && (evaluation?.evaluated ?: 0) == 0) Txt(t("tempo.emptyCycle"), T.sm.muted)
    } else {
        view.initial?.let { Txt(t("tempo.source", "tempo" to tempoLabel(it.mark.noteVal, it.mark.bpm!!), "date" to formatDate(it.date, lang, DateStyle.medium), "confidence" to it.mark.confidence!!), T.sm.muted) }; counts?.let { Txt(it, T.sm.muted) }
        TempoField(model.bpm, model.note, t("tempo.initial"), model::type)
    }
    view.evidence?.let { Txt(t("tempo.evidence", "tempo" to tempoLabel(it.mark.noteVal, it.mark.bpm!!), "date" to formatDate(it.date, lang, DateStyle.medium), "confidence" to it.mark.progression!!.minConfidence), T.sm) }
    if (model.canReview) Btn(t("tempo.review"), look = Look.outline) { if (model.review()) onOpen(true) }
    if (open && preview != null) Column(Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
        Txt((preview.current?.let { "${it.with(preview.currentClick)} → " } ?: "") + preview.proposed.with(preview.proposedClick), num); counts?.let { Txt(it, T.sm) }
        Txt(t("tempo.updateCount", "count" to preview.updates.size), T.sm)
        if (preview.updates.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { preview.updates.forEach { Txt(formatDate(it.date, lang, DateStyle.long), num) } }
        if (preview.excluded.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { preview.excluded.forEach { Txt("#${it.taskId} · ${t("tempo.excluded${it.reason.name.replaceFirstChar(Char::uppercase)}")}", T.sm.muted) } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(t(if (preview.updates.isEmpty()) "tempo.saveFuture" else "tempo.apply", "count" to preview.updates.size)) {
                model.accept()?.let { if (preview.current == null) onStart(it.state, it.reference); onOpen(false) }
            }
            Btn(t("common.cancel"), look = Look.ghost) { onOpen(false) }
        }
    }
    message?.let { Txt(it, T.sm, Modifier.focusTarget(told).semantics { liveRegion = LiveRegionMode.Polite }) }
}
