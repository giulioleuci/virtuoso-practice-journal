package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.ITEM_TITLE
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.TASK_NOTES
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.isDay
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plain
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.libraryItem
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.feature.planning.domain.bulkTasks
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.openEnd
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import java.util.UUID
import kotlin.math.abs
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

// From a homework or from words of the musician's own to materials, tasks, series, routines and performances: new ones, or changes of the ones there are.

// ---------- What may be suggested ----------

@Serializable enum class Made { item, task, series, routine, event }
/** How far a suggestion may go. */
@Serializable enum class Reach { /** New things and changes. */ all, /** What there is stays as it is. */ create, /** Only changes of what there is. */ change, /** Only on materials already in the library, as they are. */ existing }
@Serializable data class Scope(val made: Set<Made> = Made.entries.toSet(), val reach: Reach = Reach.all) {
    /** A task there already is changed by hand, or by the advice of its day. */
    fun allows(what: Made, isNew: Boolean) = what in made && (isNew || what != Made.task) && when (reach) { Reach.all -> true; Reach.create -> isNew; Reach.change -> !isNew; Reach.existing -> what != Made.item }
    /** The kinds a model may answer with: the form of the answer holds no other. */
    val kinds get() = Made.entries.flatMap { m -> listOfNotNull("$m".takeIf { allows(m, true) }, "change_$m".takeIf { allows(m, false) }) }
}

// ---------- What is asked ----------

@Serializable class ComposeRequest(
    val language: String, val today: String, val text: String, val from: String, val musician: String? = null, val allowed: List<String>, val subject: String? = null, val nextLesson: String? = null, val subjects: List<ComposeSubject>, val materials: List<ComposeMaterial>,
    val series: List<ComposeSeries> = emptyList(), val routines: List<ComposeRoutine> = emptyList(), val performances: List<ComposeEvent> = emptyList(),
)
@Serializable class ComposeSubject(val id: String, val name: String, val methods: List<String> = emptyList())
@Serializable class ComposeMaterial(val id: String, val subject: String, val kind: String, val title: String, val composer: String? = null, val catalogue: String? = null, val target: String? = null, val sections: List<ComposeSection> = emptyList())
@Serializable class ComposeSection(val id: String, val label: String, val bars: String? = null, val target: String? = null)
@Serializable class ComposeSeries(val id: String, val title: String, val material: String? = null, val sections: List<String> = emptyList(), val weekdays: List<Int> = emptyList(), val every: Int = 0, val end: String? = null, val tempo: String? = null, val minutes: Int = 0, val methods: List<String> = emptyList())
@Serializable class ComposeRoutine(val id: String, val name: String, val subject: String, val weeks: Int, val groups: List<ComposeGroup>)
@Serializable class ComposeGroup(val id: String, val name: String, val materials: List<String>, /** How many it gives on each day, from Sunday. */ val perDay: List<Int>)
/** Without its name, its place and its notes: they are never sent. */
@Serializable class ComposeEvent(val id: String, val kind: String, val date: String, val programme: List<String>)

/** A material with all of its sections. An id below zero: not in the library yet. */
@Serializable data class ItemDraft(val item: LibraryItem, val sections: List<Segment>)
@Serializable data class EventDraft(val event: PerformanceEvent, val programme: List<Int>)
/** The way back from the ids of a question to the journal, and the rules the answer is held to. `until`: the last day before the next lesson. `library`: all of it, also what was not sent. */
class ComposeAsk(
    val text: String, val scope: Scope, val today: String, val until: String?, val isOff: (String) -> Boolean, val library: List<LibraryItem>, val subjects: Map<String, Subject>, val materials: Map<String, ItemDraft>, val sections: Map<String, Segment>,
    val series: Map<String, Series>, val routines: Map<String, StudyRoutine>, val groups: Map<String, Pair<String, StudyGroup>>, val events: Map<String, EventDraft>, /** The words written, for the notes of what is planned from a homework. */ val words: String?, /** An answer is wanted, and not only suggestions. */ val question: Boolean = false, /** How many materials of the library the text does not hold. */ val left: Int = 0,
    /** The name sent in place of another, for those of performances. */ val hidden: (String) -> String = { it }, val behaviour: Behaviour = Behaviour(),
)
/** A task of the plan, as a question may look it up. */
@Serializable class PlannedAsk(val date: String, val title: String, val subject: String, val minutes: Int = 0, val done: Boolean = false, val skipped: Boolean = false)

