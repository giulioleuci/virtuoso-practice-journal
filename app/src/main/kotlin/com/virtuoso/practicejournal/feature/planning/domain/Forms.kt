package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Pause
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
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
    val endMode: EndMode = EndMode.never, val endDate: String = "", val occurrences: Int = 10, val excluded: List<String> = emptyList(), val skipHolidays: Boolean = false, val pauses: List<Pause>? = null,
) {
    constructor(rule: TaskRecurrence) : this(
        true, rule.kind, rule.days ?: listOf(weekday(rule.startDate)), rule.everyXDays ?: 1, rule.startDate,
        if (rule.occurrences != null) EndMode.count else if (rule.endDate == null || rule.endDate == openEnd(rule.startDate)) EndMode.never else EndMode.date,
        rule.endDate.orEmpty(), rule.occurrences ?: 10, rule.excluded.orEmpty(), rule.skipHolidays == true, rule.pauses,
    )
    fun build(nextLessonDate: String?): TaskRecurrence? = if (!enabled) null else TaskRecurrence(
        kind, days.sorted().takeIf { kind == RecurrenceKind.weekdays }, everyX.takeIf { kind == RecurrenceKind.interval }, startDate,
        when (endMode) { EndMode.date -> endDate.ifEmpty { null }; EndMode.nextLesson -> nextLessonDate; EndMode.never -> startDate.ifEmpty { null }?.let(::openEnd); EndMode.count -> null }, occurrences.takeIf { endMode == EndMode.count },
        excluded.sorted().ifEmpty { null }, true.takeIf { skipHolidays }, pauses,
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

/** What the form of an existing task holds. `segmentIds`: sections picked in the form; `planChanged`: their tempo, layers or repetitions were touched too. */
data class TaskEdit(
    val subjectId: Int, val linkType: TaskLinkType, val itemId: Int?, val collectionId: Int?, val title: String, val date: String, val plan: List<SegmentEntry>,
    val importance: TaskImportance, val executionNotes: String, val segmentIds: List<Int>, val planChanged: Boolean,
)
/** Traits belonging to the whole series; only the ones present were edited. */
data class SeriesEdit(val tempo: TempoEdit? = null, val skip: SkipSettings? = null, val order: SubtaskOrder? = null, val recurrence: TaskRecurrence? = null) { val any get() = tempo != null || skip != null || order != null || recurrence != null }
/** A new tempo rule, or none. */
data class TempoEdit(val rule: TempoProgressionRule?)
/** The task as edited. */
data class TaskPatch(val task: Task, val sectionsTouched: Boolean)

/** What saving the edit form writes. Series traits alone leave the activity itself alone; a change kept to this occurrence (`shared` false) marks it as customized, so later changes of its series or routine skip it. */
fun taskPatch(task: Task, edit: TaskEdit, series: SeriesEdit, shared: Boolean): TaskPatch {
    val title = edit.title.trim(); val notes = edit.executionNotes.trim()
    val sectionsTouched = edit.planChanged || edit.segmentIds != task.plan.sectionIds()
    val ownChange = sectionsTouched || edit.subjectId != task.subjectId || title != task.title || edit.date != task.date || edit.itemId != task.itemId || edit.collectionId != task.collectionId ||
        notes != task.executionNotes.orEmpty() || edit.importance != (task.importance ?: TaskImportance.medium)
    val traits = task.copy(subtaskOrder = series.order ?: task.subtaskOrder)
    if (!ownChange && series.any) return TaskPatch(traits, sectionsTouched = false)
    val generated = task.studyRoutineId != null || task.seriesRootId != null
    return TaskPatch(traits.copy(
        subjectId = edit.subjectId, linkType = edit.linkType, itemId = edit.itemId.takeIf { edit.linkType == TaskLinkType.item }, collectionId = edit.collectionId.takeIf { edit.linkType == TaskLinkType.collection },
        title = title, date = edit.date, plan = edit.plan, importance = edit.importance, executionNotes = notes.ifEmpty { null }, customized = if (generated && ownChange && !shared) true else task.customized,
    ), sectionsTouched)
}
