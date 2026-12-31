package com.virtuoso.practicejournal.feature.performances.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.ProgrammeDraw
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.domain.behind
import com.virtuoso.practicejournal.feature.library.domain.on
import com.virtuoso.practicejournal.feature.library.state.ComposerSearch
import com.virtuoso.practicejournal.feature.library.state.MaterialSearch
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.performances.domain.ToPlay
import com.virtuoso.practicejournal.feature.performances.domain.stopsOf
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.domain.entriesOf
import com.virtuoso.practicejournal.feature.planning.domain.routineEnd
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.practice.data.SessionLog
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

private fun SubjectRepository.nameOf(r: StudyRoutine) = r.name ?: this[r.subjectId]?.name ?: "—"

/** The repertoire and the events it is played at, for the screens that show them. */
@Stable
class PerformanceModels(
    private val performances: PerformanceRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val sessions: SessionRepository, private val subjects: SubjectRepository, private val questions: QuestionRepository, private val log: SessionLog,
    private val profiles: ProfileRepository, private val clock: Clock, private val random: () -> Double, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** Whether the events are part of the app, or only the repertoire is. */
    val showsEvents by live { profiles.shows(Feature.performances) }
    /** Whether what is played from memory is part of the app. */
    val showsMemory by live { profiles.shows(Feature.memory) }
    fun repertoire() = RepertoireModel(library, feedback, t)
    fun events() = EventsModel(performances, calendar)
    fun event(id: Int) = EventModel(id, performances, routines, library, subjects, calendar, feedback, t)
    fun removal(event: PerformanceEvent) = EventRemoval(event, performances, routines, subjects, calendar, feedback, t)
    /** `state`: how far it has come, kept by whoever draws it. */
    fun rehearsal(eventId: Int, state: MutableState<Rehearsed>) = RehearsalModel(eventId, state, performances, library, sessions, profiles, log, clock, random, feedback, t)
    fun readiness(eventId: Int, itemId: Int) = ReadinessModel(eventId, itemId, performances, library, sessions, questions)
    /** Of a new event with 0; null when it is gone. */
    fun form(id: Int) = performances[id].let { event -> if (id != 0 && event == null) null else EventForm(event, performances, routines, library, subjects, MaterialSearch(library, subjects, sessions, calendar, t), calendar, feedback, t) }
    fun evidence(item: LibraryItem) = live { library.evidenceOf(item) }
    /** How ready each piece of an event is. */
    fun evidence(event: PerformanceEvent) = live { performances.readiness(event.id).map { it.second } }
}

/** The pieces kept in repertoire, searched and in order. */
@Stable
class RepertoireModel(private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    val list = ComposerSearch(t, library::repertoire, { it.composer }) { listOf(it.title, it.composer, it.catalog) }
    fun remove(item: LibraryItem) { feedback.undoable(t("repertoire.removed"), { library.setInRepertoire(item.id, false) }) { library.setInRepertoire(item.id, true) } }
}

/** Concerts, exams and auditions, searched and by date. */
@Stable
class EventsModel(private val performances: PerformanceRepository, private val calendar: Calendar) {
    var search by mutableStateOf("")
    var kind by mutableStateOf<PerformanceKind?>(null)
    /** Null: past ones too. */
    var upcoming by mutableStateOf<Boolean?>(null)
    private val all by live { performances.active() }
    val isEmpty by live { all.isEmpty() }
    val kinds by live { all.map { it.kind }.distinct() }
    val found by live { all.filter { (kind == null || it.kind == kind) && (upcoming == null || (it.date >= calendar.today) == upcoming) && matchesSearch(search, it.name, it.venue) }.sortedBy { it.date } }
    fun daysLeft(event: PerformanceEvent) = daysBetween(calendar.today, event.date)
    fun clearFilters() { search = ""; kind = null; upcoming = null }
}

/** One event: how ready each piece of its programme is, the least ready first, and which routines study it. */
@Stable
class EventModel(
    private val id: Int, private val performances: PerformanceRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    val event by live { performances[id] }
    val programme by live { performances.readiness(id).sortedByDescending { (_, e) -> e.behind } }
    private val stops by live { performances.stops(id) }
    /** What a piece is drawn with. */
    fun drawsOf(piece: LibraryItem) = stops.filter { it.draw != null && piece.id in it.itemIds }
    private val parts by live { performances.sections(id) }
    /** The sections played of a piece; none = it is played whole. */
    fun sectionsOf(piece: LibraryItem) = parts[piece.id].orEmpty()
    /** Whether it can still be rehearsed. */
    val toCome by live { event.let { it != null && it.date >= calendar.today } }
    /** Whether a routine can still prepare it. */
    val ahead by live { event.let { it != null && it.date > calendar.today } }
    private val studying by live { routines.studying(shiftDay(calendar.today, 1)) }
    /** The routines that study a piece, by name. */
    fun studies(piece: LibraryItem) = studying[piece.id].orEmpty().map(subjects::nameOf)
    fun nameOf(r: StudyRoutine) = subjects.nameOf(r)
    /** The groups on this event that can take a piece, with their routine. */
    fun groupsFor(piece: LibraryItem): List<Pair<StudyRoutine, StudyGroup>> = routines.following(id).filter { it.subjectId == piece.subjectId && routineEnd(it) > calendar.today }.flatMap { r -> r.groups.filter { it.eventId == id }.map { r to it } }
    fun add(piece: LibraryItem, routine: StudyRoutine, group: StudyGroup) = feedback.attempt(done = t("toast.routineUpdated")) {
        routines.updateRoutine(routine.id) { r -> r.copy(groups = r.groups.map { if (it.id == group.id) it.with(entriesOf(piece, parts)) else it }) }
    }
}

