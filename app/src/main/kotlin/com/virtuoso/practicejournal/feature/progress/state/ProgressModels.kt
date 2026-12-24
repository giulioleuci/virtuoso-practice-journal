package com.virtuoso.practicejournal.feature.progress.state

import android.util.Log
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.progress.data.ProgressRepository
import com.virtuoso.practicejournal.feature.progress.domain.HistoryGrouping
import com.virtuoso.practicejournal.feature.progress.domain.ProgressFilter
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPreset
import com.virtuoso.practicejournal.feature.progress.domain.groupSessions
import com.virtuoso.practicejournal.feature.progress.domain.practiceStats
import com.virtuoso.practicejournal.feature.progress.domain.sessionActivity
import com.virtuoso.practicejournal.feature.progress.domain.shareBy
import com.virtuoso.practicejournal.feature.progress.domain.summaryPeriod
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable

/** What the practice adds up to, for whatever shows it. The states passed in outlive the visit's absence from the screen: whoever draws keeps them. */
@Stable
class ProgressModels(
    private val progress: ProgressRepository, private val sessions: SessionRepository, private val tasks: TaskRepository, private val library: LibraryRepository, private val subjects: SubjectRepository,
    private val lessons: LessonRepository, private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    fun analysis(period: MutableState<Period>) = AnalysisModel(period, progress, sessions, library, subjects, profiles, calendar, feedback, t)
    fun history(view: MutableState<HistoryView>) = HistoryModel(view, sessions, tasks, library, subjects, t)
    fun newReport() = ReportView(from = shiftDay(calendar.today, -6), to = calendar.today)
    /** Of one subject, or of all. */
    fun report(subjectId: Int?, view: MutableState<ReportView>) = ReportModel(subjectId, view, progress, subjects, lessons, profiles, calendar, t)
}

/** From a day to another, empty for no limit. */
@Serializable
data class Period(val from: String = "", val to: String = "")

/** Charts and trends of the practice, apart from the log of the sessions. */
@Stable
class AnalysisModel(
    period: MutableState<Period>, private val progress: ProgressRepository, private val sessions: SessionRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository,
    private val profiles: ProfileRepository, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    var period by period
    private val from by live { this.period.from.orNull() }
    private val to by live { this.period.to.orNull() }
    val isRanged by live { from != null || to != null }

    val total by live { sessions.count(from, to) }
    /** The charts draw 90 days at most: older sessions are only counted. */
    private val drawn by live { sessions.between(maxOf(from.orEmpty(), shiftDay(minOf(to ?: calendar.today, calendar.today), -89)), to) }
    val activity by live { sessionActivity(drawn.map { it.date }, from, to, calendar.today) }
    val stats by live { practiceStats(drawn, activity.from, activity.to) }
    /** The days of the week, from the one the musician starts with. */
    val weekdays by live { val first = profiles.profile.weekStart; List(7) { (first + it) % 7 } }
    fun share(byItem: Boolean) = live { shareBy(drawn.filter { it.date in activity.from..activity.to }) { s -> (if (byItem) s.snapshot?.itemTitle else s.snapshot?.subjectName).orNull()?.let { it to it } } }

    // What the trends are about.
    var subjectId by mutableStateOf<Int?>(null); private set
    var itemId by mutableStateOf<Int?>(null); private set
    var sectionId by mutableStateOf<Int?>(null); private set
    var weeks by mutableIntStateOf(WEEKS); private set
    /** How many spans of `weeks` before the last one. */
    private var back by mutableIntStateOf(0)
    fun pickSubject(id: Int?) { subjectId = id; pickItem(null) }
    fun pickItem(id: Int?) { itemId = id; pickSection(null) }
    fun pickSection(id: Int?) { sectionId = id; back = 0 }
    fun span(count: Int) { weeks = count; back = 0 }
    fun clearChoice() { pickSubject(null); span(WEEKS) }
    val subjects by live { subjectRepository.active() }
    private val allItems by live { library.active() }
    val items by live { allItems.filter { subjectId == null || it.subjectId == subjectId }.sortedWith(compareBy(alphabetical()) { it.title }) }
    val sections by live { itemId?.let { library.sectionsOf(it) }.orEmpty() }
    val subjectName by live { subjectId?.let { subjectRepository[it]?.name ?: "$it" } }
    val itemTitle by live { itemId?.let { library[it]?.title ?: "$it" } }
    val sectionName by live { sectionId?.let { library.section(it)?.label ?: "$it" } }
    /** The last day of the span shown. */
    val end by live { shiftDay(to ?: calendar.today, -back * weeks * 7) }
    val start by live { shiftDay(end, 1 - weeks * 7) }
    private val firstDay by live { sessions.practiceDays().firstOrNull() }
    val hasEarlier by live { firstDay.let { it != null && end >= it } }
    val hasLater by live { back > 0 }
    fun earlier() { back += 1 }
    fun later() { back -= 1 }
    val rows by live { progress.progressWeeks(ProgressFilter(subjectId, itemId, sectionId, from, to), weeks, end) }

    /** Hands `share` the name of the file, its title and what the charts are about, and says how it went. */
    suspend fun export(share: suspend (String, String, List<String>) -> Unit) {
        val all = t("common.all"); val day = { date: String? -> date?.let { formatDate(it, t.lang) } ?: "…" }
        val lines = listOf(
            "${t("analytics.pdfPeriod")}: ${day(from)} – ${day(to)}", "${t("common.subject")}: ${subjectName ?: all}", "${t("progress.item")}: ${itemTitle ?: t("progress.allItems")}",
            "${t("progress.segment")}: ${sectionName ?: t("progress.allSegments")}", "${t("analytics.pdfWeeks")}: $weeks",
        )
        try { share("analytics-${calendar.today}.pdf", t("analytics.title"), lines); feedback.toast(t("analytics.pdfDone")) } catch (e: Exception) { currentCoroutineContext().ensureActive(); Log.w("Virtuoso", e); feedback.toast(t("analytics.pdfError")) }
    }
    companion object { const val WEEKS = 12 }
}

