package com.virtuoso.practicejournal.feature.performances.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.ProgrammeDraw
import com.virtuoso.practicejournal.core.domain.Segment
import kotlinx.serialization.Serializable

/** Something to play: a material, whole or one section of it. */
@Serializable data class ToPlay(val itemId: Int, val sectionId: Int? = null)

/** A place in a programme: a piece always played or, with a `draw`, those of which only `count` are. */
class Stop(val name: String, val draw: ProgrammeDraw?, val from: List<ToPlay>) {
    val count get() = minOf(draw?.count ?: 1, from.size)
    val itemIds get() = from.map { it.itemId }.distinct()
}

/** The programme in its order; what is drawn together stands where the first of its materials does. `sections`: the ones a material still has. */
fun stopsOf(programme: List<LibraryItem>, draws: List<ProgrammeDraw>?, sections: (Int) -> List<Segment>): List<Stop> {
    val there = programme.map { it.id }.toSet()
    return programme.flatMap { item -> draws.orEmpty().filter { d -> d.from.any { it.item == item.id } }.ifEmpty { listOf(item) } }.distinct().map { key ->
        if (key is ProgrammeDraw) Stop(key.name, key, key.from.filter { it.item in there }.flatMap { p -> sections(p.item).filter { it.id in p.sections }.map { ToPlay(p.item, it.id) }.ifEmpty { listOf(ToPlay(p.item)) } })
        else (key as LibraryItem).let { Stop(it.title, null, listOf(ToPlay(it.id))) }
    }
}

/** What is played this time, in the order it comes out. */
fun List<Stop>.drawn(random: () -> Double): List<ToPlay> = flatMap { stop -> stop.from.map { it to random() }.sortedBy { it.second }.take(stop.count).map { it.first } }
