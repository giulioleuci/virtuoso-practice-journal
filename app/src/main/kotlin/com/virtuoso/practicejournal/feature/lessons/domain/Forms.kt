package com.virtuoso.practicejournal.feature.lessons.domain

import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.ui.t



/** Problems of a teacher's weekly schedule. */
fun lessonRuleErrors(subjectId: Int?, teacher: String, startDate: String, schedules: List<LessonScheduleSlot>, t: I18n): List<String> = listOfNotNull(
    "errors.pickSubject".takeIf { subjectId == null }, "errors.teacherRequired".takeIf { teacher.isBlank() }, "errors.dateRequired".takeIf { startDate.isEmpty() }, "teacher.schedules".takeIf { schedules.isEmpty() },
    "errors.endTimeAfterStart".takeIf { schedules.any { it.startTime.isEmpty() || it.endTime.isEmpty() || it.startTime >= it.endTime } },
).map { t(it) }
