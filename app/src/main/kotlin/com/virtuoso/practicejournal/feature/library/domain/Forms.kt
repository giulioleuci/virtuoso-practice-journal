package com.virtuoso.practicejournal.feature.library.domain

import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.libraryItem
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.segment



/** Problems of a library item and its sections, each message once. */
fun libraryItemErrors(item: LibraryItem, segments: List<Segment>, t: I18n): List<String> = (problems { libraryItem(item) }.map { problem ->
    when (problem.substringBefore(':')) {
        "title" -> "errors.titleRequired"
        "subjectId" -> "errors.pickSubject"
        "targetBpm" -> if (item.targetBpm == null || item.noteVal == null) "library.error.tempoPair" else "library.error.fields"
        else -> "library.error.fields"
    }
} + listOfNotNull("segments.invalid".takeIf { segments.any { s -> problems { segment(s) }.isNotEmpty() } })).distinct().map { t(it) }

/** Whether the bars of a section make no sense: one without the other, or in the wrong order. */
fun hasBadBars(s: Segment) = problems { segment(s.copy(label = "x", targetBpm = null, noteVal = null)) }.any { it.startsWith("bar") }

/** The number after a printed one: "12" gives "13" and "no. 09" gives "no. 10". One that does not end with a number stays. */
fun nextNumber(reference: String): String = Regex("\\d{1,9}$").replace(reference.trim()) { "${it.value.toInt() + 1}".padStart(it.value.length, '0') }
