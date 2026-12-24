package com.virtuoso.practicejournal.domain

/** Blocking problems of the forms, as messages ready to show, and what the forms save. */

private fun methodErrors(marks: List<SegmentMark>, t: I18n) = methodsPending(marks).let { if (it > 0) listOf(t("methods.missingSummary", "count" to it)) else emptyList() }

/** Blocking problems of a new session, the first kind found: something studied, every studied section fully rated, valid fields. */
fun newSessionErrors(notes: String, marks: List<SegmentMark>, t: I18n): List<String> {
    if (marks.isEmpty()) return listOf(t("rating.pickStudied"))
    fun missing(rating: RatingKey) = marks.count { rating in missingRatings(it) }
    missing(RatingKey.confidence).let { if (it > 0) return listOf(t("rating.missingSummary", "count" to it)) }
    missing(RatingKey.relaxation).let { if (it > 0) return listOf(t("rating.missingRelaxation", "count" to it)) }
    return methodErrors(marks, t).ifEmpty { problems { newSession(notes, marks) } }
}

/** Blocking problems of an edited session, all at once. Ratings stay optional: old sessions may lack them. */
fun editedSessionErrors(date: String, notes: String, marks: List<SegmentMark>, t: I18n): List<String> =
    listOfNotNull(t("session.dateRequired").takeIf { date.isEmpty() }, t("rating.pickStudied").takeIf { marks.isEmpty() }) + methodErrors(marks, t) + problems { session(notes, marks) }

/** Problems of a task, new or edited. */
fun taskErrors(subjectId: Int?, linkType: TaskLinkType?, itemId: Int?, collectionId: Int?, title: String, date: String, plan: List<SegmentEntry>, t: I18n): List<String> = listOfNotNull(
    "errors.pickSubject".takeIf { subjectId == null }, "errors.pickItem".takeIf { linkType == TaskLinkType.item && itemId == null }, "errors.pickCollection".takeIf { linkType == TaskLinkType.collection && collectionId == null },
    "errors.titleRequired".takeIf { title.isBlank() }, "errors.dateRequired".takeIf { date.isEmpty() }, "errors.bpmRange".takeIf { plan.any { it.bpm != null && it.bpm !in BPM_MIN..BPM_MAX } },
).map { t(it) }

enum class EndMode { never, nextLesson, date, count }
/** The "repeat" choices of a new task. Numbers are null while their field is empty. */
data class RecurrenceState(
    val enabled: Boolean = false, val kind: RecurrenceKind = RecurrenceKind.weekdays, val days: List<Int> = listOf(1, 3, 5), val everyX: Int = 2, val startDate: String = today(),
    val endMode: EndMode = EndMode.never, val endDate: String = "", val occurrences: Int = 10,
) {
    fun build(nextLessonDate: String?): TaskRecurrence? = if (!enabled) null else TaskRecurrence(
        kind, days.sorted().takeIf { kind == RecurrenceKind.weekdays }, everyX.takeIf { kind == RecurrenceKind.interval }, startDate,
        when (endMode) { EndMode.date -> endDate.ifEmpty { null }; EndMode.nextLesson -> nextLessonDate; EndMode.never -> schoolYearEnd(); EndMode.count -> null }, occurrences.takeIf { endMode == EndMode.count },
    )
    fun errors(nextLessonDate: String?, t: I18n): List<String> = if (!enabled) emptyList() else listOfNotNull(
        "errors.pickOneDay".takeIf { kind == RecurrenceKind.weekdays && days.isEmpty() }, "errors.intervalRange".takeIf { kind == RecurrenceKind.interval && everyX !in 1..60 },
        "errors.setEndDate".takeIf { endMode == EndMode.date && endDate.isEmpty() }, "errors.noUpcomingLesson".takeIf { endMode == EndMode.nextLesson && nextLessonDate == null },
        "errors.occurrencesRange".takeIf { endMode == EndMode.count && occurrences !in 1..200 },
    ).map { t(it) }
}

