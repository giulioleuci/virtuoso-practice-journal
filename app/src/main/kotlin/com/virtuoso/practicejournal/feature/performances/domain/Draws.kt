package com.virtuoso.practicejournal.feature.performances.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.ProgrammeDraw
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.orNull
import kotlinx.serialization.Serializable

/** Something to play: a material, whole or one section of it. */
@Serializable data class ToPlay(val itemId: Int, val sectionId: Int? = null)

/** A place in a programme: a piece always played, whole or section by section, or, with a `draw`, those of which only `count` are. */
class Stop(val name: String, val draw: ProgrammeDraw?, val from: List<ToPlay>) {
    val count get() = minOf(draw?.count ?: from.size, from.size)
    val itemIds get() = from.map { it.itemId }.distinct()
}

/** The programme in its order; what is drawn together stands where the first of its materials does. `parts`: the sections played of the materials not played whole. `sections`: the ones a material still has. */
fun stopsOf(programme: List<LibraryItem>, draws: List<ProgrammeDraw>?, parts: Map<Int, List<Int>>, sections: (Int) -> List<Segment>): List<Stop> {
    val there = programme.map { it.id }.toSet()
    fun played(itemId: Int, ids: List<Int>) = if (ids.isEmpty()) emptyList() else sections(itemId).filter { it.id in ids }
    fun toPlay(itemId: Int, own: List<Segment>) = own.map { ToPlay(itemId, it.id) }.ifEmpty { listOf(ToPlay(itemId)) }
    return programme.flatMap { item -> draws.orEmpty().filter { d -> d.from.any { it.item == item.id } }.ifEmpty { listOf(item) } }.distinct().map { key ->
        if (key is ProgrammeDraw) Stop(key.name, key, key.from.filter { it.item in there }.flatMap { toPlay(it.item, played(it.item, it.sections)) })
        else (key as LibraryItem).let { val own = played(it.id, parts[it.id].orEmpty()); Stop(listOfNotNull(it.title, own.joinToString { s -> s.label }.orNull()).joinToString(" · "), null, toPlay(it.id, own)) }
    }
}

/** What is played this time, in the order it comes out. */
fun List<Stop>.drawn(random: () -> Double): List<ToPlay> = flatMap { stop -> if (stop.draw == null) stop.from else stop.from.map { it to random() }.sortedBy { it.second }.take(stop.count).map { it.first } }