// ---------- What is answered ----------

@Serializable private class ComposeAnswer(val reading: String = "", val suggestions: List<Suggested> = emptyList())
@Serializable private class Suggested(
    val kind: String = "", val ref: String = "", val target: String = "", val why: String = "", val subject: String = "", val type: String = "", val title: String = "", val composer: String = "", val catalogue: String = "", val bpm: Int = 0, val note: String = "none",
    val sections: List<SuggestedSection> = emptyList(), val material: String = "", val parts: List<String> = emptyList(), val minutes: Int = 0, val methods: List<String> = emptyList(), val text: String = "", val start: String = "", val end: String = "",
    val weekdays: List<Int> = emptyList(), val every: Int = 0, val weeks: Int = 0, val groups: List<SuggestedGroup> = emptyList(), val add: List<String> = emptyList(), val drop: List<String> = emptyList(),
)
@Serializable private class SuggestedSection(val id: String = "", val label: String = "", val from: Int = 0, val to: Int = 0, val bpm: Int = 0, val note: String = "none")
@Serializable private class SuggestedGroup(val id: String = "", val name: String = "", val add: List<String> = emptyList(), val drop: List<String> = emptyList(), val weekdays: List<Int> = emptyList(), val perDay: Int = 0)

private val NOTE = oneOf(NoteVal.entries.map { it.key } + "none")
/** Only the kinds of `scope` can be written at all. */
fun composeSchema(scope: Scope): JsonObject = schema("reading" to STRING, "suggestions" to listOfEach(schema(
    "kind" to oneOf(scope.kinds + "none"), "ref" to STRING, "target" to STRING, "why" to STRING, "subject" to STRING, "type" to oneOf(LibraryKind.entries.map { it.name } + PerformanceKind.entries.map { it.name } + "none"), "title" to STRING, "composer" to STRING, "catalogue" to STRING, "bpm" to INTEGER, "note" to NOTE,
    "sections" to listOfEach(schema("id" to STRING, "label" to STRING, "from" to INTEGER, "to" to INTEGER, "bpm" to INTEGER, "note" to NOTE)), "material" to STRING, "parts" to listOfEach(STRING), "minutes" to INTEGER, "methods" to listOfEach(STRING), "text" to STRING, "start" to STRING, "end" to STRING,
    "weekdays" to listOfEach(INTEGER), "every" to INTEGER, "weeks" to INTEGER, "groups" to listOfEach(schema("id" to STRING, "name" to STRING, "add" to listOfEach(STRING), "drop" to listOfEach(STRING), "weekdays" to listOfEach(INTEGER), "perDay" to INTEGER)), "add" to listOfEach(STRING), "drop" to listOfEach(STRING),
)))

