package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.latestMarks
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.meanRating
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.tempoAttainment



/** Latest result per subtask over the whole history of the task's material (or of the task itself, if free-form), measured against the
 *  section's goal tempo, else the material's, else the target saved with the result. */
fun taskProgress(task: Task, sessions: List<Session>, item: LibraryItem?, segments: List<Segment>): Standing {
    val history = sessions.filter { if (task.itemId != null) it.itemId == task.itemId else it.taskId == task.id }
    // A whole-piece entry covers every section; a group covers each of its members.
    fun inPlan(m: SegmentMark) = task.plan.isEmpty() || task.plan.any { e -> e.members.isEmpty() || m.members.any { e.covers(it) } }
    fun latest(has: (SegmentMark) -> Boolean) = latestMarks(history, has).values.filter(::inPlan)
    return Standing(
        tempoAttainment(latestMarks(history).values.filter(::inPlan)) { m -> segments.find { it.id == m.segmentId }?.goal ?: item?.goal },
        meanConfidence(latest { it.confidence != null }), meanRating(latest { it.relaxation != null }, RatingKey.relaxation),
    )
}
