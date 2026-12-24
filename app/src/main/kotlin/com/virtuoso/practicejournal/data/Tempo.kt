package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.TempoProgressionRef
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.dayOf
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.feature.planning.domain.TempoEvaluation
import com.virtuoso.practicejournal.feature.planning.domain.TempoObservation
import com.virtuoso.practicejournal.feature.planning.domain.TempoPlanExclusion
import com.virtuoso.practicejournal.feature.planning.domain.TempoPlanUpdate
import com.virtuoso.practicejournal.feature.planning.domain.capAtTarget
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.evaluateInitialProgression
import com.virtuoso.practicejournal.feature.planning.domain.evaluateTempoProgression
import com.virtuoso.practicejournal.feature.planning.domain.inheritTempoProgressions
import com.virtuoso.practicejournal.feature.planning.domain.initialTempo
import com.virtuoso.practicejournal.feature.planning.domain.planTempoUpdates
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.targetEvidence
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner

/** Everything a routine's or series' tempo progressions depend on. */
data class TempoOwnerData(
    val owner: TempoOwner, val rule: TempoProgressionRule?, val ruleRevision: Int, val states: List<TempoProgression>, val tasks: List<Task>, val segments: List<Segment>,
    val items: List<LibraryItem>, val observations: List<TempoObservation>,
) {
    fun state(context: TempoContext) = states.find { it.contextKey == context.contextKey }
    fun target(context: TempoContext) = segments.find { it.id == context.segmentId }?.goal ?: items.find { it.id == context.itemId }?.goal
    fun reference(state: TempoProgression) = TempoProgressionRef(state.id, state.cycle, rule!!.minConfidence, rule.minRelaxation)
    fun updates(state: TempoProgression, sourceTaskId: Int? = null) = planTempoUpdates(owner, state.context, state.tempo, state.click, reference(state), tasks, observations, segments, dayOf(now()), sourceTaskId)
}

private fun Db.observations(sessions: List<Session>, tasks: List<Task>): List<TempoObservation> {
    val sections = segments[sessions.flatMap { it.marks.sectionIds() }]; val taskById = tasks.associateBy { it.id }
    return sessions.flatMap { s -> s.marks.mapNotNull { mark ->
        // Session-owned content survives task edits; sections resolve their own material.
        val itemId = if (s.subjectId == null) s.itemId ?: taskById[s.taskId]?.itemId else s.itemId
        resolveTempoContext(itemId, mark, sections)?.let { TempoObservation(s.id, s.taskId, s.date, s.createdAt, it, mark) }
    } }
}

fun Db.tempoData(owner: TempoOwner): TempoOwnerData {
    val routine = if (owner.kind == OwnerKind.routine) studyRoutines[owner.id] else null
    val root = if (owner.kind == OwnerKind.recurrence) tasks[owner.id]?.takeIf { it.recurrence != null && it.recurrenceTaskId == null } else null
    check(routine != null || root != null) { "Tempo progression owner is missing" }
    val states = tempoProgressions.rows("{owner.id} = ? AND {owner.kind} = ?", owner.id, owner.kind)
    val all = if (root != null) listOf(root) + tasks.rows("{recurrenceTaskId} = ?", owner.id) else tasks.rows("{studyRoutineId} = ?", owner.id)
    val logged = (sessions.holding("tempoProgressionIds", states.map { it.id }) + sessions.rows("{taskId} IN ?", all.map { it.id })).distinctBy { it.id }
    val sections = segments[all.flatMap { it.plan.sectionIds() } + states.flatMap { it.context.members }]
    val items = library[all.mapNotNull { it.itemId } + sections.map { it.itemId } + states.map { it.context.itemId }]
    return TempoOwnerData(owner, routine?.tempoRule ?: root?.tempoRule, routine?.tempoRuleRevision ?: root?.tempoRuleRevision ?: 0, states, all, sections, items, observations(logged, all))
}

/** The newest result of each subtask on an item, for each rating and way of studying: all a starting tempo can come from. A merged subtask or the whole piece starts from its sections' results. */
private fun Db.tempoHistory(itemId: Int): List<TempoObservation> {
    // Combined tasks are found through their section index on session marks.
    val found = newestSessions("""id IN (SELECT id FROM sessions WHERE {itemId} = ? UNION SELECT id FROM sessions WHERE {taskId} IN (SELECT id FROM tasks WHERE {itemId} = ?)
        UNION SELECT id FROM sessions_tempoSegmentIds WHERE key IN (SELECT id FROM segments WHERE {itemId} = ?))""", itemId, itemId, itemId, each = "subtask, detail")
    // Only sessions from before they kept their own references need their task.
    val legacy = tasks[found.filter { it.subjectId == null && it.itemId == null }.mapNotNull { it.taskId }].filter { it.itemId == itemId }
    return observations(found, legacy).filter { it.context.itemId == itemId }
}

