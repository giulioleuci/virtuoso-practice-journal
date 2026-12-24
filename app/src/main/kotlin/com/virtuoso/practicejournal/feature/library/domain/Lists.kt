package com.virtuoso.practicejournal.feature.library.domain

import com.virtuoso.practicejournal.core.domain.CollectionItem
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.alphabetical



data class LibraryFilter(
    val subjectId: Int? = null, val kind: LibraryKind? = null, val composer: String? = null, val collectionId: Int? = null, val techniqueId: Int? = null,
    val favoritesOnly: Boolean = false, val repertoireOnly: Boolean = false,
)

/** Items passing every filter that is set. */
fun filterLibrary(items: List<LibraryItem>, f: LibraryFilter, links: List<CollectionItem> = emptyList()): List<LibraryItem> {
    val inCollection = f.collectionId?.let { id -> links.filter { it.collectionId == id }.map { it.itemId }.toSet() }
    return items.filter { i ->
        (f.subjectId == null || i.subjectId == f.subjectId) && (f.kind == null || i.kind == f.kind) && (f.composer == null || i.composer == f.composer) && (inCollection == null || i.id in inCollection) &&
            (f.techniqueId == null || f.techniqueId in i.techniqueIds.orEmpty()) && (!f.favoritesOnly || i.isFavorite == true) && (!f.repertoireOnly || i.inRepertoire == true)
    }
}

enum class LibrarySort { recent, title, titleDesc, composer }

fun sortLibrary(items: List<LibraryItem>, by: LibrarySort, locale: String, repertoireFirst: Boolean = false, favoritesFirst: Boolean = false): List<LibraryItem> {
    val names = alphabetical(locale); val title = compareBy<LibraryItem, String>(names) { it.title }
    val order = when (by) {
        LibrarySort.recent -> compareByDescending { it.createdAt }
        LibrarySort.titleDesc -> title.reversed()
        LibrarySort.composer -> compareBy<LibraryItem, String>(names) { it.composer.orEmpty() }.then(title)
        LibrarySort.title -> title
    }
    return items.sortedWith(compareByDescending<LibraryItem> { repertoireFirst && it.inRepertoire == true }.thenByDescending { favoritesFirst && it.isFavorite == true }.then(order))
}