/** One thing to save, edit or leave: the record as it would be and, when it changes one that is there, the same record as it `was`. Ids below zero stand for materials and sections of other suggestions, not saved yet. */
@Serializable data class Suggestion(
    val id: Int, val why: String, val item: ItemDraft? = null, val wasItem: ItemDraft? = null, val task: Task? = null, val series: Series? = null, val wasSeries: Series? = null, val routine: StudyRoutine? = null, val wasRoutine: StudyRoutine? = null, val event: EventDraft? = null, val wasEvent: EventDraft? = null,
) {
    val made get() = if (item != null) Made.item else if (task != null) Made.task else if (series != null) Made.series else if (routine != null) Made.routine else Made.event
    val isChange get() = wasItem != null || wasSeries != null || wasRoutine != null || wasEvent != null
    /** What it would put in the library. */
    val gives: Set<Int> get() = item?.let { d -> (d.sections.map { it.id } + d.item.id).filter { it < 0 }.toSet() }.orEmpty()
    /** What it needs that is not in the library yet. */
    val needs: Set<Int> get() = (listOfNotNull(task?.itemId, series?.itemId) + task?.plan.orEmpty().flatMap { it.members } + series?.plan.orEmpty().flatMap { it.members } + routine?.groups.orEmpty().flatMap { g -> g.pool.flatMap { listOf(it.id) + it.with.orEmpty() } } + event?.programme.orEmpty()).filter { it < 0 }.toSet()
    /** With the ids given to what was saved, null for what is not there after all; null when nothing is left to do. */
    fun resolved(ids: Map<Int, Int?>): Suggestion? {
        if (needs.none { it in ids }) return this
        fun now(id: Int) = if (id in ids) ids[id] else id
        fun List<SegmentEntry>.now() = mapNotNull { e -> if (e.segmentId == null) e else e.members.mapNotNull(::now).let { m -> if (m.isEmpty()) null else e.copy(segmentId = m[0], with = m.drop(1).ifEmpty { null }) } }.ifEmpty { listOf(SegmentEntry()) }
        if (listOfNotNull(task?.itemId, series?.itemId).any { now(it) == null }) return null
        val groups = routine?.groups?.map { g -> g.copy(pool = g.pool.mapNotNull { e -> now(e.id)?.let { e.copy(id = it, with = e.with?.mapNotNull(::now)?.ifEmpty { null }) } }) }?.filter { it.pool.isNotEmpty() || it.eventId != null }
        if (groups?.isEmpty() == true) return null
        return copy(
            task = task?.let { it.copy(itemId = it.itemId?.let(::now), plan = it.plan.now()) }, series = series?.let { it.copy(itemId = it.itemId?.let(::now), plan = it.plan.now()) },
            routine = routine?.copy(groups = groups!!, matrix = routine.matrix.mapValues { (_, counts) -> counts.filterKeys { id -> groups.any { it.id == id } } }), event = event?.let { it.copy(programme = it.programme.mapNotNull(::now)) },
        )
    }
}
/** What came of a text; `homework`: the one it was, null for words written by hand. `question`: the text was one, and `reading` is its answer. `searches`: see [Pages]. */
@Serializable data class Composed(val homework: Int? = null, val text: String, val scope: Scope, val at: Long, val model: String, val reading: String, val suggestions: List<Suggestion>, val question: Boolean = false, val pages: List<Source> = emptyList(), val searches: String = "")

/** The tempo, minutes and methods asked for on every line of a plan: the minutes are for all of it, and its lines share them. */
fun List<SegmentEntry>.aimed(tempo: Tempo?, minutes: Int, methods: List<String>): List<SegmentEntry> = ifEmpty { listOf(SegmentEntry()) }.let { all -> all.mapIndexed { i, e ->
    e.copy(bpm = tempo?.bpm ?: e.bpm, noteVal = tempo?.noteVal ?: e.noteVal, minutes = if (minutes > 0) (minutes / all.size + if (i < minutes % all.size) 1 else 0).takeIf { it > 0 } else e.minutes, methods = methods.ifEmpty { null } ?: e.methods)
} }

private const val MOST = 16
/** Longest text of the musician's own. */
const val MOST_WRITTEN = 4000
/** Longest answer to a question. */
private const val MOST_ANSWERED = 4000
private const val MOST_SECTIONS = 60
private const val NAME = 80
private const val FAR = 730

