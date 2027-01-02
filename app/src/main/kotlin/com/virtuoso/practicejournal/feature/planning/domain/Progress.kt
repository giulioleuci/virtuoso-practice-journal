package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.latestMarks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.standingOf



/** Latest result per subtask over the whole history of the task's material (or of the task itself, if free-form), measured against the
 *  section's goal tempo, else the material's, else the target saved with the result. */
fun taskProgress(task: Task, sessions: List<Session>, item: LibraryItem?, segments: List<Segment>, /** Count the sessions on several materials, which name none, by their marks on these sections. */ shared: Boolean = false): Standing {
    val own = segments.map { it.id }.toSet()
    val history = if (task.itemId == null) sessions.filter { it.taskId == task.id } else sessions.mapNotNull { s ->
        when { s.itemId == task.itemId -> s; shared && s.itemId == null -> s.copy(marks = s.marks.filter { m -> m.members.any { it in own } }); else -> null }
    }
    // A whole-piece entry covers every section; a group covers each of its members.
    fun inPlan(m: SegmentMark) = task.plan.isEmpty() || task.plan.any { e -> e.members.isEmpty() || m.members.any { e.covers(it) } }
    val parts = task.plan.sectionIds().ifEmpty { segments.map { it.id } }
    return standingOf(segments, item?.goal, { tempos -> tempos.none { it.members.isEmpty() } && parts.any { id -> tempos.none { it.covers(id) } } }) { has -> latestMarks(history, has).values.filter(::inPlan) }
}
