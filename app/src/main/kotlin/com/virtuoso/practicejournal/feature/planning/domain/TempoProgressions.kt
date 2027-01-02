package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.StepKind
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoIncreaseBase
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.TempoProgressionRef
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.TempoStep
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.inheritMark
import com.virtuoso.practicejournal.core.domain.isFasterThan
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.lessClick
import com.virtuoso.practicejournal.core.domain.moreClick
import com.virtuoso.practicejournal.core.domain.partResults
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.rank
import com.virtuoso.practicejournal.core.domain.slowest
import com.virtuoso.practicejournal.core.domain.speed
import com.virtuoso.practicejournal.core.domain.stepTempo
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.tempo
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonArray

data class TempoObservation(val sessionId: Int, val taskId: Int?, val date: String, val createdAt: Long, val context: TempoContext, val mark: SegmentMark)
data class TempoSuggestion(val increase: Boolean, val tempo: Tempo, val click: ClickLevel? = null, val afterSuccesses: Boolean)
data class TempoEvaluation(
    val evaluated: Int = 0, val successes: Int = 0, val trailingSuccesses: Int = 0, val trailingFailures: Int = 0, val suggestion: TempoSuggestion? = null,
    val beatsPerBar: Int? = null, val outOfRange: Boolean = false,
)
data class TempoPlanUpdate(val taskId: Int, val date: String, val plan: List<SegmentEntry>)
enum class ExclusionReason { source, studied, customized, closed, past }
data class TempoPlanExclusion(val taskId: Int, val date: String, val reason: ExclusionReason)
data class TempoStart(val source: TempoObservation, val tempo: Tempo, val evaluation: TempoEvaluation)

/** Stored with every progression, so it must never change. A group appends its sections: keys stored before groups existed stay valid. */
val TempoContext.contextKey: String get() = buildJsonArray {
    add(itemId)
    add(segmentId?.let(::JsonPrimitive) ?: JsonNull)
    addJsonArray { layers.distinct().sorted().forEach { add(it) } }
    addJsonArray { techniques.distinct().sorted().forEach { add(it) } }
    if (!with.isNullOrEmpty()) addJsonArray { with.sorted().forEach { add(it) } }
}.toString()

/** What a progression on `entry` is about: its material, sections, aspects and techniques; null without a material. */
fun resolveTempoContext(taskItemId: Int?, entry: Entry, segments: List<Segment>): TempoContext? {
    val segment = entry.segmentId?.let { id -> segments.find { it.id == id } }
    val itemId = segment?.itemId ?: ((entry as? SegmentMark)?.itemId ?: taskItemId).takeIf { entry.segmentId == null } ?: return null
    if (segment != null && taskItemId != null && segment.itemId != taskItemId) return null
    return TempoContext(itemId, entry.segmentId, entry.with?.ifEmpty { null }, entry.layers, entry.techniques)
}

/** The series or routine a task comes from. */
val Task.tempoOwner get() = studyRoutineId?.let { TempoOwner(OwnerKind.routine, it) } ?: seriesId?.let { TempoOwner(OwnerKind.recurrence, it) }

/** Confident enough and, when the rule counts relaxation, loose enough. */
private data class Bar(val minConfidence: Int, val minRelaxation: Int? = null) {
    fun clearedBy(mark: SegmentMark) = (mark.confidence ?: 0) >= minConfidence && (minRelaxation == null || (mark.relaxation ?: 0) >= minRelaxation)
}
private val TempoProgressionRule.bar get() = Bar(minConfidence, minRelaxation)
private val Tempo?.valid get() = this != null && bpm in BPM_MIN..BPM_MAX

private fun qualified(o: TempoObservation, context: TempoContext, bar: Bar) =
    o.mark.isClean && o.context.contextKey == context.contextKey && o.mark.tempo.valid && o.mark.confidence.let { it != null && it <= 5 } && bar.clearedBy(o.mark)

private fun List<TempoObservation>.ordered() = sortedWith(compareBy({ it.date }, { it.createdAt }, { it.sessionId }))

/** Where a progression on `context` starts: its latest result that clears the rule among `own`, else what its sections pass on
 *  from `all` (merged sections or the whole piece not yet studied as such). */