/** The real boundary, as for the advice: what passes is a record the app itself would accept, within what the musician allowed. */
fun checkCompose(text: String, asked: ComposeAsk): Checked<Pair<String, List<Suggestion>>> {
    val answer = decoded<ComposeAnswer>(text) ?: return Checked(null, listOf(NOT_JSON)); val real = answer.suggestions.filter { it.kind != "none" }
    val check = Composer(asked); val wrong = mutableListOf<String>(); val good = sortedMapOf<Int, Suggestion>()
    // The materials first: what is planned may be on them.
    real.withIndex().sortedBy { (_, s) -> !s.kind.endsWith("${Made.item}") }.forEach { (at, s) ->
        val found = if (good.size >= MOST) Result.failure(IllegalStateException("one too many")) else runCatching { check.suggestion(at + 1, s) }
        found.onSuccess { good[at] = it }.onFailure { wrong += "${said(s.kind, 20)} ${said(s.title.ifEmpty { s.target }, 40)}: ${it.message}" }
    }
    val reading = if (asked.question) paragraphs(answer.reading, asked.behaviour.room(MOST_ANSWERED)) else prose(answer.reading, asked.behaviour.room(500))
    // An answer stands also when nothing it suggests does.
    return if (if (asked.question) reading.isEmpty() else real.isNotEmpty() && good.isEmpty()) Checked(null, wrong.ifEmpty { listOf("\"reading\" is empty") }) else Checked(reading to good.values.toList(), wrong)
}

/** Whether an answer puts in the library a work someone wrote: models remember wrong numbers for those, and say them all the same. */
fun namesWorks(text: String) = decoded<ComposeAnswer>(text)?.suggestions.orEmpty().any { it.kind == "${Made.item}" && it.type in listOf("${LibraryKind.piece}", "${LibraryKind.study}") }

private class Composer(private val asked: ComposeAsk) {
    /** Every material that can be named, as it would be after the suggestions so far. */
    private val materials = asked.materials.toMutableMap(); private var fresh = 0; private val touched = mutableSetOf<String>()
    /** A tempo said without its note value takes the one already used there: dropping it would leave the old number in its place. */
    private fun tempoOf(bpm: Int, note: String, usual: NoteVal?) = bpm.takeIf { it in BPM_MIN..BPM_MAX }?.let { Tempo(it, NoteVal.entries.find { n -> n.key == note } ?: usual ?: NoteVal.quarter) }
    private fun valid(found: List<String>) = check(found.isEmpty()) { found.first() }

    fun suggestion(id: Int, s: Suggested): Suggestion {
        val isNew = !s.kind.startsWith("change_"); val made = Made.entries.find { it.name == s.kind.removePrefix("change_") } ?: error("unknown kind")
        check(asked.scope.allows(made, isNew)) { "this kind is not allowed" }; check(isNew || touched.add(s.target)) { "changed twice: put it all in one" }; val base = Suggestion(id, prose(s.why, asked.behaviour.room(WHY)))
        return when (made) {
            Made.item -> if (isNew) base.copy(item = newItem(s)) else asked.materials[s.target].let { was -> was ?: error("unknown material"); base.copy(item = changed(was, s), wasItem = was) }
            Made.task -> { check(isNew) { "tasks are only made new" }; base.copy(task = task(s)) }
            Made.series -> if (isNew) base.copy(series = task(s).let { t -> t.repeated(rule(s, null)) }.also(::happens)) else asked.series[s.target].let { was -> was ?: error("unknown series"); base.copy(series = changed(was, s), wasSeries = was) }
            Made.routine -> if (isNew) base.copy(routine = routine(s)) else asked.routines[s.target].let { was -> was ?: error("unknown routine"); base.copy(routine = changed(was, s), wasRoutine = was) }
            Made.event -> if (isNew) base.copy(event = event(s, EventDraft(PerformanceEvent(name = "", kind = PerformanceKind.concert, date = asked.today), emptyList()))) else asked.events[s.target].let { was -> was ?: error("unknown performance"); base.copy(event = event(s, was).also { check(it != was) { "nothing would change" } }, wasEvent = was) }
        }
    }

    // ---------- Materials ----------

