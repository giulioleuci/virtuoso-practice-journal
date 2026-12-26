package com.virtuoso.practicejournal.feature.practice.domain

import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.sectionIds

// Practicing at once, from a material. Lists of sections: an empty one stands for the whole material.

/** The sections offered at first: those of the `latest` session, or all of them when there is none. */
fun startingSections(sections: List<Segment>, latest: Session?): List<Int> {
    val all = sections.map { it.id }; val studied = latest?.marks?.sectionIds() ?: return all
    return all.filter { it in studied }
}

/** The task of the day that `fits` and is still to do: one already `begun`, else the first. `tasks`: in the order of the day. */
fun todaysTask(tasks: List<Task>, begun: (Task) -> Boolean, fits: (Task) -> Boolean): Task? =
    tasks.filter { !it.done && it.skipped != true && fits(it) }.let { open -> open.find(begun) ?: open.firstOrNull() }

/** What changes in a plan of `planned` sections to study the `chosen` ones; null stands for the whole material. */
class SectionChanges(planned: List<Int>, chosen: List<Int>) {
    private fun List<Int>.parts(): List<Int?> = ifEmpty { listOf(null) }
    val added = chosen.parts() - planned.parts().toSet()
    val removed = planned.parts() - chosen.parts().toSet()
    val any get() = added.isNotEmpty() || removed.isNotEmpty()
}