/** An event about to be deleted, and what becomes of each routine that follows it. */
@Stable
class EventRemoval(
    private val event: PerformanceEvent, private val performances: PerformanceRepository, private val routines: RoutineRepository, private val subjects: SubjectRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    val following = routines.following(event.id)
    private val pieces = performances.programmeIds(event.id).toSet()
    /** The routines that give up the pieces of the programme; the others go on as before. */
    private var emptied by mutableStateOf(emptySet<Int>())
    fun givesUp(r: StudyRoutine) = r.id in emptied
    fun giveUp(r: StudyRoutine, on: Boolean) { emptied = if (on) emptied + r.id else emptied - r.id }
    /** Nothing is left of these, so they are deleted too. */
    val ending by live { following.filter { it.id in emptied && routines.left(it, event.id, pieces) == null } }
    /** The groups on an event already past had stopped: without it they start again. */
    fun restarts(r: StudyRoutine) = event.date <= calendar.today && routineEnd(r) > calendar.today
    fun nameOf(r: StudyRoutine) = subjects.nameOf(r)
    fun remove() = feedback.attempt(done = t("toast.deleted")) { performances.remove(event.id, emptied) }
}

/** What the log holds for one piece of a programme. */
@Stable
class ReadinessModel(eventId: Int, itemId: Int, performances: PerformanceRepository, library: LibraryRepository, sessions: SessionRepository, questions: QuestionRepository) {
    /** Null once the event, the piece or its place in the programme is gone. */
    val item by live { library[itemId]?.takeIf { it.active && performances[eventId] != null && itemId in performances.programmeIds(eventId) } }
    /** The sections played of it; null = it is played whole. */
    val played by live { performances.sections(eventId)[itemId] }
    val evidence by live { item?.let { library.evidenceOf(it, played) } }
    val sessions by live { sessions.ofItem(itemId).let { all -> played?.let(all::on) ?: all } }
    val questions by live { questions.of(itemId) }
}

