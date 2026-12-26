package com.virtuoso.practicejournal.core.domain

/** Whether a section is to be played from memory: like its material, unless it says otherwise. */
fun Segment.memorized(item: LibraryItem?) = toMemorize ?: (item?.memorized == true)
/** What of a material is to be played from memory: its sections, or null for the whole of one that has none. */
fun partsToMemorize(item: LibraryItem, sections: List<Segment>): List<Int?> = 
    if (sections.isNotEmpty()) sections.filter { it.memorized(item) }.map { it.id } else if (item.memorized) listOf(null) else emptyList()

/** The `parts` known from memory after each day that said something of them, oldest first. The latest answer on a part wins; one on the whole piece speaks for all of them. */
fun knownByDay(parts: List<Int?>, sessions: List<Session>): List<Pair<String, Set<Int?>>> {
    val known = mutableSetOf<Int?>()
    return sessions.sortedWith(chronological).mapNotNull { s ->
        val answers = s.marks.filter { it.fromMemory != null }.ifEmpty { return@mapNotNull null }
        for (m in answers) parts.filter { m.segmentId == null || it in m.members }.let { if (m.fromMemory == true) known += it else known -= it.toSet() }
        s.date to known.toSet()
    }.toMap().toList()
}

/** How much of a material is known from memory: `known` parts of `total`, and the names of the `others`. */
data class Memory(val known: Int, val total: Int, val others: List<String>)
/** Null when nothing of the material is to be memorised. */
fun memoryOf(item: LibraryItem, sections: List<Segment>, sessions: List<Session>): Memory? {
    val parts = partsToMemorize(item, sections).ifEmpty { return null }; val known = knownByDay(parts, sessions).lastOrNull()?.second.orEmpty()
    return Memory(known.size, parts.size, sections.filter { it.id in parts && it.id !in known }.map { it.label })
}