fun initialTempo(context: TempoContext, own: List<TempoObservation>, rule: TempoProgressionRule, all: List<TempoObservation> = own): TempoObservation? =
    own.ordered().lastOrNull { qualified(it, context, rule.bar) } ?: inheritedStart(context, all)

/** Sections merged into one subtask, or the whole piece, with no result of their own start from their sections' latest results:
 *  the slowest tempo reached, at the lowest confidence. */
fun inheritedStart(context: TempoContext, observations: List<TempoObservation>): TempoObservation? {
    val own = context.contextKey
    val inside = observations.ordered().filter { it.context.itemId == context.itemId && it.mark.isClean && it.context.contextKey != own && it.mark.tempo.valid }
    val parts = partResults(context, inside) { it.context }.ifEmpty { return null }
    return slowest(parts) { it.mark.bpm to it.mark.noteVal }.copy(context = context, mark = inheritMark(context, parts.map { it.mark }))
}

fun targetEvidence(state: TempoProgression, observations: List<TempoObservation>, target: Tempo): TempoObservation? = observations.ordered().lastOrNull { o ->
    val ref = o.mark.progression
    ref?.id == state.id && qualified(o, state.context, Bar(ref.minConfidence, ref.minRelaxation)) && o.mark.tempo!!.speed >= target.speed
}

private fun SegmentMark.aimedAt(tempo: Tempo) = target.valid && target!!.speed == tempo.speed

fun evaluateTempoProgression(rule: TempoProgressionRule, state: TempoProgression, observations: List<TempoObservation>, cycleStartDate: String, target: Tempo?): TempoEvaluation =
    evaluate(rule, state.context, state.tempo, state.click, observations, target) { o ->
        o.mark.progression?.id == state.id && o.mark.progression.cycle == state.cycle && o.date >= cycleStartDate && o.mark.aimedAt(state.tempo)
    }

fun evaluateInitialProgression(rule: TempoProgressionRule, context: TempoContext, observations: List<TempoObservation>, target: Tempo?): TempoStart? {
    val untracked = observations.filter { it.mark.progression == null }
    val source = initialTempo(context, untracked, rule, observations) ?: return null
    val tempo = source.mark.tempo!!
    // A confident performance is evidence at the starting tempo even when the plan aimed higher.
    return TempoStart(source, tempo, evaluate(rule, context, tempo, null, untracked, target) { (_, _, _, _, _, mark) ->
        mark.aimedAt(tempo) || (rule.bar.clearedBy(mark) && mark.tempo!!.speed >= tempo.speed)
    })
}

private fun evaluate(
    rule: TempoProgressionRule, context: TempoContext, tempo: Tempo, click: ClickLevel?, observations: List<TempoObservation>, target: Tempo?, eligible: (TempoObservation) -> Boolean,
): TempoEvaluation {
    if (!rule.enabled) return TempoEvaluation()
    val evaluable = observations.ordered().filter { qualified(it, context, Bar(1)) && eligible(it) }.distinctBy { it.sessionId }
    val successes = evaluable.map { rule.bar.clearedBy(it.mark) && it.mark.tempo!!.speed >= tempo.speed && it.mark.click.rank >= click.rank }
    val result = TempoEvaluation(
        successes.size, (rule.window?.let { successes.takeLast(it) } ?: successes).count { it }, successes.takeLastWhile { it }.size, successes.takeLastWhile { !it }.size,
        beatsPerBar = evaluable.lastOrNull()?.mark?.beatsPerBar,
    )
    val reduce = rule.decrease != null && result.trailingFailures >= rule.decrease.failures
    if (!reduce && (if (rule.window == null) result.trailingSuccesses else result.successes) < rule.successes) return result
    // On the ladder a failure steps the click back, never the tempo.
    if (reduce && click.rank > 0) return result.copy(suggestion = TempoSuggestion(false, tempo, moreClick(click, result.beatsPerBar), false))
    val lastSuccess = evaluable.getOrNull(successes.lastIndexOf(true))?.mark?.tempo
    val next = if (reduce) stepTempo(tempo, rule.decrease.step, false)
        else if (rule.increase.kind == StepKind.percent && lastSuccess != null) percentIncrease(rule.increase, tempo.noteVal, lastSuccess, target)
        else stepTempo(tempo, rule.increase, true)
    return if (next == null) result.copy(outOfRange = true) else result.copy(suggestion = TempoSuggestion(!reduce, next, afterSuccesses = !reduce))
}

