package com.virtuoso.practicejournal.feature.progress.data

import com.virtuoso.practicejournal.core.domain.byMaterial
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.progress.domain.ProgressFilter
import com.virtuoso.practicejournal.feature.progress.domain.ProgressWeek
import com.virtuoso.practicejournal.feature.progress.domain.Summary
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPeriod
import com.virtuoso.practicejournal.feature.progress.domain.assignmentsBetween
import com.virtuoso.practicejournal.feature.progress.domain.pieceReport
import com.virtuoso.practicejournal.feature.progress.domain.weeklyProgress
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.sessions.data.Studied
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

private const val NOTES = 8

/** What the journal says over time, read from every feature that adds to it. */
class ProgressRepository(
    private val sessions: SessionRepository, private val tasks: TaskRepository, private val library: LibraryRepository, private val subjects: SubjectRepository,
    private val lessons: LessonRepository, private val performances: PerformanceRepository, private val profiles: ProfileRepository, private val clock: Clock,
) {
    /** `weeks` weeks of progress ending at `end`, from the sessions of those weeks alone. */
    fun progressWeeks(filter: ProgressFilter, weeks: Int, end: String, about: Studied? = null): List<ProgressWeek> {
        // weeklyProgress counts whole weeks, the one of `end` included to its last day.
        val between = sessions.between(shiftDay(end, -7 * weeks), shiftDay(end, 6), about)
        val logged = filter.itemId?.let { id -> between.byMaterial(library.sectionIds(id).associateWith { id })[id].orEmpty() } ?: between
        return weeklyProgress(logged, tasks[logged.mapNotNull { it.taskId }], filter, weeks, end, profiles.profile.weekStart)
    }

    /** The report of a period, on one subject or on all. */
    fun summary(period: SummaryPeriod, subjectId: Int?, i18n: I18n): Summary {
        val lang = i18n.lang; fun <R> List<R>.ofSubject(subject: (R) -> Int?) = if (subjectId == null) this else filter { subject(it) == subjectId }
        val (from, to) = period; val logged = sessions.between(from, to).ofSubject { it.subjectId }; val before = period.previous.let { sessions.between(it.first, it.second) }.ofSubject { it.subjectId }
        return Summary(
            i18n("print.title"), "${formatDate(from, lang, DateStyle.medium)} – ${formatDate(to, lang, DateStyle.medium)}", listOfNotNull(profiles.profile?.name.orNull(), subjects[subjectId]?.name).joinToString(" · ").orNull(), logged.size, "${logged.distinctBy { it.date }.size} / ${period.days}",
            pieceReport(logged, before, library.active(), library.sections(), i18n("history.untitled")), if (profiles.shows(Feature.lessons)) assignmentsBetween(lessons.assignments(), lessons.all().ofSubject { it.subjectId }, period.lessonFrom, to).map { it.text } else null, performances.upcoming(clock.today(), subjectId),
            logged.filter { !it.notes.isNullOrBlank() }.take(NOTES).map { formatDate(it.date, lang, DateStyle.dayMonth) to it.notes!! }, i18n("print.generated", "date" to formatDate(clock.today(), lang, DateStyle.medium)),
        )
    }
}
