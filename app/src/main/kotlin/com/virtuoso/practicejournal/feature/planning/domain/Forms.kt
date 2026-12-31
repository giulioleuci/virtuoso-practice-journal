package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.weekday

/** Problems of a task, new or edited. */
fun taskErrors(subjectId: Int?, linkType: TaskLinkType?, itemId: Int?, collectionId: Int?, title: String, date: String, plan: List<SegmentEntry>, t: I18n): List<String> = listOfNotNull(
    "errors.pickSubject".takeIf { subjectId == null }, "errors.pickItem".takeIf { linkType == TaskLinkType.item && itemId == null }, "errors.pickCollection".takeIf { linkType == TaskLinkType.collection && collectionId == null },
    "errors.titleRequired".takeIf { title.isBlank() }, "errors.dateRequired".takeIf { date.isEmpty() }, "errors.bpmRange".takeIf { plan.any { it.bpm != null && it.bpm !in BPM_MIN..BPM_MAX } },
).map { t(it) }

enum class EndMode { never, nextLesson, date, count }
/** The "repeat" choices of a task. Numbers are null while their field is empty. */
data class RecurrenceState(
    val enabled: Boolean = false, val kind: RecurrenceKind = RecurrenceKind.weekdays, val days: List<Int>, val everyX: Int = 2, val startDate: String,
    val endMode: EndMode = EndMode.never, val endDate: String = "", val occurrences: Int = 10, val excluded: List<String> = emptyList(), val skipHolidays: Boolean = false, val pauses: List<Pause>? = null, val included: List<String> = emptyList(),
    /** Over once all is studied, counting from `since`; null: from its first day. */
    val once: Boolean = false, val since: String? = null,
) {
    constructor(rule: TaskRecurrence) : this(
        true, rule.kind, rule.days ?: listOf(weekday(rule.startDate)), rule.everyXDays ?: 1, rule.startDate,
        if (rule.finished != null) EndMode.date else if (rule.occurrences != null) EndMode.count else if (rule.endDate == null || rule.endDate == openEnd(rule.startDate)) EndMode.never else EndMode.date,
        (rule.finished ?: rule.endDate).orEmpty(), rule.occurrences ?: 10, rule.excluded.orEmpty(), rule.skipHolidays == true, rule.pauses, rule.included.orEmpty(), rule.once != null, rule.once,
    )
    fun build(nextLessonDate: String?): TaskRecurrence? = if (!enabled) null else TaskRecurrence(
        kind, days.sorted().takeIf { kind == RecurrenceKind.weekdays }, everyX.takeIf { kind == RecurrenceKind.interval }, startDate,
        when (endMode) { EndMode.date -> endDate.ifEmpty { null }; EndMode.nextLesson -> nextLessonDate; EndMode.never -> startDate.ifEmpty { null }?.let(::openEnd); EndMode.count -> null }, occurrences.takeIf { endMode == EndMode.count },
        excluded.sorted().ifEmpty { null }, true.takeIf { skipHolidays }, pauses, (since ?: startDate).takeIf { once },
        included = included.filter { it >= startDate }.sorted().ifEmpty { null },
    )
    fun errors(nextLessonDate: String?, t: I18n): List<String> = if (!enabled) emptyList() else listOfNotNull(
        "errors.pickOneDay".takeIf { kind == RecurrenceKind.weekdays && days.isEmpty() }, "errors.intervalRange".takeIf { kind == RecurrenceKind.interval && everyX !in 1..60 },
        "errors.setEndDate".takeIf { endMode == EndMode.date && (endDate.isEmpty() || endDate < startDate) }, "errors.noUpcomingLesson".takeIf { endMode == EndMode.nextLesson && nextLessonDate == null },
        "errors.occurrencesRange".takeIf { endMode == EndMode.count && occurrences !in 1..200 },
    ).map { t(it) }
}

/** Title offered for the picked material: the piece, plus its section or how many. */
fun linkedTitle(item: LibraryItem, sections: List<Segment>, t: I18n): String =
    if (sections.isEmpty()) item.title else "${item.title} — ${if (sections.size == 1) sections[0].label else t("library.segments", "count" to sections.size)}"

/** What `task` plans, again and again. */
fun Task.repeated(rule: TaskRecurrence) = Series(subjectId = subjectId, linkType = linkType, itemId = itemId, collectionId = collectionId, title = title, importance = importance, plan = plan, subtaskOrder = subtaskOrder, executionNotes = executionNotes, rule = rule)
/** The task of one day. */
fun Series.on(date: String, now: Long = 0) = Task(date = date, subjectId = subjectId, linkType = linkType, itemId = itemId, collectionId = collectionId, title = title, importance = importance, plan = plan, subtaskOrder = subtaskOrder, executionNotes = executionNotes, seriesId = id.takeIf { it != 0 }, createdAt = now)
fun Series.with(task: Task) = copy(title = task.title, importance = task.importance, plan = task.plan, executionNotes = task.executionNotes)
/** Edited for its day alone: later changes of its series or routine leave it as it is. */
fun Task.byHand() = if (tempoOwner != null) copy(customized = true) else this
fun Series.with(skip: SkipSettings) = copy(skipLevels = skip.skipLevels, skipWindow = skip.skipWindow, skipRunDays = skip.skipRunDays)
/** "every 2 days · until 30/06/2026" for a series; weekday series leave their days to the caller. */
fun recurrenceSummary(rec: TaskRecurrence, t: I18n): String = listOfNotNull(
    if (rec.kind == RecurrenceKind.weekdays) null else t("recurrence.summaryEvery", "count" to (rec.everyXDays ?: 1)),
    (rec.finished ?: rec.endDate)?.let { t("recurrence.summaryUntil", "date" to formatDate(it, t.lang)) } ?: rec.occurrences?.let { t("recurrence.summaryOccurrences", "count" to it) },
    t("recurrence.summaryOnce").takeIf { rec.once != null && rec.finished == null },
).joinToString(" · ")