private const val PAGE = 15
private fun pages(count: Int) = maxOf(1, (count + PAGE - 1) / PAGE)
/** How the history is looked at. */
@Serializable
data class HistoryView(val period: Period = Period(), val by: HistoryGrouping = HistoryGrouping.day, val newestFirst: Boolean = true, val subjectId: Int? = null, val kind: LibraryKind? = null)

/** Every session logged, gathered by day, task, material or section, a page at a time. */
@Stable
class HistoryModel(view: MutableState<HistoryView>, private val sessions: SessionRepository, private val tasks: TaskRepository, private val library: LibraryRepository, private val subjectRepository: SubjectRepository, private val t: Texts) {
    private var kept by view
    private var asked by mutableIntStateOf(0)
    var view get() = kept; set(value) { kept = value; asked = 0 }
    private val from by live { this.view.period.from.orNull() }
    private val to by live { this.view.period.to.orNull() }
    private val bySubject by live { subjectRepository.all().associateBy { it.id } }
    fun subject(id: Int?) = bySubject[id]
    val subjects by live { bySubject.values.filter { it.deletedAt == null } }

    /** By day and unfiltered, a page is known from the days alone: only its sessions are read, not the whole history. */
    private val byDay by live { this.view.run { by == HistoryGrouping.day && subjectId == null && kind == null } }
    private val days by live { sessions.practiceDays(from, to).let { if (this.view.newestFirst) it.asReversed() else it } }
    private val dayPage by live { minOf(asked, pages(days.size) - 1) }
    private val items by live { library.active().associateBy { it.id } }
    private val found by live {
        if (byDay) days.drop(dayPage * PAGE).take(PAGE).sorted().let { if (it.isEmpty()) emptyList() else sessions.between(it.first(), it.last()) }
        else sessions.between(from, to).filter { (this.view.subjectId == null || it.subjectId == this.view.subjectId) && (this.view.kind == null || items[it.itemId]?.kind == this.view.kind) }
    }
    private val sections by live { library.sections().associateBy { it.id } }
    private val collections by live { library.allCollections().associateBy { it.id } }
    private val all by live { groupSessions(found, this.view.by, this.view.newestFirst, items, sections, collections, t.current) }
    val pageCount by live { pages(if (byDay) days.size else all.size) }
    val page by live { if (byDay) dayPage else minOf(asked, pageCount - 1) }
    fun turnTo(page: Int) { asked = page }
    /** The ones on the page. */
    val groups by live { if (byDay) all else all.drop(page * PAGE).take(PAGE) }
    val count by live { if (byDay) sessions.count(from, to) else found.size }
    private val titles by live { tasks[groups.flatMap { g -> g.sessions.mapNotNull { it.taskId } }].associate { it.id to it.title } }
    /** A renamed task shows its current title. */
    fun titleOf(session: Session) = titles[session.taskId]
}

/** What a report covers. */
@Serializable
data class ReportView(val preset: SummaryPreset = SummaryPreset.week, val from: String, val to: String, val sinceLesson: Boolean = true)

/** The report of a period, to read or print. */
@Stable
class ReportModel(private val subjectId: Int?, view: MutableState<ReportView>, private val progress: ProgressRepository, private val subjects: SubjectRepository, private val lessons: LessonRepository, private val profiles: ProfileRepository, private val calendar: Calendar, private val t: Texts) {
    var view by view
    /** The subject is gone. */
    val isMissing by live { subjectId != null && subjects[subjectId]?.takeIf { it.deletedAt == null } == null }
    val summary by live {
        val held = if (this.view.sinceLesson && profiles.shows(Feature.lessons)) lessons.all().filter { subjectId == null || it.subjectId == subjectId } else emptyList()
        this.view.run { progress.summary(summaryPeriod(preset, from to to, calendar.today, held), subjectId, t.current) }
    }
}