/** A new rule for a routine or series (null: none). Every progression starts a new cycle under it. */
fun Db.configureTempo(owner: TempoOwner, rule: TempoProgressionRule?) {
    requireValid(problems { tempoRule(rule) })
    transaction {
        val data = tempoData(owner)
        if (data.rule == rule) return@transaction
        val revision = data.ruleRevision + 1
        if (owner.kind == OwnerKind.routine) studyRoutines.update(owner.id) { it.copy(tempoRule = rule, tempoRuleRevision = revision) }
        else tasks.update(owner.id) { it.copy(tempoRule = rule, tempoRuleRevision = revision) }
        val at = now()
        for (state in data.states) {
            val next = state.copy(click = state.click.takeIf { rule?.releaseClick == true }, cycle = state.cycle + 1, startedAt = at, ruleRevision = revision)
            tempoProgressions.put(next)
            // Read again: the progressions before this one may have moved the same tasks.
            if (rule?.enabled == true) savePlans(tempoData(owner).updates(next).first)
        }
    }
}
private fun Db.savePlans(updates: List<TempoPlanUpdate>) = updates.forEach { u -> check(tasks.update(u.taskId) { it.copy(plan = u.plan) }) { "Task disappeared" } }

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

fun Db.tempoView(owner: TempoOwner, context: TempoContext): TempoView = tempoView(tempoData(owner), context)
private fun Db.tempoView(data: TempoOwnerData, context: TempoContext): TempoView {
    val state = data.state(context); val rule = data.rule
    if (rule?.enabled != true) return TempoView(state, rule)
    val target = data.target(context); val release = rule.releaseClick == true
    if (state == null) {
        val start = evaluateInitialProgression(rule, context, data.observations, target) ?: return TempoView(rule = rule, initial = initialTempo(context, tempoHistory(context.itemId), rule))
        return TempoView(rule = rule, initial = start.source, working = start.tempo, evaluation = capAtTarget(start.evaluation, start.tempo, target, release, null))
    }
    val evaluation = capAtTarget(evaluateTempoProgression(rule, state, data.observations, dayOf(state.startedAt), target), state.tempo, target, release, state.click)
    val released = state.click == ClickLevel.none && (if (rule.window == null) evaluation.trailingSuccesses else evaluation.successes) >= rule.successes
    return TempoView(state, rule, working = state.tempo, evaluation = evaluation, released = released, evidence = target?.let { targetEvidence(state, data.observations, it) })
}

/** What accepting the suggested (or given starting) tempo would change; null when there is nothing to propose. */
fun Db.previewTempo(request: TempoChangeRequest): TempoPreview? {
    val data = tempoData(request.owner); val context = request.context
    if (data.rule?.enabled != true) return null
    require(data.items.any { it.id == context.itemId } && context.members.all { id -> data.segments.any { it.id == id && it.itemId == context.itemId } }) { "Invalid tempo context" }
    val view = tempoView(data, context); val state = view.state
    val suggestion = if (state != null || request.initialTempo == null) view.evaluation?.suggestion else null
    val current = state?.tempo ?: view.working.takeIf { suggestion != null }
    val proposed = if (state != null) suggestion?.tempo else request.initialTempo ?: suggestion?.tempo ?: view.working ?: view.initial?.mark?.tempo
    if (proposed == null) return null
    require(proposed.bpm in BPM_MIN..BPM_MAX) { "Invalid tempo" }
    val reference = state?.let { data.reference(it).copy(cycle = it.cycle + 1) }
    val (updates, excluded) = planTempoUpdates(request.owner, context, proposed, suggestion?.click, reference, data.tasks, data.observations, data.segments, dayOf(now()), request.sourceTaskId.takeIf { current != null })
    return TempoPreview(request, current, state?.click, proposed, suggestion?.click, updates, excluded, data, view.initial)
}

fun Db.acceptTempo(preview: TempoPreview): TempoAccepted = transaction {
    val fresh = previewTempo(preview.request)
    if (fresh != preview) return@transaction TempoAccepted.Stale(fresh)
    val (owner, context) = preview.request
    val data = tempoData(owner); val previous = data.state(context)
    val next = TempoProgression(previous?.id ?: 0, owner, context, context.contextKey, preview.proposed, preview.proposedClick, (previous?.cycle ?: 0) + 1, now(), data.ruleRevision)
    val state = next.copy(id = tempoProgressions.put(next))
    savePlans(data.updates(state, preview.request.sourceTaskId.takeIf { preview.current != null }).first)
    TempoAccepted.Applied(state, data.reference(state))
}

/** `task` with the tempo history of its series or routine carried into its plan. */
internal fun Db.withTempoHistory(task: Task): Task = task.tempoOwner?.let { tempoData(it) }?.let { inheritTempoProgressions(task, it.states, it.rule, it.segments) } ?: task
