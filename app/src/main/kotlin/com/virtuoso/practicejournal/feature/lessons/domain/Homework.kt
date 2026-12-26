package com.virtuoso.practicejournal.feature.lessons.domain

import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.plain

// ---------- Homework ----------

/** Homework still to do: unplanned, or planned with at least one linked task not yet done or skipped. */
fun isOpenAssignment(a: Assignment, activeTasks: Map<Int, Task>): Boolean {
    if (a.ignored == true) return false
    val linked = a.taskIds.mapNotNull { activeTasks[it] }
    return linked.isEmpty() || linked.any { !it.done && it.skipped != true }
}

private const val PROPOSED = 3
private val SPEED = Regex("\\d+\\s*bpm")
private val BETWEEN = Regex("[^\\p{L}\\p{N}]+")
private val String.isNumber get() = all(Char::isDigit)
/** Written without spaces between the words. */
private val String.isJoined get() = any { Character.isIdeographic(it.code) }
/** The words that tell a name from another: not the ones of one or two letters. */
private fun wordsOf(text: String) = plain(text).split(BETWEEN).filter { it.isNotEmpty() && (it.length > 2 || it.isNumber || it.isJoined) }.distinct()

/**
 * The materials, each with its sections, that the text of a homework seems to name: at most three, the ones with a section named first, then the best match, then the last practiced (`recent`, the
 * latest first). One word of the title is enough, but numbers on both sides must agree: "Hanon 5" is no. 5 and not no. 7. One already
 * `tied` comes again only for sections named since.
 */
fun homeworkMatches(text: String, items: List<LibraryItem>, sections: List<Segment>, recent: List<Int>, tied: List<Picked> = emptyList()): List<Picked> {
    val whole = plain(text).replace(SPEED, " "); val said = wordsOf(whole).toSet(); if (said.isEmpty()) return emptyList()
    fun said(word: String) = word in said || word.isJoined && word in whole
    val numbers = said.filter { it.isNumber }; val order = recent.withIndex().associate { (at, id) -> id to at }
    fun named(item: LibraryItem) = sections.filter { s -> s.itemId == item.id && wordsOf(s.label).let { it.isNotEmpty() && it.all(::said) } }.map { it.id }
    val more = items.mapNotNull { item -> tied.find { it.item == item.id }?.let { p -> p.copy(sections = p.sections.union(named(item)).toList()).takeIf { it != p } } }
    return more + items.filter { item -> tied.none { it.item == item.id } }.mapNotNull { item ->
        val title = wordsOf(item.title); val found = title.filter(::said); val own = title.filter { it.isNumber }
        if (found.all { it.isNumber } || own.isNotEmpty() && numbers.isNotEmpty() && own.none { it in numbers }) null else Triple(item, named(item), found.size.toDouble() / title.size)
    }.sortedWith(compareBy({ (_, parts) -> parts.isEmpty() }, { -it.third }, { order[it.first.id] ?: Int.MAX_VALUE })).take(PROPOSED - minOf(more.size, PROPOSED)).map { (item, parts) -> Picked(item.id, parts) }
}