    private fun newItem(s: Suggested): ItemDraft {
        val subject = asked.subjects[s.subject] ?: asked.subjects.values.singleOrNull() ?: error("unknown subject"); val kind = LibraryKind.entries.find { it.name == s.type } ?: error("unknown type"); val title = said(s.title, ITEM_TITLE); val composer = said(s.composer, 120).orNull()
        check(asked.library.none { it.subjectId == subject.id && plain(it.title) == plain(title) && (composer == null || it.composer == null || plain(it.composer) == plain(composer)) }) { "it is in the library already" }
        check(materials.values.none { it.item.id < 0 && it.item.subjectId == subject.id && plain(it.item.title) == plain(title) }) { "suggested twice" }
        val tempo = tempoOf(s.bpm, s.note, null)?.takeIf { kind.tempo }; val item = LibraryItem(--fresh, subject.id, kind, title, composer, said(s.catalogue, 60).orNull(), targetBpm = tempo?.bpm, noteVal = tempo?.noteVal, createdAt = 0)
        return ItemDraft(item, sections(s, item, emptyList())).also { valid(problems { libraryItem(item); each("sections", it.sections) { x -> segment(x) } }); if (s.ref.isNotEmpty() && s.ref !in materials) materials[s.ref] = it }
    }
    private fun changed(was: ItemDraft, s: Suggested): ItemDraft {
        val old = was.item; val tempo = tempoOf(s.bpm, s.note, old.noteVal)?.takeIf { old.kind.tempo }
        val item = old.copy(title = said(s.title, ITEM_TITLE).orNull() ?: old.title, composer = said(s.composer, 120).orNull() ?: old.composer, catalog = said(s.catalogue, 60).orNull() ?: old.catalog, targetBpm = tempo?.bpm ?: old.targetBpm, noteVal = tempo?.noteVal ?: old.noteVal)
        val now = ItemDraft(item, sections(s, item, was.sections)); check(now != was) { "nothing would change" }; valid(problems { libraryItem(item); each("sections", now.sections) { segment(it) } })
        materials[s.target] = now; return now
    }
    /** The sections there are, as changed, and the new ones after them. None is ever taken away: they have a history. */
    private fun sections(s: Suggested, item: LibraryItem, old: List<Segment>): List<Segment> {
        val all = old.toMutableList()
        s.sections.take(MOST_SECTIONS).forEach { x ->
            val label = said(x.label, 140); val bars = (x.from to x.to).takeIf { (a, b) -> a in 1..b }; val at = asked.sections[x.id]?.let { own -> all.indexOfFirst { it.id == own.id } }?.takeIf { it >= 0 } ?: all.indexOfFirst { plain(it.label) == plain(label) }
            val tempo = tempoOf(x.bpm, x.note, all.getOrNull(at)?.noteVal ?: item.noteVal)?.takeIf { item.kind.tempo }
            if (at >= 0) all[at] = all[at].let { it.copy(label = label.ifEmpty { it.label }, barStart = bars?.first ?: it.barStart, barEnd = bars?.second ?: it.barEnd, targetBpm = tempo?.bpm ?: it.targetBpm, noteVal = tempo?.noteVal ?: it.noteVal) }
            // An id that names nothing here is one the model made up for a section of its own.
            else if (label.isNotEmpty()) all += Segment(--fresh, maxOf(item.id, 0), label, all.size, bars?.first, bars?.second, targetBpm = tempo?.bpm, noteVal = tempo?.noteVal)
        }
        return all
    }

    // ---------- Tasks and series ----------

