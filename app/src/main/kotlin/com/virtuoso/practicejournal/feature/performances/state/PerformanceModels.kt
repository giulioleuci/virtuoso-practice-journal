package com.virtuoso.practicejournal.feature.performances.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.changes
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.state.ComposerSearch
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.domain.routineEnd
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

private fun SubjectRepository.nameOf(r: StudyRoutine) = r.name ?: this[r.subjectId]?.name ?: "—"

/** The repertoire and the events it is played at, for the screens that show them. */
@Stable
class PerformanceModels(
    private val performances: PerformanceRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val sessions: SessionRepository, private val subjects: SubjectRepository, private val questions: QuestionRepository,
    private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** Whether the events are part of the app, or only the repertoire is. */
    val showsEvents by live { profiles.shows(Feature.performances) }
    /** Whether what is played from memory is part of the app. */
    val showsMemory by live { profiles.shows(Feature.memory) }
    fun repertoire() = RepertoireModel(library, feedback, t)
    fun events() = EventsModel(performances, calendar)
    fun event(id: Int) = EventModel(id, performances, routines, library, subjects, calendar, feedback, t)
    fun removal(event: PerformanceEvent) = EventRemoval(event, performances, routines, subjects, calendar, feedback, t)
    fun readiness(eventId: Int, itemId: Int) = ReadinessModel(eventId, itemId, performances, library, sessions, questions)
    /** Of a new event with 0; null when it is gone. */
    fun form(id: Int) = performances[id].let { event -> if (id != 0 && event == null) null else EventForm(event, performances, routines, library, subjects, calendar, feedback, t) }
    fun evidence(item: LibraryItem) = live { library.evidenceOf(item) }
    /** How ready each piece of an event is. */
    fun evidence(event: PerformanceEvent) = live { performances.programme(event.id).map(library::evidenceOf) }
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
    val programme by live { performances.programme(id).map { it to library.evidenceOf(it) }.sortedByDescending { (_, e) -> e.toDo.size + e.lowConfidence.size } }
    /** Whether a routine can still prepare it. */
    val ahead by live { event.let { it != null && it.date > calendar.today } }
    private val studying by live { routines.studying(shiftDay(calendar.today, 1)) }
    /** The routines that study a piece, by name. */
    fun studies(piece: LibraryItem) = studying[piece.id].orEmpty().map(subjects::nameOf)
    fun nameOf(r: StudyRoutine) = subjects.nameOf(r)
    /** The groups on this event that can take a piece, with their routine. */
    fun groupsFor(piece: LibraryItem): List<Pair<StudyRoutine, StudyGroup>> = routines.following(id).filter { it.subjectId == piece.subjectId && routineEnd(it) > calendar.today }.flatMap { r -> r.groups.filter { it.eventId == id }.map { r to it } }
    fun add(piece: LibraryItem, routine: StudyRoutine, group: StudyGroup) = feedback.attempt(done = t("toast.routineUpdated")) {
        routines.updateRoutine(routine.id) { r -> r.copy(groups = r.groups.map { if (it.id == group.id) it.with(listOf(StudyPoolEntry(PoolType.item, piece.id))) else it }) }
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
    val evidence by live { item?.let(library::evidenceOf) }
    val sessions by live { sessions.ofItem(itemId) }
    val questions by live { questions.of(itemId) }
}

/** An event being written, with its programme. */
@Stable
class EventForm(
    event: PerformanceEvent?, private val performances: PerformanceRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    val subjects by live { subjectRepository.active() }
    val isNew = event == null
    var draft by mutableStateOf(event ?: PerformanceEvent(name = "", kind = PerformanceKind.concert, date = calendar.today))
    var programme by mutableStateOf(event?.let { performances.programme(it.id) }.orEmpty().map { it.id }); private set
    var search by mutableStateOf("")
    var kind by mutableStateOf<LibraryKind?>(null)
    fun clearFilters() { search = ""; kind = null }
    private val all by live { library.active() }
    val kinds by live { LibraryKind.entries.filter { k -> all.any { it.kind == k } } }
    val pieces by live { all.filter { (kind == null || it.kind == kind) && matchesSearch(search, it.title, it.composer) }.sortedBy { it.title.lowercase() } }
    val valid get() = draft.name.isNotBlank() && draft.date.isNotEmpty()
    fun include(piece: LibraryItem, on: Boolean) { programme = if (on) programme + piece.id else programme - piece.id }
    val changed by changes { listOf(draft, programme) }
    private val first = programme.toSet()
    private val once = SaveOnce(feedback)
    /** Tells also which routines followed the change and, once pieces were added, how many of the programme none studies. */
    fun save() = once {
        val drawn = performances.save(draft.copy(name = draft.name.trim()), programme).routines.mapNotNull { routines[it] }
        val left = if (programme.all { it in first } || draft.date <= calendar.today || routines.active().isEmpty()) 0 else routines.studying(shiftDay(calendar.today, 1)).keys.let { studied -> programme.count { it !in studied } }
        feedback.toast(listOfNotNull(
            t(if (isNew) "toast.added" else "toast.updated"), if (drawn.isEmpty()) null else t("performances.routinesUpdated", "names" to drawn.joinToString { subjectRepository.nameOf(it) }), if (left == 0) null else t("performances.unstudied", "count" to left),
        ).joinToString(" · "))
    }
}
