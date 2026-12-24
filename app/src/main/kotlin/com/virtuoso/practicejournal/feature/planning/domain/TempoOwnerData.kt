package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.TempoProgressionRef
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.tempo

/** Everything a routine's or series' tempo progressions depend on. */
data class TempoOwnerData(
    val owner: TempoOwner, val rule: TempoProgressionRule?, val ruleRevision: Int, val states: List<TempoProgression>, val tasks: List<Task>, val segments: List<Segment>,
    val items: List<LibraryItem>, val observations: List<TempoObservation>,
) {
    fun state(context: TempoContext) = states.find { it.contextKey == context.contextKey }
    fun target(context: TempoContext) = segments.find { it.id == context.segmentId }?.goal ?: items.find { it.id == context.itemId }?.goal
    fun reference(state: TempoProgression) = TempoProgressionRef(state.id, state.cycle, rule!!.minConfidence, rule.minRelaxation)
    fun updates(state: TempoProgression, today: String, sourceTaskId: Int? = null) = planTempoUpdates(owner, state.context, state.tempo, state.click, reference(state), tasks, observations, segments, today, sourceTaskId)
}

data class TempoChangeRequest(val owner: TempoOwner, val context: TempoContext, val initialTempo: Tempo? = null, val sourceTaskId: Int? = null)
data class TempoView(
    val state: TempoProgression? = null, val rule: TempoProgressionRule? = null, val initial: TempoObservation? = null, val working: Tempo? = null, val evaluation: TempoEvaluation? = null,
    val evidence: TempoObservation? = null, val released: Boolean = false,
)
data class TempoPreview(
    val request: TempoChangeRequest, val current: Tempo?, val currentClick: ClickLevel?, val proposed: Tempo, val proposedClick: ClickLevel?, val updates: List<TempoPlanUpdate>, val excluded: List<TempoPlanExclusion>,
    /** All it was computed from: a preview is accepted only while this still holds. */
    private val basis: TempoOwnerData, private val initial: TempoObservation?,
)
sealed interface TempoAccepted {
    data class Applied(val state: TempoProgression, val reference: TempoProgressionRef) : TempoAccepted
    /** Something changed since the preview; `preview` is the one to show now, if any. */
    data class Stale(val preview: TempoPreview?) : TempoAccepted
}