    private fun task(s: Suggested): Task {
        val draft = if (s.material.isEmpty()) null else materials[s.material] ?: error("unknown material"); val subject = draft?.item?.subjectId ?: (asked.subjects[s.subject] ?: asked.subjects.values.singleOrNull() ?: error("unknown subject")).id; val title = said(s.title, ITEM_TITLE)
        val day = s.start.ifEmpty { asked.today }; check(isDay(day) && day >= asked.today && day <= shiftDay(asked.today, FAR)) { "not a day to come" }
        val task = if (draft == null) { check(title.isNotEmpty()) { "without a material it needs a title" }; Task(date = day, subjectId = subject, linkType = TaskLinkType.free, title = title) } else bulkTasks(listOf(draft.item), draft.sections.map { it.copy(itemId = draft.item.id) }, parts(s, draft), day, null).single()
        return task.copy(plan = task.plan.aimed(tempoOf(s.bpm, s.note, task.plan.firstOrNull()?.noteVal ?: draft?.item?.noteVal)?.takeIf { draft?.item?.kind?.tempo == true }, minutes(s), methods(s, subject)), executionNotes = said(s.text, TASK_NOTES).orNull() ?: asked.words?.take(TASK_NOTES).takeIf { draft != null })
    }
    private fun parts(s: Suggested, draft: ItemDraft) = s.parts.map { part -> draft.sections.find { it.id == asked.sections[part]?.id || plain(it.label) == plain(part) }?.id ?: error("unknown section") }.distinct()
    private fun minutes(s: Suggested) = s.minutes.takeIf { it in 5..180 } ?: 0
    private fun methods(s: Suggested, subjectId: Int) = named(s.methods, asked.subjects.values.find { it.id == subjectId }?.practiceModifiers.orEmpty()).filterNotNull().take(3)
    /** When it comes back. What is not said stays as it was or, of a new one, goes on until the next lesson or the end of the school year. */
    private fun rule(s: Suggested, was: TaskRecurrence?): TaskRecurrence {
        val days = s.weekdays.filter { it in 0..6 }.distinct().sorted(); val every = s.every.takeIf { it in 1..60 }; check(was != null || days.isNotEmpty() || every != null) { "it needs weekdays or every" }
        val start = was?.startDate ?: s.start.ifEmpty { asked.today }; val end = s.end.orNull(); check(isDay(start) && (was != null || start >= asked.today) && start <= shiftDay(asked.today, FAR)) { "not a day to come" }; check(end == null || isDay(end) && end >= maxOf(start, asked.today) && end <= shiftDay(asked.today, FAR)) { "the end is not a day after the start" }
        val base = (was ?: TaskRecurrence(RecurrenceKind.weekdays, startDate = start, endDate = asked.until?.takeIf { it >= start } ?: openEnd(start))).let { if (end != null) it.copy(endDate = end, occurrences = null) else it }
        return if (days.isNotEmpty()) base.copy(kind = RecurrenceKind.weekdays, days = days, everyXDays = null) else if (every != null) base.copy(kind = RecurrenceKind.interval, days = null, everyXDays = every) else base
    }
    private fun happens(s: Series) = check(expandTaskRecurrence(s.rule, asked.isOff).any { it >= asked.today }) { "it would have no days" }
    private fun changed(was: Series, s: Suggested): Series {
        val item = asked.library.find { it.id == was.itemId }; val tempo = tempoOf(s.bpm, s.note, was.plan.firstOrNull()?.noteVal ?: item?.noteVal)?.takeIf { item?.kind?.tempo == true && was.tempoRule == null }
        val now = was.copy(title = said(s.title, ITEM_TITLE).orNull() ?: was.title, executionNotes = said(s.text, TASK_NOTES).orNull() ?: was.executionNotes, rule = rule(s, was.rule), plan = if (tempo == null && minutes(s) == 0 && s.methods.isEmpty()) was.plan else was.plan.aimed(tempo, minutes(s), methods(s, was.subjectId)))
        check(now != was) { "nothing would change" }; happens(now); return now
    }

    // ---------- Routines ----------

