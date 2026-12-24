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
import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.TempoProgressionRef
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.orderSubtasks
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.scheduledOrder
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.data.TempoAccepted
import com.virtuoso.practicejournal.data.TempoChangeRequest
import com.virtuoso.practicejournal.data.TempoPreview
import com.virtuoso.practicejournal.data.acceptTempo
import com.virtuoso.practicejournal.data.previewTempo
import com.virtuoso.practicejournal.data.tempoView
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.library.ui.TempoField
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner

/** Where the tempo progression of a task stands, section by section, and the next step to review and accept. `source`: a saved session, whose results are looked at instead of the plan. */
@Composable
fun TempoSuggestions(task: Task, source: Session? = null, onStart: (TempoProgression, TempoProgressionRef) -> Unit = { _, _ -> }) = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    val owner = task.tempoOwner ?: return@Column; val entries: List<Entry> = source?.marks ?: task.plan
    val sections = live(entries.sectionIds()) { segments[entries.sectionIds()] }; val itemId = if (source == null) task.itemId else source.itemId ?: task.itemId
    val contexts = orderSubtasks(entries, if (source == null) task.scheduledOrder else null, sections, i18n.lang.code).map { resolveTempoContext(itemId, it, sections) }
    var reviewing by remember { mutableStateOf<String?>(null) }
    if (null in contexts) Txt(t("tempo.unavailable"), T.sm.muted)
    contexts.filterNotNull().distinctBy { it.contextKey }.forEach { context -> key(context.contextKey) { Progression(task, owner, context, source?.taskId, onStart, reviewing == context.contextKey) { reviewing = if (it) context.contextKey else null } } }
}
/** Whether the progression of a saved session has a next step to propose. */
@Composable
fun hasTempoOffer(task: Task, session: Session): Boolean {
    val owner = task.tempoOwner ?: return false
    return live(task, session) { val sections = segments[session.marks.sectionIds()]; session.marks.mapNotNull { resolveTempoContext(session.itemId ?: task.itemId, it, sections) }.any { c -> tempoView(owner, c).let { it.evaluation?.suggestion != null && !it.released } } }
}

@Composable
private fun Progression(task: Task, owner: TempoOwner, context: TempoContext, sourceTaskId: Int?, onStart: (TempoProgression, TempoProgressionRef) -> Unit, open: Boolean, onOpen: (Boolean) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val view = live(owner, context) { tempoView(owner, context) }; val rule = view.rule; val lang = i18n.lang
    if (rule?.enabled != true) return@Column Txt(t("tempo.disabled"), T.sm.muted)
    val evaluation = view.evaluation; val suggestion = evaluation?.suggestion; val offered = suggestion != null && !view.released; val state = view.state
    var typed by remember { mutableStateOf<Pair<Int?, NoteVal?>?>(null) }; val (bpm, note) = typed ?: view.initial?.mark?.let { it.bpm to it.noteVal } ?: (null to NoteVal.quarter)
    var preview by remember { mutableStateOf<TempoPreview?>(null) }; var message by remember { mutableStateOf<String?>(null) }; val told = remember { FocusRequester() }
    fun level(click: ClickLevel?) = t("click.${(click ?: ClickLevel.all).key}")
    fun Tempo.with(click: ClickLevel?) = if (preview?.currentClick != null || preview?.proposedClick != null) "$label · ${level(click)}" else label

    Heading((live(context.itemId) { library[context.itemId]?.title } ?: task.title) + if (context.segmentId == null) "" else " · ${live(context.members) { entryLabel(context, segments[context.members]) } ?: "—"}", T.sm.medium)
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
        TempoField(bpm, note, t("tempo.initial")) { b, n -> typed = b to n; preview = null }
    }
    view.evidence?.let { Txt(t("tempo.evidence", "tempo" to tempoLabel(it.mark.noteVal, it.mark.bpm!!), "date" to formatDate(it.date, lang, DateStyle.medium), "confidence" to it.mark.progression!!.minConfidence), T.sm) }
    val chosen = if (bpm != null && bpm in BPM_MIN..BPM_MAX && note != null) Tempo(bpm, note) else null
    if (suggestion != null || state == null && bpm != null && bpm in BPM_MIN..BPM_MAX) Btn(t("tempo.review"), look = Look.outline) {
        message = null
        attempt(t("tempo.error")) { preview = db.previewTempo(TempoChangeRequest(owner, context, chosen.takeIf { state == null && !offered }, sourceTaskId)); onOpen(true); if (preview == null) message = t("tempo.insufficient") }
    }
    val shown = preview
    if (open && shown != null) Column(Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
        Txt((shown.current?.let { "${it.with(shown.currentClick)} → " } ?: "") + shown.proposed.with(shown.proposedClick), num); counts?.let { Txt(it, T.sm) }
        Txt(t("tempo.updateCount", "count" to shown.updates.size), T.sm)
        if (shown.updates.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { shown.updates.forEach { Txt(formatDate(it.date, lang, DateStyle.long), num) } }
        if (shown.excluded.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { shown.excluded.forEach { Txt("#${it.taskId} · ${t("tempo.excluded${it.reason.name.replaceFirstChar(Char::uppercase)}")}", T.sm.muted) } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(t(if (shown.updates.isEmpty()) "tempo.saveFuture" else "tempo.apply", "count" to shown.updates.size)) {
                attempt(t("tempo.error")) { when (val result = db.acceptTempo(shown)) {
                    is TempoAccepted.Stale -> { preview = result.preview; message = t("tempo.stale") }
                    is TempoAccepted.Applied -> { if (shown.current == null) onStart(result.state, result.reference); preview = null; onOpen(false); message = t("tempo.applied") }
                } }
            }
            Btn(t("common.cancel"), look = Look.ghost) { onOpen(false) }
        }
    }
    message?.let { Txt(it, T.sm, Modifier.focusTarget(told).semantics { liveRegion = LiveRegionMode.Polite }) }
}