/** Problems of a teacher's weekly schedule. */
fun lessonRuleErrors(subjectId: Int?, teacher: String, startDate: String, schedules: List<LessonScheduleSlot>, t: I18n): List<String> = listOfNotNull(
    "errors.pickSubject".takeIf { subjectId == null }, "errors.teacherRequired".takeIf { teacher.isBlank() }, "errors.dateRequired".takeIf { startDate.isEmpty() }, "teacher.schedules".takeIf { schedules.isEmpty() },
    "errors.endTimeAfterStart".takeIf { schedules.any { it.startTime.isEmpty() || it.endTime.isEmpty() || it.startTime >= it.endTime } },
).map { t(it) }

/** Problems of a library item and its sections, each message once. */
fun libraryItemErrors(item: LibraryItem, segments: List<Segment>, t: I18n): List<String> = (problems { libraryItem(item) }.map { problem ->
    when (problem.substringBefore(':')) {
        "title" -> "errors.titleRequired"
        "subjectId" -> "errors.pickSubject"
        "targetBpm" -> if (item.targetBpm == null || item.noteVal == null) "library.error.tempoPair" else "library.error.fields"
        else -> "library.error.fields"
    }
} + listOfNotNull("segments.invalid".takeIf { segments.any { s -> problems { segment(s) }.isNotEmpty() } })).distinct().map { t(it) }

/** Title offered for the picked material: the piece, plus its section or how many. */
fun linkedTitle(item: LibraryItem, sections: List<Segment>, t: I18n): String =
    if (sections.isEmpty()) item.title else "${item.title} — ${if (sections.size == 1) sections[0].label else t("library.segments", "count" to sections.size)}"

/** What the form of an existing task holds. `segmentIds`: sections picked in the form; `planChanged`: their tempo, layers or repetitions were touched too. */
data class TaskEdit(
    val subjectId: Int, val linkType: TaskLinkType, val itemId: Int?, val collectionId: Int?, val title: String, val date: String, val plan: List<SegmentEntry>,
    val importance: TaskImportance, val executionNotes: String, val segmentIds: List<Int>, val planChanged: Boolean,
)
/** Traits belonging to the whole series; only the ones present were edited. */
data class SeriesEdit(val tempo: TempoEdit? = null, val skip: SkipSettings? = null, val order: SubtaskOrder? = null) { val any get() = tempo != null || skip != null || order != null }
/** A new tempo rule, or none. */
data class TempoEdit(val rule: TempoProgressionRule?)
/** The task as edited; `own`: the activity itself changed, not only its series traits. */
data class TaskPatch(val task: Task, val own: Boolean, val sectionsTouched: Boolean)

/** What saving the edit form writes. Series traits alone leave the activity itself alone; a change kept to this occurrence (`shared` false) marks it as customized, so later changes of its series or routine skip it. */
fun taskPatch(task: Task, edit: TaskEdit, series: SeriesEdit, shared: Boolean): TaskPatch {
    val title = edit.title.trim(); val notes = edit.executionNotes.trim()
    val sectionsTouched = edit.planChanged || edit.segmentIds != task.plan.sectionIds()
    val ownChange = sectionsTouched || edit.subjectId != task.subjectId || title != task.title || edit.date != task.date || edit.itemId != task.itemId || edit.collectionId != task.collectionId ||
        notes != task.executionNotes.orEmpty() || edit.importance != (task.importance ?: TaskImportance.medium)
    val traits = task.copy(subtaskOrder = series.order ?: task.subtaskOrder)
    if (!ownChange && series.any) return TaskPatch(traits, false, sectionsTouched)
    val generated = task.studyRoutineId != null || task.seriesRootId != null
    return TaskPatch(traits.copy(
        subjectId = edit.subjectId, linkType = edit.linkType, itemId = edit.itemId.takeIf { edit.linkType == TaskLinkType.item }, collectionId = edit.collectionId.takeIf { edit.linkType == TaskLinkType.collection },
        title = title, date = edit.date, plan = edit.plan, importance = edit.importance, executionNotes = notes.ifEmpty { null }, customized = if (generated && ownChange && !shared) true else task.customized,
    ), true, sectionsTouched)
}
