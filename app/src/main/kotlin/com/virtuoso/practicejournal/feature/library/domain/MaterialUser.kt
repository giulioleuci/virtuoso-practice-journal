package com.virtuoso.practicejournal.feature.library.domain

import com.virtuoso.practicejournal.core.domain.LibraryItem

/** A feature that keeps records about the materials of the library. The library asks these before it changes or deletes one, and never touches their records itself. */
interface MaterialUser {
    /** Whether something of the history rests on the material: it is then only hidden, never erased. */
    fun studied(itemId: Int): Boolean = false
    /** Whether the material must stay one that can be performed. */
    fun performs(itemId: Int): Boolean = false
    /** The ones of these sections that its records name: they are only hidden too. */
    fun naming(itemId: Int, segmentIds: Set<Int>): Set<Int> = emptySet()
    /** These sections of `item` are gone. */
    fun sectionsRemoved(item: LibraryItem, segmentIds: Set<Int>) {}
    /** Erases every record about a material never studied; returns what puts them back. */
    fun forget(itemId: Int, segmentIds: Set<Int>): () -> Unit
}
