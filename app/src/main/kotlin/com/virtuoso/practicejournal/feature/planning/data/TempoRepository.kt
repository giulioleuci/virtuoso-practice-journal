package com.virtuoso.practicejournal.feature.planning.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgression
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.dayOf
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.domain.TempoAccepted
import com.virtuoso.practicejournal.feature.planning.domain.TempoChangeRequest
import com.virtuoso.practicejournal.feature.planning.domain.TempoObservation
import com.virtuoso.practicejournal.feature.planning.domain.TempoOwnerData
import com.virtuoso.practicejournal.feature.planning.domain.TempoPlanUpdate
import com.virtuoso.practicejournal.feature.planning.domain.TempoPreview
import com.virtuoso.practicejournal.feature.planning.domain.TempoView
import com.virtuoso.practicejournal.feature.planning.domain.capAtTarget
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.evaluateInitialProgression
import com.virtuoso.practicejournal.feature.planning.domain.evaluateTempoProgression
import com.virtuoso.practicejournal.feature.planning.domain.inheritTempoProgressions
import com.virtuoso.practicejournal.feature.planning.domain.initialTempo
import com.virtuoso.practicejournal.feature.planning.domain.on
import com.virtuoso.practicejournal.feature.planning.domain.planTempoUpdates
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.planning.domain.resolveTempoContext
import com.virtuoso.practicejournal.feature.planning.domain.targetEvidence
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import kotlinx.serialization.json.put

