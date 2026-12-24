package com.virtuoso.practicejournal.feature.performances.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.SaveOnce
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** The repertoire and the events it is played at, for the screens that show them. */
@Stable
class PerformanceModels(
    private val performances: PerformanceRepository, private val library: LibraryRepository, private val sessions: SessionRepository, private val subjects: SubjectRepository, private val questions: QuestionRepository,
    private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** Whether the events are part of the app, or only the repertoire is. */
    val showsEvents by live { profiles.shows(Feature.performances) }
    fun repertoire() = RepertoireModel(library, feedback, t)
    fun events() = EventsModel(performances, calendar, feedback, t)
    fun event(id: Int) = EventModel(id, performances, library, feedback, t)
    fun readiness(eventId: Int, itemId: Int) = ReadinessModel(eventId, itemId, performances, library, sessions, questions)
    fun form(event: PerformanceEvent?) = EventForm(event, performances, library, subjects, calendar, feedback, t)
    fun evidence(item: LibraryItem) = live { library.evidenceOf(item) }
    /** How ready each piece of an event is. */
    fun evidence(event: PerformanceEvent) = live { performances.programme(event.id).map(library::evidenceOf) }
}

/** The pieces kept in repertoire, searched and in order. */
@Stable
class RepertoireModel(private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    var search by mutableStateOf("")
    var composer by mutableStateOf<String?>(null)
    private val names by live { alphabetical(t.lang.locale) }
    private val all by live { library.repertoire() }
    val isEmpty by live { all.isEmpty() }
    val composers by live { all.mapNotNull { it.composer }.distinct().sortedWith(names) }
    val found by live { all.filter { (composer == null || it.composer == composer) && matchesSearch(search, it.title, it.composer, it.catalog) }.sortedWith(compareBy(names) { it.title }) }
    fun clearFilters() { search = ""; composer = null }
    fun remove(item: LibraryItem) { feedback.undoable(t("repertoire.removed"), { library.setInRepertoire(item.id, false) }) { library.setInRepertoire(item.id, true) } }
}

/** Concerts, exams and auditions, searched and by date. */
@Stable
class EventsModel(private val performances: PerformanceRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts) {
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
    fun remove(event: PerformanceEvent) = feedback.attempt(done = t("toast.deleted")) { performances.remove(event.id) }
}

/** One event: how ready each piece of its programme is, the least ready first. */
@Stable
class EventModel(private val id: Int, private val performances: PerformanceRepository, private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    val event by live { performances[id] }
    val programme by live { performances.programme(id).map { it to library.evidenceOf(it) }.sortedByDescending { (_, e) -> e.toDo.size + e.lowConfidence.size } }
    fun remove() = feedback.attempt(done = t("toast.deleted")) { performances.remove(id) }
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
class EventForm(event: PerformanceEvent?, private val performances: PerformanceRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, calendar: Calendar, feedback: Feedback, private val t: Texts) {
    val subjects by live { subjectRepository.active() }
    val isNew = event == null
    var draft by mutableStateOf(event ?: PerformanceEvent(name = "", kind = PerformanceKind.concert, date = calendar.today))
    var programme by mutableStateOf(event?.let { performances.programmeIds(it.id) }.orEmpty()); private set
    var search by mutableStateOf("")
    val pieces by live { library.active().filter { it.kind.performable && matchesSearch(search, it.title, it.composer) }.sortedBy { it.title.lowercase() } }
    val valid get() = draft.name.isNotBlank() && draft.date.isNotEmpty()
    fun include(piece: LibraryItem, on: Boolean) { programme = if (on) programme + piece.id else programme - piece.id }
    private val once = SaveOnce(feedback)
    fun save() = once(t(if (isNew) "toast.added" else "toast.updated")) { performances.save(draft.copy(name = draft.name.trim()), programme) }
}