private fun percentIncrease(step: TempoStep, unit: NoteVal, lastSuccess: Tempo, target: Tempo?): Tempo? {
    val reached = lastSuccess.inUnits(unit)
    val base = when {
        target == null || step.base == TempoIncreaseBase.reached -> reached
        step.base == TempoIncreaseBase.target -> target.inUnits(unit)
        else -> (target.inUnits(unit) - reached).coerceAtLeast(0.0)
    }
    return stepTempo(reached, unit, step, true, base, target)
}

/** The target tempo is a ceiling: once reached, an increase climbs the click ladder instead (only with `releaseClick`), and a tempo increase never overshoots it. */
fun capAtTarget(evaluation: TempoEvaluation, current: Tempo, target: Tempo?, releaseClick: Boolean, click: ClickLevel?): TempoEvaluation {
    val s = evaluation.suggestion
    if (target == null || s == null || !s.increase) return evaluation
    if (current.speed >= target.speed) {
        val next = if (releaseClick) lessClick(click) else null
        return evaluation.copy(suggestion = next?.let { TempoSuggestion(true, current, it, s.afterSuccesses) })
    }
    return if (s.tempo isFasterThan target) evaluation.copy(suggestion = s.copy(tempo = target)) else evaluation
}

/** The new plans of the owner's open tasks once `context` moves to `tempo`, and the tasks left as they are. */
fun planTempoUpdates(
    owner: TempoOwner, context: TempoContext, tempo: Tempo, click: ClickLevel?, reference: TempoProgressionRef?, tasks: List<Task>, observations: List<TempoObservation>,
    segments: List<Segment>, fromDate: String, sourceTaskId: Int? = null,
): Pair<List<TempoPlanUpdate>, List<TempoPlanExclusion>> {
    val updates = mutableListOf<TempoPlanUpdate>(); val excluded = mutableListOf<TempoPlanExclusion>()
    val key = context.contextKey
    val studied = observations.filter { it.mark.key == context.key }.map { it.taskId }.toSet()
    for (task in tasks.sortedWith(compareBy({ it.date }, { it.id }))) {
        if (task.tempoOwner != owner) continue
        val matches = task.plan.map { resolveTempoContext(task.itemId, it, segments)?.contextKey == key }
        if (matches.none { it }) continue
        val reason = when {
            task.id == sourceTaskId -> ExclusionReason.source
            !task.active || task.done || task.skipped == true -> ExclusionReason.closed
            task.customized == true -> ExclusionReason.customized
            task.date < fromDate -> ExclusionReason.past
            task.id in studied -> ExclusionReason.studied
            else -> null
        }
        if (reason != null) excluded += TempoPlanExclusion(task.id, task.date, reason)
        else updates += TempoPlanUpdate(task.id, task.date, task.plan.mapIndexed { i, e -> if (matches[i]) e.copy(bpm = tempo.bpm, noteVal = tempo.noteVal, click = click, progression = reference) else e })
    }
    return updates to excluded
}

/** `task` with the tempo each of its sections has reached in the progressions of its series or routine. */
fun inheritTempoProgressions(task: Task, states: List<TempoProgression>, rule: TempoProgressionRule?, segments: List<Segment>): Task {
    if (rule?.enabled != true || task.customized == true) return task
    return task.copy(plan = task.plan.map { entry ->
        val key = resolveTempoContext(task.itemId, entry, segments)?.contextKey
        states.find { it.owner == task.tempoOwner && it.contextKey == key }?.let { state ->
            entry.copy(bpm = state.tempo.bpm, noteVal = state.tempo.noteVal, click = state.click, progression = TempoProgressionRef(state.id, state.cycle, rule.minConfidence, rule.minRelaxation))
        } ?: entry
    })
}

/** The engine's suggestion as offered at the tempo being played: nothing when it changes nothing (only a click change may keep the tempo), else pointing where the tempo goes from there, not where the progression came from. */
fun tempoOffer(suggestion: TempoSuggestion?, playing: Tempo?): TempoSuggestion? =
    if (suggestion == null || suggestion.click != null || playing == null) suggestion
    else if (suggestion.tempo.speed == playing.speed) null else suggestion.copy(increase = suggestion.tempo isFasterThan playing)