/** The tempo ladders of series and routines: what each one stands at, what it suggests, and the plans it moves. */
class TempoRepository(
    private val db: Db, private val tasks: Table<Task>, private val series: Table<Series>, private val routines: Table<StudyRoutine>, private val progressions: Table<TempoProgression>,
    private val library: LibraryRepository, private val sessions: SessionRepository, private val clock: Clock,
) {
    private fun observations(sessions: List<Session>, tasks: List<Task>): List<TempoObservation> {
        val sections = library.sections(sessions.flatMap { it.marks.sectionIds() }); val taskById = tasks.associateBy { it.id }
        return sessions.flatMap { s -> s.marks.mapNotNull { mark ->
            // Session-owned content survives task edits; sections resolve their own material.
            val itemId = if (s.subjectId == null) s.itemId ?: taskById[s.taskId]?.itemId else s.itemId
            resolveTempoContext(itemId, mark, sections)?.let { TempoObservation(s.id, s.taskId, s.date, s.createdAt, it, mark) }
        } }
    }

    fun tempoData(owner: TempoOwner): TempoOwnerData {
        val routine = if (owner.kind == OwnerKind.routine) routines[owner.id] else null
        val repeated = if (owner.kind == OwnerKind.recurrence) series[owner.id] else null
        check(routine != null || repeated != null) { "Tempo progression owner is missing" }
        val states = progressions.rows("{owner.id} = ? AND {owner.kind} = ?", owner.id, owner.kind)
        val all = tasks.rows(if (repeated != null) "{seriesId} = ?" else "{studyRoutineId} = ?", owner.id)
        val logged = (sessions.underProgressions(states.map { it.id }) + sessions.ofTasks(all.map { it.id })).distinctBy { it.id }
        val sections = library.sections(all.flatMap { it.plan.sectionIds() } + states.flatMap { it.context.members })
        val items = library[all.mapNotNull { it.itemId } + sections.map { it.itemId } + states.map { it.context.itemId }]
        return TempoOwnerData(owner, routine?.tempoRule ?: repeated?.tempoRule, routine?.tempoRuleRevision ?: repeated?.tempoRuleRevision ?: 0, states, all, sections, items, observations(logged, all))
    }

    /** The newest result of each subtask on an item, for each rating and way of studying: all a starting tempo can come from. A merged subtask or the whole piece starts from its sections' results. */
    private fun tempoHistory(itemId: Int): List<TempoObservation> {
        // Combined tasks are found through their section index on session marks.
        val found = sessions.newestWays(itemId, tasks.ids("{itemId} = ?", itemId), library.sectionIds(itemId))
        // Only sessions from before they kept their own references need their task.
        val legacy = tasks[found.filter { it.subjectId == null && it.itemId == null }.mapNotNull { it.taskId }].filter { it.itemId == itemId }
        return observations(found, legacy).filter { it.context.itemId == itemId }
    }

    /** A new rule for a routine or series (null: none). Every progression starts a new cycle under it. */
    fun configureTempo(owner: TempoOwner, rule: TempoProgressionRule?) {
        requireValid(problems { tempoRule(rule) })
        db.transaction {
            val data = tempoData(owner)
            if (data.rule == rule) return@transaction
            val revision = data.ruleRevision + 1
            if (owner.kind == OwnerKind.routine) routines.update(owner.id) { it.copy(tempoRule = rule, tempoRuleRevision = revision) }
            else series.update(owner.id) { it.copy(tempoRule = rule, tempoRuleRevision = revision) }
            val at = clock.now()
            for (state in data.states) {
                val next = state.copy(click = state.click.takeIf { rule?.releaseClick == true }, cycle = state.cycle + 1, startedAt = at, ruleRevision = revision)
                progressions.put(next)
                // Read again: the progressions before this one may have moved the same tasks.
                if (rule?.enabled == true) savePlans(tempoData(owner).updates(next, clock.today()).first)
            }
            follow(owner)
        }
    }
    /** The days a series has still to write take the tempo of its progressions too. */
    private fun follow(owner: TempoOwner) { if (owner.kind == OwnerKind.recurrence) series.update(owner.id) { it.copy(plan = withTempoHistory(it.on(clock.today())).plan) } }
    private fun savePlans(updates: List<TempoPlanUpdate>) = updates.forEach { u -> check(tasks.update(u.taskId) { it.copy(plan = u.plan) }) { "Task disappeared" } }

    fun tempoView(owner: TempoOwner, context: TempoContext): TempoView = tempoView(tempoData(owner), context)
    private fun tempoView(data: TempoOwnerData, context: TempoContext): TempoView {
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
    fun previewTempo(request: TempoChangeRequest): TempoPreview? {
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
        val (updates, excluded) = planTempoUpdates(request.owner, context, proposed, suggestion?.click, reference, data.tasks, data.observations, data.segments, clock.today(), request.sourceTaskId.takeIf { current != null })
        return TempoPreview(request, current, state?.click, proposed, suggestion?.click, updates, excluded, data, view.initial)
    }

    fun acceptTempo(preview: TempoPreview): TempoAccepted = db.transaction {
        val fresh = previewTempo(preview.request)
        if (fresh != preview) return@transaction TempoAccepted.Stale(fresh)
        val (owner, context) = preview.request
        val data = tempoData(owner); val previous = data.state(context)
        val next = TempoProgression(previous?.id ?: 0, owner, context, context.contextKey, preview.proposed, preview.proposedClick, (previous?.cycle ?: 0) + 1, clock.now(), data.ruleRevision)
        val state = next.copy(id = progressions.put(next))
        savePlans(data.updates(state, clock.today(), preview.request.sourceTaskId.takeIf { preview.current != null }).first)
        follow(owner)
        TempoAccepted.Applied(state, data.reference(state))
    }

    /** `task` with the tempo history of its series or routine carried into its plan. */
    fun withTempoHistory(task: Task): Task = task.tempoOwner?.let { tempoData(it) }?.let { inheritTempoProgressions(task, it.states, it.rule, it.segments) } ?: task

    /** Refuses results under a progression that is not there. */
    fun checkReferences(marks: List<SegmentMark>) = marks.mapNotNull { it.progression }.forEach { ref ->
        check(progressions[ref.id].let { it != null && ref.cycle <= it.cycle }) { "Invalid tempo progression reference" }
    }
}