/** An event being written, with its programme. */
@Stable
class EventForm(
    event: PerformanceEvent?, private val performances: PerformanceRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, /** What the programme is picked from: at first the materials of the subject of the event. */ val search: MaterialSearch, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    init { search.filter = LibraryFilter(subjectId = event?.subjectId) }
    val subjects by live { subjectRepository.active() }
    val isNew = event == null
    var draft by mutableStateOf(event ?: PerformanceEvent(name = "", kind = PerformanceKind.concert, date = calendar.today))
    var programme by mutableStateOf(event?.let { performances.programme(it.id) }.orEmpty().map { it.id }); private set
    fun pickSubject(id: Int?) { draft = draft.copy(subjectId = id); search.filter = search.filter.copy(subjectId = id) }
    private var parts by mutableStateOf(event?.let { performances.sections(it.id) }.orEmpty().mapValues { (_, own) -> own.map { it.id } })
    private val sections by live { library.sectionsOf(programme.toSet()).groupBy { it.itemId } }
    /** What can be picked of a piece of the programme, to play only that; nothing of one that is drawn, as the draw says it. */
    fun sectionsOf(piece: LibraryItem) = if (drawsOf(piece).isEmpty()) sections[piece.id].orEmpty() else emptyList()
    /** None = it is played whole. */
    fun chosenOf(piece: LibraryItem) = parts[piece.id].orEmpty()
    fun pickSections(itemId: Int, ids: List<Int>) { parts = if (ids.isEmpty()) parts - itemId else parts + (itemId to ids) }
    val valid get() = draft.name.isNotBlank() && draft.date.isNotEmpty()
    private val chosen by live { library[programme].filter { it.active }.associateBy { it.id }.let { programme.mapNotNull(it::get) } }
    /** The programme in the order it is played: what is drawn together moves together. */
    val stops by live { stopsOf(chosen, draft.draws, parts, library::sectionsOf) }
    fun move(from: Int, to: Int) = stops.moved(from, to).let { next -> programme = next.flatMap { it.itemIds }.distinct(); draft = draft.copy(draws = next.mapNotNull { it.draw }.ifEmpty { null }) }
    /** Of a new draw with null; what it draws from joins the programme. */
    fun draw(old: ProgrammeDraw?) = DrawForm(old, library, t) { new ->
        val draws = draft.draws.orEmpty(); draft = draft.copy(draws = (if (old == null) draws + listOfNotNull(new) else draws.mapNotNull { if (it == old) new else it }).ifEmpty { null })
        programme = (programme + new?.from.orEmpty().map { it.item }).distinct()
    }
    /** What a piece is drawn with. */
    fun drawsOf(piece: LibraryItem) = stops.filter { it.draw != null && piece.id in it.itemIds }.joinToString { it.name }
    /** Starts from what was suggested: nothing is saved yet. */
    fun take(event: PerformanceEvent, pieces: List<Int>) { draft = event; programme = pieces }
    fun include(piece: LibraryItem, on: Boolean) { programme = if (on) programme + piece.id else programme - piece.id }
    val changed by changes { listOf(draft, programme, parts) }
    /** All that can be asked on the day, a piece with sections by the section. */
    private val asked by live { stops.flatMap { it.from }.flatMap { p -> if (p.sectionId != null) listOf(p) else sections[p.itemId].orEmpty().map { ToPlay(p.itemId, it.id) }.ifEmpty { listOf(p) } }.toSet() }
    private val first = asked
    /** The names of what was just added and no routine studies: of a piece only the sections, unless it is all of them. Null when nothing is left out. */
    private fun leftOut(day: String): String? {
        val pieces = routines.studying(day).keys; val studied = routines.sectionsStudied(day)
        return (asked - first).filter { if (it.sectionId == null) it.itemId !in pieces else it.sectionId !in studied }.groupBy({ it.itemId }, { it.sectionId }).map { (id, ids) ->
            val own = sections[id].orEmpty(); listOfNotNull(library[id]?.title, own.filter { it.id in ids }.takeIf { it.size < own.size }?.joinToString(limit = 4, truncated = "…") { it.label }).joinToString(" · ")
        }.joinToString("; ", limit = 3, truncated = "…").orNull()
    }
    private val once = SaveOnce(feedback)
    /** Tells also which routines followed the change and what they did not take in: of a new event how many pieces none studies, of a changed one what to add to them by hand. */
    fun save() = once {
        val drawn = performances.save(draft.copy(name = draft.name.trim()), programme, parts).routines.mapNotNull { routines[it] }
        val day = shiftDay(calendar.today, 1); val planned = draft.date >= day && routines.active().isNotEmpty()
        val left = if (isNew && planned) routines.studying(day).keys.let { studied -> programme.count { it !in studied } } else 0
        val told = listOfNotNull(
            t(if (isNew) "toast.added" else "toast.updated"), if (drawn.isEmpty()) null else t("performances.routinesUpdated", "names" to drawn.joinToString { subjectRepository.nameOf(it) }), if (left == 0) null else t("performances.unstudied", "count" to left),
        ).joinToString(" · ")
        val names = if (isNew || !planned) null else leftOut(day)
        if (names == null) feedback.toast(told) else feedback.toast(t("performances.addByHand", "names" to names), 10_000, over = told)
    }
}

/** A draw being written, from any material of the library; `keep` puts it in the event, null takes it away. */
@Stable
class DrawForm(old: ProgrammeDraw?, private val library: LibraryRepository, private val t: Texts, private val keep: (ProgrammeDraw?) -> Unit) {
    val isNew = old == null
    var name by mutableStateOf(old?.name.orEmpty())
    var count by mutableStateOf<Int?>(old?.count ?: 1)
    private var from by mutableStateOf(old?.from.orEmpty().filter { library[it.item]?.active == true })
    /** The materials, each with all its sections and the ones drawn from; none of them = it is drawn whole. */
    val picked by live { from.mapNotNull { p -> library[p.item]?.let { item -> val sections = library.sectionsOf(item.id); Triple(item, sections, sections.map { it.id }.filter { it in p.sections }) } } }
    /** Of technique usually one key is asked, not all of them. */
    fun pick(ids: List<Int>, on: Boolean) { from = if (on) from + (ids - from.map { it.item }.toSet()).map { id -> Picked(id, if (library[id]?.kind == LibraryKind.technique) library.sectionsOf(id).map { it.id } else emptyList()) } else from.filter { it.item !in ids } }
    fun pickSections(itemId: Int, ids: List<Int>) { from = from.map { if (it.item == itemId) Picked(itemId, ids) else it } }
    private val draw get() = ProgrammeDraw(name.trim(), count ?: 0, from)
    /** How many there are to draw from. */
    val total by live { stopsOf(picked.map { it.first }, listOf(draw), emptyMap(), library::sectionsOf).sumOf { it.from.size } }
    val problem by live { if (total > 0 && (count ?: 0) > total) t("draw.tooMany", "total" to total) else null }
    val valid by live { name.isNotBlank() && (count ?: 0) in 1..total }
    val changed by changes { listOf(name, count, from) }
    fun save() = keep(draw)
    fun remove() = keep(null)
}