    private fun entry(ref: String, subjectId: Int): StudyPoolEntry? = asked.sections[ref]?.let { x -> StudyPoolEntry(PoolType.segment, x.id).takeIf { materials.values.any { d -> d.item.id == x.itemId && d.item.subjectId == subjectId } } } ?: materials[ref]?.item?.takeIf { it.subjectId == subjectId }?.let { StudyPoolEntry(PoolType.item, it.id) }
    /** Null when it is the name there `was`, given back as it was sent. */
    private fun renamed(name: String, was: String?) = said(name, NAME).orNull()?.takeIf { was == null || it != asked.hidden(was) }
    private fun StudyRoutine.with(s: Suggested): StudyRoutine {
        var groups = groups; var matrix = matrix
        s.groups.take(10).forEach { g ->
            val old = asked.groups[g.id]?.second?.let { own -> groups.find { it.id == own.id } }; check(old != null || g.id.isEmpty()) { "unknown group" }; val drop = g.drop.mapNotNull { entry(it, subjectId)?.poolKey }.toSet()
            val base = old ?: StudyGroup(UUID.randomUUID().toString(), said(g.name, NAME)); val now = base.copy(name = renamed(g.name, base.name) ?: base.name, pool = (base.pool.filter { it.poolKey !in drop } + g.add.mapNotNull { entry(it, subjectId) }).distinctBy { it.poolKey })
            check(now.pool.isNotEmpty() || now.eventId != null) { "a group without materials of the subject" }; groups = if (old == null) groups + now else groups.map { if (it.id == now.id) now else it }
            val days = g.weekdays.filter { it in 0..6 }.distinct(); if (days.isNotEmpty() || old == null) { check(days.isNotEmpty()) { "a group without days" }; val n = g.perDay.coerceIn(1, 20); matrix = (0..6).associate { "$it" to matrix["$it"].orEmpty() - now.id + if (it in days) mapOf(now.id to n) else emptyMap() }.filterValues { it.isNotEmpty() } }
        }
        return copy(name = renamed(s.title, name) ?: name, groups = groups, matrix = matrix, weeksAhead = s.weeks.takeIf { it in 1..52 } ?: weeksAhead).also { r -> valid(problems { each("groups", r.groups) { group(it.copy(pool = it.pool.map { e -> e.copy(id = abs(e.id)) })) } }) }
    }
    private fun routine(s: Suggested): StudyRoutine {
        val subject = asked.subjects[s.subject] ?: s.groups.flatMap { it.add }.firstNotNullOfOrNull { ref -> materials[ref]?.item?.subjectId?.let { id -> asked.subjects.values.find { it.id == id } } } ?: asked.subjects.values.singleOrNull() ?: error("unknown subject"); check(s.groups.isNotEmpty()) { "a routine without groups" }
        val start = s.start.takeIf { isDay(it) && it in asked.today..shiftDay(asked.today, FAR) } ?: asked.today
        return StudyRoutine(subjectId = subject.id, weeksAhead = 4, repetitionCap = 1, startDate = start, subtaskOrder = SubtaskOrder.library, adaptivity = StudyAdaptivity.uniform, avoidBackToBack = true).with(s).let { it.copy(repetitionCap = it.matrix.size.coerceIn(1, 20)) }
    }
    private fun changed(was: StudyRoutine, s: Suggested) = was.with(s).also { check(it != was) { "nothing would change" } }

    // ---------- Performances ----------

    private fun event(s: Suggested, was: EventDraft): EventDraft {
        val isNew = was.event.id == 0; val name = said(s.title, NAME).orNull() ?: was.event.name; check(name.isNotEmpty()) { "it needs a name" }; val day = s.start.orNull() ?: was.event.date.takeIf { !isNew } ?: error("it needs a day"); check(isDay(day) && (day >= asked.today || day == was.event.date) && day <= shiftDay(asked.today, FAR)) { "not a day to come" }
        fun ids(refs: List<String>) = refs.mapNotNull { materials[it]?.item }.filter { it.kind.performable }.map { it.id }
        return EventDraft(was.event.copy(name = name, kind = PerformanceKind.entries.find { it.name == s.type } ?: was.event.kind, date = day, subjectId = asked.subjects[s.subject]?.id ?: was.event.subjectId), (was.programme - ids(s.drop).toSet() + ids(s.add)).distinct())
    }
}
