package com.virtuoso.practicejournal.feature.planning.domain

import com.virtuoso.practicejournal.core.domain.byMaterial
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



/** Of a task on several materials, the one studied whole: drawn by itself, with no section in the plan. `parted`: the materials of the planned sections. */
fun Task.wholeItem(parted: Set<Int>): Int? = if (itemId != null || plan.none { it.segmentId == null }) null
    else drawn?.firstNotNullOfOrNull { key -> key.removePrefix("item:").takeIf { it != key }?.toInt()?.takeIf { it !in parted } }

/** Latest result per subtask over the whole history of the task's material (or of the task itself, if free-form), measured against the
 *  section's goal tempo, else the material's, else the target saved with the result. */
fun taskProgress(task: Task, sessions: List<Session>, item: LibraryItem?, segments: List<Segment>): Standing {
    val history = if (task.itemId == null) sessions.filter { it.taskId == task.id } else sessions.byMaterial(segments.associate { it.id to task.itemId })[task.itemId].orEmpty()
    // A whole-piece entry covers every section; a group covers each of its members.
    fun inPlan(m: SegmentMark) = task.plan.isEmpty() || task.plan.any { e -> e.members.isEmpty() || m.members.any { e.covers(it) } }
    val parts = task.plan.sectionIds().ifEmpty { segments.map { it.id } }
    return standingOf(segments, item?.goal, { tempos -> tempos.none { it.members.isEmpty() } && parts.any { id -> tempos.none { it.covers(id) } } }) { has -> latestMarks(history, has).values.filter(::inPlan) }
}
